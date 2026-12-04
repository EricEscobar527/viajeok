package cloud.doublee.viajeok.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Exact on-device OCR (half size, like a live read) of real Uber offers
 * collected Dec 4, 2026, including the newer "6 min • 3.3 km" card that
 * wasn't read at all before. Expected values come from each card.
 */
class UberDotCardTest {
    private fun check(lines: List<String>, fare: Double, pMin: Double, pKm: Double, tMin: Double, tKm: Double) {
        val o = TripParser.parse(lines, ReaderState.UBER_DRIVER)
        assertNotNull("not read: $lines", o)
        o!!
        assertEquals(fare, o.fare, 0.001)
        assertEquals(pMin, o.pickupMinutes, 0.001)
        assertEquals(pKm, o.pickupKm, 0.001)
        assertEquals(tMin, o.tripMinutes, 0.001)
        assertEquals(tKm, o.tripKm, 0.001)
        assertEquals(true, o.hasPickup)
    }

    // UberX, new "•" card, Dec 2026 (driver ticket SOP-036)
    @Test fun uber769() = check(
        listOf(
            "Ciudad de",
            "México",
            "Aeroputo",
            "Interna@ ald",
            "la Cíudad de",
            "Mexico (MEX)",
            "aro Obregón",
            "lztacalco",
            "2 UberX Exclusivo",
            "X",
            "\$113.58",
            "jd 30 min 21.5 km- \$5.28/km est.",
            "re",
            "6 min3.3 km",
            "Calle Monte Elbruz - Polanco /",
            "Anzures",
            "★ 4.80 (820)",
            "Verificado",
            "O 24 min • 18.2 km",
            "Terminal 2, Aeropuerto",
            "Internacional de la Ciudad de",
            "México (MEX), Col Peñón de los",
            "Baños, Venustiano Carranza -",
            "Aeropuerto Internacional Benito",
            "Juárez",
            "Aceptar",
        ),
        113.58, 6.0, 3.3, 24.0, 18.2,
    )

    // "+$4.00 incluido", "1l min" OCR
    @Test fun uber770() = check(
        listOf(
            "Ciudadd",
            "México",
            "dalena",
            "nicaspa",
            "57D",
            "Covoacán",
            "2 UberX Exclusivo",
            "X",
            "\$163.94",
            "50 min • 23.6 km• \$6.95/km est.",
            "9 +\$4.00 incluido",
            ": 1l min •4.9 km",
            "Calle de la Mina de Cobre,",
            "Acceso Av. Alta Tensión 2 -",
            "Camino Antiguo a Sante Fe",
            "* 4.75 (121)",
            "O39 min •18.7 km",
            "Av. Club de Golf Lomas 80,",
            "Lomas Country Club, Naucalpan",
            "de Juárez - Interlomas",
            "Aceptar",
        ),
        163.94, 11.0, 4.9, 39.0, 18.7,
    )

    // "7 min•l.9 km"
    @Test fun uber771() = check(
        listOf(
            "Naucalpan de",
            "Juárez",
            "Gustavo A.",
            "Madero",
            "134",
            "Ciudad de",
            "México",
            "Álvaro Obreón",
            "1-42ca",
            "2 UberX Exclusivo",
            "Ip",
            "X",
            "lo",
            "\$104.49",
            "a",
            "29 min • 14.4 km \$7.26/km est.",
            "7 min•l.9 km",
            "Calle José María Vigil -",
            "Condesa / Roma",
            "★ 4,48 (27)",
            "O 22 min • 12.5 km",
            "il",
            "Calle Xochimilcas 50,",
            "Tezozomoc, Azcapotzalco - EI",
            "Rosario - Azcapotzalco",
            "Aceptar",
        ),
        104.49, 7.0, 1.9, 22.0, 12.5,
    )

    // "O 30 min• 16.7 km"
    @Test fun uber772() = check(
        listOf(
            "GusA.",
            "Mà ío",
            "Ciudad de",
            "México",
            "aro gon",
            "Iztacalco",
            "2 UberX Exclusivo",
            "X",
            "\$118.29",
            "39 min • 21.0 km • \$5.63/km est.",
            "Tl",
            "9 min • 4.3 km",
            "av. san antonio - Camino",
            "Antiguo a Sante Fe",
            "* 4.55 (346)",
            "O 30 min• 16.7 km",
            "Henry Ford 259, Col Bondojito",
            "Gustavo A. Madero, Ciudad de",
            "México - Bondojito",
            "Aceptar",
        ),
        118.29, 9.0, 4.3, 30.0, 16.7,
    )

