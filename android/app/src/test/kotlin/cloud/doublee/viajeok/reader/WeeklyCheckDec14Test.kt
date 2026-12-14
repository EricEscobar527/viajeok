package cloud.doublee.viajeok.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Weekly check, Dec 14, 2026: exact on-device OCR (DebugOfferActivity
 * --ez ocr true) of drivers' and couriers' real screenshots that the reader
 * missed or misread before this check.
 */
class WeeklyCheckDec14Test {
    private val uber = ReaderState.UBER_DRIVER
    private val rappi = ReaderState.RAPPI_COURIER
    private val indrive = ReaderState.INDRIVE_DRIVER

    private val s1027 = listOf(
        "Solicitud de viaje", "acate", "3,0 km", "Tepig", "Ejido lla", "A", "Canter +", "CD DEL VA", "B", "Google", "10 min", "Yaliccd", "~3,0 km", "MXN45", "Berenice", "4.89", "Los Pinos 88 (Los", "(1228)", "8 min", "Colomos)", "O Oxxo (Ixtlan, INFONAVIT", "los Fresnos, Tepic, Nay.)", "© Primavera 420 (Los", "Sauces Infonavit, Reserva", "Territorial los Sauces,", "Tepic, Nay.)", "Viaje", "Aceptar por MXN45", "<",
    )

    private val s1040 = listOf(
        "180", "72", "3 UberX", "\$1,329.79", "\$8.81/km est.", "O ldentidad verificada * 4.95 (25)", "? 4 min (1.4 km)", "Terminal 1, Entrada Principal -", "Aeropuerto", "o 3hlmin (149.6 km)", "av. miguel hidalgo y costilla 327,", "Colonia 20 de noviembre, Ciudad", "Valles -79068", "Q3 Viaje largo (60+ min)", "Me interesa",
    )

    private val s1050 = listOf(
        "House Of Van", "Je La", "cana", "La Magdalena", "s Cedros", "Contreras", "142", "Y? Entrega Exclusivo", "X", "\$135.98", "50 min 19,9 km", "Puede incluir propinas", "? Carl's Jr. (Perisur)", "Calle San Luis 9, Corpus Christy, Álvaro", "Obregón", "Aceptar",
    )

    private val s1051 = listOf(
        "Contoy", "ch", "500 m", "1 km", "e Hopelchén", "Calle Acan", "Calle Chicoasén", "alle Sisal", "alle Tecoh", "Calle Boch", "Los Güeros del Ajusco", "Calle Tul m", "SUMEDIC ambulancias", "\"La", "techeira'\"", "DE GLORIETA", "Cal e Conkal", "Las Memelas", "COLONIA LOS", "Calle Dzemul", "ENCINOS", "NIA", "LLA DE", "OIERNA", "e Encinobox", "La Sirenita", "Calle Xitle", "30/76 +1", ", Misión", "NUEVO PEDIDO", "Rechazar", "1 entrega en la ruta", "Restaurante", "\$19.00", "5.0 km", "Kfc Turbo - Ajusco Tekal 217", "Carretera Picacho-Ajusco 756, Jardines del Ajusco,", "-", "Ciudad de México, CDMX, México", "Calle Hecelchakán 59, Cuchilla de Padierna,", "14220 Tlalpan, CDMX, México", "Aceptar pedido", "12",
    )

    private val s1052 = listOf(
        "750 m", "1.5 km", "d", "Unidad Académica", "rofesional Nezahualcoyotl", "Avenida.gepa", "Chimalhuacán", "Calle Las Mañanitas", "encho", "Avenida Doctor Gustavo B", "alcóyott", "Ciuda", "Dmapbox,", "Alta demanda 5 Pts", "Avenida Amane", "Cù", "3/120 +1", "4 Asegurado", "NUEVO PEDIDO", "Rechazar", "1 entrega en la ruta", "Restaurante", "\$23.50", "3.9 km", "Incluye propina", "n Carl's Jr - Ciudad Jardín (TH)", "Av. Ciudad Jdn. 3, Col. Raul Romero", "Ampliación, 57205 Nezahualcóyotl, Méx.", "Aceptar pedido 13", "I||",
    )

    private val s1053 = listOf(
        "Calls 3?", "Kmo", "2 km?", "Calle 38", "NIA EL", "Calle 9", "Calle 17", "AL 1A.", "Calle 25", "CIÓN", "Oidad Académica", "Calle 5", "-Calle-7.", "Prfesional Nezahualcoyotl", "Calle 29", "Calle Las M", "prte", "Ciudad", "Calle 11", "Nezahualcóyotl", "Calle 16", "D)mapboX", "Parque del", "Sumarás +1 en 2 incentivos activos", "NUEVO PEDIDO", "Rechazar", "1entrega en la ruta", "Restaurante", "\$25.00", "4.4 km", "n 15017 Moyo Cd Jardín (H)", "Avienda Bordo De Xochiaca No. 3 Locan No.", "A-04 Ciudad Jardín Bicentenario", "Nezahualcoyotl Estado De Mexico C.P. 57205", "Aceptar pedido 23", "|||",
    )

