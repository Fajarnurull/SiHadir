package com.smpn2wanadadi.sihadir.ui.guru

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.smpn2wanadadi.sihadir.MainActivity
import com.smpn2wanadadi.sihadir.R
import com.smpn2wanadadi.sihadir.databinding.DialogIzinSakitBinding
import com.smpn2wanadadi.sihadir.databinding.FragmentGuruDashboardBinding
import com.smpn2wanadadi.sihadir.model.Siswa
import com.smpn2wanadadi.sihadir.ui.LoginFragment
import com.smpn2wanadadi.sihadir.ui.adapter.AbsensiGuruAdapter
import com.smpn2wanadadi.sihadir.ui.adapter.ItemAbsensiGuru
import com.smpn2wanadadi.sihadir.ui.laporan.LaporanFragment
import com.smpn2wanadadi.sihadir.util.DateUtil
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class GuruDashboardFragment : Fragment() {

    private var _binding: FragmentGuruDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private lateinit var adapter: AbsensiGuruAdapter
    private var filterKelasAktif: String? = null
    private var tabAbsensiIndex: Int = 0 // 0 = Belum Absen, 1 = Sudah Absen

    private var listSiswa: List<Siswa> = emptyList()
    private var mapAbsensi: Map<String, com.smpn2wanadadi.sihadir.model.Absensi> = emptyMap()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGuruDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Terapkan Insets Status Bar agar presisi dan tidak bertabrakan dengan jam/sinyal
        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        val namaGuru = viewModel.currentUser.value?.nama ?: "Guru Piket"
        binding.tvGuruGreeting.text = "Selamat Bertugas, $namaGuru"
        binding.tvGuruDate.text = DateUtil.formatTanggalIndonesia(DateUtil.getTanggalHariIni())

        setupRecyclerView()
        setupListeners()
        setupObservers()

        viewModel.muatDaftarSiswa(null)
        viewModel.muatAbsensiHariIniSemua(null)
    }

    private fun setupRecyclerView() {
        adapter = AbsensiGuruAdapter(
            items = emptyList(),
            onCatatIzinClick = { siswa -> tampilkanDialogCatatIzin(siswa) }
        )
        binding.rvAbsensiGuru.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAbsensiGuru.adapter = adapter
    }

    private fun setupListeners() {
        binding.chipGroupKelas.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: R.id.chip_semua
            val chip = binding.root.findViewById<Chip>(checkedId)
            val teks = chip?.text?.toString() ?: "Semua"
            filterKelasAktif = if (teks.contains("9")) teks.replace("Kelas ", "").trim() else null

            viewModel.muatDaftarSiswa(filterKelasAktif)
            viewModel.muatAbsensiHariIniSemua(filterKelasAktif)
        }

        binding.tabLayoutAbsensi.addOnTabSelectedListener(object : com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab?) {
                tabAbsensiIndex = tab?.position ?: 0
                renderListAbsensi()
            }
            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
        })

        binding.btnCatatIzinGuru.setOnClickListener {
            // Tampilkan dialog pemilihan siswa untuk izin/sakit
            tampilkanDialogPilihSiswaUntukIzin()
        }

        binding.btnLaporanGuru.setOnClickListener {
            (activity as? MainActivity)?.navigateTo(LaporanFragment())
        }

        binding.btnLogout.setOnClickListener {
            konfirmasiLogout()
        }
    }

    private fun setupObservers() {
        viewModel.daftarSiswa.observe(viewLifecycleOwner) { siswaList ->
            listSiswa = siswaList
            renderListAbsensi()
        }

        viewModel.absensiHariIni.observe(viewLifecycleOwner) { absensiList ->
            mapAbsensi = absensiList.associateBy { it.siswaId }
            renderListAbsensi()
        }

        viewModel.rekapHariIni.observe(viewLifecycleOwner) { rekap ->
            binding.tvStatTotal.text = rekap.totalSiswa.toString()
            binding.tvStatHadir.text = rekap.totalHadir.toString()
            binding.tvStatTerlambat.text = rekap.totalTerlambat.toString()
            binding.tvStatIzin.text = (rekap.totalIzin + rekap.totalSakit).toString()
            binding.tvStatBelum.text = rekap.totalBelumAbsen.toString()
        }

        viewModel.jamAbsen.observe(viewLifecycleOwner) { jam ->
            if (jam.isLiburSekolah) {
                binding.cardGuruLiburNotif.visibility = View.VISIBLE
                val ket = jam.keteranganLibur.ifEmpty { "Presensi Siswa Dinonaktifkan" }
                binding.tvGuruLiburNotifText.text = "Mode Libur Sekolah: $ket (Presensi OFF)"
            } else {
                binding.cardGuruLiburNotif.visibility = View.GONE
            }
        }
    }

    private fun renderListAbsensi() {
        val semuaItem = listSiswa.map { s ->
            val abs = mapAbsensi[s.nis] ?: mapAbsensi[s.siswaId]
            ItemAbsensiGuru(siswa = s, absensi = abs)
        }

        val filteredItem = if (tabAbsensiIndex == 0) {
            // Belum Absen
            semuaItem.filter { it.absensi == null }
        } else {
            // Sudah Absen
            semuaItem.filter { it.absensi != null }
        }

        adapter.updateData(filteredItem)
        binding.tvEmptyAbsensi.visibility = if (filteredItem.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun tampilkanDialogCatatIzin(siswa: Siswa) {
        val dialogBinding = DialogIzinSakitBinding.inflate(layoutInflater)
        dialogBinding.tvDialogIzinSiswaInfo.text = "Siswa: ${siswa.nama} (Kelas ${siswa.kelasId} / NIS: ${siswa.nis})"

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.simpan, null)
            .setNegativeButton(R.string.batal, null)
            .create()

        dialog.setOnShowListener {
            val btnSimpan = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btnSimpan.setOnClickListener {
                val status = if (dialogBinding.rbSakit.isChecked) "Sakit" else "Izin"
                val keterangan = dialogBinding.etKeteranganIzinSakit.text?.toString()?.trim() ?: ""

                if (keterangan.isEmpty()) {
                    Toast.makeText(requireContext(), "Keterangan wajib diisi!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                viewModel.ajukanIzinSakit(siswa, status, keterangan) { sukses, pesan ->
                    Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                    if (sukses) {
                        viewModel.muatAbsensiHariIniSemua(filterKelasAktif)
                        dialog.dismiss()
                    }
                }
            }
        }

        dialog.show()
    }

    private fun tampilkanDialogPilihSiswaUntukIzin() {
        if (listSiswa.isEmpty()) {
            Toast.makeText(requireContext(), "Data siswa belum dimuat", Toast.LENGTH_SHORT).show()
            return
        }

        val namaSiswaArr = listSiswa.map { "${it.nis} - ${it.nama} (${it.kelasId})" }.toTypedArray()
        AlertDialog.Builder(requireContext())
            .setTitle("Pilih Siswa untuk Dicatat Izin/Sakit")
            .setItems(namaSiswaArr) { _, which ->
                val siswaTerpilih = listSiswa[which]
                tampilkanDialogCatatIzin(siswaTerpilih)
            }
            .setNegativeButton(R.string.batal, null)
            .show()
    }

    private fun konfirmasiLogout() {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.logout)
            .setMessage(R.string.logout_confirmation)
            .setPositiveButton("Ya, Keluar") { _, _ ->
                viewModel.logout()
                (activity as? MainActivity)?.navigateTo(LoginFragment(), addToBackStack = false)
            }
            .setNegativeButton(R.string.batal, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
