package com.smpn2wanadadi.sihadir.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.smpn2wanadadi.sihadir.R
import com.smpn2wanadadi.sihadir.model.*
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*

object PdfExporter {

    private fun getKopSuratBitmap(context: Context): Bitmap? {
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.kop_surat)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Export PDF Daftar Hadir Harian (A4 Portrait)
     */
    fun exportDaftarHadirHarian(
        context: Context,
        profilSekolah: ProfilSekolah,
        namaKelas: String,
        tanggal: String,
        daftarSiswa: List<Siswa>,
        daftarAbsensi: List<Absensi>
    ): Uri? {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        var y = 20f

        // Gambar Kop Surat
        val kopBitmap = getKopSuratBitmap(context)
        if (kopBitmap != null) {
            val kopWidth = 535f
            val kopHeight = kopWidth * (kopBitmap.height.toFloat() / kopBitmap.width.toFloat())
            val dstRect = RectF(30f, y, 30f + kopWidth, y + kopHeight)
            canvas.drawBitmap(kopBitmap, null, dstRect, paint)
            y += kopHeight + 15f
        } else {
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText(profilSekolah.namaSekolah.uppercase(Locale.ROOT), 595f / 2, y + 20f, paint)
            y += 40f
        }

        // Judul Dokumen
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 12f
        paint.isFakeBoldText = true
        paint.color = Color.BLACK
        canvas.drawText("DAFTAR HADIR SISWA HARIAN", 595f / 2, y, paint)
        y += 15f

        paint.textSize = 10f
        paint.isFakeBoldText = false
        val subJudul = "Kelas: $namaKelas   |   Hari / Tanggal: ${DateUtil.formatTanggalIndonesia(tanggal)}"
        canvas.drawText(subJudul, 595f / 2, y, paint)
        y += 20f

        // Header Tabel
        val startX = 30f
        val colWidths = floatArrayOf(25f, 65f, 150f, 65f, 65f, 75f, 90f) // Total: 535
        val headers = arrayOf("No", "NIS", "Nama Siswa", "Jam Masuk", "Jam Pulang", "Status", "Keterangan")

        paint.color = Color.rgb(220, 230, 245)
        paint.style = Paint.Style.FILL
        canvas.drawRect(startX, y, startX + 535f, y + 20f, paint)

        paint.color = Color.DKGRAY
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        canvas.drawRect(startX, y, startX + 535f, y + 20f, paint)

        paint.color = Color.BLACK
        paint.style = Paint.Style.FILL
        paint.textSize = 8.5f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.LEFT

        var curX = startX
        for (i in headers.indices) {
            val alignCenter = i == 0 || i == 1 || i == 3 || i == 4 || i == 5
            if (alignCenter) {
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText(headers[i], curX + colWidths[i] / 2, y + 13f, paint)
            } else {
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(headers[i], curX + 4f, y + 13f, paint)
            }
            curX += colWidths[i]
        }
        y += 20f

        // Isi Tabel
        val absensiMap = daftarAbsensi.associateBy { it.siswaId }
        val rowHeight = 18f
        paint.isFakeBoldText = false

        var no = 1
        for (siswa in daftarSiswa) {
            if (y > 720f) break // Batasi halaman tunggal
            val abs = absensiMap[siswa.nis] ?: absensiMap[siswa.siswaId]
            val jamMasuk = abs?.jamMasuk ?: "-"
            val jamPulang = if (!abs?.jamPulang.isNullOrEmpty()) abs?.jamPulang ?: "-" else "-"

            // Pastikan jika jam masuk lewat dari 07:00, terdata sebagai Terlambat
            val jamMenit = if (jamMasuk.length >= 5 && jamMasuk != "-") jamMasuk.substring(0, 5) else ""
            val isLewatJamTujuh = jamMenit.isNotEmpty() && jamMenit > "07:00"
            val status = when {
                abs?.status == "Terlambat" || (isLewatJamTujuh && abs?.status != "Izin" && abs?.status != "Sakit") -> "Terlambat"
                abs != null -> abs.status
                else -> "Alpa"
            }
            val keterangan = when {
                status == "Terlambat" -> {
                    if (!abs?.keterangan.isNullOrEmpty()) abs?.keterangan ?: ""
                    else "Terlambat (>07:00)"
                }
                else -> abs?.keterangan ?: ""
            }

            // Garis pembatas baris
            paint.color = Color.LTGRAY
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.5f
            canvas.drawRect(startX, y, startX + 535f, y + rowHeight, paint)

            paint.color = Color.BLACK
            paint.style = Paint.Style.FILL
            paint.textSize = 8f

            var rX = startX
            // No
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("$no", rX + colWidths[0] / 2, y + 12f, paint)
            rX += colWidths[0]

            // NIS
            canvas.drawText(siswa.nis, rX + colWidths[1] / 2, y + 12f, paint)
            rX += colWidths[1]

            // Nama
            paint.textAlign = Paint.Align.LEFT
            val namaPendek = if (siswa.nama.length > 25) siswa.nama.take(24) + "…" else siswa.nama
            canvas.drawText(namaPendek, rX + 4f, y + 12f, paint)
            rX += colWidths[2]

            // Jam Masuk
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(jamMasuk, rX + colWidths[3] / 2, y + 12f, paint)
            rX += colWidths[3]

            // Jam Pulang
            canvas.drawText(jamPulang, rX + colWidths[4] / 2, y + 12f, paint)
            rX += colWidths[4]

            // Status
            paint.isFakeBoldText = true
            when (status) {
                "Hadir" -> paint.color = Color.rgb(5, 150, 105)
                "Terlambat" -> paint.color = Color.rgb(217, 119, 6)
                "Izin" -> paint.color = Color.rgb(37, 99, 235)
                "Sakit" -> paint.color = Color.rgb(124, 58, 237)
                else -> paint.color = Color.rgb(220, 38, 38)
            }
            canvas.drawText(status, rX + colWidths[5] / 2, y + 12f, paint)
            rX += colWidths[5]

            // Keterangan
            paint.isFakeBoldText = false
            paint.color = Color.DKGRAY
            paint.textAlign = Paint.Align.LEFT
            val ketPendek = if (keterangan.length > 18) keterangan.take(17) + "…" else keterangan
            canvas.drawText(ketPendek, rX + 4f, y + 12f, paint)

            y += rowHeight
            no++
        }

        // Tanda Tangan Kepala Sekolah
        y += 25f
        drawTandaTangan(canvas, paint, profilSekolah, y, 595f)

        doc.finishPage(page)
        val fileName = "Daftar_Hadir_${namaKelas}_${tanggal}.pdf"
        val uri = simpanPdfKeDownload(context, doc, fileName)
        doc.close()
        return uri
    }

