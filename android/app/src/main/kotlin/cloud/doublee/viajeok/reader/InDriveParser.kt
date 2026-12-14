package cloud.doublee.viajeok.reader

/**
 * inDrive's "Solicitud de viaje" card (sinet.startup.inDriver), read only
 * while inDrive is in front; DiDi/Uber/Rappi never go through here.
 *
 * The card gives the fare ("Aceptar por MXN95", also "MXN95" or
 * "MX$70, Efectivo") and the pickup distance ("~8,6 km"). Times only appear
 * on the map's two chips, "29 min" / "8,6 km" (blue, pickup) and "8 min" /
 * "2,1 km" (green, trip), in any order on screen. OCR reads each chip as two
 * lines, but often glued to a map label on the same row ("Ciudad Nicolás
 * 8,6 km", "IMSS Hospital Gene 2,1 km"), so times and distances are picked
 * out of the lines, and only above the card, where addresses can't be
 * mistaken for them. The chip whose distance matches the card's "~" distance
 * is the pickup; the other one is the trip.
 *
 * The "Solicitud de viaje" title often hides the top chip's time, and the
 * card the bottom chip's distance ("19 min" with nothing under it). Only
 * then, a hidden value is estimated (pickup at [CITY_KMH], the trip at a
 * speed that grows with its length, [tripKmh]), and the offer is marked [TripOffer.estimated] so
 * the popup says "≈". The pickup distance always comes from the card.
 *
 * inDrive always shows distances with one decimal ("7,0 km", "16,0 km"),
 * and OCR often drops the comma ("70 km", "~79 km"), so a km value without
 * one gets it back before its last digit.
 *
 * "Aceptar por" and "Ofrece tu tarifa" are required: the request list also
 * has "Aceptar por" buttons, several at once, and isn't one offer. A card
 * with stops taller than the screen hides "Ofrece tu tarifa": then the
 * "Solicitud de viaje" title and a single "Aceptar por" stand in for it.
 */
object InDriveParser {
    // OCR can lose the button's first letters ("eptar por MXN40").
    private val acceptLine = Regex("""(?:ac)?(?:ep)?tar\s*p[o0]r(?=\s*M)""", RegexOption.IGNORE_CASE)
    private val counterOffer = Regex("""ofrece\s*tu\s*tar""", RegexOption.IGNORE_CASE)

    // "MXN95", "MXN 95", "MX$70", "$70"; OCR may read 0/1 as O/l.
    private val fareAmount = Regex("""(?:MX\s*N|MX\s*\$|MN|\$)\s*([0-9OolI|][0-9OolI|.,]*)""", RegexOption.IGNORE_CASE)

    // The card's first fare line ("MXN95 Precio justo", "MX$70, Efectivo"):
    // the map ends above it.
    private val cardFareLine = Regex("""^MX\s*(?:N|\$)""", RegexOption.IGNORE_CASE)

    // A chip's time ("29 min", "8 min.", "1 h 5 min", "28 h 41 min.") or
    // distance ("8,6 km", "800 m"), anywhere in a line; never the card's "~".
    private val chipPart = Regex(
        """(?<![\d.,~∼≈])(?:(?:(\d+)\s*h\.?\s*)?(\d+)\s*min\w*\.?""" +
            """|(\d+(?:[.,]\d+)?)\s*(k(?:rn|[mn]{1,2})?|metros?|m)(?![A-Za-zÀ-ÿ]))""",
        RegexOption.IGNORE_CASE,
    )

    // The card's "~3,4 km", also inside a longer line ("MX$70, Efectivo ~2,9 km").
    private val cardDist = Regex("""[~∼≈]\s*(\d+(?:[.,]\d+)?)\s*(k(?:rn|[mn]{1,2})?|metros?|m)(?![A-Za-zÀ-ÿ])""", RegexOption.IGNORE_CASE)

    // OCR also reads the "~" as "-" or "="; then only a whole line counts.
    private val cardDistLine = Regex("""^[-–=]\s*(\d+(?:[.,]\d+)?)\s*(k(?:rn|[mn]{1,2})?|metros?|m)\.?$""", RegexOption.IGNORE_CASE)

    private fun cardDistIn(line: String) = cardDist.find(line) ?: cardDistLine.find(line)

    // A line that is only a distance ("1.4 km"), for a card "~" OCR lost.
    private val plainDistLine = Regex("""^(\d+(?:[.,]\d+)?)\s*(k(?:rn|[mn]{1,2})?|metros?|m)\.?$""", RegexOption.IGNORE_CASE)

    private class Chip(val minutes: Double?, val km: Double?)

    fun parse(texts: List<String>): TripOffer? {
        val clean = texts.map { TripParser.ocrDigits(it.trim()) }
        val fare = fare(clean) ?: return null
        val legs = legs(clean) ?: return null
        return TripOffer(
            fare,
            legs.pickupMinutes,
            legs.pickupKm,
            legs.tripMinutes,
            legs.tripKm,
            hasPickup = true,
            estimated = legs.estimated,
        )
    }

