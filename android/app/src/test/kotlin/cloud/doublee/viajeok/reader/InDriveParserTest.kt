package cloud.doublee.viajeok.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** inDrive's "Solicitud de viaje" card, from drivers' screenshots (Dec 2026). */
class InDriveParserTest {
    private val indrive = ReaderState.INDRIVE_DRIVER

    // Trip chip above, pickup chip below; card "~3,7 km" = pickup.
    private val tehuacan = listOf(
        "Solicitud de viaje", "EL EDÉN", "Sensity Home", "8 min", "2,1 km", "IMSS Hospital Gene",
        "de Zona 15 Tehuacan", "GRAINE", "SANTIAGO TULA", "Tehuacán", "13 min", "3,7 km",
        "CENTRO DE", "LA CIUDAD", "Google", "~3,7 km", "MXN35", "Crescenci",
        "Av. Independencia Ote. Sn Centro Comercial", "Chedraui (Centro de la Ciudad)",
        "IMSS Hospital General de Zona 15 Tehuacán", "Viaje", "5.0 (2)", "Justo ahora",
        "Llevo 2 borregos 2 guajolotes 3 boltos de maíz", "Aceptar por MXN35", "Ofrece tu tarifa",
        "MXN39", "MXN42", "MXN46",
    )

    @Test
    fun parsesRideWithBothChips() {
        val o = TripParser.parse(tehuacan, indrive)!!
        assertEquals(35.0, o.fare, 0.001)
        assertEquals(13.0, o.pickupMinutes, 0.001)
        assertEquals(3.7, o.pickupKm, 0.001)
        assertEquals(8.0, o.tripMinutes, 0.001)
        assertEquals(2.1, o.tripKm, 0.001)
        assertTrue(o.hasPickup)
        assertTrue(o.hasTime)
    }

    @Test
    fun tripChipTimeHiddenIsEstimated() {
        // The trip chip's time is behind the "Solicitud de viaje" title.
        val lines = listOf(
            "Solicitud de viaje", "7,2 km", "Cuautitlán", "29 min", "8,6 km", "Google",
            "~8,6 km", "MXN95", "Precio justo", "Dana", "Viaje", "Aceptar por MXN95", "Ofrece tu tarifa",
            "MXN105", "MXN115",
        )
        val o = TripParser.parse(lines, indrive)!!
        assertEquals(95.0, o.fare, 0.001)
        assertEquals(8.6, o.pickupKm, 0.001)
        assertEquals(7.2, o.tripKm, 0.001)
        // A short town trip: 25 km/h.
        assertEquals(7.2 / 25 * 60, o.tripMinutes, 0.001)
        assertTrue(o.estimated)
        assertEquals(95.0 / 15.8, o.perKm, 0.001)
    }

    @Test
    fun parsesDeliveryWithHoursAndCashFare() {
        val lines = listOf(
            "9:40", "Ignorar ofe", "28 h 41 min.", "1783,8 km", "Monterrey", "México", "8 min.", "2,9 km",
            "Guadalajara", "Google", "C. Varsovia 5484", "Avenida Vicente Guerrero &", "Privada Ecuador",
            "MX$70, Efectivo", "~2,9 km", "Entregas", "Puerta a puerta", "Aceptar por MXN70",
            "Ofrece tu tarifa", "MXN77", "MXN84",
        )
        val o = TripParser.parse(lines, indrive)!!
        assertEquals(70.0, o.fare, 0.001)
        assertEquals(8.0, o.pickupMinutes, 0.001)
        assertEquals(2.9, o.pickupKm, 0.001)
        assertEquals(28 * 60.0 + 41, o.tripMinutes, 0.001)
        assertEquals(1783.8, o.tripKm, 0.001)
    }

    @Test
    fun cardDistanceWithoutTildeStillFindsPickup() {
        val lines = tehuacan.map { if (it == "~3,7 km") "3,7 km" else it }
        val o = TripParser.parse(lines, indrive)!!
        assertEquals(3.7, o.pickupKm, 0.001)
        assertEquals(2.1, o.tripKm, 0.001)
    }

    @Test
    fun ocrLookAlikesInFareAndChips() {
        val lines = tehuacan.map {
            when (it) {
                "Aceptar por MXN35" -> "Aceptar por MXN3O"
                "13 min" -> "l3 min"
                else -> it
            }
        }
        val o = TripParser.parse(lines, indrive)!!
        assertEquals(30.0, o.fare, 0.001)
        assertEquals(13.0, o.pickupMinutes, 0.001)
    }

    @Test
    fun pickupInMeters() {
        val lines = listOf("4 min", "800 m", "15 min", "6,4 km", "~800 m", "MXN60", "Aceptar por MXN60", "Ofrece tu tarifa")
        val o = TripParser.parse(lines, indrive)!!
        assertEquals(0.8, o.pickupKm, 0.001)
        assertEquals(6.4, o.tripKm, 0.001)
        assertEquals(15.0, o.tripMinutes, 0.001)
    }

    @Test
    fun noAcceptButtonIsNoOffer() {
        assertNull(TripParser.parse(tehuacan.filter { !it.startsWith("Aceptar") }, indrive))
    }

