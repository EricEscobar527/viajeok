package cloud.doublee.viajeok.reader

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import cloud.doublee.viajeok.R

/**
 * "Lectura de pantalla": reads the trip offer from DiDi/Uber/Rappi while analysis
 * is running, and shows [TripOverlay] with the verdict. Uses the apps'
 * accessibility text when they expose it, and falls back to [ScreenOcr]
 * when an offer card is on screen without readable text (DiDi).
 */
class TripReaderService : AccessibilityService() {
    private lateinit var state: ReaderState
    private lateinit var overlay: TripOverlay
    private lateinit var ocr: ScreenOcr
    private lateinit var billing: BillingSync
    private val handler = Handler(Looper.getMainLooper())
    private var debug = false

    /** The offer the popup is showing, so each card is shown only once. */
    private var currentOffer: TripOffer? = null
    private var scanQueued = false
    private var polling = false

    private val scan = Runnable {
        scanQueued = false
        scanScreen()
    }

    // DiDi's offer card fires no accessibility events while it's shown, so
    // while a ride app is in front the screen is re-read on a timer too.
    private val poll = object : Runnable {
        override fun run() {
            if (!state.running || !rideAppInFront()) {
                polling = false
                offerGone()
                return
            }
            inPoll = true
            scanScreen()
            inPoll = false
            handler.postDelayed(this, nextPollDelay ?: POLL_MS)
            nextPollDelay = null
        }
    }

    // Set by [deferEventRead] when it runs inside a poll: that poll's next
    // run is moved after the deferred read, instead of a second chain.
    private var inPoll = false
    private var nextPollDelay: Long? = null
    private var hidePending = false
    private val hide = Runnable {
        hidePending = false
        overlay.hide()
        currentOffer = null
    }