    private val s1054 = listOf(
        "3 km", "Tkm", "2 Km", "Bordo de Xochiaca", "Ciudad", "DmapbOX", "Nezahualcóyotl", "Avenida Panti", "27/120 +1", "4 Asegurado", "NUEVO PEDIDO", "Autoaceptando", "1entrega en la ruta", "Restaurante", "\$18.50", "4.2 km", "n Subway - Cd. Jardín", "Av. Bordo de Xochiaca 3 Local H 16 Dentro del", "centro comercial Ciudad Jardin Ciudad Jardín", "Bicentenario Nezahualcoyotl 57205 Estado De", "México", "Comenzar",
    )

    private val s1057 = listOf(
        "Calle D=", "1 km", "0", "500 m", "COLONIA", "qe Estatal", "REFORMA", "o del Fortín", "COLC", "City Eress", "AMÉRICA", "R190", "BARRIO", "'or Sae", "Auditorio Guelaguetza", "MÁGICO DE", "de Guzmán", "JLATLACO", "Calle Norte 3", "Templo de Santo", "omingo de Guzmán", "Basilica de la", "Morelos", "Omopbox", "CuLedral de Oaxaca", "Hidalgo", "EVO PEDIDO", "Rechazar", "Rpmentregas en la ruta", "Misma zona", "Restaurante", "\$63.50", "4.4 km", "Incluye propina", "Carl's Jr - Porfirio Diaz (CT)", "Calzada Porfirio Díaz", "Agua que Canta", "Gómez Farías 403 con centro", "Tortas la Hormiaa Conzatti", "Aceptar pedido 16",
    )

    private val s1064 = listOf(
        "lzazag", "a", "Arena México", "ia", "IA", "EST KANZA", "AROMA", "Avenida Cuauhtémoc", "ULINO", "COL", "GCONDEA", "NA ARRO", "Calle Bajío", "SANTA ANIT", "ZACATLALMA", "HUEHUETI", "Xola", "NARVARTE", "DmapbOX", "BARRI0 DI", "Palenque", "alle Mitla", "SANTIAG", "DEL VA", "14/32 +1", "Misión", "NUEVO PEDIDO", "Rechazar", "2 entregas en la ruta", "Ş73.00", "9,0 km", "Incluye propina", "41300044 - Little Caesars Condesa", "Avenida Nuevo León 26, Hipódromo, Mexico City,", "CDMX, Mexico", "Av. del Taller 66, Tránsito, Cuauhtémoc,", "06820 Ciudad de México, CDMX, México", "Recibes efectivo", "Eronican laviorClaviara 5", "Aceptar pedido 12",
    )

    private val s1066 = listOf(
        "/50 m", "T5 kmn", "DIF", "RÍAA", "COLONIA", "DIVISIÓN", "DEL NOR/E", "Uber", "DLONIA", "→", "COLONIA LA", "PEPAN", "ENRAMADA", "COLONIA", "OLONIA SAN", "HUICHAPAN", "MARCOS", "FRACCIONA MIENTO", "UINES", "DEL SUR", ") Mepbox", "DCHITEPEC", "Calle Cu", "Issste Clinica Med", "Familiar Xochimil", "Misión *2 Sumás en 1 incentivo adicional", "NUEVO PEDIDO", "Rechazar", "1 entrega en la ruta", "H Super / Tienda", "\$52.00", "4.4 km", "\$28.50", "Base del pedido", "Hasta \$23.50 ?", "Extra por picking", "\$3.38 por producto que encuentres", "7 productos 32 unds Tú seleccionas", "Aceptar pedido 17",
    )

    private val s1072 = listOf(
        "1 km", "2 km", "3 km", "455", "EL RETIRO", "co B", "SAN ANTONIO", "Boulevard Vid", "Calle Candelaria", "BAR", "ON", "A FE", "JO EFINA", "PRIVADA PUERTO", "DE IBIZA", "FERIA", "de la Merced", "Omapbo", "DE", "Boulevard", "NAS", "Fnario", "AN", "10/125 +1", "Asegurado", "NUEVO PEDIDO", "Autoaceptando", "1entrega en la ruta", "Restaurante", "\$49.00", "7.3 km", "m Mc Donald's - Jardín Central", "McDonald's, Portal Aldama 2, Centro, 37000", "León, Gto.", "O Burgos 808, Vista Hermosa, 37330", "León de los Aldama, Gto., México", "Comenzar",
    )