    // hours as "lh 13 min 87.2 km", "Me interesa" button
    @Test fun uber774() = check(
        listOf(
            "LIENTES",
            "León",
            "Radar de solicitud de viaje2",
            "2 UberX",
            "X",
            "\$484.72",
            "lh 22 min 91.6 km \$5.29/km est.",
            "9 +\$34.00 incluido",
            "A",
            "9 min•4.4 km",
            "Central de Autobuses del Norte,",
            "O Entrada Principal - Magdalena",
            "de las Salinas",
            "4.91 (156)",
            "Verificado",
            "lh 13 min 87.2 km",
            "Blvd. Javier Rojo Gómez s/n,",
            "Ex-hacienda de Coscotitlán, Ex",
            "Hacienda de Coscotitlán, Pachuca -",
            "42064",
            "AY Viaje largo (60+ min)",
            "Me interesa",
        ),
        484.72, 9.0, 4.4, 73.0, 87.2,
    )

    // InterUrbano: total line without "/km est."
    @Test fun uber775() = check(
        listOf(
            "Ciudad de",
            "Tlalpan",
            "2 uberX Interurbano",
            "Exclusivo",
            "X",
            "X",
            "\$474.61",
            "nai",
            "De",
            "2h 13 min79.3 km",
            "um",
            "lal",
            "9 min 2.l km",
            "Calle Primera Oaxaca -",
            "D)",
            "ya",
            "Ixtlahuacan- Nezahualcóyotl",
            "4.64 (288)",
            "Verificado",
            "ip",
            "2h4 min•77.2 km",
            "Ti",
            "Calle Emiliano Zapata 211, Santa",
            "Ana Tlapaltitlán, Santa Ana",
            "Tlapaltitlán - TOLUCA",
            "Aceptar",
        ),
        474.61, 9.0, 2.1, 124.0, 77.2,
    )

    // Uber Priority with "(km)" legs and an included start bonus
    @Test fun uber776() = check(
        listOf(
            "Radar de solicitud de viaje 2)",
            "2 Uber Priority",
            "X",
            "\$116.75",
            "\$32.43/km est.",
            "★ 5.00 (914)",
            "Verificado",
            "9 +\$24.00 incluido",
            "+\$10.11 incluido para inicio de",
            "8 min (2.5 km)",
            "coatepec - Coatepec - Chalco/",
            "Ixtapaxulca",
            "1l min (1.1 km)",
            "camino real a san francisco san",
            "vicente 308 z-l p2/6, Manzana 012,",
            "Ixtapaluca - Coatepec - Chalco/",
            "Ixtapaxulca",
            "Me interesa",
            "15",
            "Ozumba d",
            "Alzate",
        ),
        116.75, 8.0, 2.5, 11.0, 1.1,
    )

    // "2h7 min98.0 km": dot lost
    @Test fun uber777() = check(
        listOf(
            "150D",
            "Tlalpan.",
            "115D",
            "438D",
            "2 UberX",
            "X",
            "\$598.81",
            "2h 14 min 99.1 km- \$6.04/km est.",
            "9 +\$10.00 incluido",
            "e 7 min• 1.l km",
            "Calle Orquídea - Santiago",
            "Acahualtepec - Nezahualcóyotl",
            "* 4.73 (44)",
            "Verificado",
            "2h7 min98.0 km",
            "San Juan 103, El Rocio, Yautepec de",
            "Zaragoza - YAUTEPEC",
            "A viaje largo (60+ min)",
            "931",
            "Me interesa",
        ),
        598.81, 7.0, 1.1, 127.0, 98.0,
    )

    // Uber Priority, "+$37.89 por inicio de viaje"
    @Test fun uber778() = check(
        listOf(
            "MÉXICO",
            "150D",
            "115D",
            "12",
            "4380",
            "MORELOS",
            "2 Uber Priority",
            "X",
            "\$895.28",
            "\$5.20/km (estimado)",
            "ldentidad verificada",
            "5.00 (5)",
            "O +\$37.89 por inicio de viaje",
            "6 min (1.4 km)",
            "Mercado de Apatlaco - Iztacalco",
            "2h 44 min (170.8 km)",
            "c. benito juárez 6, Providencia,",
            "Acapulco - 40200",
            "Viaje largo (60+ min)",
            "Me interesa",
        ),
        895.28, 6.0, 1.4, 164.0, 170.8,
    )