    @Test
    fun sameCardWithChipsCoveredIsStillShowing() {
        val shown = TripParser.parse(tehuacan, indrive)!!
        // Our popup covers the top chip: no whole offer, but the same button.
        val covered = tehuacan.filter { it != "8 min" && it != "2,1 km" }
        assertNull(TripParser.parse(covered, indrive))
        assertTrue(TripParser.stillShowing(covered, shown, indrive))
        assertFalse(TripParser.stillShowing(covered.map { it.replace("MXN35", "MXN50") }, shown, indrive))
        // A later read with a chip time hidden is the same offer, not a new one.
        val partial = TripParser.parse(tehuacan.filter { it != "8 min" }, indrive)!!
        assertTrue(TripParser.sameOffer(partial, shown, indrive))
    }

    @Test
    fun inDriveFormatNeverAppliesToOtherApps() {
        assertNull(TripParser.parse(tehuacan, ReaderState.DIDI_DRIVER))
        assertNull(TripParser.parse(tehuacan, ReaderState.UBER_DRIVER))
        assertNull(TripParser.parse(tehuacan, ReaderState.RAPPI_COURIER))
        assertNotNull(TripParser.parse(tehuacan, indrive))
    }

    // Exact on-device OCR of drivers' screenshots (DebugOfferActivity, Dec 3
    // 2026), misreads included. Map labels get glued to chip lines.
    private fun ocr(joined: String) = joined.split(" | ")

    @Test
    fun realDeliveryWithBogusDestination() {
        val o = TripParser.parse(ocr(
            "A | 9:40 O9OE | ll 654• | MÉXICo | as | X lgnorar ofe | 28 h 41 min. | 1783,8 km | -2 | + | ifornia | " +
                "•Monterrey | México | 8 min. | 2,9 km | Guadalajara • | iudad de | Google | México | C. Varsovia 5484 | " +
                "Avenida Vicente Guerrero & | Paty | Privada Ecuador | 4.8 (0) | Justo ahora | MX$70, Efectivo | ~2,9 km | " +
                "Puerta a puerta | Entregas | Aceptar por MXN70 | Ofrece tu tarifa | MXN | MXN77 | MXN84 | C",
        ), indrive)!!
        assertEquals(70.0, o.fare, 0.001)
        assertEquals(8.0, o.pickupMinutes, 0.001)
        assertEquals(2.9, o.pickupKm, 0.001)
        assertEquals(1721.0, o.tripMinutes, 0.001)
        assertEquals(1783.8, o.tripKm, 0.001)
        assertTrue(o.hasTime)
    }

    @Test
    fun realPickupChipGluedToMapLabel() {
        // "Ciudad Nicolás 8,6 km": the pickup chip's distance; the trip
        // chip's time is behind the title.
        val o = TripParser.parse(ocr(
            "10:05 D | 53 | Ocupado | Solicitud de viaje | 7,2 km | Tultepec | B Cuautitlán | + | ACuautitlán | calli | " +
                "5D | 29 min | Ciudad Nicolás 8,6 km | Googleero | ~8,6 km | MXN95 O Precio justo | Dana | K4.86 | " +
                "C. San Antonio de Padua | 8) | Manzana 5 Lote 1 c33 (Ejido de | 3 min | San Francisco Tepojaco, 015) | " +
                "B MOVISTAR PLAZA SAN MARCOS. | (MZ 001, San Juan Atlamica, | VALLE DE MEXICO, Méx.) | Viaje | " +
                "Aceptar por MXN95 | Ofrece tu tarifa | MX > | MXN105 | MXN115",
        ), indrive)!!
        assertEquals(95.0, o.fare, 0.001)
        assertEquals(29.0, o.pickupMinutes, 0.001)
        assertEquals(8.6, o.pickupKm, 0.001)
        assertEquals(7.2, o.tripKm, 0.001)
        assertTrue(o.estimated)
    }

    @Test
    fun realChipLinesSplitByMapLabel() {
        val o = TripParser.parse(ocr(
            "10:08a | Libre | Nextialpan | Solicitudide viaje | 6,5 km | B | uautitlán | Cuautitlán | Izcalli A | 5D | " +
                "Ciudad Nicolás | 9 min | Google | 3,4 km | ~3,4 km | MXN66 | diana | 4.92 | A Av. Jose María Morelos 77 | " +
                "(29) | (Jardines del Alba 2, 001) | Justo ahora | Torneros (Industrial Xhala, | Cuautitlán lzcalli, Méx.) | " +
                "Viaje | Aceptar por MXN66 | Ofrece tu tarifa | MXN80 | MXN86 | MXN75 | Omit+ir",
        ), indrive)!!
        assertEquals(66.0, o.fare, 0.001)
        assertEquals(9.0, o.pickupMinutes, 0.001)
        assertEquals(3.4, o.pickupKm, 0.001)
        assertEquals(6.5, o.tripKm, 0.001)
        assertEquals(6.5 / 25 * 60, o.tripMinutes, 0.001)
        assertTrue(o.estimated)
    }

