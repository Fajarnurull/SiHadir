package com.smpn2wanadadi.sihadir.util

import kotlin.math.*

object LocationUtil {
    // Radius rata-rata bumi dalam meter
    private const val EARTH_RADIUS_METERS = 6371000.0

    /**
     * Menghitung jarak antara dua koordinat geografis menggunakan formula Haversine.
     * Hasil dalam satuan meter.
     */
    fun hitungJarak(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)

        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2.0)

        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    /**
     * Memformat jarak menjadi string yang mudah dibaca (contoh: "85 meter" atau "1.40 km").
     */
    fun formatJarak(jarakMeter: Double): String {
        return if (jarakMeter < 1000.0) {
            "${jarakMeter.roundToInt()} meter"
        } else {
            val km = jarakMeter / 1000.0
            String.format("%.2f km", km)
        }
    }
}