    /**
     * Whether a different offer card than [shown] is on screen (its button
     * has another fare): the driver opened another request from the list.
     */
    fun otherOffer(texts: List<String>, shown: TripOffer): Boolean =
        acceptFare(texts)?.let { it != shown.fare } == true

    /**
     * Whether an offer card (or the request list) may be on screen, from a
     * cheap half-size read: then the screen is read again at full size for
     * the map chips. Deliberately loose; a false "yes" only costs one more
     * OCR pass, a false "no" would miss an offer.
     */
    /**
     * Strict: the card's own buttons ("Aceptar por MXN95", "Ofrece tu
     * tarifa"). Used on inDrive's accessibility text, which has them as soon
     * as a card or the request list is up and never on the waiting map.
     */
    fun cardButtons(texts: List<String>): Boolean = texts.any { line ->
        counterOffer.containsMatchIn(line) || acceptLine.containsMatchIn(line)
    }

    fun mayShowCard(texts: List<String>): Boolean {
        val cardMark = texts.any { line ->
            counterOffer.containsMatchIn(line) || acceptLine.containsMatchIn(line) || cardTitle.containsMatchIn(line)
        }
        if (cardMark) return true
        // The request list shows fares and "~" distances too, but also the
        // bottom tabs ("Demanda", "Desempeño"), which a card covers (never
        // seen in a card's read, Dec 14, 2026 live test): no full-size pass
        // for it, saving ~200–450 ms of OCR per read while the list is open.
        if (texts.any { listTabs.containsMatchIn(it) }) return false
        return texts.any { cardHint.containsMatchIn(it) }
    }

    private val listTabs = Regex("""demanda|desempe[ñn]o""", RegexOption.IGNORE_CASE)

    // "Solicitud de viaje" is the card's title; "Solicitudes de viaje" is a
    // tab always shown at the bottom of the waiting screen, so it doesn't count.
    private val cardHint = Regex("""solicitud(?!es)|aceptar|tarifa|precio\s*justo|MX\s*N|MX\s*\$|[~∼≈]\s*\d""", RegexOption.IGNORE_CASE)

    /** The fare on the "Aceptar por" button, or null if there's no offer card. */
    fun acceptFare(texts: List<String>): Double? = fare(texts.map { it.trim() })

    // A card with stops can be taller than the screen and push "Ofrece tu
    // tarifa" off the bottom: then its "Solicitud de viaje" title and a
    // single "Aceptar por" button identify it (the list has several buttons,
    // and its tab says "Solicitudes").
    private val cardTitle = Regex("""solicitud(?!es)\s*de\s*viaje""", RegexOption.IGNORE_CASE)

    private fun isCard(texts: List<String>): Boolean =
        texts.any { counterOffer.containsMatchIn(it) } ||
            (texts.any { cardTitle.containsMatchIn(it) } && texts.count { acceptLine.containsMatchIn(it) } == 1)

    private fun fare(texts: List<String>): Double? {
        if (!isCard(texts)) return null
        val button = texts.firstOrNull { acceptLine.containsMatchIn(it) } ?: return null
        val afterAccept = button.substring(acceptLine.find(button)!!.range.last + 1)
        amountIn(afterAccept)?.let { return it }
        // The button's amount was misread: the card's big "MXN95" line.
        return texts.firstNotNullOfOrNull { line ->
            if (acceptLine.containsMatchIn(line) || line.contains("/")) null else amountIn(line)
        }
    }

    private fun amountIn(text: String): Double? {
        val raw = fareAmount.find(text)?.groupValues?.get(1) ?: return null
        val digits = raw.replace('O', '0').replace('o', '0').replace('l', '1').replace('I', '1').replace('|', '1')
            .trimEnd('.', ',')
        // Whole pesos, with "," or "." grouping thousands; 1–2 digits after
        // the last separator are cents.
        val sep = digits.indexOfLast { it == '.' || it == ',' }
        val value = if (sep >= 0 && digits.length - sep - 1 in 1..2) {
            (digits.substring(0, sep).filter(Char::isDigit) + "." + digits.substring(sep + 1)).toDoubleOrNull()
        } else {
            digits.filter(Char::isDigit).toDoubleOrNull()
        }
        return value?.takeIf { it > 0 }
    }