    @Test
    fun realTripChipGluedToMapLabel() {
        // "IMSS Hospital Gene 2,1 km": the trip chip's distance.
        val o = TripParser.parse(ocr(
            "SAN NICOLAS | 752 Maria Morelos | Solicitud de viaje | TETITZINTLA | Calle 9 Nte | EL EDEN | Sensity Home | " +
                "8 min | Parque | IMSS Hospital Gene 2,1 km | Emiliano | C.Via Puebla | de Zona 15 Tehuacan | B | Zapata | " +
                "GRAINE | RAFAEL | an | SANTIAGO TULA | Tehuacán | 13 min | 3,7 km | itos | CENTRO DE | " +
                "Avindependencia-Pte- | LA CIUDAD | Google | ARCAD|A | Ins | Calle 3 Ote | ~3,7 km | MXN35 | Crescenci | " +
                "5.0 (2) | A Av. Independencia Ote. Sn Centro Comercial | Justo ahora | Chedraui (Centro de la Ciudad) | " +
                "B IMSS Hospital General de Zona 15 Tehuacán | Viaje | Llevo 2 borregos 2 guajolotes 3 boltos de maíz | " +
                "Aceptar por MXN35 | Ofrece tu tarifa | MXN42 | MXN46 | MXN39",
        ), indrive)!!
        assertEquals(35.0, o.fare, 0.001)
        assertEquals(13.0, o.pickupMinutes, 0.001)
        assertEquals(3.7, o.pickupKm, 0.001)
        assertEquals(8.0, o.tripMinutes, 0.001)
        assertEquals(2.1, o.tripKm, 0.001)
        assertTrue(o.hasTime)
    }

    // Live offers on the user's phone (Dec 3 2026), exact OCR.

    @Test
    fun realLiveDroppedDecimalsAndCutPickupChip() {
        // "~79 km" is "~7,9 km"; the pickup chip shows only "15 min", its
        // distance cut off by the card. Shown before the fix as 95 km.
        val o = TripParser.parse(ocr(
            "Libre | oloyucar | Solicitud de viajepan | otlán | 16,0 km | 2 | Tultepeć | B | José | 57D | + | " +
                "Cuautitlán | Vidrio | 5D | Ciudad Nicolás | Romero | A A | 57D | Göogle | Ecatèpes | 15 min | " +
                "de Morelo | ~79 km | MXN116 | Jaquelinn | ★ 5.0 (1) A Hacienda de Sierra Vieja 2 | 10 min | " +
                "(Hacienda del Parque, 037) | B Calle Prolongación Artemisa | (Loma de Los Angeles, Loma de | " +
                "los Angeles, Cuautitlán lzcalli, | Méx.) | Viaje | Aceptar por MXN116 | Ofrece tu tarifa | M > | " +
                "MXN130 | MXN140",
        ), indrive)!!
        assertEquals(116.0, o.fare, 0.001)
        assertEquals(7.9, o.pickupKm, 0.001)
        assertEquals(15.0, o.pickupMinutes, 0.001)
        assertEquals(16.0, o.tripKm, 0.001)
        // 16 km in town: 25 km/h.
        assertEquals(38.4, o.tripMinutes, 0.001)
        assertTrue(o.estimated)
        assertEquals(116.0 / 23.9, o.perKm, 0.001)
    }

    @Test
    fun realLiveTripDistanceCutOffIsEstimated() {
        // The trip chip shows only "19 min": its km at 25 km/h.
        val o = TripParser.parse(ocr(
            "Libre | Solicitud de viaje | 20 min | 57D | 6,3 km | + | A | Ecatépec | Ciudad López | de ofelos | " +
                "Mateos | B | Google | 136D | 19 min | ~6,3 km | MXN83 | Gonzalo | " +
                "A P° de Las Villas 23 (Villas de la | 4.68 | (117) | Hacienda) | 2 min | B La Loma | Viaje | " +
                "Aceptar por MXN83 | Ofrece tu tarifa | MX > | MXN92 | MXN100 | Cerrar",
        ), indrive)!!
        assertEquals(83.0, o.fare, 0.001)
        assertEquals(20.0, o.pickupMinutes, 0.001)
        assertEquals(6.3, o.pickupKm, 0.001)
        assertEquals(19.0, o.tripMinutes, 0.001)
        assertEquals(19 * 25 / 60.0, o.tripKm, 0.001)
        assertTrue(o.estimated)
        assertEquals(83.0 / (39.0 / 60), o.perHour, 0.001)
    }

    @Test
    fun realLiveOnlyPickupKmAndTripTimeVisible() {
        // Top chip "71 km" (7,1; its time behind the title), bottom chip
        // "27 min" (its km behind the card), the card's "~" read as "-".
        val o = TripParser.parse(ocr(
            "Libre | de Ocamy | Solicitud de viaje | 71 km | Cua n | 57D | + | Ecatepec | Ciudad Lópe | de Morelos | " +
                "B | Mateos | Google | 27 min | 136D | -71 km | MXN135 O Precio justo | Jesus | A San Juan Atlamica | " +
                "* 5.0 (5) | 53 seg. | B Bodega Aurrera (Av. Tenayuca | Sta. Cecilia MZ 021, Sta Cecilia | " +
                "Acatitlan, Tlalnepantla, Méx.) | Viaje | Aceptar por MXN135 | Ofrece tu tarifa | MX > | MXN150 | " +
                "MXN162 | Cerrar",
        ), indrive)!!
        assertEquals(135.0, o.fare, 0.001)
        assertEquals(7.1, o.pickupKm, 0.001)
        assertEquals(7.1 * 3, o.pickupMinutes, 0.001) // 20 km/h
        assertEquals(27.0, o.tripMinutes, 0.001)
        assertEquals(27 * 25 / 60.0, o.tripKm, 0.001)
        assertTrue(o.estimated)
    }