    /**
     * Export Matriks Bulanan Siswa (A4 Landscape: 842 x 595 pt)
     */
    fun exportMatriksBulanan(
        context: Context,
        profilSekolah: ProfilSekolah,
        namaKelas: String,
        tahun: Int,
        bulan: Int,
        rekapList: List<RekapSiswaPeriode>
    ): Uri? {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        var y = 15f
        val kopBitmap = getKopSuratBitmap(context)
        if (kopBitmap != null) {
            val kopWidth = 780f
            val kopHeight = kopWidth * (kopBitmap.height.toFloat() / kopBitmap.width.toFloat())
            val dstRect = RectF(31f, y, 31f + kopWidth, y + kopHeight)
            canvas.drawBitmap(kopBitmap, null, dstRect, paint)
            y += kopHeight + 10f
        } else {
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 13f
            paint.isFakeBoldText = true
            canvas.drawText(profilSekolah.namaSekolah.uppercase(Locale.ROOT), 842f / 2, y + 15f, paint)
            y += 30f
        }

        // Judul
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 11f
        paint.isFakeBoldText = true
        paint.color = Color.BLACK
        canvas.drawText("REKAPITULASI PRESENSI BULANAN (MATRIKS)", 842f / 2, y, paint)
        y += 13f

        paint.textSize = 9f
        paint.isFakeBoldText = false
        val namaBulan = DateUtil.getNamaBulan(bulan)
        canvas.drawText("Kelas: $namaKelas   |   Periode: $namaBulan $tahun", 842f / 2, y, paint)
        y += 15f

        val jumlahHari = DateUtil.getJumlahHariDalamBulan(tahun, bulan)
        val startX = 25f
        val colNo = 20f
        val colNis = 45f
        val colNama = 110f
        val colHari = 14f // 31 * 14 = 434
        val colTotal = 18f // 5 total col = 90
        val colPersen = 32f

        // Header Background
        paint.color = Color.rgb(230, 240, 255)
        paint.style = Paint.Style.FILL
        canvas.drawRect(startX, y, startX + 792f, y + 20f, paint)

        paint.color = Color.DKGRAY
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        canvas.drawRect(startX, y, startX + 792f, y + 20f, paint)

        paint.color = Color.BLACK
        paint.style = Paint.Style.FILL
        paint.textSize = 7f
        paint.isFakeBoldText = true

        var cX = startX
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("No", cX + colNo / 2, y + 13f, paint)
        cX += colNo
        canvas.drawText("NIS", cX + colNis / 2, y + 13f, paint)
        cX += colNis
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Nama Siswa", cX + 4f, y + 13f, paint)
        cX += colNama

        paint.textAlign = Paint.Align.CENTER
        for (h in 1..jumlahHari) {
            canvas.drawText("$h", cX + colHari / 2, y + 13f, paint)
            cX += colHari
        }
        // Lewati sisa hari jika bulan < 31 hari
        val sisaHari = 31 - jumlahHari
        cX += (sisaHari * colHari)

        canvas.drawText("H", cX + colTotal / 2, y + 13f, paint)
        cX += colTotal
        canvas.drawText("T", cX + colTotal / 2, y + 13f, paint)
        cX += colTotal
        canvas.drawText("I", cX + colTotal / 2, y + 13f, paint)
        cX += colTotal
        canvas.drawText("S", cX + colTotal / 2, y + 13f, paint)
        cX += colTotal
        canvas.drawText("A", cX + colTotal / 2, y + 13f, paint)
        cX += colTotal
        canvas.drawText("%", cX + colPersen / 2, y + 13f, paint)

        y += 20f
        val rowH = 14f
        paint.isFakeBoldText = false

        var no = 1
        for (item in rekapList) {
            if (y > 510f) break
            paint.color = Color.LTGRAY
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.4f
            canvas.drawRect(startX, y, startX + 792f, y + rowH, paint)

            paint.color = Color.BLACK
            paint.style = Paint.Style.FILL
            paint.textSize = 6.5f

            var rX = startX
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("$no", rX + colNo / 2, y + 10f, paint)
            rX += colNo

            canvas.drawText(item.siswa.nis, rX + colNis / 2, y + 10f, paint)
            rX += colNis

            paint.textAlign = Paint.Align.LEFT
            val nNama = if (item.siswa.nama.length > 20) item.siswa.nama.take(19) + "…" else item.siswa.nama
            canvas.drawText(nNama, rX + 2f, y + 10f, paint)
            rX += colNama

            val absensiMap = item.absensiList.associateBy { it.tanggal }
            paint.textAlign = Paint.Align.CENTER
            for (h in 1..jumlahHari) {
                val tglStr = String.format("%04d-%02d-%02d", tahun, bulan, h)
                val status = absensiMap[tglStr]?.status
                val code = when (status) {
                    "Hadir" -> "H"
                    "Terlambat" -> "T"
                    "Izin" -> "I"
                    "Sakit" -> "S"
                    "Alpa" -> "A"
                    else -> "-"
                }
                when (code) {
                    "H" -> paint.color = Color.rgb(5, 150, 105)
                    "T" -> paint.color = Color.rgb(217, 119, 6)
                    "I" -> paint.color = Color.rgb(37, 99, 235)
                    "S" -> paint.color = Color.rgb(124, 58, 237)
                    "A" -> paint.color = Color.rgb(220, 38, 38)
                    else -> paint.color = Color.LTGRAY
                }
                canvas.drawText(code, rX + colHari / 2, y + 10f, paint)
                rX += colHari
            }
            rX += (sisaHari * colHari)

            paint.color = Color.BLACK
            canvas.drawText("${item.jumlahHadir}", rX + colTotal / 2, y + 10f, paint)
            rX += colTotal
            canvas.drawText("${item.jumlahTerlambat}", rX + colTotal / 2, y + 10f, paint)
            rX += colTotal
            canvas.drawText("${item.jumlahIzin}", rX + colTotal / 2, y + 10f, paint)
            rX += colTotal
            canvas.drawText("${item.jumlahSakit}", rX + colTotal / 2, y + 10f, paint)
            rX += colTotal
            canvas.drawText("${item.jumlahAlpa}", rX + colTotal / 2, y + 10f, paint)
            rX += colTotal
            canvas.drawText(String.format("%.0f%%", item.persentase), rX + colPersen / 2, y + 10f, paint)

            y += rowH
            no++
        }

        // TTD
        y += 15f
        drawTandaTangan(canvas, paint, profilSekolah, y, 842f)

        doc.finishPage(page)
        val fileName = "Matriks_Bulanan_${namaKelas}_${namaBulan}_${tahun}.pdf"
        val uri = simpanPdfKeDownload(context, doc, fileName)
        doc.close()
        return uri
    }

