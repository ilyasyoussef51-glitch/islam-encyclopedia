package com.islamencyclopedia.app.domain

import kotlin.math.*

data class QiblaResult(
    val bearingDegrees: Double,
    val distanceKm: Double
)

object QiblaCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    fun calculate(latitude: Double, longitude: Double): QiblaResult {
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val dLon = Math.toRadians(KAABA_LON - longitude)

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        var bearing = Math.toDegrees(atan2(y, x))
        bearing = (bearing + 360.0) % 360.0

        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        val distance = EARTH_RADIUS_KM * c

        return QiblaResult(bearingDegrees = bearing, distanceKm = distance)
    }

    fun directionLabelArabic(bearing: Double): String {
        val b = ((bearing % 360.0) + 360.0) % 360.0
        return when {
            b < 22.5 || b >= 337.5 -> "الشمال"
            b < 67.5 -> "الشمال الشرقي"
            b < 112.5 -> "الشرق"
            b < 157.5 -> "الجنوب الشرقي"
            b < 202.5 -> "الجنوب"
            b < 247.5 -> "الجنوب الغربي"
            b < 292.5 -> "الغرب"
            else -> "الشمال الغربي"
        }
    }
}