    @Test
    fun realLivePickupKmAndTripTimeOnly() {
        val o = TripParser.parse(ocr(
            "Libre | Solicitud de viaje | 3,4 km | Cuaut | 57D | + | Ecatépec | Ciudad | nez | de Morelo | Mate B | " +
                "Google | 32 min | 126D | ~3,4 km | MXN146 | Gabriel | A Ciruelos Ote. 1 (Arcos del Alba, | 4.86 | " +
                "(107) | 048) | Justo ahora | B Walmart (Paseo de las Palomas | MZ 005, Las Alamedas, Ciudad | " +
                "López Mateos, Méx.) | Viaje | Aceptar por MXN146 | Ofrece tu tarifa | MXN176 | MXN161 | MXN190",
        ), indrive)!!
        assertEquals(146.0, o.fare, 0.001)
        assertEquals(3.4, o.pickupKm, 0.001)
        assertEquals(32.0, o.tripMinutes, 0.001)
        assertTrue(o.estimated)
    }

    @Test
    fun wholeChipsAreNeverEstimated() {
        assertFalse(TripParser.parse(tehuacan, indrive)!!.estimated)
    }

    @Test
    fun realLiveSameOfferWhilePopupCoversChips() {
        val first = TripParser.parse(ocr(
            "Ocupado | Solicitud de viaje | 14,4 km | + | A | 23 min | Google | 7.0 km | ~7,0 km | " +
                "MXN135 O Precio justo | Jose Luis | * 5.0 (3) | A San Martín Caballero 17 (Ejido de | 31 seg. | " +
                "San Francisco Tepojaco) | B Universidad Mexiquense Del | Bicentenario (Calle Avenida del | " +
                "Convento MZ 001, El Trebol, | Tepotzotlán, Méx.) | Viaje | Aceptar por MXN135 | Ofrece tu tarifa | " +
                "MX > | MXN150 | MXN162 | |||",
        ), indrive)!!
        assertEquals(7.0, first.pickupKm, 0.001)
        assertEquals(23.0, first.pickupMinutes, 0.001)
        assertEquals(14.4, first.tripKm, 0.001)
        val later = TripParser.parse(ocr(
            "Ocupado | Pango | S | 14,4 kmn | Can | Nextlalpan | Tep B lán | + | Tultepec | 5 | 2 | Cuautitlán | " +
                "57D | A | 5D | 23 min | Google | 70 km | 4 | ~7,0 km | MXN135 O Precio justo | Jose Luis | " +
                "* 5.0 (3) | A San Martín Caballero 17 (Ejido de | 31 seg. | San Francisco Tepojaco) | " +
                "B Universidad Mexiquense Del | Bicentenario (Calle Avenida del | Convento MZ 001, El Trebol, | " +
                "Tepotzotlán, Méx.) | Viaje | Aceptar por MXN135 | Ofrece tu tarifa | MX > | MXN150 | MXN162",
        ), indrive)!!
        assertEquals(7.0, later.pickupKm, 0.001)
        assertEquals(14.4, later.tripKm, 0.001)
        assertTrue(TripParser.sameOffer(later, first, indrive))
    }

    @Test
    fun realRequestListIsNotAnOffer() {
        val list = ocr(
            "Ocupado | Resuelve estos problemas para | evitar perder las mejores | (Tú) | solicitudes | " +
                "ismo número. | 8:46 a, m. | ~4,9 km | (9 min | MXN130 O Precio justo | 3,4 kr | -3,4 km | Jocelyn | " +
                "MXN66 | *496 () La Era (Avenida Lago de Guadalupe | A Av, Jose Maria Morelos 77 | " +
                "Wardines del Alba 2, 001) | Justo | MZ 010, Bosques de Ixtacala, | O Torneros (Industrial Xhala | " +
                "Cuautitlán lzcalli, Méx.) | ahora | Viaje | Ciudad López Mateos, Méx.) | " +
                "Prolongacion Moctezuma 34 (MZ | Aceptar por MXN66 | 034, San Francisco Tepojaco, | " +
                "Cuautitlán lzcalli, Méx.) | ) Bmin. | 2.9 km | +2",
        )
        assertNull(TripParser.parse(list, indrive))
    }

    @Test
    fun anotherOpenedOfferDropsThePopupAtOnce() {
        val shown = TripParser.parse(tehuacan, indrive)!!
        val other = tehuacan.map { it.replace("MXN35", "MXN83") }.filter { it != "8 min" && it != "2,1 km" }
        assertTrue(TripParser.otherOffer(other, shown, indrive))
        assertFalse(TripParser.otherOffer(tehuacan, shown, indrive))
        // Never on the other apps.
        assertFalse(TripParser.otherOffer(other, shown, ReaderState.DIDI_DRIVER))
        assertFalse(TripParser.otherOffer(other, shown, ReaderState.UBER_DRIVER))
    }

    @Test
    fun realLiveButtonWithFirstLettersLost() {
        // First read of a freshly opened request: "eptar por MXN40".
        val o = TripParser.parse(ocr(
            "Libre | Solicitud de viaje | Izcalli | 5D | 13 min | ra | + | ac | 7,3 km | A | VILLAS DE LA | B | " +
                "HACIENDA | Google | 4 min | ~7,3 km | MXN40 O Precio justo | Isabel | A PERINORTE MULTIMARCA | " +
                "4.56 | (102) | (Autopista México - Querétaro MZ | Justo ahora | 031, Lechería, San Martin | " +
                "Tepetlixpan, Cuautitlán Izcalli, | Méx.) | B Premium Outlets Punta Norte | " +
                "(Hacienda de Sierra Vieja MZ 037, | Hacienda del Parque, Cuautitlán | Izcalli, Méx.) | SPEI Viaje | " +
                "eptar por MXN40 | Ofrece tu tarifa",
        ), indrive)!!
        assertEquals(40.0, o.fare, 0.001)
        assertEquals(13.0, o.pickupMinutes, 0.001)
        assertEquals(7.3, o.pickupKm, 0.001)
        assertEquals(4.0, o.tripMinutes, 0.001)
        assertTrue(o.estimated)
        assertEquals(40.0 / (17.0 / 60), o.perHour, 0.01)
    }

