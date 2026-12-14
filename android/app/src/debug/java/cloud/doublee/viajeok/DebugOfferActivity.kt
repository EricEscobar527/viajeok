package cloud.doublee.viajeok

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import cloud.doublee.viajeok.reader.ReaderState
import cloud.doublee.viajeok.reader.TripReaderService
import java.io.File

/**
 * Debug builds only. Shows a saved offer screenshot full screen and runs it
 * through the real OCR → parser → filters → popup pipeline, so ride-app
 * offer cards can be checked on a phone without a live offer:
 *
 *   adb push card.jpg /data/local/tmp/card.jpg
 *   adb shell run-as cloud.doublee.viajeok cp /data/local/tmp/card.jpg files/card.jpg
 *   adb shell am start -n cloud.doublee.viajeok/.DebugOfferActivity --es image card.jpg --es app didi
 *
 * `app` (didi | uber | rappi | indrive, default uber) picks the card format and
 * where the popup is placed. `--ez live true` reads a real screenshot of the
 * shown image the way a live poll does (crop and scaling included), instead
 * of OCR on the file.
 * The result is logged under the ViajeOK tag. Needs the accessibility
 * service enabled (the popup is drawn by it).
 */
class DebugOfferActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        show(intent)
    }

    // Launching again with another image reuses this activity.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        show(intent)
    }

    // Like a real card disappearing: the popup goes with the image.
    override fun onStop() {
        super.onStop()
        TripReaderService.instance?.hideDebugPopup()
    }

    private fun show(intent: Intent) {
        val name = intent.getStringExtra("image") ?: return finish()
        val bitmap = BitmapFactory.decodeFile(File(filesDir, name).path)
        if (bitmap == null) {
            Log.w(TAG, "debug-image: can't read files/$name")
            return finish()
        }
        setContentView(
            ImageView(this).apply {
                setBackgroundColor(Color.BLACK)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageBitmap(bitmap)
            },
        )
        val app = when (intent.getStringExtra("app")) {
            "didi" -> ReaderState.DIDI_DRIVER
            "rappi" -> ReaderState.RAPPI_COURIER
            "indrive" -> ReaderState.INDRIVE_DRIVER
            else -> ReaderState.UBER_DRIVER
        }
        // --ez ocr true: no accessibility service needed. The image is laid
        // out on a screen-sized canvas the way it's shown here, then cropped
        // and scaled like a live read, OCR'd and parsed.
        if (intent.getBooleanExtra("ocr", false)) {
            ocrLikeLive(name, bitmap, app)
            return
        }
        val service = TripReaderService.instance
        if (service == null) {
            Log.w(TAG, "debug-image: accessibility service not running")
            return
        }
        Log.d(TAG, "debug-image: analyzing $name (${bitmap.width}x${bitmap.height})")
        // --ez live true: take a real screenshot of the image once it's drawn
        // and read it exactly like a live poll (crop, scaling, OCR, popup).
        if (intent.getBooleanExtra("live", false)) {
            window.decorView.postDelayed({ service.readScreenForDebug(app) }, LIVE_DELAY_MS)
            return
        }
        service.analyzeForDebug(bitmap, app) { Log.d(TAG, "debug-image result $name: $it") }
    }

    private fun ocrLikeLive(name: String, image: android.graphics.Bitmap, app: String) {
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels
        val h = metrics.heightPixels
        val screen = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(screen).apply {
            drawColor(Color.BLACK)
            val s = minOf(w.toFloat() / image.width, h.toFloat() / image.height)
            val dw = image.width * s
            val dh = image.height * s
            drawBitmap(
                image, null,
                android.graphics.RectF((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2),
                android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG),
            )
        }
        val top = (h * 0.05).toInt()
        val full = app == ReaderState.RAPPI_COURIER || app == ReaderState.INDRIVE_DRIVER
        val k = if (full) 1f else 0.5f
        val shot = android.graphics.Bitmap.createBitmap(
            screen, 0, top, w, h - top, android.graphics.Matrix().apply { setScale(k, k) }, true,
        )
        val recognizer = com.google.mlkit.vision.text.TextRecognition.getClient(
            com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS,
        )
        val started = android.os.SystemClock.elapsedRealtime()
        recognizer.process(com.google.mlkit.vision.common.InputImage.fromBitmap(shot, 0))
            .addOnSuccessListener { result ->
                val ocrMs = android.os.SystemClock.elapsedRealtime() - started
                val lines = result.textBlocks.flatMap { it.lines }
                    .sortedBy { it.boundingBox?.top ?: 0 }
                    .map { it.text }
                val parseStart = System.nanoTime()
                val offer = cloud.doublee.viajeok.reader.TripParser.parse(lines, app)
                val parseUs = (System.nanoTime() - parseStart) / 1000
                Log.d(TAG, "debug-ocr $name ocr=${ocrMs}ms parse=${parseUs}us size=${shot.width}x${shot.height} lines(${lines.size})=${lines.joinToString(" | ")} offer=$offer")
            }
            .addOnFailureListener { Log.w(TAG, "debug-ocr $name failed", it) }
    }

    private companion object {
        const val TAG = "ViajeOK"
        const val LIVE_DELAY_MS = 900L
    }
}