    private val s1075 = listOf(
        "57D", "Amazcala", "uilla", "San José El Alto", "Campestre San", "Isidro", "Cañada", "Agua", "Querétaro,", "45D", "ELCarmnen-", "ÈL Paraís", "EI Progreso, Las", "430", "Trojas", "Y? Agrega una entrega", "Exclusivo", "X", "|In", "+ \$36", "Puede incluir propinas", "O Total: + 26 min (+ 10.8 km)", "Va", "Carl's Jr. (Milenio)", "Anillo Vial 3 Ote., Saldarriaga", "Aceptar", "El Aserri", "San lanacio",
    )

    private val s1079 = listOf(
        "House Of Van", "e La", "cana", "La Magdalena", "s Cedros", "Contreras", "142", "Y? Entrega Exclusivo", "X", "\$135.98", "50 min• 19,9 km", "Puede incluir propinas", "? Carl's Jr. (Perisur)", "Calle San Luis 9, Corpus Christy, Álvaro", "Obregón", "Aceptar",
    )

    private val s1082 = listOf(
        "81", "129", "180", "Exclusivo", "3 UberX", "X", "\$1,307.92", "\$8.05/km est.", "* 4.72 (508)", "Verificado", "L80", "5 min (1.5 km)", "Central de autobuses tampico,", "Tampico, Tampico", "o 2h57 min (160.9 km)", "Guillermo Prieto 701, Tamaulipas, El", "Mante -89858", "A3 Viaje largo (45+ min)", "Aceptar", "113", "HIDALGO",
    )

    private val s1086 = listOf(
        "180", "72", "3 UberX", "X", "\$1,329.79", "\$8.81/km est.", "4.95 (25)", "ldentidad verificada", "? 4 min (1.4 km)", "Terminal 1, Entrada Principal -", "Aeropuerto", "o 3hlmin (149.6 km)", "av. miguel hidalgo y costilla 327,", "Colonia 20 de noviembre, Ciudad", "Valles -79068", "QU Viaje largo (60+ min)", "Me interesa",
    )

    private val s1046 = listOf(
        "500 m", "km", "Catedral de Oaxaca", "Hidalgo", "Waldos", "ba Xtilu", "Calle Mitla", "Universidad", "Universidad Regio", "Autonoma Benito", "del Sureste", "Juarez de Oaxaca", "OmapboX", "ENEPO", "41/115 +1", "Asegurado", "NUEVO PEDIDO", "Autoaceptando", "1 entrega en la ruta", "Super / Tienda", "\$98.50", "3.4 km", "18 productos · 41 unds Tú seleccionas", "D Chedraui, Oaxaca La Noria - 23_Super", "Av. Periférico No. 300, Frac San José De La", "Noria, Oaxaca De Juarez, Oaxaca. C.P. 68120,", "Oaxaca", "Comenzar",
    )

    private val s1055 = listOf(
        "plongac", "da del La", "0.2 ml", "0.5 ml", "ale Real de Montroy", "nida d", "Calle Xallan", "Calle", "nida Real de Bugambilias", "Hotel Briy", "Calle Inés Ramirez", "Calle Carlos Silva .", "Prolongación Miguel Hidalgo", "rcedes", "Oniversidad", "Pdagógica Nacional", "Omapbox Unidad Colima", "Cariana Hinor", "PEDIDO ADICIONAL", "Rechazar", "Se agregará a tu ruta en curso", "Restaurante", "\$46.20", "+0.3 km", "Ganancia por pedido adicional \$11.20", "m Tacos de Barbacoa el Wero", "av. ayuntamiento 639 1 lomas de la higuera", "Paseo del Nogal # 54", "Recibes efectivo", "Aceptar pedido", "27",
    )

    // Uber "3 h 1 min" read as "3hlmin"; "$1,329.79" with thousands.
    @Test
    fun uberHoursWithGluedOne() {
        for (s in listOf(s1040, s1086)) {
            val o = TripParser.parse(s, uber)!!
            assertEquals(1329.79, o.fare, 0.001)
            assertEquals(4.0, o.pickupMinutes, 0.001)
            assertEquals(1.4, o.pickupKm, 0.001)
            assertEquals(181.0, o.tripMinutes, 0.001)
            assertEquals(149.6, o.tripKm, 0.001)
        }
        assertEquals("3h1min (1", TripParser.ocrDigits("3hlmin (1"))
        // Words with an "l" after an "h" are left alone.
        assertEquals("hl min", TripParser.ocrDigits("hl min"))
    }

    @Test
    fun uberLongTripStillReads() {
        val o = TripParser.parse(s1082, uber)!!
        assertEquals(1307.92, o.fare, 0.001)
        assertEquals(177.0, o.tripMinutes, 0.001)
        assertEquals(160.9, o.tripKm, 0.001)
    }