    // Other drivers' phones (Dec 3 2026), exact on-device OCR.

    @Test
    fun drivers714() {
        // Tommy: both chips whole, highway trip, fare with thousands
        val o = TripParser.parse(ocr(
            "11:15 | Libre | Soliçitud de viaje | GUANAJUAT | 10 min | rapuato | )uadalaia | 2,8 km | + ét | 135 " +
                "min | 15 | 154,8 km | JALISCO | amora de | B | Aidalgo | Google | • VIorelia | -2,8 km | MXN1,081 O " +
                "Precio justo | Tommy | (16) A C. Ramón López Velarde 821 | * 5.0 (16) | 40 seg. | Walmart (Lomas del" +
                " Paradero) | B McDonald's (Avenue Virrey de | Mendoza Oriente, Colonia, | Zamora de Hidalgo, Mich.) " +
                "| Viaje | Aceptar por MXN1,081 | Ofrece tu tarifa | MXN1,290 | MXN1,190 | Omitir",
        ), indrive)!!
        assertEquals(1081.0, o.fare, 0.001)
        assertEquals(10.0, o.pickupMinutes, 0.001)
        assertEquals(2.8, o.pickupKm, 0.001)
        assertEquals(135.0, o.tripMinutes, 0.001)
        assertEquals(154.8, o.tripKm, 0.001)
        assertFalse(o.estimated)
    }

    @Test
    fun drivers715() {
        // fran: pickup time behind the title
        val o = TripParser.parse(ocr(
            "12.0 Vo | ke/s LTE 69% | 5G | 11:39 | BBVA | Libre | .jos Aldama | Solicitud de viaje | 2,5 km | Aad" +
                "alajara | + | 127 min | Tlajomulco | de Zúñiga | 107,6 km | B | 37 | Google | Zamora de | ~2,5 km | " +
                "MXN950 | fran | K4.59 | A Clínica IMSS 92 miravalle (Calle | (38) | Huertas, San Francisco, San | 2 " +
                "min. | Pedro Tlaquepaque, Jal.) | B Ibarra (Michoacán) | Viaje | Aceptar por MXN950 | Ofrece tu tari" +
                "fa | MXN1,045 | MXN1,140 | Cerrar",
        ), indrive)!!
        assertEquals(950.0, o.fare, 0.001)
        assertEquals(2.5 * 3, o.pickupMinutes, 0.001)
        assertEquals(127.0, o.tripMinutes, 0.001)
        assertEquals(107.6, o.tripKm, 0.001)
        assertTrue(o.estimated)
    }

    @Test
    fun drivers716() {
        // Juan: pickup in "metro"
        val o = TripParser.parse(ocr(
            "11:02 D | 5 | OCuDado | NAYAR. | Solicitud de viaje | 3 min | GUANAJUATO | 800 metro | 117 min | + |" +
                " CO | B | 152,7 km | M | MICHOACÁN | COLIMA | Google | ~800 metro | MXN1,410 | Juan | 4.63 | O Preci" +
                "o justo | (67) | 4 min | A Walmart (La Paz, | Guadalajara, Jal.) | B Zamora (Mich.) | SPEI Viaje | A" +
                "ceptar por MXN1,410 | Ofrece tu tarifa | <",
        ), indrive)!!
        assertEquals(1410.0, o.fare, 0.001)
        assertEquals(3.0, o.pickupMinutes, 0.001)
        assertEquals(0.8, o.pickupKm, 0.001)
        assertEquals(117.0, o.tripMinutes, 0.001)
        assertEquals(152.7, o.tripKm, 0.001)
        assertFalse(o.estimated)
    }

    @Test
    fun drivers717() {
        // coss: light theme
        val o = TripParser.parse(ocr(
            "12:34 CD | Ocupado | 8OD) | Solicitud de viaje | 247 min | 45D | 226,0 km | LeôneB | 54 | los Aldama" +
                " | G | + | 16 min | Irapuatnó | ara | 2,1 km | ulco | Google | 15D | ~2,1 km | MXN150 | COSS | 5.0 |" +
                " Guadalajara (Jal.) | (0) | 3 min | O Leon (Guanajuato) | Viaje | Aceptar por MXN150 | Ofrece tu tar" +
                "ifa | MXN > | MXN165 | MXN180 | Cerrar",
        ), indrive)!!
        assertEquals(150.0, o.fare, 0.001)
        assertEquals(16.0, o.pickupMinutes, 0.001)
        assertEquals(2.1, o.pickupKm, 0.001)
        assertEquals(247.0, o.tripMinutes, 0.001)
        assertEquals(226.0, o.tripKm, 0.001)
    }

