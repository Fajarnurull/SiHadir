package com.smpn2wanadadi.sihadir

import com.smpn2wanadadi.sihadir.util.DateUtil
import com.smpn2wanadadi.sihadir.util.LocationUtil
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testHaversineDistance_sameLocation_isZero() {
        val lat = -7.3656
        val lon = 109.6361
        val jarak = LocationUtil.hitungJarak(lat, lon, lat, lon)
        assertEquals(0.0, jarak, 0.001)
    }

    @Test
    fun testHaversineDistance_knownOffset_withinRadius() {
        val latSchool = -7.3656
        val lonSchool = 109.6361

        // Pergeseran kecil (~30 meter)
        val latStudent = -7.3654
        val lonStudent = 109.6362

        val jarak = LocationUtil.hitungJarak(latSchool, lonSchool, latStudent, lonStudent)
        assertTrue("Jarak harus kurang dari 100 meter", jarak < 100.0)
    }

    @Test
    fun testDateUtil_timeComparisons() {
        assertTrue(DateUtil.waktuSebelum("06:30", "07:00"))
        assertFalse(DateUtil.waktuSebelum("07:15", "07:00"))
        assertTrue(DateUtil.waktuSebelumAtauSama("07:00", "07:00"))
        assertTrue(DateUtil.waktuAntara("06:30", "06:00", "07:00"))
        assertFalse(DateUtil.waktuAntara("08:15", "06:00", "08:00"))
    }
}
