package com.smpn2wanadadi.sihadir.ui.laporan

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.smpn2wanadadi.sihadir.R
import com.smpn2wanadadi.sihadir.data.FirebaseRepository
import com.smpn2wanadadi.sihadir.databinding.FragmentLaporanBinding
import com.smpn2wanadadi.sihadir.databinding.ItemKartuKelasLaporanBinding
import com.smpn2wanadadi.sihadir.model.*
import com.smpn2wanadadi.sihadir.ui.adapter.LaporanDetailAdapter
import com.smpn2wanadadi.sihadir.ui.adapter.LaporanItem
import com.smpn2wanadadi.sihadir.util.DateUtil
import com.smpn2wanadadi.sihadir.util.ExcelExporter
import com.smpn2wanadadi.sihadir.util.PdfExporter
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.*

class LaporanFragment : Fragment() {

    private var _binding: FragmentLaporanBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private val repository = FirebaseRepository()

    private lateinit var detailAdapter: LaporanDetailAdapter
    private var terpilihKelasId: String? = null
    private var terpilihNamaKelas: String = "Kelas 9A"
    private var tabPeriodeIndex: Int = 0 // 0: Harian, 1: Mingguan, 2: Bulanan, 3: Tahunan, 4: Rentang Tanggal

    // Periode Filter Values
    private var tanggalHarian: String = DateUtil.getTanggalHariIni()
    private var tahunTerpilih: Int = Calendar.getInstance().get(Calendar.YEAR)
    private var bulanTerpilih: Int = Calendar.getInstance().get(Calendar.MONTH) + 1
    private var tanggalRentangMulai: String = DateUtil.getTanggalHariIni()
    private var tanggalRentangSelesai: String = DateUtil.getTanggalHariIni()