    @Test
    fun drivers719() {
        // alexis: trip chip half under the card
        val o = TripParser.parse(ocr(
            "Solicitud de viaje | 70 | Guadalaiara | Bosque La | 80D | 5 min | Primavera | tlat | 90D | 1,6 km | " +
                "aqu | 80 | B | Tlajom | de Zú 63 min | Google | 44 | 161km | -1,6 km | MXN110 | alexis r | A Calle L" +
                "onginos Cadena 1448 | 4.96 | (6) | (Echeverría, Guadalajara, Jal.) | 8 min. | Calle San Pedro 121 (H" +
                "acienda | Santa Fe, Jal.) | Viaje | oferta si no te parece el precio yevo | prisa | Aceptar por MXN1" +
                "10 | Ofrece tu tarifa | MX > | MXN121 | MXN132",
        ), indrive)!!
        assertEquals(110.0, o.fare, 0.001)
        assertEquals(5.0, o.pickupMinutes, 0.001)
        assertEquals(1.6, o.pickupKm, 0.001)
        assertEquals(63.0, o.tripMinutes, 0.001)
        assertEquals(16.1, o.tripKm, 0.001)
    }

    @Test
    fun drivers720() {
        // jimmys: light theme, pickup time hidden
        val o = TripParser.parse(ocr(
            "2:52 | 44% | Vo | LTE | Ocupado | Solicitud.de viaje | 73 km | Tlajomulco | de Zúñiga | t | B | JALI" +
                "SCO | 78 min | de | 54,1 km | Google | ~7,3 km | MXN200 | jimmys | 4.87 | A Nueva Central Camionera " +
                "| (9) | 47 seg. | (Tlaquepaque, Jalisco) | Ocampo 71(Colonia Centro, | Ajijic, Jalisco) | Viaje | Ac" +
                "eptar por MXN200 | Ofrece tu tarifa | KN220 | MXN240 | MXN260 | Cerrar | <",
        ), indrive)!!
        assertEquals(200.0, o.fare, 0.001)
        assertEquals(7.3, o.pickupKm, 0.001)
        assertEquals(78.0, o.tripMinutes, 0.001)
        assertEquals(54.1, o.tripKm, 0.001)
        assertTrue(o.estimated)
    }

    @Test
    fun drivers721() {
        // Kevyn: light theme, small screen
        val o = TripParser.parse(ocr(
            "6:05 ii | O.il 10 | Libre | Tesistán | Solicitud de viaje | 1,8 km | 3 | Guadalajara | que La | nave" +
                "ra | Zapotlanejo. | San Pedro | 90D | Tlaquepaque | 80 | 72 min | Tlajomulco | 62,6 km | de Zúñiga |" +
                " B | Googla | 35 | Poncitlán | ~1,8 km | MXN331 | Kevyn | A Hacienda La Purísima 254 (Colonia | 4.86" +
                " | (76) | Oblatos) | Justo ahora | B Calle Aguamarina 207 (Los Olivos, Jal.) | Viaje | Aceptar por M" +
                "XN331 | Ofrece tu tarifa | MXN365 | MXN398 | MXN431 | Omitir",
        ), indrive)!!
        assertEquals(331.0, o.fare, 0.001)
        assertEquals(1.8, o.pickupKm, 0.001)
        assertEquals(72.0, o.tripMinutes, 0.001)
        assertEquals(62.6, o.tripKm, 0.001)
    }

    @Test
    fun drivers722() {
        // Angel: blue pickup chip below the green trip chip
        val o = TripParser.parse(ocr(
            "9 YE SG 77% | 11:35 D | Ocupado | FRACCIONAMIENTO | Solicitud de viaje | Av. Patria | Av. Patria | M" +
                "IRAVALLE | 6 minidente | Radisson Hotel | Acueducto | 1,0 km | Tapatio Guadalajara | Preparatoria No" +
                " | DE | Gonzál | LAS JUNTAS | RÍA | 6 Universidad De.. | EL TA | SMiche | San Pedro | Tlaquepaque | " +
                "Colima | 21 min | Prol Gobernador Curiel | + | 9,9 km | jənuensiJled GómeziMorín | LAS TERRAZAS | ZI" +
                "MALTA | W | TLAQUEPAQUE | Google | Foxconn del Bosquer | Dann | ~9,9 km | MXN2,007 O Precio justo | " +
                "Angel | Libertad 100 (Guayabitos, San Pedro | 4.69 | (8) | Tlaquepaque, Jal.) | 4 min. | B Isaac Arr" +
                "iaga 1809 (Nueva Santa María, | San Pedro Tlaquepaque, Jal.) | Viaje+ | Aceptar por MXN2,007 | Ofrec" +
                "e tu tarifa | MXN2, > | MXN2,210 | MXN2,410 | Cerrar",
        ), indrive)!!
        assertEquals(2007.0, o.fare, 0.001)
        assertEquals(21.0, o.pickupMinutes, 0.001)
        assertEquals(9.9, o.pickupKm, 0.001)
        assertEquals(6.0, o.tripMinutes, 0.001)
        assertEquals(1.0, o.tripKm, 0.001)
    }

