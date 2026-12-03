package cloud.doublee.viajeok.reader

/**
 * A trip offer as read from the DiDi/Uber/Rappi screen. Uber deliveries
 * and Rappi only give a combined distance, so [hasPickup] is false there
 * and the pickup fields are 0. Rappi shows no time at all, so [hasTime] is
 * false and $/h can't be known. On inDrive a time or distance hidden by
 * the card is estimated; then [estimated] is true and the popup says "≈".
 */
data class TripOffer(
    val fare: Double,
    val pickupMinutes: Double,
    val pickupKm: Double,
    val tripMinutes: Double,
    val tripKm: Double,
    val hasPickup: Boolean = true,
    val hasTime: Boolean = true,
    val estimated: Boolean = false,
) {
    // The driver isn't paid for driving to the passenger, so pickup counts too.
    val totalKm get() = pickupKm + tripKm
    val totalMinutes get() = pickupMinutes + tripMinutes
    val perKm get() = if (totalKm > 0) fare / totalKm else 0.0
    val perHour get() = if (hasTime && totalMinutes > 0) fare / (totalMinutes / 60) else 0.0

    val legs get() = TripLegs(pickupMinutes, pickupKm, tripMinutes, tripKm, hasPickup)
}

/** The time/distance part of an offer, readable even when the fare isn't. */
data class TripLegs(
    val pickupMinutes: Double,
    val pickupKm: Double,
    val tripMinutes: Double,
    val tripKm: Double,
    val hasPickup: Boolean,
)

/**
 * Extracts an offer from the visible texts of an offer card. Formats seen:
 *
 * - DiDi: "$46.04", "8 min (1.8 km)", "24 min (8.7 km)", "Aceptar $46.04",
 *   counter-offer chips "$47.04", "$2.46 de tarifa base dinámica".
 * - Uber rides: "$152.75" or "MXN209.86", "A 8 min (3.8 km)",
 *   "Viaje: 1 h 25 min (32.8 km)", "$14.83/km (estimado)", "+$8.00 incluido".
 * - Uber Moto: legs without "A"/"Viaje:", "$14.91 Turbo+ incluido",
 *   "Incluye un monto extra de $11"; surge chips on the map OCR as "$ 1.3~1.4x".
 * - Uber deliveries: "MXN44", "Total: 26 min (11.4 km)", "Puede incluir propinas".
 * - Rappi (SoyRappi), read by [parseRappi] only: "Nuevo pedido" / "Aceptar
 *   pedido", "$24.00", the route's total "2.4 km" (alone or "$51.00 9.1 km"),
 *   no time.
 * - inDrive: read by [InDriveParser] only (see there).
 *
 * Two legs mean pickup then trip; a single "Total" leg covers everything.
 */
object TripParser {
    // "1 h 5 min (12.3 km)", "8 min (1.8 km)", "3 min (800 m)". OCR also
    // reads "km" as "knm" or "krn".
    private val leg = Regex(
        """(?:(\d+)\s*h\s*)?(\d+)\s*min\w*\s*\(\s*(\d+(?:[.,]\d+)?)\s*(k(?:rn|[mn]{1,2})|m)\s*\)""",
        RegexOption.IGNORE_CASE,
    )

    // "$46.04", "MXN209.86", "MXN 44", "MX$1,046.50"; phones set to a
    // comma-decimal language show Uber fares as "136,20 MXN" or
    // "1.046,50 MXN". A currency marker is required so ratings, counts and
    // street numbers are never taken as fares.
    private val money = Regex(
        """(?:MXN\s*\$?|MX\$|\$)\s?(\d{1,3}(?:,\d{3})+(?:\.\d{1,2})?|\d+,\d{1,2}(?!\d)|\d+(?:\.\d{1,2})?)""" +
            """|(\d{1,3}(?:\.\d{3})+(?:,\d{1,2})?|\d+(?:[.,]\d{1,2})?)\s*MXN""",
        RegexOption.IGNORE_CASE,
    )
    private val acceptButton = Regex("""aceptar|accept""", RegexOption.IGNORE_CASE)
    private val total = Regex("""total""", RegexOption.IGNORE_CASE)

    // Amounts that are not the fare: rates, bonuses already included, tips.
    private val notFareLine = Regex(
        """inclu[iy]|propina|tarifa base|din[aá]mica|estimad""",
        RegexOption.IGNORE_CASE,
    )
    private val rateSuffix = Regex("""^\s*/\s*(km|h|hr|min)""", RegexOption.IGNORE_CASE)