    /**
     * Export Rekap Mingguan / Tahunan Siswa (A4 Portrait)
     */
    fun exportRekapPeriode(
        context: Context,
        profilSekolah: ProfilSekolah,
        namaKelas: String,
        judulPeriode: String,
        rekapList: List<RekapSiswaPeriode>
    ): Uri? {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        var y = 20f
        val kopBitmap = getKopSuratBitmap(context)
        if (kopBitmap != null) {
            val kopWidth = 535f
            val kopHeight = kopWidth * (kopBitmap.height.toFloat() / kopBitmap.width.toFloat())
            val dstRect = RectF(30f, y, 30f + kopWidth, y + kopHeight)
            canvas.drawBitmap(kopBitmap, null, dstRect, paint)
            y += kopHeight + 15f
        } else {
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText(profilSekolah.namaSekolah.uppercase(Locale.ROOT), 595f / 2, y + 20f, paint)
            y += 40f
        }

        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 12f
        paint.isFakeBoldText = true
        paint.color = Color.BLACK
        canvas.drawText("REKAPITULASI PRESENSI SISWA", 595f / 2, y, paint)
        y += 15f

        paint.textSize = 10f
        paint.isFakeBoldText = false
        canvas.drawText("Kelas: $namaKelas   |   Periode: $judulPeriode", 595f / 2, y, paint)
        y += 20f

        val startX = 30f
        val colWidths = floatArrayOf(25f, 65f, 165f, 45f, 50f, 45f, 45f, 45f, 50f) // Total: 535
        val headers = arrayOf("No", "NIS", "Nama Siswa", "Hadir", "Terlambat", "Izin", "Sakit", "Alpa", "% Hadir")

        paint.color = Color.rgb(220, 230, 245)
        paint.style = Paint.Style.FILL
        canvas.drawRect(startX, y, startX + 535f, y + 20f, paint)

        paint.color = Color.DKGRAY
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        canvas.drawRect(startX, y, startX + 535f, y + 20f, paint)

        paint.color = Color.BLACK
        paint.style = Paint.Style.FILL
        paint.textSize = 8.5f
        paint.isFakeBoldText = true

        var curX = startX
        for (i in headers.indices) {
            val isLeft = i == 2
            if (isLeft) {
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(headers[i], curX + 4f, y + 13f, paint)
            } else {
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText(headers[i], curX + colWidths[i] / 2, y + 13f, paint)
            }
            curX += colWidths[i]
        }
        y += 20f

        val rowHeight = 18f
        paint.isFakeBoldText = false

        var no = 1
        for (item in rekapList) {
            if (y > 720f) break
            paint.color = Color.LTGRAY
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.5f
            canvas.drawRect(startX, y, startX + 535f, y + rowHeight, paint)

            paint.color = Color.BLACK
            paint.style = Paint.Style.FILL
            paint.textSize = 8f

            var rX = startX
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("$no", rX + colWidths[0] / 2, y + 12f, paint)
            rX += colWidths[0]

            canvas.drawText(item.siswa.nis, rX + colWidths[1] / 2, y + 12f, paint)
            rX += colWidths[1]

            paint.textAlign = Paint.Align.LEFT
            val nNama = if (item.siswa.nama.length > 26) item.siswa.nama.take(25) + "…" else item.siswa.nama
            canvas.drawText(nNama, rX + 4f, y + 12f, paint)
            rX += colWidths[2]

            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("${item.jumlahHadir}", rX + colWidths[3] / 2, y + 12f, paint)
            rX += colWidths[3]
            canvas.drawText("${item.jumlahTerlambat}", rX + colWidths[4] / 2, y + 12f, paint)
            rX += colWidths[4]
            canvas.drawText("${item.jumlahIzin}", rX + colWidths[5] / 2, y + 12f, paint)
            rX += colWidths[5]
            canvas.drawText("${item.jumlahSakit}", rX + colWidths[6] / 2, y + 12f, paint)
            rX += colWidths[6]
            canvas.drawText("${item.jumlahAlpa}", rX + colWidths[7] / 2, y + 12f, paint)
            rX += colWidths[7]
            paint.isFakeBoldText = true
            canvas.drawText(String.format("%.1f%%", item.persentase), rX + colWidths[8] / 2, y + 12f, paint)
            paint.isFakeBoldText = false

            y += rowHeight
            no++
        }

        y += 25f
        drawTandaTangan(canvas, paint, profilSekolah, y, 595f)

        doc.finishPage(page)
        val cleanJudul = judulPeriode.replace("[^a-zA-Z0-9]".toRegex(), "_")
        val fileName = "Rekap_${namaKelas}_${cleanJudul}.pdf"
        val uri = simpanPdfKeDownload(context, doc, fileName)
        doc.close()
        return uri
    }