    @Test
    fun drivers724() {
        // Embarq: trip time and pickup km hidden
        val o = TripParser.parse(ocr(
            "10:01 | Libre | Solicitud de viaje | Tesistán | 15,9 km | B | + | Guadalaj e | Google | Zapoti | DDS" +
                " | San P | 6 min | Tlaqued | -2,3 km | MXN1,307 | Embarq | 4.88 | O Precio justo | (16) | 5 min. | W" +
                " Gasolinera Mochicahui SA de | CV (Avenida Malecón, | Insurgentes, Guadalajara, | Jal.) | B Centro V" +
                "olcán Miño 170 | (Huentitán El Bajo, | Guadalajara, Jal.) | Viaje | Aceptar por MXN1,307 | Ofrece tu" +
                " tarifa",
        ), indrive)!!
        assertEquals(1307.0, o.fare, 0.001)
        assertEquals(6.0, o.pickupMinutes, 0.001)
        assertEquals(2.3, o.pickupKm, 0.001)
        assertEquals(15.9, o.tripKm, 0.001)
        assertEquals(15.9 / 25 * 60, o.tripMinutes, 0.001)
        assertTrue(o.estimated)
    }

    @Test
    fun drivers728() {
        // Imelda: pickup time hidden
        val o = TripParser.parse(ocr(
            "8:57 | Libre | Solicitud de viaje | 1,7 km | Matatlán | Guaara | 106 | Tonalá | 90D | San P | Tlaque" +
                "pa | 39 min | 20,9 km | 80 | PuenteG | Las PrmR | B | Santa Anita | Google | Hacienda | El Salto | C" +
                "onta Co | -1,7 km | MXN140 | Imelda | *4.95 | Torre de Especialidades del Hospital Civil | (481) | d" +
                "e Guadalajara (Coronel Calderón, EI | 1 min. | Retiro, Guadalajara, Jal.) | B Privada Ejido 10 (EI V" +
                "erde, San José el | Verde, Jal.) | Viaje | Aceptar por MXN140 | Ofrece tu tarifa | MXN155 | MXN170 |" +
                " MXN182 | Cerrar | IDI",
        ), indrive)!!
        assertEquals(140.0, o.fare, 0.001)
        assertEquals(1.7, o.pickupKm, 0.001)
        assertEquals(39.0, o.tripMinutes, 0.001)
        assertEquals(20.9, o.tripKm, 0.001)
    }

    @Test
    fun drivers729() {
        // Victor: a stop on the way, chips whole
        val o = TripParser.parse(ocr(
            "Pin 9 TE${"$"} 48 | 11:45 | You Get W | Solicitud de viaje | 23 | 2 min | NUEVA CEN | 1,1 km | CAMIO" +
                "N | SanRedfo | Tl | 32 min | Google | TLAQUEPAQUE 13,3 km | ~1,1 km | MXN140 O Precio justo | Victor" +
                " | *4.52 | C.11338 (Colón lndustrial) | (65) | 32 seg. | O J. Jiménez Romo 513 (Miravalle, | Guadala" +
                "jara, Jal.) | B Jazmín 3 (La Huizachera, San Pedro | Tlaquepaque, Jal.) | SPEI Viaje | Se quejan que" +
                " no hay trabajo, aquí hay | trabajo, y nadie lo agarra ni ofrecen. | Aceptar por MXN140 | Ofrece tu " +
                "tarifa | MXN155 | MXN165 | Omitir",
        ), indrive)!!
        assertEquals(140.0, o.fare, 0.001)
        assertEquals(2.0, o.pickupMinutes, 0.001)
        assertEquals(1.1, o.pickupKm, 0.001)
        assertEquals(32.0, o.tripMinutes, 0.001)
        assertEquals(13.3, o.tripKm, 0.001)
        assertFalse(o.estimated)
    }

    @Test
    fun drivers730() {
        // Daniel: delivery, "8.7 k" cut, card "~" read as "-"
        val o = TripParser.parse(ocr(
            "Arena GuOYái26% | 8:46 a.m. D | HU | er Estadio | E | X Ignorar oferta | Ay. Fidel Velazquey | 20 mi" +
                "n. | C Igualdac | C. Monte San Elias | 8.7 k | Par | JARDINES | 54 | ) Estadio Jalisco | ALCALDE | M" +
                "onte de La Luna | Independencia Note | Av Norno | iera Nevada | Av. CircunvalaciónOble | Centro Médi" +
                "co Nacional | (H) | (H) | de Ogcidente IMSS | TALPITA | baldi | SAN JUAN | lanuel | BOSCO | Repúblic" +
                "a | 29 min. | alaja | Mercado Felipe Ángeles | 9,6 km | Av. Francisco Javier Mina | C. Gigantes | Av" +
                ". Revolucion | ) | Google | Parque | Hospital del Sagrado Corazón | Calle Batallón de San Patricio |" +
                " Daniel | *1.0 (0) MX${"$"}110, Efectivo | -9,6 km | Justo ahora | Puerta a puerta | Entregas | Reco" +
                "ger unos medicamentos y pagarlos | buena propina | Aceptar por MXN110 | Ofrece tu tarifa | MXN143 | " +
                "MXN121 | MXN132",
        ), indrive)!!
        assertEquals(110.0, o.fare, 0.001)
        assertEquals(29.0, o.pickupMinutes, 0.001)
        assertEquals(9.6, o.pickupKm, 0.001)
        assertEquals(20.0, o.tripMinutes, 0.001)
        assertEquals(8.7, o.tripKm, 0.001)
    }