    // Uber's surge chips on the map ("⚡1.3~1.4x"): OCR reads the bolt as "$".
    private val multiplierSuffix = Regex("""^\s*(?:[~\-–]\s*\d+(?:[.,]\d+)?\s*)?x""", RegexOption.IGNORE_CASE)

    // OCR reads digits as look-alike letters: "lh 44 min" (1 h), "O9 min",
    // "1O min". Inside number tokens (and an hour count right before "h"),
    // map O/o → 0 and l/I/| → 1. Tokens without any digit are left alone,
    // so words aren't touched.
    private val numberToken = Regex(
        """(?<![A-Za-zÀ-ÿ])(?=[0-9OolI|.,]*\d)[0-9OolI|][0-9OolI|.,]*(?![A-Za-zÀ-ÿ])""",
    )
    private val hourDigit = Regex("""(?<![A-Za-zÀ-ÿ0-9])[lI|](?=\s*h\s*\d)""")

    internal fun ocrDigits(line: String): String =
        numberToken.replace(hourDigit.replace(line, "1")) { m ->
            m.value.replace('O', '0').replace('o', '0').replace('l', '1').replace('I', '1').replace('|', '1')
        }

    /** Reads the offer of [app]'s screen: Rappi and inDrive have their own formats. */
    fun parse(texts: List<String>, app: String?): TripOffer? = when (app) {
        ReaderState.RAPPI_COURIER -> parseRappi(texts)
        ReaderState.INDRIVE_DRIVER -> InDriveParser.parse(texts)
        else -> parse(texts)
    }

    /**
     * Whether [offer] is the card the popup already shows. Legs identify it,
     * so a misread fare on a later poll isn't a new offer. On inDrive the
     * times come from map chips our popup may cover, so the fare and the
     * card's pickup distance identify it instead.
     */
    fun sameOffer(offer: TripOffer, shown: TripOffer?, app: String?): Boolean = when (app) {
        ReaderState.INDRIVE_DRIVER ->
            shown != null && offer.fare == shown.fare && kotlin.math.abs(offer.pickupKm - shown.pickupKm) < 0.05
        else -> offer.legs == shown?.legs
    }

    /**
     * For a read that found no whole offer: whether another offer card than
     * [shown] is on screen, so the popup should go now instead of after the
     * usual delay. Only inDrive, where drivers open requests one after
     * another from its list; elsewhere always false.
     */
    fun otherOffer(texts: List<String>, shown: TripOffer, app: String?): Boolean =
        app == ReaderState.INDRIVE_DRIVER && InDriveParser.otherOffer(texts, shown)

    /**
     * For a read that found no whole offer: whether [shown]'s card is still
     * on screen (our popup can cover part of it). The same legs mean the
     * same card; on inDrive, the same fare on its "Aceptar por" button.
     */
    fun stillShowing(texts: List<String>, shown: TripOffer, app: String?): Boolean = when (app) {
        ReaderState.INDRIVE_DRIVER -> InDriveParser.acceptFare(texts) == shown.fare
        else -> shown.legs == legs(texts, app)
    }

    /**
     * For support diagnostics: text that has an offer's shape (its legs or
     * an accept button) whether or not it parsed, so "read but not
     * recognized" can be told apart from an idle screen.
     */
    fun looksLikeOffer(texts: List<String>, app: String?): Boolean =
        legs(texts, app) != null || texts.any { acceptButton.containsMatchIn(it) }

    /** [legs] for [app]'s screen. */
    fun legs(texts: List<String>, app: String?): TripLegs? = when (app) {
        ReaderState.RAPPI_COURIER -> rappiLegs(texts)
        ReaderState.INDRIVE_DRIVER -> InDriveParser.legs(texts.map { ocrDigits(it.trim()) })?.tripLegs
        else -> legs(texts)
    }

    /** DiDi and Uber. */
    fun parse(texts: List<String>): TripOffer? {
        val clean = texts.map(::ocrDigits)
        val legs = legs(clean) ?: return null
        val fare = fare(clean) ?: return null
        return TripOffer(fare, legs.pickupMinutes, legs.pickupKm, legs.tripMinutes, legs.tripKm, legs.hasPickup)
    }