    // Stopping analysis from the app hides the popup right away.
    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if ((key == "running" || key == "lock_at") && !state.running) handler.post(hide)
    }

    override fun onServiceConnected() {
        instance = this
        state = ReaderState(this)
        overlay = TripOverlay(this)
        debug = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        ReadStats.reset()
        ocr = ScreenOcr(this, debug)
        billing = BillingSync(state, debug)
        Log.i(TAG, "reader connected, ocr supported=${ocr.isSupported}")
        getSharedPreferences("trip_reader", Context.MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(prefsListener)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        // Billing is re-checked here too, not only when the app is opened.
        // Guarded: nothing in it may ever get in the way of reading offers.
        runCatching { billing.maybeRun() }
        if (!state.running) {
            runCatching { if (state.stoppedByLock) maybeShowLockNotice(event.packageName?.toString()) }
            return
        }
        val pkg = event.packageName?.toString() ?: return
        if (debug) Log.v(TAG, "event ${AccessibilityEvent.eventTypeToString(event.eventType)} pkg=$pkg")
        if (pkg !in state.packages) return
        lastEventAt = System.currentTimeMillis()
        // Offer cards fire bursts of events; scan once per burst.
        queueScan(SCAN_DELAY_MS)
        if (!polling) {
            polling = true
            handler.postDelayed(poll, POLL_MS)
        }
    }

    /**
     * Analysis was on but billing stopped it (no subscription, or it
     * lapsed): tells the driver over the ride app, at most every
     * [LOCK_NOTICE_EVERY_MS], instead of alerts silently stopping.
     */
    private fun maybeShowLockNotice(pkg: String?) {
        if (pkg == null || pkg !in state.packages || overlay.isShowing) return
        val now = System.currentTimeMillis()
        if (now - state.lockNoticeAt in 0 until LOCK_NOTICE_EVERY_MS) return
        state.lockNoticeAt = now
        overlay.showNotice(getString(R.string.lock_notice_title), getString(R.string.lock_notice_body), pkg)
        hidePending = true
        handler.postDelayed(hide, LOCK_NOTICE_MS)
    }

    /** Package of the app in front; kept when its window is hidden from us. */
    private var frontPackage: String? = null

    // While DiDi shows an offer its window can come back with no root (the
    // app hides it from accessibility services), so a missing root keeps the
    // last known front app instead of meaning "left the ride app".
    private fun rideAppInFront(): Boolean {
        val front = windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive }
        val pkg = front?.root?.packageName?.toString()
        if (pkg != null) frontPackage = pkg
        if (debug) {
            Log.d(TAG, "front=${front?.title} root=$pkg kept=$frontPackage windows=" +
                windows.joinToString { "${it.type}:${it.title}:${it.root?.packageName}:${if (it.isActive) "A" else ""}" })
        }
        val inFront = frontPackage in state.packages
        if (inFront) noteRideApp(frontPackage!!)
        return inFront
    }

    // For support diagnostics; written at most every 30 s while polling.
    private var notedAt = 0L
    private fun noteRideApp(pkg: String) {
        val now = System.currentTimeMillis()
        if (now - notedAt < NOTE_EVERY_MS && pkg == state.lastRideApp) return
        notedAt = now
        state.lastRideApp = pkg
        state.lastRideAppAt = now
    }

    private fun scanScreen() {
        val texts = readTexts()
        val offer = TripParser.parse(texts, frontPackage)
        if (debug) {
            Log.d(TAG, "scan texts(${texts.size})=${texts.take(60).joinToString(" | ")}")
            Log.d(TAG, "offer=$offer")
        }

        // DiDi exposes no offer text at all, and its view tree gives no
        // reliable "offer showing" signal, so whenever a ride app is in
        // front and its text has no offer, the screenshot decides.
        if (offer != null) {
            showOffer(offer)
            return
        }
        // inDrive's accessibility text has the card's buttons as soon as it's
        // up (never on the waiting map): then skip the half-size check.
        val cardUp = frontPackage == ReaderState.INDRIVE_DRIVER && InDriveParser.cardButtons(texts)
        scanWithOcr(cardUp)
    }

    // Busy or rate-limited reads are skipped; the next poll retries, or
    // sooner when a card is known to be up (see [retrySoon]).
    private fun scanWithOcr(cardUp: Boolean = false) {
        // inDrive needs full size for its small map chips, but only once a
        // card may be on screen: while the driver waits, a half-size read
        // (like DiDi's, about a third of the CPU) is enough to see one
        // appear. With a popup up, or the card's buttons in the
        // accessibility text, every read is full size, as before.
        val cheapFirst = frontPackage == ReaderState.INDRIVE_DRIVER && currentOffer == null && !cardUp
        val started = ocr.read(
            exclude = overlay.screenBounds(),
            fullSize = frontPackage in FULL_SIZE_OCR && !cheapFirst,
            fullIf = if (cheapFirst) InDriveParser::mayShowCard else null,
        ) { lines ->
            val offer = TripParser.parse(lines, frontPackage)
            if (debug) Log.d(TAG, "ocr lines(${lines.size})=${lines.joinToString(" | ")} offer=$offer")
            when {
                offer != null -> showOffer(offer)
                // Our popup can cover the fare on tall cards (Uber), or a map
                // chip on inDrive; the same card still on screen keeps it.
                currentOffer?.let { TripParser.stillShowing(lines, it, frontPackage) } == true ->
                    offerStillVisible()
                // inDrive: the driver opened another request; drop this popup
                // now, so the next read sees the whole new card.
                currentOffer?.let { TripParser.otherOffer(lines, it, frontPackage) } == true -> {
                    offerStillVisible()
                    hide.run()
                }
                else -> {
                    val partial = TripParser.looksLikeOffer(lines, frontPackage)
                    if (partial) ReadStats.unrecognized++
                    offerGone()
                    // A card caught mid-animation (or half covered): look
                    // again as soon as Android allows instead of at the next
                    // poll. At most twice in a row, so a screen that only
                    // resembles an offer (a trip in progress) isn't read
                    // faster than usual for long.
                    if (partial && noLiveOffer()) retrySoon() else fastRetries = 0
                }
            }
        }
        if (!started) {
            if (debug) Log.v(TAG, "ocr not started (busy or too soon)")
            // A card is known to be up but this read came too soon after the
            // last one: take it the moment Android allows, not 0.2–1.2 s later.
            if (cardUp && noLiveOffer() && !ocr.isBusy) retrySoon()
            else deferEventRead()
        }
    }

    /**
     * No popup, or only one already on its way out (its card was seen gone
     * and [hide] is pending). Fast retries must not wait for that hide: in
     * the Dec 14, 2026 live test, inDrive requests opened one after another
     * lost 0.3–0.7 s each because the previous popup's 2.5 s counted as an
     * offer still on screen.
     */
    private fun noLiveOffer() = currentOffer == null || hidePending

    // When the last ride-app event came, and which one already got a deferred read.
    private var lastEventAt = 0L
    private var deferredEventAt = 0L

    /**
     * DiDi and Uber have no offer text, so the burst of events when a card
     * appears is the only early sign of it. If that read was refused by
     * Android's ~1/s screenshot limit, it's taken the moment the limit
     * allows instead of at the next poll (the Dec 14, 2026 live test lost
     * ~1 s there on most DiDi offers). Once per event, only with no popup
     * up, and the poll is moved after it, so no read is added.
     */
    private fun deferEventRead() {
        if (frontPackage != ReaderState.DIDI_DRIVER && frontPackage != ReaderState.UBER_DRIVER) return
        if (currentOffer != null || lastEventAt == deferredEventAt) return
        if (System.currentTimeMillis() - lastEventAt > EVENT_FRESH_MS) return
        deferredEventAt = lastEventAt
        val delay = ocr.msUntilReady + RETRY_SLACK_MS
        if (debug) Log.d(TAG, "event read deferred $delay ms")
        queueScan(delay)
        if (inPoll) {
            nextPollDelay = delay + POLL_MS
        } else if (polling) {
            handler.removeCallbacks(poll)
            handler.postDelayed(poll, delay + POLL_MS)
        }
    }

    private var fastRetries = 0

    private fun retrySoon() {
        if (fastRetries >= MAX_FAST_RETRIES) return
        fastRetries++
        if (debug) Log.d(TAG, "retry in ${ocr.msUntilReady} ms")
        queueScan(ocr.msUntilReady + RETRY_SLACK_MS)
    }

    private fun queueScan(delay: Long) {
        if (scanQueued) return
        scanQueued = true
        handler.postDelayed(scan, delay)
    }

    // Card gone (accepted, rejected or expired): hide shortly after the last
    // time it was seen. Later "gone" reads must not push the hide back, or
    // the popup would linger as long as polling keeps finding nothing.
    private fun offerGone() {
        if (overlay.isShowing && !hidePending) {
            hidePending = true
            handler.postDelayed(hide, HIDE_AFTER_GONE_MS)
        }
    }

    private fun offerStillVisible() {
        handler.removeCallbacks(hide)
        hidePending = false
    }

    private fun showOffer(offer: TripOffer) {
        if (!state.running) return
        fastRetries = 0
        offerStillVisible()
        // A misread fare on a later poll of the same card isn't a new offer.
        if (!TripParser.sameOffer(offer, currentOffer, frontPackage)) {
            currentOffer = offer
            state.lastOfferAt = System.currentTimeMillis()
            ReadStats.offers++
            val failed = TripEvaluator.failed(offer, state.filters)
            // Picked once per offer, so later polls of it keep the same text.
            overlay.show(offer, failed, frontPackage, state.labelFor(failed.isEmpty()))
            if (debug) Log.d(TAG, "popup shown $frontPackage fare=${offer.fare} failed=${failed.size}")
        }
    }

    /**
     * Debug builds only: runs a saved screenshot through OCR → parser →
     * filters → popup. Lets Uber/DiDi/Rappi cards be checked
     * on a real phone without a live offer (see DebugOfferActivity).
     */
    fun analyzeForDebug(bitmap: android.graphics.Bitmap, app: String, onResult: (String) -> Unit) {
        if (!debug) return
        ocr.recognize(bitmap) { lines ->
            val offer = TripParser.parse(lines, app)
            val failed = offer?.let { TripEvaluator.failed(it, state.filters) }
            Log.d(TAG, "debug-image lines(${lines.size})=${lines.joinToString(" | ")}")
            Log.d(TAG, "debug-image offer=$offer failed=$failed")
            if (offer != null) {
                overlay.show(offer, failed!!, app, state.labelFor(failed.isEmpty()))
            } else {
                overlay.hide()
            }
            onResult("offer=$offer failed=$failed")
        }
    }

    /**
     * Once, right after setup: a made-up green popup labeled as an example,
     * so new users see what ViajeOK does before their first real offer.
     */
    fun showSample(label: String) {
        handler.post {
            if (currentOffer != null) return@post
            val sample = TripOffer(fare = 85.0, pickupMinutes = 4.0, pickupKm = 1.5, tripMinutes = 16.0, tripKm = 8.5)
            overlay.show(sample, emptyList(), null, label)
            hidePending = true
            handler.postDelayed(hide, SAMPLE_MS)
        }
    }

    /** Removes the popup and switches this service off in Android settings. */
    @androidx.annotation.RequiresApi(android.os.Build.VERSION_CODES.N)
    fun turnOff() {
        handler.removeCallbacksAndMessages(null)
        overlay.hide()
        currentOffer = null
        disableSelf()
    }

    /**
     * Debug builds only: reads the screen exactly like a live poll of [app]
     * would (screenshot, crop, scaling, OCR, parser, popup), for a replayed
     * screenshot shown by DebugOfferActivity. The lines are logged as
     * "ocr lines(...)" by [scanWithOcr].
     */
    fun readScreenForDebug(app: String) {
        if (!debug) return
        handler.post {
            hide.run()
            frontPackage = app
            if (!ocr.isSupported) return@post
            scanWithOcrForDebug(attempts = 5)
        }
    }

    private fun scanWithOcrForDebug(attempts: Int) {
        val before = ReadStats.shots
        scanWithOcr()
        // Rate-limited or busy: try again shortly.
        if (ReadStats.shots == before && attempts > 0) handler.postDelayed({ scanWithOcrForDebug(attempts - 1) }, 600)
    }

    /** Debug builds only: the replayed screenshot left the screen. */
    fun hideDebugPopup() {
        if (debug) handler.post(hide)
    }


    /** Text and content descriptions from every window of a monitored app. */
    private fun readTexts(): List<String> {
        val roots = (windows.mapNotNull { it.root } + listOfNotNull(rootInActiveWindow))
            .filter { it.packageName?.toString() in state.packages }
            .distinct()
        val texts = mutableListOf<String>()
        fun walk(node: AccessibilityNodeInfo, depth: Int) {
            if (depth > MAX_DEPTH) return
            node.text?.toString()?.takeIf { it.isNotBlank() }?.let(texts::add)
            node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let(texts::add)
            for (i in 0 until node.childCount) node.getChild(i)?.let { walk(it, depth + 1) }
        }
        for (root in roots) walk(root, 0)
        return texts
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        handler.removeCallbacksAndMessages(null)
        if (::overlay.isInitialized) overlay.hide()
        if (::ocr.isInitialized) ocr.close()
        if (::state.isInitialized) {
            getSharedPreferences("trip_reader", Context.MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(prefsListener)
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ViajeOK"
        private const val SCAN_DELAY_MS = 250L
        private const val HIDE_AFTER_GONE_MS = 2500L
        private const val MAX_DEPTH = 40
        private const val POLL_MS = 1200L
        private const val NOTE_EVERY_MS = 30_000L
        private const val SAMPLE_MS = 6000L
        private const val LOCK_NOTICE_MS = 8000L
        private const val LOCK_NOTICE_EVERY_MS = 3 * 3_600_000L
        private const val MAX_FAST_RETRIES = 2
        private const val RETRY_SLACK_MS = 30L
        private const val EVENT_FRESH_MS = 1000L

        // Small text that half-size OCR misreads: Rappi's distance chip,
        // inDrive's map chips.
        private val FULL_SIZE_OCR = setOf(ReaderState.RAPPI_COURIER, ReaderState.INDRIVE_DRIVER)

        /** The running service, for the debug-only image check. */
        var instance: TripReaderService? = null
            private set

        fun isEnabled(context: Context): Boolean {
            val me = ComponentName(context, TripReaderService::class.java).flattenToString()
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            return enabled.split(':').any { it.equals(me, ignoreCase = true) }
        }
    }
}
