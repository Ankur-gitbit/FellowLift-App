package com.ankursingh.postdocfunding.data

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(val lat: Double, val lon: Double)

/**
 * Offline GPS coordinates for all 40 curated labs + 19 country hubs.
 * Enables the interactive World Lab Map AND real Haversine distance (km)
 * calculations for the Married / Couples co-location matcher (zero API keys!).
 */
object LabGeoCoordinates {
    private val labPoints: Map<String, GeoPoint> = mapOf(
        "lab-deu-goepfrich" to GeoPoint(49.4176, 8.6708),
        "lab-deu-jungmann" to GeoPoint(48.1056, 11.4586),
        "lab-deu-dizmunoz" to GeoPoint(49.3842, 8.7105),
        "lab-deu-ladoux" to GeoPoint(49.5965, 11.0076),
        "lab-deu-liedl" to GeoPoint(48.1486, 11.5802),
        "lab-deu-heuer" to GeoPoint(51.4912, 7.4126),
        "lab-esp-roca" to GeoPoint(41.3779, 2.1190),
        "lab-esp-trepat" to GeoPoint(41.3782, 2.1194),
        "lab-fra-bellot" to GeoPoint(43.6317, 3.8617),
        "lab-fra-piel" to GeoPoint(48.8431, 2.3446),
        "lab-che-mueller" to GeoPoint(47.5621, 7.5812),
        "lab-che-tibbitt" to GeoPoint(47.3764, 8.5477),
        "lab-che-mayer" to GeoPoint(46.7931, 7.1520),
        "lab-swe-hogberg" to GeoPoint(59.3489, 18.0232),
        "lab-swe-helleday" to GeoPoint(59.3496, 18.0258),
        "lab-gbr-paluch" to GeoPoint(52.2053, 0.1218),
        "lab-gbr-mela" to GeoPoint(52.2089, 0.0956),
        "lab-gbr-stevens" to GeoPoint(51.7587, -1.2586),
        "lab-gbr-hoogenboom" to GeoPoint(51.5246, -0.1340),
        "lab-nld-koenderink" to GeoPoint(51.9990, 4.3740),
        "lab-bel-gabriele" to GeoPoint(50.4542, 3.9567),
        "lab-dnk-gothelf" to GeoPoint(56.1681, 10.2039),
        "lab-dnk-bric" to GeoPoint(55.6961, 12.5646),
        "lab-usa-bhatia" to GeoPoint(42.3688, -71.0894),
        "lab-usa-varghese" to GeoPoint(36.0014, -78.9382),
        "lab-usa-tanner" to GeoPoint(39.0005, -77.1043),
        "lab-usa-wang" to GeoPoint(40.1020, -88.2272),
        "lab-usa-yin" to GeoPoint(42.3370, -71.1038),
        "lab-usa-janelia" to GeoPoint(39.0715, -77.4650),
        "lab-sgp-chan" to GeoPoint(1.2958, 103.7802),
        "lab-sgp-astar" to GeoPoint(1.3042, 103.7924),
        "lab-jpn-nanolsi" to GeoPoint(36.5446, 136.7069),
        "lab-jpn-cira" to GeoPoint(35.0211, 135.7810),
        "lab-can-ubc" to GeoPoint(49.2606, -123.2460),
        "lab-aus-uq" to GeoPoint(-27.4975, 153.0137),
        "lab-nor-ntnu" to GeoPoint(63.4195, 10.4020),
        "lab-ita-ifom" to GeoPoint(45.4426, 9.2044),
        "lab-isr-weizmann" to GeoPoint(31.9072, 34.8109),
        "lab-hkg-hku" to GeoPoint(22.2830, 114.1371),
        "lab-ind-ncbs" to GeoPoint(13.0716, 77.5806),
    )

    private val countryCenters: Map<String, GeoPoint> = mapOf(
        "USA" to GeoPoint(39.8, -98.5),
        "DEU" to GeoPoint(51.2, 10.4),
        "GBR" to GeoPoint(54.0, -2.0),
        "CHE" to GeoPoint(46.8, 8.2),
        "FRA" to GeoPoint(46.6, 2.2),
        "SWE" to GeoPoint(60.1, 18.6),
        "DNK" to GeoPoint(56.2, 9.5),
        "NLD" to GeoPoint(52.1, 5.3),
        "SGP" to GeoPoint(1.35, 103.82),
        "JPN" to GeoPoint(36.2, 138.2),
        "ESP" to GeoPoint(40.5, -3.7),
        "CAN" to GeoPoint(56.1, -106.3),
        "AUS" to GeoPoint(-25.3, 133.8),
        "BEL" to GeoPoint(50.5, 4.5),
        "NOR" to GeoPoint(60.5, 8.5),
        "ITA" to GeoPoint(41.9, 12.6),
        "ISR" to GeoPoint(31.5, 34.8),
        "HKG" to GeoPoint(22.3, 114.2),
        "IND" to GeoPoint(20.6, 78.9),
    )

    fun forLab(lab: ResearchLab): GeoPoint =
        labPoints[lab.id] ?: countryCenters[lab.countryCode] ?: GeoPoint(20.0, 0.0)

    fun forCountry(code: String): GeoPoint =
        countryCenters[code] ?: GeoPoint(20.0, 0.0)

    /**
     * Phase 2 honesty rule: returns exact coordinates ONLY when a position's location
     * matches a known lab/institution or city — never fabricates (20,0) or random jitter!
     */
    fun exactForPositionOrNull(p: TrackedPosition): GeoPoint? {
        val hay = "${p.institution} ${p.location}".lowercase()
        if (hay.isBlank()) return null
        val cityCoords = mapOf(
            "heidelberg" to GeoPoint(49.3988, 8.6724),
            "munich" to GeoPoint(48.1351, 11.5820),
            "berlin" to GeoPoint(52.5200, 13.4050),
            "zurich" to GeoPoint(47.3769, 8.5417),
            "basel" to GeoPoint(47.5596, 7.5886),
            "london" to GeoPoint(51.5072, -0.1276),
            "oxford" to GeoPoint(51.7520, -1.2577),
            "cambridge" to GeoPoint(52.2053, 0.1218),
            "paris" to GeoPoint(48.8566, 2.3522),
            "barcelona" to GeoPoint(41.3874, 2.1686),
            "stockholm" to GeoPoint(59.3293, 18.0686),
            "copenhagen" to GeoPoint(55.6761, 12.5683),
            "delft" to GeoPoint(52.0116, 4.3571),
            "amsterdam" to GeoPoint(52.3676, 4.9041),
            "boston" to GeoPoint(42.3601, -71.0589),
            "singapore" to GeoPoint(1.3521, 103.8198),
            "tokyo" to GeoPoint(35.6762, 139.6503),
            "bengaluru" to GeoPoint(12.9716, 77.5946),
            "bangalore" to GeoPoint(12.9716, 77.5946),
            "mumbai" to GeoPoint(19.0760, 72.8777),
            "delhi" to GeoPoint(28.6139, 77.2090),
            "hyderabad" to GeoPoint(17.3850, 78.4867),
            "pune" to GeoPoint(18.5204, 73.8567),
        )
        return cityCoords.entries.firstOrNull { (city, _) -> hay.contains(city) }?.value
    }

    /** Great-circle distance in kilometers between two GPS points. */
    fun haversineKm(a: GeoPoint, b: GeoPoint): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val s1 = sin(dLat / 2).pow(2)
        val s2 = cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLon / 2).pow(2)
        return 2.0 * r * asin(sqrt((s1 + s2).coerceIn(0.0, 1.0)))
    }
}
