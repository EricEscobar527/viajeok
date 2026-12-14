package cloud.doublee.viajeok.reader

import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

/**
 * Re-checks billing from the accessibility service, so it doesn't depend on
 * the driver opening ViajeOK: many leave analysis on for weeks and only open
 * DiDi or Uber. Without this, someone who never reopened the app stayed free
 * after billing was switched on, and a subscriber was cut off the day after
 * each renewal (the app only learned about renewals when opened).
 *
 * Same backend and contract as the app (lib/billing/): `GET app/config` and
 * `POST subscriptions/verify`. Any network or server error keeps the current
 * lock, like the app keeps its cached entitlement.
 */
class BillingSync(private val state: ReaderState, private val debug: Boolean) {
    @Volatile private var inFlight = false

    /** Cheap enough to call on every accessibility event. */
    fun maybeRun() {
        val now = System.currentTimeMillis()
        if (inFlight || state.apiBase == null || !isDue(now, state.billingCheckedAt, state.lockAt)) return
        inFlight = true
        state.billingCheckedAt = now
        Thread {
            try {
                run()
            } catch (e: Throwable) {
                // Never let a failed check take the service (and reading) down.
                Log.w(TAG, "billing check failed: $e")
            } finally {
                inFlight = false
            }
        }.start()
    }

    private fun run() {
        val base = state.apiBase ?: return
        // What the app had pushed when this check started; see [changedMeanwhile].
        val startLock = state.lockAt
        val token = state.purchaseToken
        val config = request("$base/app/config", null) ?: return
        val paywall = config.optBoolean("paywall_enabled", false)
        val entitlement = if (paywall && token != null) {
            val body = JSONObject()
                .put("package_name", PACKAGE)
                .put("product_id", state.productId)
                .put("purchase_token", token)
                .put("install_id", state.installId ?: "")
            val res = request("$base/subscriptions/verify", body) ?: return
            Entitlement(res.optBoolean("active", false), parseTime(res.optString("expires_at", "")))
        } else {
            null
        }
        val now = System.currentTimeMillis()
        val lock = decideLock(paywall, entitlement, state.lockAt, now)
        if (changedMeanwhile(startLock, token, state.lockAt, state.purchaseToken)) {
            if (debug) Log.d(TAG, "billing check dropped: the app updated billing meanwhile")
            return
        }
        if (debug) Log.d(TAG, "billing check: paywall=$paywall token=${token != null} entitlement=$entitlement lock ${state.lockAt} -> $lock")
        if (lock != state.lockAt) state.lockAt = lock
    }

    /** null on any failure (no connection, non-2xx, bad JSON). */
    private fun request(url: String, body: JSONObject?): JSONObject? {
        val conn = URL(url).openConnection() as HttpURLConnection
        return try {
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.setRequestProperty("Authorization", "Bearer ${state.apiToken}")
            conn.setRequestProperty("Accept", "application/json")
            if (body != null) {
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            if (conn.responseCode !in 200..299) {
                Log.w(TAG, "billing check: HTTP ${conn.responseCode} from $url")
                return null
            }
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } catch (e: Exception) {
            Log.w(TAG, "billing check: $e")
            null
        } finally {
            conn.disconnect()
        }
    }

    /** What the backend verified; [expiresAt] in epoch millis, null if none. */
    data class Entitlement(val active: Boolean, val expiresAt: Long?)

    companion object {
        private const val TAG = "ViajeOK"
        private const val PACKAGE = "cloud.doublee.viajeok"
        private const val TIMEOUT_MS = 20_000
        const val HOUR = 3_600_000L
        const val DAY = 24 * HOUR

        /** Same as the app's `SubscriptionController.lockGrace`. */
        const val GRACE_MS = DAY

        /** Normal re-check interval. */
        const val EVERY_MS = 12 * HOUR

        /** Re-check interval from a day before the lock: a renewal must lift it. */
        const val NEAR_LOCK_EVERY_MS = HOUR

        fun isDue(now: Long, checkedAt: Long, lockAt: Long): Boolean {
            val since = now - checkedAt
            if (since < 0 || since >= EVERY_MS) return true
            return lockAt > 0 && now >= lockAt - DAY && since >= NEAR_LOCK_EVERY_MS
        }

        /**
         * The new lock time (0 = never), following the app's rules
         * (`SubscriptionController.lockAt`):
         * - billing off: never locked;
         * - a verified subscription: its expiry + [GRACE_MS], or now if inactive;
         * - no purchase on this phone: locked now, unless the app already set
         *   a future lock (a subscription it verified before this phone had
         *   its purchase token: keep it until the app re-verifies).
         */
        fun decideLock(paywall: Boolean, entitlement: Entitlement?, current: Long, now: Long): Long = when {
            !paywall -> 0L
            entitlement != null -> {
                val expires = entitlement.expiresAt
                val valid = entitlement.active && (expires == null || expires > now)
                if (!valid) now else expires?.plus(GRACE_MS) ?: 0L
            }
            current == 0L -> now
            else -> current
        }

        /**
         * The app pushed a new lock or purchase token while this check was
         * on the network (e.g. the driver bought right then): the app's
         * answer is newer, so the check must not overwrite it with one based
         * on the old purchase.
         */
        fun changedMeanwhile(startLock: Long, startToken: String?, lockNow: Long, tokenNow: String?): Boolean =
            lockNow != startLock || tokenNow != startToken

        fun parseTime(iso: String): Long? = runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()
            ?: runCatching { java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli() }.getOrNull()
    }
}
