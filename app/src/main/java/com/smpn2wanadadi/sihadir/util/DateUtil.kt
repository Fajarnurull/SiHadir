package com.smpn2wanadadi.sihadir.util

import java.text.SimpleDateFormat
import java.util.*

object DateUtil {
    private val localeId = Locale("id", "ID")

    fun getTanggalHariIni(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun getJamSekarang(): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
        return sdf.format(Date())
    }

    fun getJamMenitSekarang(): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        return sdf.format(Date())
    }

    fun formatTanggalIndonesia(tanggalStr: String): String {
        return try {
            val sdfInput = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = sdfInput.parse(tanggalStr) ?: return tanggalStr
            val sdfOutput = SimpleDateFormat("EEEE, d MMMM yyyy", localeId)
            sdfOutput.format(date)
        } catch (e: Exception) {
            tanggalStr
        }
    }

    fun formatTanggalPendek(tanggalStr: String): String {
        return try {
            val sdfInput = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = sdfInput.parse(tanggalStr) ?: return tanggalStr
            val sdfOutput = SimpleDateFormat("d MMM yyyy", localeId)
            sdfOutput.format(date)
        } catch (e: Exception) {
            tanggalStr
        }
    }

    /**
     * Membandingkan dua string waktu format "HH:mm".
     * Mengembalikan true jika t1 <= t2.
     */
    fun waktuSebelumAtauSama(t1: String, t2: String): Boolean {
        return parseMenit(t1) <= parseMenit(t2)
    }

    fun waktuSebelum(t1: String, t2: String): Boolean {
        return parseMenit(t1) < parseMenit(t2)
    }

    fun waktuSesudah(t1: String, t2: String): Boolean {
        return parseMenit(t1) > parseMenit(t2)
    }

    fun waktuAntara(t: String, mulai: String, selesai: String): Boolean {
        val menitT = parseMenit(t)
        return menitT in parseMenit(mulai)..parseMenit(selesai)
    }

    private fun parseMenit(jamStr: String): Int {
        val parts = jamStr.trim().split(":")
        val jam = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val menit = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return jam * 60 + menit
    }

    fun getNamaBulan(bulan1Indexed: Int): String {
        val bulan = arrayOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        return if (bulan1Indexed in 1..12) bulan[bulan1Indexed - 1] else ""
    }

    fun getJumlahHariDalamBulan(tahun: Int, bulan1Indexed: Int): Int {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, tahun)
        calendar.set(Calendar.MONTH, bulan1Indexed - 1)
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        return calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * Mengembalikan daftar tanggal (yyyy-MM-dd) untuk 1 minggu kerja (Senin sampai Sabtu).
     */
    fun getTanggalMingguIni(tanggalReferensi: String = getTanggalHariIni()): List<String> {
        val list = mutableListOf<String>()
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            cal.time = sdf.parse(tanggalReferensi) ?: Date()
            cal.firstDayOfWeek = Calendar.MONDAY
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

            for (i in 0..5) { // Senin sampai Sabtu
                list.add(sdf.format(cal.time))
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
        } catch (e: Exception) {
            list.add(tanggalReferensi)
        }
        return list
    }

    fun hitungSelisihHari(tglMulai: String, tglSelesai: String): Int {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d1 = sdf.parse(tglMulai)?.time ?: 0L
            val d2 = sdf.parse(tglSelesai)?.time ?: 0L
            val diff = (Math.abs(d2 - d1) / (1000 * 60 * 60 * 24)).toInt() + 1
            diff.coerceAtLeast(1)
        } catch (_: Exception) {
            1
        }
    }

    fun getDaftarTanggalRentang(tglMulai: String, tglSelesai: String): List<String> {
        val list = mutableListOf<String>()
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            val dateStart = sdf.parse(tglMulai) ?: Date()
            val dateEnd = sdf.parse(tglSelesai) ?: Date()
            cal.time = if (dateStart.before(dateEnd)) dateStart else dateEnd
            val endCal = Calendar.getInstance()
            endCal.time = if (dateStart.before(dateEnd)) dateEnd else dateStart

            while (!cal.after(endCal)) {
                list.add(sdf.format(cal.time))
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
        } catch (_: Exception) {
            list.add(tglMulai)
        }
        return list
    }
}