    private var listSiswaKelas: List<Siswa> = emptyList()
    private var listAbsensiPeriode: List<Absensi> = emptyList()
    private var listRekapSiswa: List<RekapSiswaPeriode> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLaporanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBar)

        binding.toolbar.setNavigationOnClickListener {
            if (viewModel.currentUser.value?.role == "admin" && terpilihKelasId != null) {
                // Kembali ke pilihan kartu kelas
                terpilihKelasId = null
                renderTampilanAdmin()
            } else {
                parentFragmentManager.popBackStack()
            }
        }

        setupRecyclerViewDetail()
        setupListeners()

        val role = viewModel.currentUser.value?.role ?: "admin"
        if (role == "admin") {
            renderTampilanAdmin()
        } else {
            // Guru Piket atau default: langsung buka kelas 9A
            terpilihKelasId = "9A"
            terpilihNamaKelas = "Kelas 9A"
            binding.layoutPilihKelasAdmin.visibility = View.GONE
            binding.layoutKontenLaporan.visibility = View.VISIBLE
            updateLabelPeriode()
            muatDataLaporan()
        }
    }

    private fun setupRecyclerViewDetail() {
        detailAdapter = LaporanDetailAdapter(items = emptyList())
        binding.rvDetailLaporan.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDetailLaporan.adapter = detailAdapter
    }

    private fun setupListeners() {
        binding.tabLayoutPeriode.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                tabPeriodeIndex = tab?.position ?: 0
                updateLabelPeriode()
                muatDataLaporan()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        binding.btnPilihPeriode.setOnClickListener {
            tampilkanPemilihPeriode()
        }

        binding.btnExportPdf.setOnClickListener {
            eksporKePdf()
        }

        binding.btnExportExcel.setOnClickListener {
            eksporKeExcel()
        }
    }

    private fun renderTampilanAdmin() {
        if (terpilihKelasId == null) {
            binding.layoutPilihKelasAdmin.visibility = View.VISIBLE
            binding.layoutKontenLaporan.visibility = View.GONE
            binding.toolbar.title = "Pilih Kelas untuk Laporan"

            // Setup kartu kelas 9A-9G
            val daftarKelas = viewModel.daftarKelas.value ?: listOf(
                Kelas("9A", "Kelas 9A", "Budi Santoso, S.Pd.", "2026/2027", 32),
                Kelas("9B", "Kelas 9B", "Siti Aminah, S.Pd.", "2026/2027", 32),
                Kelas("9C", "Kelas 9C", "Ahmad Fauzi, M.Pd.", "2026/2027", 30),
                Kelas("9D", "Kelas 9D", "Sri Wahyuni, S.Pd.", "2026/2027", 32),
                Kelas("9E", "Kelas 9E", "Tri Wibowo, S.Pd.", "2026/2027", 31),
                Kelas("9F", "Kelas 9F", "Dewi Lestari, S.Pd.", "2026/2027", 30),
                Kelas("9G", "Kelas 9G", "Heri Setiawan, S.Pd.", "2026/2027", 32)
            )

            binding.rvKartuKelas.layoutManager = LinearLayoutManager(requireContext())
            binding.rvKartuKelas.adapter = KartuKelasLaporanAdapter(daftarKelas) { kelas ->
                terpilihKelasId = kelas.kelasId
                terpilihNamaKelas = kelas.namaKelas
                renderTampilanAdmin()
            }
        } else {
            binding.layoutPilihKelasAdmin.visibility = View.GONE
            binding.layoutKontenLaporan.visibility = View.VISIBLE
            binding.toolbar.title = "Laporan $terpilihNamaKelas"
            binding.tvLaporanSubjudul.text = "$terpilihNamaKelas (SMP Negeri 2 Wanadadi)"
            updateLabelPeriode()
            muatDataLaporan()
        }
    }

    private fun updateLabelPeriode() {
        val label = when (tabPeriodeIndex) {
            0 -> DateUtil.formatTanggalIndonesia(tanggalHarian)
            1 -> {
                val minggu = DateUtil.getTanggalMingguIni(tanggalHarian)
                val m = minggu.firstOrNull() ?: tanggalHarian
                val s = minggu.lastOrNull() ?: tanggalHarian
                "Minggu Ini (${DateUtil.formatTanggalPendek(m)} - ${DateUtil.formatTanggalPendek(s)})"
            }
            2 -> "Bulan ${DateUtil.getNamaBulan(bulanTerpilih)} $tahunTerpilih"
            3 -> "Tahun Ajaran / Tahun $tahunTerpilih"
            else -> "Rentang: ${DateUtil.formatTanggalPendek(tanggalRentangMulai)} s/d ${DateUtil.formatTanggalPendek(tanggalRentangSelesai)}"
        }
        binding.tvLabelPeriodeTerpilih.text = label
    }

    private fun tampilkanPemilihPeriode() {
        when (tabPeriodeIndex) {
            0, 1 -> {
                // Pilih Tanggal
                val cal = Calendar.getInstance()
                val dpd = DatePickerDialog(
                    requireContext(),
                    { _, y, m, d ->
                        tanggalHarian = String.format("%04d-%02d-%02d", y, m + 1, d)
                        updateLabelPeriode()
                        muatDataLaporan()
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                dpd.show()
            }
            2 -> {
                // Pilih Bulan
                val daftarBulan = arrayOf(
                    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
                    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
                )
                AlertDialog.Builder(requireContext())
                    .setTitle("Pilih Bulan")
                    .setSingleChoiceItems(daftarBulan, bulanTerpilih - 1) { dialog, which ->
                        bulanTerpilih = which + 1
                        updateLabelPeriode()
                        muatDataLaporan()
                        dialog.dismiss()
                    }
                    .setNegativeButton(R.string.batal, null)
                    .show()
            }
            3 -> {
                // Pilih Tahun
                val tahunArr = arrayOf("2024", "2025", "2026", "2027")
                val curIdx = tahunArr.indexOf(tahunTerpilih.toString()).coerceAtLeast(0)
                AlertDialog.Builder(requireContext())
                    .setTitle("Pilih Tahun")
                    .setSingleChoiceItems(tahunArr, curIdx) { dialog, which ->
                        tahunTerpilih = tahunArr[which].toInt()
                        updateLabelPeriode()
                        muatDataLaporan()
                        dialog.dismiss()
                    }
                    .setNegativeButton(R.string.batal, null)
                    .show()
            }
            else -> {
                // Pilih Rentang Tanggal (Mulai dan Selesai)
                val cal = Calendar.getInstance()
                val dpdMulai = DatePickerDialog(
                    requireContext(),
                    { _, y, m, d ->
                        val mulai = String.format("%04d-%02d-%02d", y, m + 1, d)
                        val dpdSelesai = DatePickerDialog(
                            requireContext(),
                            { _, y2, m2, d2 ->
                                val selesai = String.format("%04d-%02d-%02d", y2, m2 + 1, d2)
                                if (selesai < mulai) {
                                    tanggalRentangMulai = selesai
                                    tanggalRentangSelesai = mulai
                                } else {
                                    tanggalRentangMulai = mulai
                                    tanggalRentangSelesai = selesai
                                }
                                updateLabelPeriode()
                                muatDataLaporan()
                            },
                            y, m, d
                        )
                        dpdSelesai.setTitle("Pilih Tanggal Selesai")
                        dpdSelesai.show()
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                dpdMulai.setTitle("Pilih Tanggal Mulai")
                dpdMulai.show()
            }
        }
    }

    private fun muatDataLaporan() {
        val kelasId = terpilihKelasId ?: return

        lifecycleScope.launch {
            try {
                listSiswaKelas = repository.getDaftarSiswa(kelasId)

                when (tabPeriodeIndex) {
                    0 -> muatLaporanHarian(kelasId)
                    1 -> muatLaporanMingguan(kelasId)
                    2 -> muatLaporanBulanan(kelasId)
                    3 -> muatLaporanTahunan(kelasId)
                    else -> muatLaporanRentang(kelasId)
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal memuat laporan: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun muatLaporanHarian(kelasId: String) {
        val absensi = repository.getAbsensiHariIni(tanggalHarian, kelasId)
        val jam = viewModel.jamAbsen.value ?: JamAbsen()
        val isLiburHariIni = jam.isLiburSekolah && (tanggalHarian == DateUtil.getTanggalHariIni())
        val batasTepatWaktu = jam.jamBatasTepatWaktu.ifEmpty { "07:00" }

        // Standardisasi status jika jam masuk lewat batas 07:00 menjadi Terlambat
        val normalizedAbsensi = absensi.map { a ->
            if (a.jamMasuk.isNotEmpty() && a.jamMasuk != "-" && a.status != "Izin" && a.status != "Sakit") {
                val jamMenit = if (a.jamMasuk.length >= 5) a.jamMasuk.substring(0, 5) else a.jamMasuk
                if (DateUtil.waktuSesudah(jamMenit, batasTepatWaktu)) {
                    val ket = if (a.keterangan.isNotEmpty()) a.keterangan else "Terlambat (Masuk setelah pukul $batasTepatWaktu)"
                    a.copy(status = "Terlambat", keterangan = ket)
                } else a
            } else a
        }

        listAbsensiPeriode = normalizedAbsensi
        val map = normalizedAbsensi.associateBy { it.siswaId }

        var hadir = 0
        var terlambat = 0
        var izin = 0
        var sakit = 0
        var alpa = 0

        val items = listSiswaKelas.mapIndexed { index, siswa ->
            val a = map[siswa.nis] ?: map[siswa.siswaId]
            if (a != null) {
                when (a.status) {
                    "Hadir" -> hadir++
                    "Terlambat" -> terlambat++
                    "Izin" -> izin++
                    "Sakit" -> sakit++
                    else -> alpa++
                }
            } else {
                if (!isLiburHariIni) {
                    alpa++
                }
            }
            LaporanItem.Harian(
                siswa = siswa,
                absensi = a,
                no = index + 1,
                isLibur = isLiburHariIni && a == null,
                keteranganLibur = jam.keteranganLibur.ifEmpty { "Libur Sekolah / Tanggal Merah (Presensi OFF)" }
            )
        }

        updateStatistikRingkasan(hadir, terlambat, izin, sakit, alpa, listSiswaKelas.size)
        detailAdapter.updateData(items)
        binding.tvEmptyLaporan.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    private suspend fun muatLaporanMingguan(kelasId: String) {
        val minggu = DateUtil.getTanggalMingguIni(tanggalHarian)
        val tglMulai = minggu.firstOrNull() ?: tanggalHarian
        val tglSelesai = minggu.lastOrNull() ?: tanggalHarian
        val totalHari = minggu.size

        val absensiList = repository.getAbsensiKelasRange(kelasId, tglMulai, tglSelesai)
        listAbsensiPeriode = absensiList
        val mapPerSiswa = absensiList.groupBy { it.siswaId }

        var totH = 0
        var totT = 0
        var totI = 0
        var totS = 0
        var totA = 0

        val rekapItems = listSiswaKelas.mapIndexed { index, siswa ->
            val list = mapPerSiswa[siswa.nis] ?: mapPerSiswa[siswa.siswaId] ?: emptyList()
            var h = 0
            var t = 0
            var i = 0
            var s = 0

            for (a in list) {
                when (a.status) {
                    "Hadir" -> h++
                    "Terlambat" -> t++
                    "Izin" -> i++
                    "Sakit" -> s++
                }
            }
            val aCount = (totalHari - (h + t + i + s)).coerceAtLeast(0)

            totH += h
            totT += t
            totI += i
            totS += s
            totA += aCount

            val r = RekapSiswaPeriode(
                siswa = siswa,
                jumlahHadir = h,
                jumlahTerlambat = t,
                jumlahIzin = i,
                jumlahSakit = s,
                jumlahAlpa = aCount,
                totalHari = totalHari,
                absensiList = list
            )
            LaporanItem.Periode(r, index + 1)
        }

        listRekapSiswa = rekapItems.map { (it as LaporanItem.Periode).rekap }
        val grandTotal = listSiswaKelas.size * totalHari
        updateStatistikRingkasan(totH, totT, totI, totS, totA, grandTotal)
        detailAdapter.updateData(rekapItems)
        binding.tvEmptyLaporan.visibility = if (rekapItems.isEmpty()) View.VISIBLE else View.GONE
    }

    private suspend fun muatLaporanBulanan(kelasId: String) {
        val totalHari = DateUtil.getJumlahHariDalamBulan(tahunTerpilih, bulanTerpilih)
        val tglMulai = String.format("%04d-%02d-01", tahunTerpilih, bulanTerpilih)
        val tglSelesai = String.format("%04d-%02d-%02d", tahunTerpilih, bulanTerpilih, totalHari)

        val absensiList = repository.getAbsensiKelasRange(kelasId, tglMulai, tglSelesai)
        listAbsensiPeriode = absensiList
        val mapPerSiswa = absensiList.groupBy { it.siswaId }

        var totH = 0
        var totT = 0
        var totI = 0
        var totS = 0
        var totA = 0

        val rekapItems = listSiswaKelas.mapIndexed { index, siswa ->
            val list = mapPerSiswa[siswa.nis] ?: mapPerSiswa[siswa.siswaId] ?: emptyList()
            var h = 0
            var t = 0
            var i = 0
            var s = 0

            for (a in list) {
                when (a.status) {
                    "Hadir" -> h++
                    "Terlambat" -> t++
                    "Izin" -> i++
                    "Sakit" -> s++
                }
            }
            val aCount = (totalHari - (h + t + i + s)).coerceAtLeast(0)

            totH += h
            totT += t
            totI += i
            totS += s
            totA += aCount

            val r = RekapSiswaPeriode(
                siswa = siswa,
                jumlahHadir = h,
                jumlahTerlambat = t,
                jumlahIzin = i,
                jumlahSakit = s,
                jumlahAlpa = aCount,
                totalHari = totalHari,
                absensiList = list
            )
            LaporanItem.Periode(r, index + 1)
        }

        listRekapSiswa = rekapItems.map { (it as LaporanItem.Periode).rekap }
        val grandTotal = listSiswaKelas.size * totalHari
        updateStatistikRingkasan(totH, totT, totI, totS, totA, grandTotal)
        detailAdapter.updateData(rekapItems)
        binding.tvEmptyLaporan.visibility = if (rekapItems.isEmpty()) View.VISIBLE else View.GONE
    }

    private suspend fun muatLaporanTahunan(kelasId: String) {
        val totalHari = 240 // Rata-rata hari efektif per tahun
        val tglMulai = "$tahunTerpilih-01-01"
        val tglSelesai = "$tahunTerpilih-12-31"

        val absensiList = repository.getAbsensiKelasRange(kelasId, tglMulai, tglSelesai)
        listAbsensiPeriode = absensiList
        val mapPerSiswa = absensiList.groupBy { it.siswaId }

        var totH = 0
        var totT = 0
        var totI = 0
        var totS = 0
        var totA = 0

        val rekapItems = listSiswaKelas.mapIndexed { index, siswa ->
            val list = mapPerSiswa[siswa.nis] ?: mapPerSiswa[siswa.siswaId] ?: emptyList()
            var h = 0
            var t = 0
            var i = 0
            var s = 0

            for (a in list) {
                when (a.status) {
                    "Hadir" -> h++
                    "Terlambat" -> t++
                    "Izin" -> i++
                    "Sakit" -> s++
                }
            }
            val aCount = (list.size - (h + t + i + s)).coerceAtLeast(0)

            totH += h
            totT += t
            totI += i
            totS += s
            totA += aCount

            val r = RekapSiswaPeriode(
                siswa = siswa,
                jumlahHadir = h,
                jumlahTerlambat = t,
                jumlahIzin = i,
                jumlahSakit = s,
                jumlahAlpa = aCount,
                totalHari = if (list.isNotEmpty()) list.size else 1,
                absensiList = list
            )
            LaporanItem.Periode(r, index + 1)
        }

        listRekapSiswa = rekapItems.map { (it as LaporanItem.Periode).rekap }
        val grandTotal = (totH + totT + totI + totS + totA).coerceAtLeast(1)
        updateStatistikRingkasan(totH, totT, totI, totS, totA, grandTotal)
        detailAdapter.updateData(rekapItems)
        binding.tvEmptyLaporan.visibility = if (rekapItems.isEmpty()) View.VISIBLE else View.GONE
    }

    private suspend fun muatLaporanRentang(kelasId: String) {
        val daftarTgl = DateUtil.getDaftarTanggalRentang(tanggalRentangMulai, tanggalRentangSelesai)
        val totalHari = daftarTgl.size.coerceAtLeast(1)

        val absensiList = repository.getAbsensiKelasRange(kelasId, tanggalRentangMulai, tanggalRentangSelesai)
        listAbsensiPeriode = absensiList
        val mapPerSiswa = absensiList.groupBy { it.siswaId }

        var totH = 0
        var totT = 0
        var totI = 0
        var totS = 0
        var totA = 0

        val rekapItems = listSiswaKelas.mapIndexed { index, siswa ->
            val list = mapPerSiswa[siswa.nis] ?: mapPerSiswa[siswa.siswaId] ?: emptyList()
            var h = 0
            var t = 0
            var i = 0
            var s = 0

            for (a in list) {
                when (a.status) {
                    "Hadir" -> h++
                    "Terlambat" -> t++
                    "Izin" -> i++
                    "Sakit" -> s++
                }
            }
            val aCount = (totalHari - (h + t + i + s)).coerceAtLeast(0)

            totH += h
            totT += t
            totI += i
            totS += s
            totA += aCount

            val r = RekapSiswaPeriode(
                siswa = siswa,
                jumlahHadir = h,
                jumlahTerlambat = t,
                jumlahIzin = i,
                jumlahSakit = s,
                jumlahAlpa = aCount,
                totalHari = totalHari,
                absensiList = list
            )
            LaporanItem.Periode(r, index + 1)
        }

        listRekapSiswa = rekapItems.map { (it as LaporanItem.Periode).rekap }
        val grandTotal = listSiswaKelas.size * totalHari
        updateStatistikRingkasan(totH, totT, totI, totS, totA, grandTotal)
        detailAdapter.updateData(rekapItems)
        binding.tvEmptyLaporan.visibility = if (rekapItems.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun updateStatistikRingkasan(hadir: Int, terlambat: Int, izin: Int, sakit: Int, alpa: Int, total: Int) {
        binding.tvLapHadir.text = hadir.toString()
        binding.tvLapTerlambat.text = terlambat.toString()
        binding.tvLapIzin.text = izin.toString()
        binding.tvLapSakit.text = sakit.toString()
        binding.tvLapAlpa.text = alpa.toString()

        val persen = if (total > 0) {
            ((hadir + terlambat).toDouble() / total.toDouble()) * 100.0
        } else 0.0
        binding.tvPersenKehadiran.text = String.format("%.1f%%", persen)
    }

    private fun eksporKePdf() {
        val profilSekolah = viewModel.profilSekolah.value ?: ProfilSekolah()
        val namaKelas = terpilihNamaKelas

        val uri = when (tabPeriodeIndex) {
            0 -> {
                // Harian: Daftar Hadir Harian
                PdfExporter.exportDaftarHadirHarian(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    tanggalHarian,
                    listSiswaKelas,
                    listAbsensiPeriode
                )
            }
            1 -> {
                // Mingguan
                PdfExporter.exportRekapPeriode(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    "Mingguan (${binding.tvLabelPeriodeTerpilih.text})",
                    listRekapSiswa
                )
            }
            2 -> {
                // Bulanan: Matriks Bulanan Landscape A4
                PdfExporter.exportMatriksBulanan(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    tahunTerpilih,
                    bulanTerpilih,
                    listRekapSiswa
                )
            }
            3 -> {
                // Tahunan
                PdfExporter.exportRekapPeriode(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    "Tahunan $tahunTerpilih",
                    listRekapSiswa
                )
            }
            else -> {
                // Rentang Tanggal
                PdfExporter.exportRekapPeriode(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    "Rentang (${DateUtil.formatTanggalPendek(tanggalRentangMulai)} - ${DateUtil.formatTanggalPendek(tanggalRentangSelesai)})",
                    listRekapSiswa
                )
            }
        }

        if (uri != null) {
            AlertDialog.Builder(requireContext())
                .setTitle("Laporan PDF Berhasil Dibuat")
                .setMessage("Dokumen PDF resmi dengan kop surat dan tanda tangan telah disimpan ke folder Download.")
                .setPositiveButton("Buka PDF") { _, _ ->
                    PdfExporter.bukaPdf(requireContext(), uri)
                }
                .setNegativeButton("Bagikan") { _, _ ->
                    PdfExporter.bagikanPdf(requireContext(), uri)
                }
                .setNeutralButton("Tutup", null)
                .show()
        } else {
            Toast.makeText(requireContext(), "Gagal membuat dokumen PDF", Toast.LENGTH_SHORT).show()
        }
    }

    private fun eksporKeExcel() {
        val profilSekolah = viewModel.profilSekolah.value ?: ProfilSekolah()
        val namaKelas = terpilihNamaKelas

        val uri = when (tabPeriodeIndex) {
            0 -> {
                ExcelExporter.exportHarianExcel(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    tanggalHarian,
                    listSiswaKelas,
                    listAbsensiPeriode
                )
            }
            1 -> {
                ExcelExporter.exportRekapPeriodeExcel(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    "Mingguan (${binding.tvLabelPeriodeTerpilih.text})",
                    listRekapSiswa
                )
            }
            2 -> {
                ExcelExporter.exportRekapPeriodeExcel(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    "Bulan ${DateUtil.getNamaBulan(bulanTerpilih)} $tahunTerpilih",
                    listRekapSiswa
                )
            }
            3 -> {
                ExcelExporter.exportRekapPeriodeExcel(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    "Tahunan $tahunTerpilih",
                    listRekapSiswa
                )
            }
            else -> {
                ExcelExporter.exportRekapPeriodeExcel(
                    requireContext(),
                    profilSekolah,
                    namaKelas,
                    "Rentang (${DateUtil.formatTanggalPendek(tanggalRentangMulai)} - ${DateUtil.formatTanggalPendek(tanggalRentangSelesai)})",
                    listRekapSiswa
                )
            }
        }

        if (uri != null) {
            AlertDialog.Builder(requireContext())
                .setTitle("Laporan Excel / CSV Berhasil Dibuat")
                .setMessage("Dokumen spreadsheet (Excel / CSV) telah disimpan ke folder Download perangkat Anda.")
                .setPositiveButton("Buka File") { _, _ ->
                    ExcelExporter.bukaExcel(requireContext(), uri)
                }
                .setNegativeButton("Bagikan") { _, _ ->
                    ExcelExporter.bagikanExcel(requireContext(), uri)
                }
                .setNeutralButton("Tutup", null)
                .show()
        } else {
            Toast.makeText(requireContext(), "Gagal membuat dokumen Excel", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // Inner Adapter untuk kartu kelas di tampilan Admin
    private class KartuKelasLaporanAdapter(
        private val listKelas: List<Kelas>,
        private val onClick: (Kelas) -> Unit
    ) : RecyclerView.Adapter<KartuKelasLaporanAdapter.ViewHolder>() {

        class ViewHolder(val binding: ItemKartuKelasLaporanBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemKartuKelasLaporanBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val k = listKelas[position]
            with(holder.binding) {
                tvKartuNamaKelas.text = k.namaKelas
                tvKartuWaliKelas.text = if (k.waliKelas.isNotEmpty()) "Wali Kelas: ${k.waliKelas}" else "Wali Kelas: -"
                tvKartuInfoSiswa.text = "${k.jumlahSiswa} Siswa Terdaftar  |  ${k.tahunAjaran}"
                root.setOnClickListener { onClick(k) }
            }
        }

        override fun getItemCount(): Int = listKelas.size
    }
}