    // Uber delivery card with one "50 min • 19.9 km" line (OCR: "50 min 19,9 km").
    @Test
    fun uberDeliveryDotTotal() {
        for (s in listOf(s1050, s1079)) {
            val o = TripParser.parse(s, uber)!!
            assertEquals(135.98, o.fare, 0.001)
            assertFalse(o.hasPickup)
            assertEquals(50.0, o.tripMinutes, 0.001)
            assertEquals(19.9, o.tripKm, 0.001)
        }
    }

    // A ride whose second dot leg OCR lost is not taken as a delivery.
    @Test
    fun rideWithOneDotLegIsNoOffer() {
        assertNull(TripParser.parse(listOf("UberX", "\$93.09", "6 min • 1.7 km", "Calle Heliotropos", "Aceptar"), uber))
    }

    // "Agrega una entrega": "+ $36", "Total: + 26 min (+ 10.8 km)".
    @Test
    fun uberAddedDelivery() {
        val o = TripParser.parse(s1075, uber)!!
        assertEquals(36.0, o.fare, 0.001)
        assertFalse(o.hasPickup)
        assertEquals(26.0, o.tripMinutes, 0.001)
        assertEquals(10.8, o.tripKm, 0.001)
    }

    // Rappi's map scale bar ("500 m", "1 km") is not the order's distance.
    @Test
    fun rappiIgnoresMapScale() {
        val expected = mapOf(
            s1051 to (19.0 to 5.0), s1052 to (23.5 to 3.9), s1053 to (25.0 to 4.4), s1054 to (18.5 to 4.2),
            s1057 to (63.5 to 4.4), s1066 to (52.0 to 4.4), s1072 to (49.0 to 7.3), s1046 to (98.5 to 3.4),
            s1055 to (46.2 to 0.3),
        )
        for ((s, v) in expected) {
            val o = TripParser.parse(s, rappi)
            assertNotNull(s.joinToString(" | "), o)
            assertEquals(v.first, o!!.fare, 0.001)
            assertEquals(v.second, o.tripKm, 0.001)
        }
    }

    // Rappi: "Ş73.00" (bold $ misread) and "9,0 km".
    @Test
    fun rappiCedillaDollarAndCommaKm() {
        val o = TripParser.parse(s1064, rappi)!!
        assertEquals(73.0, o.fare, 0.001)
        assertEquals(9.0, o.tripKm, 0.001)
    }

    // inDrive card with a stop: "Ofrece tu tarifa" is below the screen.
    @Test
    fun inDriveTallCardWithoutCounterOffer() {
        val o = TripParser.parse(s1027, indrive)!!
        assertEquals(45.0, o.fare, 0.001)
        assertEquals(3.0, o.pickupKm, 0.001)
        assertEquals(10.0, o.tripMinutes, 0.001)
        assertTrue(o.estimated)
    }

    // Live test: the request list (fares, "~" km, bottom tabs) needs no
    // full-size pass; a card (its buttons or title) always gets one.
    @Test
    fun inDriveListSkipsFullPass() {
        val list = listOf(
            "Libre", "Tu saldo es bajo. Auméntalo", "~1,8 km", "MXN221", "Mariana", "SPEI Viaje", "~6,0 km",
            "MXN86", "Mara", "~9,5 km", "MXN87 O Precio justo", "Daniel", "Solicitudes de viaje", "Demanda", "Desempeño",
        )
        assertFalse(InDriveParser.mayShowCard(list))
        val card = listOf(
            "Libre", "Solicitud de viaje", "Ciudad de", "Google", "~3,0 km", "MXN221", "Mariana",
            "SPEI Viaje", "Aceptar por MXN221", "Ofrece tu tarifa", "MXN245",
        )
        assertTrue(InDriveParser.mayShowCard(card))
        // A card sliding over the list: its button already shows.
        assertTrue(InDriveParser.mayShowCard(list + "Aceptar por MXN221"))
        // The waiting map without tabs read: unchanged, loose as before.
        assertTrue(InDriveParser.mayShowCard(listOf("~3,0 km", "MXN221")))
    }

    // The request list is still never an offer, even with one button showing.
    @Test
    fun inDriveListIsNoOffer() {
        assertNull(
            TripParser.parse(
                listOf("Solicitudes de viaje", "~2,1 km", "MXN120", "Morelia 2806", "Aceptar por MXN120"),
                indrive,
            ),
        )
        assertNull(
            TripParser.parse(
                listOf("Solicitud de viaje", "~2,1 km", "MXN120", "Aceptar por MXN120", "~1,0 km", "MXN80", "Aceptar por MXN80"),
                indrive,
            ),
        )
    }
}
