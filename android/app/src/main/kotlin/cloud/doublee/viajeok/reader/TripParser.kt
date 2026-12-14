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
    // reads "km" as "knm" or "krn". Uber also writes "18 mín" and, on some
    // phones, "A 2 min y (0.5 km)": one stray letter before "(" is allowed.
    // An added delivery's total is "Total: + 26 min (+ 10.8 km)".
    private val leg = Regex(
        """(?:(\d+)\s*h\s*)?(\d+)\s*m[ií]n\w*\s*(?:[A-Za-z]\s*)?\(\s*\+?\s*(\d+(?:[.,]\d+)?)\s*(k(?:rn|[mn]{1,2})|m)\s*\)""",
        RegexOption.IGNORE_CASE,
    )

    // Uber's newer card (Dec 2026): "6 min • 3.3 km", a total line
    // "30 min • 21.5 km • $5.28/km est." above the legs, and hours as
    // "1 h 13 min • 87.2 km". OCR reads the dot as "•", "-" or nothing
    // ("6 min3.3 km", "2h 13 min79.3 km").
    private val dotLeg = Regex(
        """(?:(\d+)\s*h\s*)?(\d+)\s*m[ií]n\s*[•·∙*\-–]?\s*(\d+(?:[.,]\d+)?)\s*(k(?:rn|[mn]{1,2})|m)(?![A-Za-zÀ-ÿ])""",
        RegexOption.IGNORE_CASE,
    )
    private val rateOnLine = Regex("""/\s*km""", RegexOption.IGNORE_CASE)

    // The ride type chip above an Uber card's fare ("UberX", "Uber Priority",
    // "uberX Interurbano"). Anything above it (the day's earnings pill,
    // "$180.26") is not the offer's fare.
    private val uberProduct = Regex("""\buber\s*[a-z]*""", RegexOption.IGNORE_CASE)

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

    // A minute count made only of look-alikes ("ll min (2.8 km)" for 11 min,
    // seen live on Uber) has no digit for [numberToken] to anchor on.
    private val minuteDigits = Regex("""(?<![A-Za-zÀ-ÿ0-9])(?=[OolI|]*[lI|])[OolI|]{1,2}(?=\s*m[ií]n(?![A-Za-zÀ-ÿ]))""")

    // "3 h 1 min" read as "3hlmin" (Uber, Dec 2026): the "1" glued between
    // the hour's "h" and "min" has no digit for [numberToken] either.
    private val minuteAfterHour = Regex("""(?<=\d\s{0,2}h\s{0,2})[lI|](?=\s*m[ií]n(?![A-Za-zÀ-ÿ]))""")

    // A bold "$" read as "Ş" or "Ș" (Rappi, "Ş73.00"), only right before a number.
    private val cedillaDollar = Regex("""[ŞȘ](?=\s?\d)""")

    internal fun ocrDigits(line: String): String =
        numberToken.replace(
            minuteDigits.replace(
                minuteAfterHour.replace(hourDigit.replace(cedillaDollar.replace(line, "\\$"), "1"), "1"),
            ) { m ->
                m.value.replace('O', '0').replace('o', '0').replace('l', '1').replace('I', '1').replace('|', '1')
            },
        ) { m ->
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
        val fare = fare(clean) ?: addedFare(clean) ?: return null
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
        // The distance chip sits next to the fare (beside, below, or on older
        // cards a line or two above). Rappi's map now also has a scale bar
        // ("500 m", "1 km") at its top, far above the card, so the distance
        // nearest the fare's line wins (on a tie, the one below).
        val fareAt = clean.indexOfFirst { line -> !notFareLine.containsMatchIn(line) && money.containsMatchIn(line) }
        val found = clean.mapIndexedNotNull { i, line -> rappiDistance.find(line)?.let { i to it } }
        val nearest = if (fareAt < 0) found.firstOrNull()
        else found.minByOrNull { (i, _) -> kotlin.math.abs(i - fareAt) * 2 + if (i < fareAt) 1 else 0 }
        val digits = nearest?.second?.groupValues?.get(1) ?: return null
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

    private class Leg(val minutes: Double, val km: Double, val isTotal: Boolean)

    private fun toLeg(m: MatchResult, isTotal: Boolean): Leg {
        val minutes = (m.groupValues[1].toIntOrNull() ?: 0) * 60.0 + m.groupValues[2].toDouble()
        val digits = m.groupValues[3]
        val dist = digits.replace(',', '.').toDouble()
        var km = if (m.groupValues[4].startsWith("k", ignoreCase = true)) dist else dist / 1000
        // OCR can drop a distance's decimal point ("(13 km)" for 1.3 km).
        // Whole kilometers are real too (DiDi's "9 min (2 km)"), so only a
        // speed no car reaches in the city (over 100 km/h) is fixed.
        if (digits.length >= 2 && digits.all(Char::isDigit) && minutes > 0 && km * 60 / minutes > MAX_KMH) {
            km /= 10
        }
        return Leg(minutes, km, isTotal)
    }

    fun legs(texts: List<String>): TripLegs? {
        val clean = texts.map(::ocrDigits)
        val found = clean.flatMap { line ->
            leg.findAll(line).map { m -> toLeg(m, total.containsMatchIn(line.substring(0, m.range.first))) }.toList()
        }

        val parts = found.filter { !it.isTotal }
        if (parts.size >= 2) {
            return TripLegs(parts[0].minutes, parts[0].km, parts[1].minutes, parts[1].km, hasPickup = true)
        }
        val all = found.firstOrNull { it.isTotal } ?: return dotLegs(clean)
        return TripLegs(0.0, 0.0, all.minutes, all.km, hasPickup = false)
    }

    // Uber's "6 min • 3.3 km" card, only tried when the "(km)" formats found
    // no offer, so screens read before keep their exact result. Its total
    // line carries the rate ("/km est.") or, without one (InterUrbano),
    // equals the two legs added up, and is left out either way.
    private fun dotLegs(clean: List<String>): TripLegs? {
        var found = clean.filterNot { rateOnLine.containsMatchIn(it) }
            .flatMap { line -> dotLeg.findAll(line).map { toLeg(it, isTotal = false) }.toList() }
        if (found.size >= 3 && kotlin.math.abs(found[0].km - (found[1].km + found[2].km)) <= 0.5) {
            found = found.drop(1)
        }
        // A delivery's card has one line, the whole route ("50 min • 19.9 km"),
        // like the "Total:" of the other delivery card. Only on a delivery,
        // so a ride whose second leg OCR missed never passes as one.
        if (found.size == 1 && clean.any { deliveryCard.containsMatchIn(it) }) {
            return TripLegs(0.0, 0.0, found[0].minutes, found[0].km, hasPickup = false)
        }
        if (found.size < 2) return null
        return TripLegs(found[0].minutes, found[0].km, found[1].minutes, found[1].km, hasPickup = true)
    }

    private val deliveryCard = Regex("""\bentrega|\bpaquete|propinas""", RegexOption.IGNORE_CASE)

    // Uber's "Agrega una entrega" card: its fare is what the delivery adds
    // ("+ $36"), which [firstFare] otherwise skips as a bonus.
    private val addedDelivery = Regex("""agrega\s*una\s*entrega""", RegexOption.IGNORE_CASE)
    private val addedFareLine = Regex("""^\s*\+\s*\$\s?(\d+(?:\.\d{1,2})?)\s*$""")

    private fun addedFare(texts: List<String>): Double? {
        if (texts.none { addedDelivery.containsMatchIn(it) }) return null
        return texts.firstNotNullOfOrNull { addedFareLine.find(it)?.groupValues?.get(1)?.toDoubleOrNull() }
    }

    // DiDi's accept button repeats the real fare ("Aceptar $46.04"), unlike
    // the counter-offer chips next to it, so it wins. Otherwise the first
    // amount that isn't a rate, a surge multiplier, an included bonus or a tip.
    private fun fare(texts: List<String>): Double? {
        texts.firstOrNull { acceptButton.containsMatchIn(it) }
            ?.let { money.find(it) }
            ?.let { return amount(it) }

        // Uber: the fare is below the ride type chip; amounts above it (the
        // earnings pill at the top of the map) are skipped.
        val chip = texts.indexOfFirst { uberProduct.containsMatchIn(it) }
        if (chip > 0) firstFare(texts.drop(chip))?.let { return it }
        return firstFare(texts)
    }

    private fun firstFare(texts: List<String>): Double? {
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

    private const val MAX_KMH = 100.0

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
