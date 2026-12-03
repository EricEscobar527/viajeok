package cloud.doublee.viajeok.reader

/**
 * How screen reading went since the service started, for support
 * diagnostics (MainActivity `diagnostics`). Counts and Android's error
 * code only, never what was on screen. Kept in memory: a restarted
 * service starts over, and nothing is written on every poll.
 */
object ReadStats {
    /** When the counts started (service connected), epoch millis; 0 = never. */
    @Volatile var since = 0L

    /** Screenshots requested for OCR. */
    @Volatile var shots = 0

    /** Screenshots Android refused or returned empty. */
    @Volatile var shotFailures = 0

    /** Android's last TakeScreenshotCallback error code (-1 = no bitmap). */
    @Volatile var lastFailCode: Int? = null

    /** Screenshots where OCR found no text at all (e.g. a black capture). */
    @Volatile var noText = 0

    /** Text that looked like an offer (legs or an accept button) but didn't parse. */
    @Volatile var unrecognized = 0

    /** Offers read (new cards shown). */
    @Volatile var offers = 0

    /** Text lines in the last OCR read. */
    @Volatile var lastLines = 0

    /** ML Kit couldn't start on this phone. */
    @Volatile var ocrUnavailable = false

    fun reset() {
        since = System.currentTimeMillis()
        shots = 0
        shotFailures = 0
        lastFailCode = null
        noText = 0
        unrecognized = 0
        offers = 0
        lastLines = 0
    }
}