    /**
     * Export Rekap Pribadi Siswa (A4 Portrait)
     */
    fun exportRekapPribadi(
        context: Context,
        profilSekolah: ProfilSekolah,
        siswa: Siswa,
        periode: String,
        absensiList: List<Absensi>
    ): Uri? {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        var y = 20f
        val kopBitmap = getKopSuratBitmap(context)
        if (kopBitmap != null) {
            val kopWidth = 535f
            val kopHeight = kopWidth * (kopBitmap.height.toFloat() / kopBitmap.width.toFloat())
            val dstRect = RectF(30f, y, 30f + kopWidth, y + kopHeight)
            canvas.drawBitmap(kopBitmap, null, dstRect, paint)
            y += kopHeight + 15f
        } else {
            y += 30f
        }

        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 12f
        paint.isFakeBoldText = true
        paint.color = Color.BLACK
        canvas.drawText("SURAT KETERANGAN REKAP PRESENSI SISWA", 595f / 2, y, paint)
        y += 15f

        paint.textSize = 10f
        paint.isFakeBoldText = false
        canvas.drawText("Periode: $periode", 595f / 2, y, paint)
        y += 20f

        // Data Siswa
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 9.5f
        canvas.drawText("NIS / ID      : ${siswa.nis}", 35f, y, paint)
        y += 15f
        canvas.drawText("Nama Siswa    : ${siswa.nama}", 35f, y, paint)
        y += 15f
        canvas.drawText("Kelas         : ${siswa.namaKelas}", 35f, y, paint)
        y += 20f

        val startX = 30f
        val colWidths = floatArrayOf(25f, 100f, 95f, 95f, 95f, 125f) // Total: 535
        val headers = arrayOf("No", "Tanggal", "Jam Masuk", "Jam Pulang", "Status", "Keterangan")

        paint.color = Color.rgb(220, 230, 245)
        paint.style = Paint.Style.FILL
        canvas.drawRect(startX, y, startX + 535f, y + 20f, paint)

        paint.color = Color.DKGRAY
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        canvas.drawRect(startX, y, startX + 535f, y + 20f, paint)

        paint.color = Color.BLACK
        paint.style = Paint.Style.FILL
        paint.textSize = 8.5f
        paint.isFakeBoldText = true

        var curX = startX
        for (i in headers.indices) {
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(headers[i], curX + colWidths[i] / 2, y + 13f, paint)
            curX += colWidths[i]
        }
        y += 20f

        val rowHeight = 18f
        paint.isFakeBoldText = false

        var no = 1
        for (abs in absensiList) {
            if (y > 720f) break
            paint.color = Color.LTGRAY
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.5f
            canvas.drawRect(startX, y, startX + 535f, y + rowHeight, paint)

            paint.color = Color.BLACK
            paint.style = Paint.Style.FILL
            paint.textSize = 8f

            var rX = startX
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("$no", rX + colWidths[0] / 2, y + 12f, paint)
            rX += colWidths[0]

            canvas.drawText(DateUtil.formatTanggalPendek(abs.tanggal), rX + colWidths[1] / 2, y + 12f, paint)
            rX += colWidths[1]

            canvas.drawText(if (abs.jamMasuk.isNotEmpty()) abs.jamMasuk else "-", rX + colWidths[2] / 2, y + 12f, paint)
            rX += colWidths[2]

            canvas.drawText(if (abs.jamPulang.isNotEmpty()) abs.jamPulang else "-", rX + colWidths[3] / 2, y + 12f, paint)
            rX += colWidths[3]

            paint.isFakeBoldText = true
            when (abs.status) {
                "Hadir" -> paint.color = Color.rgb(5, 150, 105)
                "Terlambat" -> paint.color = Color.rgb(217, 119, 6)
                "Izin" -> paint.color = Color.rgb(37, 99, 235)
                "Sakit" -> paint.color = Color.rgb(124, 58, 237)
                else -> paint.color = Color.rgb(220, 38, 38)
            }
            canvas.drawText(abs.status, rX + colWidths[4] / 2, y + 12f, paint)
            rX += colWidths[4]

            paint.isFakeBoldText = false
            paint.color = Color.DKGRAY
            val ket = if (abs.keterangan.length > 20) abs.keterangan.take(19) + "…" else abs.keterangan
            canvas.drawText(ket, rX + colWidths[5] / 2, y + 12f, paint)

            y += rowHeight
            no++
        }

        y += 25f
        drawTandaTangan(canvas, paint, profilSekolah, y, 595f)

        doc.finishPage(page)
        val fileName = "Rekap_Pribadi_${siswa.nis}_${periode}.pdf"
        val uri = simpanPdfKeDownload(context, doc, fileName)
        doc.close()
        return uri
    }