    @Test
    fun drivers718IsNoOffer() {
        // Alfredo: a trip already accepted ("Completar solicitud")
        assertNull(TripParser.parse(ocr(
            "2:21 No Te Qui | O.l41 | X | MXN1,015 | 2 pasajeros | Viaje privado | Recogida más rápida | Cash | P" +
                "ago del servicio: 4.3% O | Lo más pronto posible | Mexico, San Samuel de la Cruz 3, | 45645 San Agus" +
                "tín, Jal. | 44160 Guadalajara, Jal., Mexico, | C. Prado 239, Col Americana, | Americana | Alfredo | " +
                "t4.8 2 solicitudes | 4 Se necesita recoger rápido al | cliente | Completar solicitud | Mostrar en el" +
                " mapa | Cancelar solicitud",
        ), indrive))
    }

    @Test
    fun drivers725IsNoOffer() {
        // Abraham: the "Ten cuidado" banner hides the trip chip
        assertNull(TripParser.parse(ocr(
            "Soliçitud de viaje | Matatla | GEala 3,4 km | 106 | + | Ten cuidado en esta ruta | ~3,4 km | MXN202 " +
                "O Precio justo | Abraham | 5.0 (0) | Av. de los Maestros 596 (Alcalde | 45 seg. | Barranquitas) | Ca" +
                "lle José Othón Núñez 4192 | (Doctor Valentín Gómez Farias, | Guadalajara, Jal.) | Confort | Aceptar " +
                "por MXN202 | Ofrece tu tarifa",
        ), indrive))
    }

    @Test
    fun drivers726IsNoOffer() {
        // Guiller: banner, button cut off in the screenshot
        assertNull(TripParser.parse(ocr(
            "Libre | SAN LUIS | ARIT Solicitud de viaje | 14 min JUA 389 min | Ten cuidado en esta | ruta | DIICD" +
                "IA | 3,5 km | MXN3,407 | Guiller | ★5.0 | (1) | 1min. Precio justo | Av. de las Torres 6216 | (Nueva" +
                " Central | Camionera) | B Central de Autobuses | del Norte (Eje Central | Lázaro Cárdenas, | Magdale" +
                "na de las | Salinas, Ciudad de | México, CDMX) | Viaje",
        ), indrive))
    }

    // While waiting (half-size reads), only a card or the request list may
    // trigger the full-size read: map labels and chips alone don't.
    @Test
    fun `a card or the request list asks for the full-size read`() {
        assertTrue(InDriveParser.mayShowCard(tehuacan))
        assertTrue(InDriveParser.mayShowCard(listOf("Libre", "Solicitud de viaje", "7,1 km")))
        assertTrue(InDriveParser.mayShowCard(listOf("eptar por MXN40")))
        assertTrue(InDriveParser.mayShowCard(listOf("~5,2 km", "MXN45 O Precio justo")))
    }

    @Test
    fun `the waiting map doesn't ask for the full-size read`() {
        // On-device OCR of inDrive's waiting screen (Dec 3, 2026).
        assertFalse(InDriveParser.mayShowCard(listOf(
            "Libre", "Orelo", "deViajes", "Envíos", "57D", "Catedral d", "AKChalma Buenaventur",
            "LA PIEDAD", "INDUSTRIAL", "CUAMATLA", "Luna Parc", "Cuautitlán", "Google", "6,9 km", "29 min",
            // The bottom bar's tabs.
            "Demanda", "Solicitudes de viaje", "Desempeño",
        )))
    }

    @Test
    fun `only the card's buttons count as a card in the accessibility text`() {
        // The waiting screen: tabs, the status switch, map labels.
        assertFalse(InDriveParser.cardButtons(listOf(
            "Libre", "Demanda", "Solicitudes de viaje", "Desempeño", "Tarifa", "MXN", "~2 km",
        )))
        assertTrue(InDriveParser.cardButtons(listOf("Solicitud de viaje", "MXN61", "Aceptar por MXN61", "Ofrece tu tarifa")))
        assertTrue(InDriveParser.cardButtons(listOf("Ofrece tu tarifa")))
    }

    // The user's live offer (Dec 3, 2026): for ~20 s OCR read the card's
    // "~1,4 km" as "1.4 km", and "46 min" got paired with it as a map chip.
    @Test
    fun `a card distance that lost its tilde is still the pickup`() {
        val lostTilde = listOf(
            "Libre", "Solicitud de viaje", "1,4 km", "57D", "+", "Ecatepec", "Ciudad López", "de Morelos", "Mateos",
            "B", "136D", "Google", "46 mind-de", "CBinaalhi", "1.4 km", "MXN175 O Precio justo", "Jimmy", "5.0 (4)",
            "A Av. de las Flores K12 (INFONAVIT", "5 min", "Centro, 034)", "B IMSS Unidad Medicina Familiar",
            "186 (Avenida Somex MZ 084, Los", "Reyes Ixtacala, Gustavo Baz", "Prada Los Reyes lxtacala,",
            "Tlalnepantla, Méx.)", "Viaje", "Aceptar por MXN175", "Ofrece tu tarifa", "MXN193", "MXN206",
        )
        val offer = TripParser.parse(lostTilde, indrive)!!
        val withTilde = TripParser.parse(lostTilde.map { if (it == "1.4 km") "~1,4 km" else it }, indrive)!!
        assertEquals(175.0, offer.fare, 0.001)
        assertEquals(1.4, offer.pickupKm, 0.001)
        assertEquals(46.0, offer.tripMinutes, 0.001)
        assertTrue(offer.estimated)
        assertEquals(withTilde, offer)
    }
}