    // Rappi cards have no "min (km)" legs, just the route's total distance.
    // A distance and a fare alone could be anything on Rappi's other screens
    // (an order in progress), so the new-order header is required too.
    private val rappiNewOrder = Regex("""nuevo\s*pedido|aceptar\s*pedido""", RegexOption.IGNORE_CASE)
    private val rappiDistance = Regex(
        """(?<![\d.,])(\d+(?:[.,]\d+)?)\s*(?:k(?:rn|[mn]{1,2}))(?![A-Za-zÀ-ÿ])""",
        RegexOption.IGNORE_CASE,
    )

    fun parseRappi(texts: List<String>): TripOffer? {
        val clean = texts.map(::ocrDigits)
        val legs = rappiLegs(clean) ?: return null
        val fare = fare(clean) ?: return null
        return TripOffer(fare, 0.0, 0.0, 0.0, legs.tripKm, hasPickup = false, hasTime = false)
    }

    private fun rappiLegs(texts: List<String>): TripLegs? {
        val clean = texts.map(::ocrDigits)
        if (clean.none { rappiNewOrder.containsMatchIn(it) }) return null
        val digits = clean.firstNotNullOfOrNull { rappiDistance.find(it) }?.groupValues?.get(1) ?: return null
        val km = rappiKm(digits)?.takeIf { it > 0 } ?: return null
        return TripLegs(0.0, 0.0, 0.0, km, hasPickup = false)
    }

    // Rappi always shows one decimal ("2.0 km", "9.1 km"). Its small, tight
    // font makes OCR drop the point ("91 km"), so a number without one gets
    // it back before the last digit.
    private fun rappiKm(digits: String): Double? = when {
        digits.contains('.') || digits.contains(',') -> digits.replace(',', '.').toDoubleOrNull()
        digits.length >= 2 -> "${digits.dropLast(1)}.${digits.last()}".toDoubleOrNull()
        else -> digits.toDoubleOrNull()
    }

    fun legs(texts: List<String>): TripLegs? {
        class Leg(val minutes: Double, val km: Double, val isTotal: Boolean)

        val found = texts.map(::ocrDigits).flatMap { line ->
            leg.findAll(line).map { m ->
                val minutes = (m.groupValues[1].toIntOrNull() ?: 0) * 60.0 + m.groupValues[2].toDouble()
                val dist = m.groupValues[3].replace(',', '.').toDouble()
                val km = if (m.groupValues[4].startsWith("k", ignoreCase = true)) dist else dist / 1000
                Leg(minutes, km, total.containsMatchIn(line.substring(0, m.range.first)))
            }.toList()
        }

        val parts = found.filter { !it.isTotal }
        if (parts.size >= 2) {
            return TripLegs(parts[0].minutes, parts[0].km, parts[1].minutes, parts[1].km, hasPickup = true)
        }
        val all = found.firstOrNull { it.isTotal } ?: return null
        return TripLegs(0.0, 0.0, all.minutes, all.km, hasPickup = false)
    }

    // DiDi's accept button repeats the real fare ("Aceptar $46.04"), unlike
    // the counter-offer chips next to it, so it wins. Otherwise the first
    // amount that isn't a rate, a surge multiplier, an included bonus or a tip.
    private fun fare(texts: List<String>): Double? {
        texts.firstOrNull { acceptButton.containsMatchIn(it) }
            ?.let { money.find(it) }
            ?.let { return amount(it) }

        for (line in texts) {
            if (notFareLine.containsMatchIn(line)) continue
            for (m in money.findAll(line)) {
                val before = line.substring(0, m.range.first).trimEnd()
                val after = line.substring(m.range.last + 1)
                if (before.endsWith("+") || rateSuffix.containsMatchIn(after) || multiplierSuffix.containsMatchIn(after)) continue
                return amount(m)
            }
        }
        return null
    }

    // Group 1: "$" first, "," is a thousands separator unless it has only 1–2
    // digits after it. Group 2: "MXN" last, "." groups thousands, "," is decimal.
    private fun amount(m: MatchResult): Double? {
        val (prefixed, suffixed) = m.destructured
        val digits = when {
            prefixed.isNotEmpty() ->
                if (Regex(""",\d{1,2}$""").containsMatchIn(prefixed)) prefixed.replace(',', '.') else prefixed.replace(",", "")
            Regex("""\.\d{3}""").containsMatchIn(suffixed) -> suffixed.replace(".", "").replace(',', '.')
            else -> suffixed.replace(',', '.')
        }
        return digits.toDoubleOrNull()
    }
}
