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

    /**
     * Calls [onLines] with the recognized lines, top to bottom, or with an
     * empty list on failure. Returns false (and does nothing) if a capture
     * is already in flight or Android's ~1/s screenshot limit would hit.
     * Lines overlapping [exclude] (screen coordinates; our own popup) are
     * dropped. [fullSize] skips the usual half-size scaling, for cards with
     * small text (Rappi's distance chip).
     */
    fun read(exclude: Rect? = null, fullSize: Boolean = false, onLines: (List<String>) -> Unit): Boolean {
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
        scale = if (fullSize) 1 else SCALE
        ReadStats.shots++
        val mine = ++generation
        capture { bitmap ->
            // Given up on after BUSY_TIMEOUT_MS: a newer capture owns `busy`.
            if (mine != generation) {
                bitmap?.recycle()
                return@capture
            }
            if (bitmap == null) {
                busy = false
                onLines(emptyList())
                return@capture
            }
            if (debug) saveForDebug(bitmap)
            recognize(bitmap, exclude?.let { toImage(it, bitmap) }) { lines ->
                bitmap.recycle()
                if (mine != generation) return@recognize
                busy = false
                ReadStats.lastLines = lines.size
                if (lines.isEmpty()) ReadStats.noText++
                onLines(lines)
            }
        }
        return true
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
    private fun capture(onBitmap: (Bitmap?) -> Unit) {
        service.takeScreenshot(
            Display.DEFAULT_DISPLAY,
            service.mainExecutor,
            object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(shot: AccessibilityService.ScreenshotResult) {
                    val hw = Bitmap.wrapHardwareBuffer(shot.hardwareBuffer, shot.colorSpace)
                    shot.hardwareBuffer.close()
                    if (hw == null) {
                        ReadStats.shotFailures++
                        ReadStats.lastFailCode = -1
                        return onBitmap(null)
                    }
                    // Skip the status bar. Our own popup is removed by bounds
                    // instead, since tall cards (Uber) start near the top.
                    val top = (hw.height * CROP_TOP).toInt()
                    cropTopPx = top
                    val soft = hw.copy(Bitmap.Config.ARGB_8888, false)
                    hw.recycle()
                    // Half resolution is plenty for DiDi's and Uber's large
                    // text and keeps OCR cheap enough to run every poll.
                    val cropped = Bitmap.createBitmap(soft, 0, top, soft.width, soft.height - top)
                    if (cropped !== soft) soft.recycle()
                    if (scale == 1) return onBitmap(cropped)
                    val small = Bitmap.createScaledBitmap(cropped, cropped.width / scale, cropped.height / scale, true)
                    cropped.recycle()
                    onBitmap(small)
                }

                override fun onFailure(errorCode: Int) {
                    Log.w(TAG, "screenshot failed: $errorCode")
                    ReadStats.shotFailures++
                    ReadStats.lastFailCode = errorCode
                    onBitmap(null)
                }
            },
        )
    }

    // Screen coordinates → the cropped, scaled image's coordinates.
    private var cropTopPx = 0
    private var scale = SCALE

    private fun toImage(r: Rect, bitmap: Bitmap) =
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
