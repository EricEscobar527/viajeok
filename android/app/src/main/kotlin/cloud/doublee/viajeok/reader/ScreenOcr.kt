package cloud.doublee.viajeok.reader

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.Display
import androidx.annotation.RequiresApi
import com.google.mlkit.common.sdkinternal.MlKitContext
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/**
 * Reads text from a screenshot, for ride apps that draw the offer card
 * without accessibility text (DiDi renders it with Flutter). Uses the
 * accessibility screenshot API, so there's no screen-share prompt, and
 * on-device ML Kit OCR, so nothing leaves the phone.
 */
class ScreenOcr(private val service: AccessibilityService, private val debug: Boolean) {
    // If ML Kit can't start (it once crashed here in release builds when R8
    // stripped its internals), OCR is just unavailable: the service keeps
    // running instead of taking the whole app down with it.
    // If it fails, it's retried every RETRY_INIT_MS instead of leaving
    // reading off until the service restarts.
    private var recognizer: TextRecognizer? = null
    private var lastInitAt = 0L

    private fun initRecognizer() {
        lastInitAt = System.currentTimeMillis()
        recognizer = runCatching {
            MlKitContext.initializeIfNeeded(service.applicationContext)
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }.onFailure { Log.e(TAG, "OCR unavailable", it) }.getOrNull()
        ReadStats.ocrUnavailable = recognizer == null
    }

    init {
        initRecognizer()
    }

    private var busy = false
    private var lastShotAt = 0L

    /** Bumped per capture, so a late answer from one given up on is ignored. */
    private var generation = 0

    val isSupported get() = recognizer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    /** A capture or OCR is running; its result is on the way. */
    val isBusy get() = busy

    /** How long until Android's ~1/s screenshot limit allows the next capture. */
    val msUntilReady get() = (MIN_INTERVAL_MS - (System.currentTimeMillis() - lastShotAt)).coerceAtLeast(0L)

    /**
     * Calls [onLines] with the recognized lines, top to bottom, or with an
     * empty list on failure. Returns false (and does nothing) if a capture
     * is already in flight or Android's ~1/s screenshot limit would hit.
     * Lines overlapping [exclude] (screen coordinates; our own popup) are
     * dropped. [fullSize] skips the usual half-size scaling, for cards with
     * small text (Rappi's distance chip). With [fullIf], the screenshot is
     * read at half size first and, only if [fullIf] accepts those lines,
     * the same screenshot is read again at full size (inDrive: a card's
     * small map chips need full size, but seeing that a card is there
     * doesn't, and most reads find none).
     */
    fun read(
        exclude: Rect? = null,
        fullSize: Boolean = false,
        fullIf: ((List<String>) -> Boolean)? = null,
        onLines: (List<String>) -> Unit,
    ): Boolean {
        val now = System.currentTimeMillis()
        if (recognizer == null && now - lastInitAt > RETRY_INIT_MS) initRecognizer()
        if (!isSupported) {
            if (debug) Log.d(TAG, "ocr skipped: unsupported (recognizer=${recognizer != null})")
            return false
        }
        // A capture or OCR whose callback never came back would leave
        // `busy` set forever and silently stop all reading; give it up.
        if (busy && now - lastShotAt > BUSY_TIMEOUT_MS) {
            Log.w(TAG, "ocr stuck for ${now - lastShotAt} ms; retrying")
            busy = false
            generation++
            ReadStats.shotFailures++
            ReadStats.lastFailCode = STUCK_CODE
        }
        if (busy) return false
        if (now - lastShotAt < MIN_INTERVAL_MS) return false
        busy = true
        lastShotAt = System.currentTimeMillis()
        ReadStats.shots++
        val mine = ++generation
        val keepFull = !fullSize && fullIf != null
        capture(fullSize, keepFull) { shot ->
            // Given up on after BUSY_TIMEOUT_MS: a newer capture owns `busy`.
            if (mine != generation) {
                shot?.recycle()
                return@capture
            }
            if (shot == null) {
                busy = false
                onLines(emptyList())
                return@capture
            }
            fun finish(lines: List<String>) {
                if (mine != generation) return
                busy = false
                ReadStats.lastLines = lines.size
                if (lines.isEmpty()) ReadStats.noText++
                onLines(lines)
            }
            val ocrStart = System.currentTimeMillis()
            // Debug builds save the OCR input only after the result is out,
            // so the saving never delays the popup or skews timings.
            recognize(shot.image, exclude?.let { toImage(it, shot.image, shot.scale) }) { lines ->
                val full = shot.full
                val firstMs = System.currentTimeMillis() - ocrStart
                if (full == null || mine != generation || fullIf?.invoke(lines) != true) {
                    if (debug) logTiming(firstMs, null)
                    finish(lines)
                    if (debug) saveForDebug(full ?: shot.image)
                    shot.image.recycle()
                    full?.recycle()
                    return@recognize
                }
                shot.image.recycle()
                if (debug) Log.d(TAG, "ocr full-size pass")
                val fullStart = System.currentTimeMillis()
                recognize(full, exclude?.let { toImage(it, full, 1) }) { fullLines ->
                    if (debug) logTiming(firstMs, System.currentTimeMillis() - fullStart)
                    finish(fullLines)
                    if (debug) saveForDebug(full)
                    full.recycle()
                }
            }
        }
        return true
    }

