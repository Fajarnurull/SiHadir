package com.smpn2wanadadi.sihadir.ui.siswa

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayout
import com.smpn2wanadadi.sihadir.data.FirebaseRepository
import com.smpn2wanadadi.sihadir.databinding.FragmentSiswaRiwayatBinding
import com.smpn2wanadadi.sihadir.model.Absensi
import com.smpn2wanadadi.sihadir.model.Siswa
import com.smpn2wanadadi.sihadir.ui.adapter.LaporanDetailAdapter
import com.smpn2wanadadi.sihadir.ui.adapter.LaporanItem
import com.smpn2wanadadi.sihadir.util.DateUtil
import com.smpn2wanadadi.sihadir.util.PdfExporter
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.*

class SiswaRiwayatFragment : Fragment() {

    private var _binding: FragmentSiswaRiwayatBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private val repository = FirebaseRepository()

    private lateinit var adapter: LaporanDetailAdapter
    private var tabIndex = 0 // 0: Mingguan, 1: Bulanan, 2: Tahunan
    private var absensiList: List<Absensi> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSiswaRiwayatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupRecyclerView()
        setupListeners()
        muatDataRiwayat()
    }

    private fun setupRecyclerView() {
        adapter = LaporanDetailAdapter(items = emptyList())
        binding.rvRiwayatSiswa.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRiwayatSiswa.adapter = adapter
    }

    private fun setupListeners() {
        binding.tabLayoutSiswaPeriode.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                tabIndex = tab?.position ?: 0
                muatDataRiwayat()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        binding.btnExportPdfSiswa.setOnClickListener {
            exportPdfPribadi()
        }
    }

    private fun muatDataRiwayat() {
        val user = viewModel.currentUser.value ?: return
        val siswaId = user.nis.ifEmpty { user.uid }
        val cal = Calendar.getInstance()
        val tahun = cal.get(Calendar.YEAR)
        val bulan = cal.get(Calendar.MONTH) + 1

        val (mulai, selesai, label) = when (tabIndex) {
            0 -> {
                // Mingguan
                val minggu = DateUtil.getTanggalMingguIni()
                val m = minggu.firstOrNull() ?: DateUtil.getTanggalHariIni()
                val s = minggu.lastOrNull() ?: DateUtil.getTanggalHariIni()
                Triple(m, s, "Minggu Ini (${DateUtil.formatTanggalPendek(m)} - ${DateUtil.formatTanggalPendek(s)})")
            }
            1 -> {
                // Bulanan
                val maxHari = DateUtil.getJumlahHariDalamBulan(tahun, bulan)
                val m = String.format("%04d-%02d-01", tahun, bulan)
                val s = String.format("%04d-%02d-%02d", tahun, bulan, maxHari)
                Triple(m, s, "Bulan ${DateUtil.getNamaBulan(bulan)} $tahun")
            }
            else -> {
                // Tahunan
                val m = "$tahun-01-01"
                val s = "$tahun-12-31"
                Triple(m, s, "Tahun $tahun")
            }
        }

        binding.tvSiswaLabelRekap.text = "Rekap Kehadiran: $label"

        lifecycleScope.launch {
            try {
                val list = repository.getAbsensiSiswaRange(siswaId, mulai, selesai)
                absensiList = list

                var hadir = 0
                var terlambat = 0
                var izin = 0
                var sakit = 0
                var alpa = 0

                for (a in list) {
                    when (a.status) {
                        "Hadir" -> hadir++
                        "Terlambat" -> terlambat++
                        "Izin" -> izin++
                        "Sakit" -> sakit++
                        else -> alpa++
                    }
                }

                binding.tvSiswaStatHadir.text = hadir.toString()
                binding.tvSiswaStatTerlambat.text = terlambat.toString()
                binding.tvSiswaStatIzin.text = izin.toString()
                binding.tvSiswaStatSakit.text = sakit.toString()
                binding.tvSiswaStatAlpa.text = alpa.toString()

                val items = list.mapIndexed { index, abs ->
                    val sModel = Siswa(
                        siswaId = user.nis,
                        nis = user.nis,
                        nama = user.nama,
                        kelasId = user.kelasId
                    )
                    LaporanItem.Harian(siswa = sModel, absensi = abs, no = index + 1)
                }

                adapter.updateData(items)
                binding.tvEmptyRiwayat.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal memuat riwayat: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportPdfPribadi() {
        val user = viewModel.currentUser.value ?: return
        val profilSekolah = viewModel.profilSekolah.value ?: com.smpn2wanadadi.sihadir.model.ProfilSekolah()
        val labelPeriode = when (tabIndex) {
            0 -> "Mingguan"
            1 -> "Bulanan"
            else -> "Tahunan"
        }

        val siswa = Siswa(
            siswaId = user.nis,
            nis = user.nis,
            nama = user.nama,
            kelasId = user.kelasId,
            namaKelas = "Kelas ${user.kelasId}"
        )

        val uri = PdfExporter.exportRekapPribadi(
            requireContext(),
            profilSekolah,
            siswa,
            labelPeriode,
            absensiList
        )

        if (uri != null) {
            AlertDialog.Builder(requireContext())
                .setTitle("Laporan PDF Berhasil Dibuat")
                .setMessage("File PDF telah disimpan di folder Download. Pilih tindakan selanjutnya:")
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
