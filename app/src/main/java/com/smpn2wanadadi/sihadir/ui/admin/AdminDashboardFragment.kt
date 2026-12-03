package com.smpn2wanadadi.sihadir.ui.admin

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.smpn2wanadadi.sihadir.MainActivity
import com.smpn2wanadadi.sihadir.R
import com.smpn2wanadadi.sihadir.databinding.FragmentAdminDashboardBinding
import com.smpn2wanadadi.sihadir.ui.LoginFragment
import com.smpn2wanadadi.sihadir.ui.laporan.LaporanFragment
import com.smpn2wanadadi.sihadir.ui.profil.ProfilFragment
import com.smpn2wanadadi.sihadir.util.DateUtil
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Terapkan Insets Status Bar agar presisi dan tidak bertabrakan dengan jam/sinyal
        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        // Setup Header
        val namaUser = viewModel.currentUser.value?.nama ?: "Admin"
        binding.tvAdminGreeting.text = "Selamat Datang, $namaUser"
        binding.tvAdminDate.text = DateUtil.formatTanggalIndonesia(DateUtil.getTanggalHariIni())

        // Muat data absensi hari ini & reset requests
        viewModel.muatAbsensiHariIniSemua()
        viewModel.muatResetPasswordRequests()

        viewModel.rekapHariIni.observe(viewLifecycleOwner) { rekap ->
            binding.tvStatTotal.text = rekap.totalSiswa.toString()
            binding.tvStatHadir.text = rekap.totalHadir.toString()
            binding.tvStatTerlambat.text = rekap.totalTerlambat.toString()
            binding.tvStatIzin.text = rekap.totalIzin.toString()
            binding.tvStatSakit.text = rekap.totalSakit.toString()
            binding.tvStatBelum.text = rekap.totalBelumAbsen.toString()
        }

        viewModel.resetRequests.observe(viewLifecycleOwner) { list ->
            val pending = list.filter { it.status == "Pending" }
            if (pending.isNotEmpty()) {
                binding.cardResetNotif.visibility = View.VISIBLE
                binding.tvResetNotifText.text = "Ada ${pending.size} permintaan reset password baru"
                binding.cardResetNotif.setOnClickListener {
                    (activity as? MainActivity)?.navigateTo(AdminResetPasswordFragment())
                }
            } else {
                binding.cardResetNotif.visibility = View.GONE
            }
        }

        viewModel.jamAbsen.observe(viewLifecycleOwner) { jam ->
            if (jam.isLiburSekolah) {
                binding.cardAdminLiburNotif.visibility = View.VISIBLE
                val ket = jam.keteranganLibur.ifEmpty { "Presensi Siswa Dinonaktifkan" }
                binding.tvAdminLiburNotifText.text = "Mode Libur Aktif: $ket (Presensi OFF)"
                binding.cardAdminLiburNotif.setOnClickListener {
                    (activity as? MainActivity)?.navigateTo(AdminJamAbsenFragment())
                }
            } else {
                binding.cardAdminLiburNotif.visibility = View.GONE
            }
        }

        // Navigasi Menu Admin
        val act = activity as? MainActivity

        binding.menuDataSiswa.setOnClickListener {
            act?.navigateTo(AdminDataSiswaFragment())
        }

        binding.menuDataKelas.setOnClickListener {
            act?.navigateTo(AdminDataKelasFragment())
        }

        binding.menuDataGuru.setOnClickListener {
            act?.navigateTo(AdminDataGuruFragment())
        }

        binding.menuJamAbsen.setOnClickListener {
            act?.navigateTo(AdminJamAbsenFragment())
        }

        binding.menuLokasiSekolah.setOnClickListener {
            act?.navigateTo(AdminLokasiSekolahFragment())
        }

        binding.menuProfilSekolah.setOnClickListener {
            act?.navigateTo(AdminProfilSekolahFragment())
        }

        binding.menuLaporan.setOnClickListener {
            act?.navigateTo(LaporanFragment())
        }

        binding.menuProfilSaya.setOnClickListener {
            act?.navigateTo(ProfilFragment())
        }

        binding.btnLogout.setOnClickListener {
            konfirmasiLogout()
        }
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