    /** A capture ready for OCR at [scale]; [full] is the unscaled one, if kept. */
    private class Shot(val image: Bitmap, val scale: Int, val full: Bitmap?) {
        fun recycle() {
            image.recycle()
            full?.recycle()
        }
    }

    /** OCR of an already captured image; lines overlapping [skip] are dropped. */
    fun recognize(bitmap: Bitmap, skip: Rect? = null, onLines: (List<String>) -> Unit) {
        val recognizer = recognizer ?: return onLines(emptyList())
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result ->
                onLines(
                    result.textBlocks.flatMap { it.lines }
                        .filter { line -> skip == null || line.boundingBox?.let { Rect.intersects(it, skip) } != true }
                        .sortedBy { it.boundingBox?.top ?: 0 }
                        .map { it.text },
                )
            }
            .addOnFailureListener {
                Log.w(TAG, "ocr failed", it)
                onLines(emptyList())
            }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun capture(fullSize: Boolean, keepFull: Boolean, onShot: (Shot?) -> Unit) {
        service.takeScreenshot(
            Display.DEFAULT_DISPLAY,
            service.mainExecutor,
            object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(shot: AccessibilityService.ScreenshotResult) {
                    gotShotAt = System.currentTimeMillis()
                    val hw = Bitmap.wrapHardwareBuffer(shot.hardwareBuffer, shot.colorSpace)
                    shot.hardwareBuffer.close()
                    if (hw == null) {
                        ReadStats.shotFailures++
                        ReadStats.lastFailCode = -1
                        return onShot(null)
                    }
                    // Skip the status bar. Our own popup is removed by bounds
                    // instead, since tall cards (Uber) start near the top.
                    val top = (hw.height * CROP_TOP).toInt()
                    cropTopPx = top
                    val soft = hw.copy(Bitmap.Config.ARGB_8888, false)
                    hw.recycle()
                    // Half resolution is plenty for DiDi's and Uber's large
                    // text and keeps OCR cheap enough to run every poll.
                    // Cropped and scaled in one step: no full-size copy
                    // (~14 MB per read) is made just to be thrown away.
                    if (!fullSize && !keepFull) {
                        val half = android.graphics.Matrix().apply { setScale(1f / SCALE, 1f / SCALE) }
                        val small = Bitmap.createBitmap(soft, 0, top, soft.width, soft.height - top, half, true)
                        if (small !== soft) soft.recycle()
                        return onShot(Shot(small, SCALE, null))
                    }
                    val cropped = Bitmap.createBitmap(soft, 0, top, soft.width, soft.height - top)
                    if (cropped !== soft) soft.recycle()
                    if (fullSize) return onShot(Shot(cropped, 1, null))
                    val small = Bitmap.createScaledBitmap(cropped, cropped.width / SCALE, cropped.height / SCALE, true)
                    onShot(Shot(small, SCALE, cropped))
                }

                override fun onFailure(errorCode: Int) {
                    Log.w(TAG, "screenshot failed: $errorCode")
                    ReadStats.shotFailures++
                    ReadStats.lastFailCode = errorCode
                    onShot(null)
                }
            },
        )
    }

    // Debug timings of the last read: capture (request → Android's answer),
    // prep (copy, crop, scale), OCR passes, and the whole read.
    private var gotShotAt = 0L

    private fun logTiming(firstMs: Long, fullMs: Long?) {
        val end = System.currentTimeMillis()
        val ocrMs = firstMs + (fullMs ?: 0)
        val shotMs = gotShotAt - lastShotAt
        val prepMs = end - gotShotAt - ocrMs
        Log.d(TAG, "timing shot=${shotMs}ms prep=${prepMs}ms ocr=${firstMs}ms" +
            (fullMs?.let { "+full=${it}ms" } ?: "") + " total=${end - lastShotAt}ms")
    }

    // Screen coordinates → the cropped, scaled image's coordinates.
    private var cropTopPx = 0

    private fun toImage(r: Rect, bitmap: Bitmap, scale: Int) =
        Rect(r.left / scale, (r.top - cropTopPx) / scale, r.right / scale, (r.bottom - cropTopPx) / scale)
            .takeIf { it.bottom > 0 && it.top < bitmap.height }

    // Debug builds keep the last few OCR inputs in cache/ocr/ to inspect with
    // `adb shell run-as cloud.doublee.viajeok ls cache/ocr`.
    private fun saveForDebug(bitmap: Bitmap) {
        runCatching {
            val dir = java.io.File(service.cacheDir, "ocr").apply { mkdirs() }
            dir.listFiles()?.sortedBy { it.name }?.dropLast(KEEP_DEBUG_SHOTS)?.forEach { it.delete() }
            val name = java.text.SimpleDateFormat("HHmmss_SSS", java.util.Locale.US).format(java.util.Date())
            java.io.File(dir, "$name.jpg").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 60, it)
            }
        }
    }

    fun close() {
        recognizer?.close()
    }

    private companion object {
        const val TAG = "ViajeOK"
        const val MIN_INTERVAL_MS = 1000L
        const val BUSY_TIMEOUT_MS = 5000L
        const val RETRY_INIT_MS = 30_000L

        /** ReadStats.lastFailCode for a capture/OCR that never answered. */
        const val STUCK_CODE = -2
        const val CROP_TOP = 0.05
        const val SCALE = 2
        const val KEEP_DEBUG_SHOTS = 40
    }
}