    /** Pickup and trip from the map chips, or null if they can't be told apart. */
    internal fun legs(clean: List<String>): InDriveLegs? {
        val tilde = clean.firstNotNullOfOrNull { cardDistIn(it) }
        // OCR can also lose the "~" entirely ("1.4 km"): the card's distance
        // is then the plain distance line right above the card's fare.
        val fareAt = clean.indexOfFirst { cardFareLine.containsMatchIn(it) }
        val plainAt = if (tilde == null && fareAt > 0 && plainDistLine.matches(clean[fareAt - 1])) fareAt - 1 else -1
        val card = tilde ?: if (plainAt >= 0) plainDistLine.find(clean[plainAt]) else null
        val cardKm = card?.let { km(it.groupValues[1], it.groupValues[2]) }
        val mapEnd = clean.indexOfFirst {
            cardDistIn(it) != null || cardFareLine.containsMatchIn(it) || acceptLine.containsMatchIn(it)
        }.let { if (it < 0) clean.size else it }.let { if (plainAt >= 0) minOf(it, plainAt) else it }

        val chips = mutableListOf<Chip>()
        var pendingMinutes: Double? = null
        for (line in clean.subList(0, mapEnd)) {
            for (m in chipPart.findAll(line)) {
                val g = m.groupValues
                if (g[2].isNotEmpty()) {
                    // A second time before any distance: the first chip's
                    // distance wasn't read.
                    pendingMinutes?.let { chips += Chip(it, null) }
                    pendingMinutes = minutes(g[1], g[2])
                } else {
                    chips += Chip(pendingMinutes, km(g[3], g[4]))
                    pendingMinutes = null
                }
            }
        }

        // A time with nothing under it: the card cut that chip's distance off.
        pendingMinutes?.let { chips += Chip(it, null) }

        val withKm = chips.filter { it.km != null }
        val timeOnly = chips.filter { it.km == null }.toMutableList()

        // Without the "~", the card's distance is read as a plain line that
        // repeats the pickup chip's: the distance seen twice is the pickup.
        val pickupKm = cardKm
            ?: withKm.groupBy { it.km }.entries.firstOrNull { it.value.size >= 2 }?.key
            ?: return null
        val pickups = withKm.filter { same(it.km!!, pickupKm) }
        val pickup = pickups.firstOrNull { it.minutes != null } ?: pickups.firstOrNull()
        val trip = withKm.filter { !same(it.km!!, pickupKm) }
            .let { others -> others.firstOrNull { it.minutes != null } ?: others.firstOrNull() }

        // The pickup chip's distance cut off: its time is the time-only chip.
        var pickupMinutes = pickup?.minutes ?: if (pickup == null) timeOnly.removeFirstOrNull()?.minutes else null
        var tripMinutes = trip?.minutes ?: timeOnly.firstOrNull()?.minutes
        var tripKm = trip?.km
        if (tripMinutes == null && tripKm == null) return null

        val estimated = pickupMinutes == null || tripMinutes == null || tripKm == null
        if (pickupMinutes == null) pickupMinutes = pickupKm / CITY_KMH * 60
        if (tripMinutes == null) tripMinutes = tripKm!! / tripKmh(km = tripKm) * 60
        if (tripKm == null) tripKm = tripMinutes * tripKmh(minutes = tripMinutes) / 60
        return InDriveLegs(pickupMinutes, pickupKm, tripMinutes, tripKm, estimated)
    }

    /**
     * Speeds for a hidden value, from the chips of drivers' real offers
     * (Dec 2026, CDMX and Guadalajara). Pickups are short city drives
     * (~20 km/h). Trips get faster the longer they are: ~25 km/h in town,
     * ~40 km/h across a metro area, ~60 km/h on the highway (e.g. 135 min /
     * 154.8 km, 247 min / 226 km).
     */
    private const val CITY_KMH = 20.0

    private fun tripKmh(minutes: Double? = null, km: Double? = null): Double = when {
        minutes != null -> if (minutes <= 45) 25.0 else if (minutes <= 100) 40.0 else 60.0
        km != null -> if (km <= 20) 25.0 else if (km <= 60) 40.0 else 60.0
        else -> CITY_KMH
    }

    private fun same(a: Double, b: Double) = kotlin.math.abs(a - b) < 0.05

    private fun minutes(hours: String, mins: String) = (hours.toIntOrNull() ?: 0) * 60.0 + (mins.toIntOrNull() ?: 0)

    private fun km(value: String, unit: String): Double {
        if (!unit.startsWith("k", ignoreCase = true)) return value.replace(',', '.').toDouble() / 1000
        val digits = if (value.none { it == '.' || it == ',' } && value.length >= 2) {
            "${value.dropLast(1)}.${value.last()}"
        } else {
            value.replace(',', '.')
        }
        return digits.toDouble()
    }
}

/** inDrive's legs; [estimated] when a hidden time or distance was filled in. */
data class InDriveLegs(
    val pickupMinutes: Double,
    val pickupKm: Double,
    val tripMinutes: Double,
    val tripKm: Double,
    val estimated: Boolean,
) {
    val tripLegs get() = TripLegs(pickupMinutes, pickupKm, tripMinutes, tripKm, hasPickup = true)
}
