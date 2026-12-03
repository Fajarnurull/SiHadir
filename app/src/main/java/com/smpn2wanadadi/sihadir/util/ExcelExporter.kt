package com.smpn2wanadadi.sihadir.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.smpn2wanadadi.sihadir.model.Absensi
import com.smpn2wanadadi.sihadir.model.ProfilSekolah
import com.smpn2wanadadi.sihadir.model.RekapSiswaPeriode
import com.smpn2wanadadi.sihadir.model.Siswa
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * Utilitas untuk mengekspor Laporan Presensi ke format spreadsheet Excel/CSV
 * dengan dukungan UTF-8 BOM agar langsung kompatibel dibuka di Microsoft Excel,
 * Google Sheets, dan WPS Office tanpa teks rusak.
 */
object ExcelExporter {

    private fun escapeCsv(text: String): String {
        val clean = text.replace("\"", "\"\"")
        return "\"$clean\""
    }

    /**
     * Ekspor Laporan Presensi Harian ke format Excel/CSV
     */
    fun exportHarianExcel(
        context: Context,
        profilSekolah: ProfilSekolah,
        namaKelas: String,
        tanggal: String,
        daftarSiswa: List<Siswa>,
        daftarAbsensi: List<Absensi>
    ): Uri? {
        val sb = StringBuilder()
        // UTF-8 BOM untuk Microsoft Excel
        sb.append("\uFEFF")

        // Header Dokumen
        sb.append(escapeCsv("PEMERINTAH KABUPATEN BANJARNEGARA")).append("\n")
        sb.append(escapeCsv("DINAS PENDIDIKAN KEPEMUDAAN DAN OLAHRAGA")).append("\n")
        sb.append(escapeCsv(profilSekolah.namaSekolah.uppercase())).append("\n")
        sb.append(escapeCsv(profilSekolah.alamat + " - Telp: " + profilSekolah.telepon)).append("\n")
        sb.append("\n")
        sb.append(escapeCsv("DAFTAR HADIR HARIAN SISWA")).append("\n")
        sb.append(escapeCsv("Kelas: $namaKelas")).append("\n")
        sb.append(escapeCsv("Tanggal: ${DateUtil.formatTanggalIndonesia(tanggal)}")).append("\n")
        sb.append("\n")

        // Header Kolom Tabel (Menggunakan delimiter koma/titik koma yang ramah Excel)
        sb.append(
            listOf(
                "No",
                "NIS",
                "NISN",
                "Nama Siswa",
                "JK",
                "Kelas",
                "Status Kehadiran",
                "Jam Masuk",
                "Jam Pulang",
                "Keterangan"
            ).joinToString(",") { escapeCsv(it) }
        ).append("\n")

        val mapAbsensi = daftarAbsensi.associateBy { it.siswaId }
        var totH = 0
        var totT = 0
        var totI = 0
        var totS = 0
        var totA = 0

        daftarSiswa.forEachIndexed { index, siswa ->
            val abs = mapAbsensi[siswa.nis] ?: mapAbsensi[siswa.siswaId]
            val jamMasuk = abs?.jamMasuk?.ifEmpty { "-" } ?: "-"
            val jamPulang = abs?.jamPulang?.ifEmpty { "-" } ?: "-"

            val jamMenit = if (jamMasuk.length >= 5 && jamMasuk != "-") jamMasuk.substring(0, 5) else ""
            val isLewatJamTujuh = jamMenit.isNotEmpty() && jamMenit > "07:00"

            val status = when {
                abs?.status == "Terlambat" || (isLewatJamTujuh && abs?.status != "Izin" && abs?.status != "Sakit") -> "Terlambat"
                abs != null -> abs.status
                else -> "Alpa"
            }

            when (status) {
                "Hadir" -> totH++
                "Terlambat" -> totT++
                "Izin" -> totI++
                "Sakit" -> totS++
                else -> totA++
            }

            val keterangan = when {
                status == "Terlambat" -> {
                    if (!abs?.keterangan.isNullOrEmpty()) abs?.keterangan ?: ""
                    else "Terlambat (>07:00)"
                }
                else -> abs?.keterangan?.ifEmpty { "-" } ?: "-"
            }

            val baris = listOf(
                (index + 1).toString(),
                siswa.nis,
                if (siswa.nisn.isNotEmpty()) siswa.nisn else "-",
                siswa.nama,
                siswa.jenisKelamin,
                siswa.namaKelas.ifEmpty { namaKelas },
                status,
                jamMasuk,
                jamPulang,
                keterangan
            )
            sb.append(baris.joinToString(",") { escapeCsv(it) }).append("\n")
        }

        // Rekapitulasi Statistik
        val totalSiswa = daftarSiswa.size
        val totalHadirSemua = totH + totT
        val persentase = if (totalSiswa > 0) (totalHadirSemua.toDouble() / totalSiswa.toDouble()) * 100.0 else 0.0

        sb.append("\n")
        sb.append(escapeCsv("REKAPITULASI:")).append("\n")
        sb.append(escapeCsv("Total Siswa")).append(",").append(escapeCsv(totalSiswa.toString())).append("\n")
        sb.append(escapeCsv("Hadir (Tepat Waktu)")).append(",").append(escapeCsv(totH.toString())).append("\n")
        sb.append(escapeCsv("Terlambat")).append(",").append(escapeCsv(totT.toString())).append("\n")
        sb.append(escapeCsv("Izin")).append(",").append(escapeCsv(totI.toString())).append("\n")
        sb.append(escapeCsv("Sakit")).append(",").append(escapeCsv(totS.toString())).append("\n")
        sb.append(escapeCsv("Alpa / Tanpa Keterangan")).append(",").append(escapeCsv(totA.toString())).append("\n")
        sb.append(escapeCsv("Persentase Kehadiran")).append(",").append(escapeCsv(String.format(Locale.US, "%.1f%%", persentase))).append("\n")
        sb.append("\n")

        // Tanda Tangan
        sb.append(escapeCsv("Wanadadi, ${DateUtil.formatTanggalIndonesia(tanggal)}")).append("\n")
        sb.append(escapeCsv("Mengetahui,")).append(",,,").append(escapeCsv("Guru Piket / Pengajar,")).append("\n")
        sb.append(escapeCsv("Kepala Sekolah")).append("\n")
        sb.append("\n\n\n")
        sb.append(escapeCsv(profilSekolah.kepalaSekolah)).append(",,,").append(escapeCsv("....................................")).append("\n")
        sb.append(escapeCsv("NIP. ${profilSekolah.nipKepalaSekolah}")).append("\n")

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val namaFile = "Presensi_Harian_${namaKelas.replace(" ", "_")}_$tanggal.csv"
        return simpanFileCsv(context, namaFile, sb.toString())
    }