    // "Viaje disponible" button
    @Test fun uber779() = check(
        listOf(
            "malhuacán",
            "Chicoloa",
            "Juár",
            ": UberX",
            "X",
            "ra",
            "MXN43.36",
            "ldentidad verificada",
            "5.00",
            "At",
            "A 14 min (3.0 km)",
            "Avenida Benito Juárez,",
            "Chimalhuacán / Chicoloapan",
            "de Juárez",
            "Viaje: 12 min (2.4 km)",
            "Calle Fresno & Avenida lI,",
            "56337 Chimalhuacán, México",
            "- Chimalhuacán / Chicoloapan",
            "de Juárez",
            "a",
            "Viaje disponible",
        ),
        43.36, 14.0, 3.0, 12.0, 2.4,
    )

    // earnings pill "$180.26" above the card, "18 mín"
    @Test fun uber780() = check(
        listOf(
            "\$180.26",
            "Aeropuerto",
            "134",
            "Internacional de",
            "Toluca (TLC)",
            "15",
            "AVENIDA SOLIDARIDAD LAS To",
            "Sa",
            "ParqeLa",
            "Providencia",
            "Metepec",
            "2 uberX",
            "Exclusivo",
            "\$90.21",
            "E",
            "Identidad verificada",
            "* 4.88 +\$4.00 incluido",
            "+\$4 en el próximo viaje",
            "A7 min (1.5 km)",
            "Blv Aeropuerto S/N, TOLUCA",
            "Viaje: 18 mín (14.2 km)",
            "Av lgnacio Comonfort Nte l100, Metepec,",
            "52177 Metepec, México - METEPEC",
            "5auos",
        ),
        90.21, 7.0, 1.5, 18.0, 14.2,
    )

    // "A 2 min y (0.5 km)"
    @Test fun uber781() = check(
        listOf(
            "Centro Deportivo",
            "Plateros",
            "Coyoacán",
            "La Magdalena",
            "Contreras",
            "Deportivo Santa",
            "Ursula",
            "UberX Exclusivo",
            "X",
            "MXN126.56",
            "4.75 (218)",
            "Identidad verificada",
            "A2 min y (0.5 km)",
            "Calle 3 Zapotes, Del Valle",
            "Viaje: 30 min (19.8 km)",
            "Carr Picacho al Ajusco 1500, Col Heroes",
            "de Padierna, 14200 Tlalpan, CMX, MX -",
            "Tlalpan",
            "Aceptar",
        ),
        126.56, 2.0, 0.5, 30.0, 19.8,
    )

    // "A6 min (13 km)": OCR dropped the point of 1.3
    @Test fun uber782() = check(
        listOf(
            "Ciudad de",
            "México",
            "Cuajimaipade",
            "Morel",
            "Aztapalapa",
            "15",
            "Tlalpan",
            "UberX (2) Exclusivo",
            "Ip",
            "X",
            "MXN304.94",
            "4.87",
            "4.71",
            "A6 min (13 km)",
            "13",
            "Calle Miguel Alemán, Tláhuac",
            "l destino, l Inicio de viaje (4 min)",
            "Viaje: l h 8 min (46.4 km)",
            "Juárez 23-51, San Lorenzo Acopilco,",
            "Cuajimalpa de Morelos, 05410 San",
            "Lorenzo Acopilco, CDMX, México",
            "Conjunto de viajes",
            "Aceptar 2 viajes",
        ),
        304.94, 6.0, 1.3, 68.0, 46.4,
    )

    // "A 2 min (0.4 km)", "Viaje largo (30+ min)"
    @Test fun uber783() = check(
        listOf(
            "litre de",
            "ñones",
            "Villa de",
            "Almoloya de",
            "Juárez",
            "Toluca derdo",
            "San Miguel",
            "Zinacantepec",
            "UberX Exclusivo",
            "X",
            "pe",
            "\$113.72",
            "e",
            "5.00 (9)",
            "Sa",
            "Identidad verificada",
            "X",
            "A2 min (0.4 km)",
            "Calle México, TOLUuCA",
            "Viaje: 32 min (22.1 km)",
            "50920 Toluca, México",
            "Viaje largo (30+ min)",
            "Aceptar",
            "En",
        ),
        113.72, 2.0, 0.4, 32.0, 22.1,
    )

}
