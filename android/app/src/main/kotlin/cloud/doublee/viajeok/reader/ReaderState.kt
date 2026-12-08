package cloud.doublee.viajeok.reader

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Settings pushed from Flutter (via MainActivity) plus the running flag,
 * stored natively so the accessibility service can read them without a
 * Flutter engine.
 */
class ReaderState(context: Context) {
    private val prefs = context.getSharedPreferences("trip_reader", Context.MODE_PRIVATE)

    /** The user's start/stop choice; reads false while [locked]. */
    var running: Boolean
        get() = prefs.getBoolean("running", false) && !locked
        set(v) = prefs.edit().putBoolean("running", v).apply()

    /**
     * Epoch millis after which analysis stops until the app unlocks it again
     * (subscription lapsed or not bought); 0 = never. Pushed from Dart
     * (lib/billing/) so a lapsed subscription stops even if the app isn't
     * reopened.
     */
    var lockAt: Long
        get() = prefs.getLong("lock_at", 0L)
        set(v) = prefs.edit().putLong("lock_at", v).apply()

    val locked: Boolean
        get() = lockAt in 1..System.currentTimeMillis()

    /** The user turned analysis on, but [lockAt] has stopped it. */
    val stoppedByLock: Boolean
        get() = prefs.getBoolean("running", false) && locked

    /**
     * What [BillingSync] needs to re-check billing without the app: the
     * backend (same as support), the subscription and this install's
     * purchase token, if it ever bought one. Pushed from Dart.
     */
    val apiBase: String? get() = prefs.getString("api_base", null)?.takeIf { it.isNotBlank() }
    val apiToken: String get() = prefs.getString("api_token", "") ?: ""
    val productId: String get() = prefs.getString("product_id", null) ?: "viajeok_mensual"
    val purchaseToken: String? get() = prefs.getString("purchase_token", null)
    val installId: String? get() = prefs.getString("install_id", null)

    /** When [BillingSync] last asked the backend (epoch millis). */
    var billingCheckedAt: Long
        get() = prefs.getLong("billing_checked_at", 0L)
        set(v) = prefs.edit().putLong("billing_checked_at", v).apply()

    /** When the "open ViajeOK" notice was last shown over a ride app. */
    var lockNoticeAt: Long
        get() = prefs.getLong("lock_notice_at", 0L)
        set(v) = prefs.edit().putLong("lock_notice_at", v).apply()

    /**
     * [billing] = {apiBase, apiToken, productId, installId, purchaseToken?}.
     * A missing purchaseToken keeps the stored one: it only changes when
     * a purchase is verified.
     */
    fun setBilling(billing: Map<*, *>) {
        val edit = prefs.edit()
            .putString("api_base", billing["apiBase"] as? String)
            .putString("api_token", billing["apiToken"] as? String)
            .putString("product_id", billing["productId"] as? String)
            .putString("install_id", billing["installId"] as? String)
        (billing["purchaseToken"] as? String)?.let { edit.putString("purchase_token", it) }
        edit.apply()
    }

    /**
     * For support reports only (MainActivity `diagnostics`): which ride app
     * the service last saw in front and when, and when it last read an
     * offer. Times only, never what the offer said.
     */
    var lastRideApp: String?
        get() = prefs.getString("diag_ride_app", null)
        set(v) = prefs.edit().putString("diag_ride_app", v).apply()
    var lastRideAppAt: Long
        get() = prefs.getLong("diag_ride_app_at", 0L)
        set(v) = prefs.edit().putLong("diag_ride_app_at", v).apply()
    var lastOfferAt: Long
        get() = prefs.getLong("diag_offer_at", 0L)
        set(v) = prefs.edit().putLong("diag_offer_at", v).apply()

    /** The supported ride apps are fixed; the user can't change them. */
    val packages: Set<String> = setOf(DIDI_DRIVER, UBER_DRIVER, RAPPI_COURIER, INDRIVE_DRIVER)

    val filters: List<TripFilter>
        get() {
            val json = JSONArray(prefs.getString("filters", "[]"))
            return (0 until json.length()).mapNotNull { i ->
                val o = json.getJSONObject(i)
                val kind = FilterKind.entries.firstOrNull { it.name == o.getString("kind") }
                kind?.let { TripFilter(it, o.getBoolean("enabled"), o.getDouble("value")) }
            }
        }

    /**
     * The user's own texts for the top of the popup, or null when they
     * turned labels off or wrote none for this verdict. Random each call.
     */
    fun labelFor(accept: Boolean): String? {
        if (!prefs.getBoolean("labels_on", false)) return null
        val json = JSONArray(prefs.getString(if (accept) "labels_accept" else "labels_reject", "[]"))
        return (0 until json.length()).map { json.getString(it) }.filter { it.isNotBlank() }.randomOrNull()
    }

    /**
     * [config] = {filters: [{kind, enabled, value}],
     * labels: {enabled, accept: [String], reject: [String]}}
     */
    fun setConfig(config: Map<*, *>) {
        val labels = config["labels"] as? Map<*, *>
        prefs.edit()
            .putString("filters", JSONArray((config["filters"] as List<*>).map { JSONObject(it as Map<*, *>) }).toString())
            .putBoolean("labels_on", labels?.get("enabled") == true)
            .putString("labels_accept", JSONArray(labels?.get("accept") as? List<*> ?: emptyList<Any>()).toString())
            .putString("labels_reject", JSONArray(labels?.get("reject") as? List<*> ?: emptyList<Any>()).toString())
            .apply()
    }

    companion object {
        const val DIDI_DRIVER = "com.didiglobal.driver"
        const val UBER_DRIVER = "com.ubercab.driver"

        /** SoyRappi, Rappi's courier app (not com.grability.rappi, the customers' app). */
        const val RAPPI_COURIER = "com.rappi.storekeeper"

        /** inDrive: one app for passengers and drivers. */
        const val INDRIVE_DRIVER = "sinet.startup.inDriver"
    }
}