    /**
     * Ekspor Rekap Presensi Periode (Mingguan / Bulanan / Tahunan / Rentang) ke format Excel/CSV
     */
    fun exportRekapPeriodeExcel(
        context: Context,
        profilSekolah: ProfilSekolah,
        namaKelas: String,
        labelPeriode: String,
        daftarRekap: List<RekapSiswaPeriode>
    ): Uri? {
        val sb = StringBuilder()
        sb.append("\uFEFF") // UTF-8 BOM

        // Header Dokumen
        sb.append(escapeCsv("PEMERINTAH KABUPATEN BANJARNEGARA")).append("\n")
        sb.append(escapeCsv("DINAS PENDIDIKAN KEPEMUDAAN DAN OLAHRAGA")).append("\n")
        sb.append(escapeCsv(profilSekolah.namaSekolah.uppercase())).append("\n")
        sb.append(escapeCsv(profilSekolah.alamat + " - Telp: " + profilSekolah.telepon)).append("\n")
        sb.append("\n")
        sb.append(escapeCsv("REKAPITULASI PRESENSI SISWA")).append("\n")
        sb.append(escapeCsv("Kelas: $namaKelas")).append("\n")
        sb.append(escapeCsv("Periode: $labelPeriode")).append("\n")
        sb.append("\n")

        // Header Kolom Tabel
        sb.append(
            listOf(
                "No",
                "NIS",
                "NISN",
                "Nama Siswa",
                "JK",
                "Kelas",
                "Total Hari",
                "Hadir (H)",
                "Terlambat (T)",
                "Izin (I)",
                "Sakit (S)",
                "Alpa (A)",
                "Persentase Kehadiran (%)"
            ).joinToString(",") { escapeCsv(it) }
        ).append("\n")

        var totH = 0
        var totT = 0
        var totI = 0
        var totS = 0
        var totA = 0
        var grandHari = 0

        daftarRekap.forEachIndexed { index, item ->
            totH += item.jumlahHadir
            totT += item.jumlahTerlambat
            totI += item.jumlahIzin
            totS += item.jumlahSakit
            totA += item.jumlahAlpa
            grandHari += item.totalHari

            val baris = listOf(
                (index + 1).toString(),
                item.siswa.nis,
                if (item.siswa.nisn.isNotEmpty()) item.siswa.nisn else "-",
                item.siswa.nama,
                item.siswa.jenisKelamin,
                item.siswa.namaKelas.ifEmpty { namaKelas },
                item.totalHari.toString(),
                item.jumlahHadir.toString(),
                item.jumlahTerlambat.toString(),
                item.jumlahIzin.toString(),
                item.jumlahSakit.toString(),
                item.jumlahAlpa.toString(),
                String.format(Locale.US, "%.1f%%", item.persentase)
            )
            sb.append(baris.joinToString(",") { escapeCsv(it) }).append("\n")
        }

        // Ringkasan Total
        val persenTotal = if (grandHari > 0) ((totH + totT).toDouble() / grandHari.toDouble()) * 100.0 else 0.0
        sb.append("\n")
        sb.append(escapeCsv("TOTAL KELAS")).append(",,,,,")
        sb.append(escapeCsv(grandHari.toString())).append(",")
        sb.append(escapeCsv(totH.toString())).append(",")
        sb.append(escapeCsv(totT.toString())).append(",")
        sb.append(escapeCsv(totI.toString())).append(",")
        sb.append(escapeCsv(totS.toString())).append(",")
        sb.append(escapeCsv(totA.toString())).append(",")
        sb.append(escapeCsv(String.format(Locale.US, "%.1f%%", persenTotal))).append("\n")
        sb.append("\n")

        // Tanda Tangan
        val tglSekarang = DateUtil.getTanggalHariIni()
        sb.append(escapeCsv("Wanadadi, ${DateUtil.formatTanggalIndonesia(tglSekarang)}")).append("\n")
        sb.append(escapeCsv("Mengetahui,")).append(",,,,,,").append(escapeCsv("Wali Kelas $namaKelas,")).append("\n")
        sb.append(escapeCsv("Kepala Sekolah")).append("\n")
        sb.append("\n\n\n")
        sb.append(escapeCsv(profilSekolah.kepalaSekolah)).append(",,,,,,").append(escapeCsv("....................................")).append("\n")
        sb.append(escapeCsv("NIP. ${profilSekolah.nipKepalaSekolah}")).append("\n")

        val safePeriode = labelPeriode.replace("[^a-zA-Z0-9]".toRegex(), "_")
        val namaFile = "Rekap_Presensi_${namaKelas.replace(" ", "_")}_${safePeriode}.csv"
        return simpanFileCsv(context, namaFile, sb.toString())
    }

    private fun simpanFileCsv(context: Context, namaFile: String, content: String): Uri? {
        val bytes = content.toByteArray(Charsets.UTF_8)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, namaFile)
                put(MediaStore.Downloads.MIME_TYPE, "text/csv")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                    }
                    return uri
                } catch (_: Exception) {}
            }
        }

        // Fallback simpan ke cache jika Downloads tidak dapat diakses langsung
        return try {
            val cacheFile = File(context.cacheDir, namaFile)
            FileOutputStream(cacheFile).use { out ->
                out.write(bytes)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
        } catch (_: Exception) {
            null
        }
    }

    fun bukaExcel(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "text/csv")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            bagikanExcel(context, uri)
        }
    }

    fun bagikanExcel(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Bagikan Laporan Spreadsheet (Excel/CSV)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