    private fun drawTandaTangan(canvas: Canvas, paint: Paint, profil: ProfilSekolah, startY: Float, pageWidth: Float) {
        val ttdX = pageWidth - 200f
        paint.color = Color.BLACK
        paint.textSize = 9.5f
        paint.textAlign = Paint.Align.LEFT
        paint.isFakeBoldText = false

        val tanggalCetak = SimpleDateFormat("d MMMM yyyy", Locale("id", "ID")).format(Date())
        canvas.drawText("Wanadadi, $tanggalCetak", ttdX, startY, paint)
        canvas.drawText("Mengetahui,", ttdX, startY + 14f, paint)
        canvas.drawText("Kepala SMP Negeri 2 Wanadadi", ttdX, startY + 28f, paint)

        paint.isFakeBoldText = true
        paint.isUnderlineText = true
        canvas.drawText(profil.kepalaSekolah, ttdX, startY + 80f, paint)

        paint.isUnderlineText = false
        paint.isFakeBoldText = false
        canvas.drawText("NIP. ${profil.nipKepalaSekolah}", ttdX, startY + 93f, paint)
    }

    private fun simpanPdfKeDownload(context: Context, doc: PdfDocument, namaFile: String): Uri? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, namaFile)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        doc.writeTo(out)
                    }
                }
                uri
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, namaFile)
                FileOutputStream(file).use { out ->
                    doc.writeTo(out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        } catch (_: Exception) {
            // Fallback simpan ke folder cache app
            try {
                val cacheFile = File(context.cacheDir, namaFile)
                FileOutputStream(cacheFile).use { out ->
                    doc.writeTo(out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun bukaPdf(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // Jika tidak ada PDF viewer bawaan, panggil bagikan
            bagikanPdf(context, uri)
        }
    }

    fun bagikanPdf(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Bagikan Laporan PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
