package com.smpn2wanadadi.sihadir.ui.siswa

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.smpn2wanadadi.sihadir.MainActivity
import com.smpn2wanadadi.sihadir.R
import com.smpn2wanadadi.sihadir.databinding.DialogIzinSakitBinding
import com.smpn2wanadadi.sihadir.databinding.FragmentSiswaDashboardBinding
import com.smpn2wanadadi.sihadir.model.JamAbsen
import com.smpn2wanadadi.sihadir.model.LokasiSekolah
import com.smpn2wanadadi.sihadir.model.Siswa
import com.smpn2wanadadi.sihadir.ui.LoginFragment
import com.smpn2wanadadi.sihadir.ui.profil.ProfilFragment
import com.smpn2wanadadi.sihadir.util.DateUtil
import com.smpn2wanadadi.sihadir.util.LocationUtil
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class SiswaDashboardFragment : Fragment() {

    private var _binding: FragmentSiswaDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val clockHandler = Handler(Looper.getMainLooper())
    private var clockRunnable: Runnable? = null

    private var userLatitude: Double = 0.0
    private var userLongitude: Double = 0.0
    private var isAbsenMasukAction = true

    // Launcher izin lokasi
    private val requestLocationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
            val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

            if (fineLocationGranted || coarseLocationGranted) {
                ambilLokasiSiswa()
            } else {
                Toast.makeText(requireContext(), "Izin GPS diperlukan untuk verifikasi lokasi absensi", Toast.LENGTH_SHORT).show()
            }
        }

    // Launcher kamera selfie
    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
            if (bitmap != null) {
                prosesAbsensiDenganFoto(bitmap)
            } else {
                Toast.makeText(requireContext(), "Foto selfie dibatalkan", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSiswaDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Terapkan Insets Status Bar agar presisi dan tidak bertabrakan dengan jam/sinyal
        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        setupHeader()
        startLiveClock()
        setupListeners()
        setupObservers()

        // Ambil lokasi awal dan data absensi hari ini
        cekIzinDanAmbilLokasi()
        val user = viewModel.currentUser.value
        val siswaId = user?.nis?.ifEmpty { user.uid } ?: ""
        if (siswaId.isNotEmpty()) {
            viewModel.muatAbsensiSiswaHariIni(siswaId)
        }
    }

    private fun setupHeader() {
        val user = viewModel.currentUser.value
        binding.tvSiswaNama.text = "Halo, ${user?.nama ?: "Siswa"}"
        val nisText = user?.nis?.ifEmpty { "-" } ?: "-"
        val kelasText = user?.kelasId?.ifEmpty { "-" } ?: "-"
        binding.tvSiswaSub.text = "NIS: $nisText  |  Kelas: $kelasText"
        binding.tvClockDate.text = DateUtil.formatTanggalIndonesia(DateUtil.getTanggalHariIni())
    }

    private fun startLiveClock() {
        clockRunnable = object : Runnable {
            override fun run() {
                if (_binding != null) {
                    binding.tvClockTime.text = DateUtil.getJamSekarang()
                    updateStatusTombolAbsensi()
                }
                clockHandler.postDelayed(this, 1000)
            }
        }
        clockHandler.post(clockRunnable!!)
    }

    private fun setupListeners() {
        binding.btnRefreshLokasi.setOnClickListener {
            ambilLokasiSiswa()
        }

        binding.btnAbsenMasuk.setOnClickListener {
            isAbsenMasukAction = true
            bukaKameraSelfie()
        }

        binding.btnAbsenPulang.setOnClickListener {
            isAbsenMasukAction = false
            bukaKameraSelfie()
        }

        binding.btnAjukanIzinSiswa.setOnClickListener {
            tampilkanDialogAjukanIzin()
        }

        binding.btnRiwayatSiswa.setOnClickListener {
            (activity as? MainActivity)?.navigateTo(SiswaRiwayatFragment())
        }

        binding.btnJadikanTitikSekolahSiswa.setOnClickListener {
            konfirmasiSetTitikSekolahSaatIni()
        }

        binding.btnAktifkanModeBebas.setOnClickListener {
            konfirmasiAktifkanModeBebas()
        }

        binding.btnProfilSiswa.setOnClickListener {
            (activity as? MainActivity)?.navigateTo(ProfilFragment())
        }

        binding.btnLogout.setOnClickListener {
            konfirmasiLogout()
        }
    }

    private fun setupObservers() {
        viewModel.jamAbsen.observe(viewLifecycleOwner) { jam ->
            binding.tvJamAturanInfo.text = "Masuk: ${jam.jamMasukMulai} - ${jam.jamBatasTepatWaktu} (Tepat Waktu) | Pulang: ${jam.jamPulangMulai} - ${jam.jamPulangTutup}"
            updateStatusTombolAbsensi()
        }

        viewModel.lokasiSekolah.observe(viewLifecycleOwner) { lokasi ->
            updateStatusLokasiTampilan(lokasi, viewModel.dalamRadius.value ?: false)
            updateStatusTombolAbsensi()
        }

        viewModel.jarakKeSekolah.observe(viewLifecycleOwner) { jarak ->
            val formatJarak = LocationUtil.formatJarak(jarak)
            val lokasi = viewModel.lokasiSekolah.value ?: LokasiSekolah()
            if (lokasi.modeBebasLokasi) {
                binding.tvJarakSekolah.text = "Bisa presensi di mana saja (Jarak: $formatJarak)"
            } else {
                binding.tvJarakSekolah.text = "Jarak ke SMPN 2 Wanadadi: $formatJarak"
            }
        }

        viewModel.dalamRadius.observe(viewLifecycleOwner) { dalamRadius ->
            val lokasi = viewModel.lokasiSekolah.value ?: LokasiSekolah()
            updateStatusLokasiTampilan(lokasi, dalamRadius)
            updateStatusTombolAbsensi()
        }

        viewModel.absensiSiswaHariIni.observe(viewLifecycleOwner) { absensi ->
            if (absensi != null) {
                binding.tvBadgeStatusHariIni.text = absensi.status
                when (absensi.status) {
                    "Hadir" -> {
                        binding.tvBadgeStatusHariIni.setBackgroundResource(R.drawable.bg_chip_hadir)
                        binding.tvBadgeStatusHariIni.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_hadir))
                    }
                    "Terlambat" -> {
                        binding.tvBadgeStatusHariIni.setBackgroundResource(R.drawable.bg_chip_terlambat)
                        binding.tvBadgeStatusHariIni.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_terlambat))
                    }
                    "Izin" -> {
                        binding.tvBadgeStatusHariIni.setBackgroundResource(R.drawable.bg_chip_izin)
                        binding.tvBadgeStatusHariIni.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_izin))
                    }
                    "Sakit" -> {
                        binding.tvBadgeStatusHariIni.setBackgroundResource(R.drawable.bg_chip_sakit)
                        binding.tvBadgeStatusHariIni.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_sakit))
                    }
                    else -> {
                        binding.tvBadgeStatusHariIni.setBackgroundResource(R.drawable.bg_chip_alpa)
                        binding.tvBadgeStatusHariIni.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_alpa))
                    }
                }

                val masuk = if (absensi.jamMasuk.isNotEmpty()) absensi.jamMasuk else "-"
                val pulang = if (absensi.jamPulang.isNotEmpty()) absensi.jamPulang else "-"
                binding.tvJamMasukHariIni.text = "Masuk: $masuk"
                binding.tvJamPulangHariIni.text = "Pulang: $pulang"
            } else {
                binding.tvBadgeStatusHariIni.text = "Belum Absen"
                binding.tvBadgeStatusHariIni.setBackgroundResource(R.drawable.bg_chip_neutral)
                binding.tvBadgeStatusHariIni.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted))
                binding.tvJamMasukHariIni.text = "Masuk: -"
                binding.tvJamPulangHariIni.text = "Pulang: -"
            }
            updateStatusTombolAbsensi()
        }
    }

    private fun updateStatusLokasiTampilan(lokasi: LokasiSekolah, dalamRadius: Boolean) {
        if (lokasi.modeBebasLokasi) {
            binding.tvStatusRadius.text = "Mode Bebas Radius Aktif (Presensi Diizinkan)"
            binding.tvStatusRadius.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_hadir))
            binding.ivLokasiIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.status_hadir))
            val jarakFormat = LocationUtil.formatJarak(viewModel.jarakKeSekolah.value ?: 0.0)
            binding.tvJarakSekolah.text = "Presensi diizinkan dari mana saja (Jarak: $jarakFormat)"
            binding.layoutOpsiLuarSekolah.visibility = View.GONE
        } else if (dalamRadius) {
            binding.tvStatusRadius.text = "Dalam Radius Presensi Sekolah"
            binding.tvStatusRadius.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_hadir))
            binding.ivLokasiIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.status_hadir))
            val formatJarak = LocationUtil.formatJarak(viewModel.jarakKeSekolah.value ?: 0.0)
            binding.tvJarakSekolah.text = "Jarak ke Titik Sekolah: $formatJarak"
            binding.layoutOpsiLuarSekolah.visibility = View.GONE
        } else {
            binding.tvStatusRadius.text = "Di Luar Radius Sekolah"
            binding.tvStatusRadius.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_alpa))
            binding.ivLokasiIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.status_alpa))
            val formatJarak = LocationUtil.formatJarak(viewModel.jarakKeSekolah.value ?: 0.0)
            binding.tvJarakSekolah.text = "Jarak ke Titik Sekolah: $formatJarak"
            binding.layoutOpsiLuarSekolah.visibility = View.VISIBLE
        }
    }

    private fun konfirmasiSetTitikSekolahSaatIni() {
        if (userLatitude == 0.0 && userLongitude == 0.0) {
            Toast.makeText(requireContext(), "Sedang mendeteksi sinyal GPS. Tunggu sebentar...", Toast.LENGTH_SHORT).show()
            ambilLokasiSiswa()
            return
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Gunakan Lokasi Anda Saat Ini?")
            .setMessage("Titik koordinat presensi sekolah akan disetel ke lokasi GPS perangkat Anda saat ini ($userLatitude, $userLongitude).\n\nDengan ini, Anda dapat langsung melakukan presensi masuk & pulang saat ini juga meski sedang berada di luar sekolah.")
            .setPositiveButton("Terapkan Sekarang") { _, _ ->
                viewModel.setLokasiKePosisiSekarang(userLatitude, userLongitude) { sukses, pesan ->
                    if (sukses) {
                        Toast.makeText(requireContext(), "Berhasil! Titik sekolah disetel ke lokasi Anda saat ini.", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton(R.string.batal, null)
            .show()
    }

    private fun konfirmasiAktifkanModeBebas() {
        AlertDialog.Builder(requireContext())
            .setTitle("Aktifkan Mode Bebas Radius?")
            .setMessage("Mode ini mengizinkan presensi dari mana saja tanpa batasan jarak GPS (sangat cocok untuk uji coba dari rumah/luar sekolah).\n\nAktifkan sekarang?")
            .setPositiveButton("Aktifkan") { _, _ ->
                viewModel.toggleModeBebasLokasi(true) { sukses, pesan ->
                    if (sukses) {
                        Toast.makeText(requireContext(), "Mode Bebas Radius aktif! Tombol presensi sekarang dapat digunakan.", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton(R.string.batal, null)
            .show()
    }

    private fun updateStatusTombolAbsensi() {
        val jam = viewModel.jamAbsen.value ?: JamAbsen()
        val absensi = viewModel.absensiSiswaHariIni.value
        val jamMenit = DateUtil.getJamMenitSekarang()
        val dalamRadius = viewModel.dalamRadius.value ?: false

        // 0. Cek Mode Libur Sekolah (Presensi OFF)
        if (jam.isLiburSekolah) {
            binding.cardBannerLibur.visibility = View.VISIBLE
            binding.tvKeteranganLiburSiswa.text = jam.keteranganLibur.ifEmpty { "Hari ini libur sekolah / tanggal merah. Presensi dinonaktifkan." }
            binding.btnAbsenMasuk.isEnabled = false
            binding.btnAbsenMasuk.text = "Presensi Masuk OFF (Hari Libur)"
            binding.btnAbsenPulang.isEnabled = false
            binding.btnAbsenPulang.text = "Presensi Pulang OFF (Hari Libur)"
            return
        } else {
            binding.cardBannerLibur.visibility = View.GONE
        }

        // 1. Logika Tombol Absen Masuk
        if (absensi != null && (absensi.status == "Hadir" || absensi.status == "Terlambat")) {
            binding.btnAbsenMasuk.isEnabled = false
            binding.btnAbsenMasuk.text = "Sudah Absen Masuk (${absensi.jamMasuk})"
        } else if (absensi != null && (absensi.status == "Izin" || absensi.status == "Sakit")) {
            binding.btnAbsenMasuk.isEnabled = false
            binding.btnAbsenMasuk.text = "Status Hari Ini: ${absensi.status}"
        } else if (DateUtil.waktuSebelum(jamMenit, jam.jamMasukMulai)) {
            binding.btnAbsenMasuk.isEnabled = false
            binding.btnAbsenMasuk.text = "Presensi dibuka pukul ${jam.jamMasukMulai}"
        } else if (DateUtil.waktuSesudah(jamMenit, jam.jamMasukTutup)) {
            binding.btnAbsenMasuk.isEnabled = false
            binding.btnAbsenMasuk.text = "Presensi masuk ditutup (Lapor Piket)"
        } else {
            // Jam buka masuk
            binding.btnAbsenMasuk.isEnabled = dalamRadius
            binding.btnAbsenMasuk.text = if (dalamRadius) "Ambil Selfie & Absen Masuk" else "Di Luar Radius (Absen Nonaktif)"
        }

        // 2. Logika Tombol Absen Pulang
        val sudahAbsenPulang = absensi?.jamPulang?.isNotEmpty() == true

        if (sudahAbsenPulang) {
            binding.btnAbsenPulang.isEnabled = false
            binding.btnAbsenPulang.text = "Sudah Absen Pulang (${absensi?.jamPulang})"
        } else if (DateUtil.waktuSebelum(jamMenit, jam.jamPulangMulai)) {
            binding.btnAbsenPulang.isEnabled = false
            binding.btnAbsenPulang.text = "Absen Pulang dibuka pukul ${jam.jamPulangMulai}"
        } else if (DateUtil.waktuSesudah(jamMenit, jam.jamPulangTutup)) {
            binding.btnAbsenPulang.isEnabled = false
            binding.btnAbsenPulang.text = "Batas absen pulang telah berakhir (${jam.jamPulangTutup})"
        } else {
            binding.btnAbsenPulang.isEnabled = dalamRadius
            binding.btnAbsenPulang.text = if (dalamRadius) "Ambil Selfie & Absen Pulang" else "Di Luar Radius (Absen Pulang Nonaktif)"
        }
    }

    private fun cekIzinDanAmbilLokasi() {
        val fineGranted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted) {
            ambilLokasiSiswa()
        } else {
            requestLocationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun ambilLokasiSiswa() {
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    userLatitude = location.latitude
                    userLongitude = location.longitude
                    viewModel.updateLokasiUser(userLatitude, userLongitude)
                } else {
                    fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            userLatitude = lastLoc.latitude
                            userLongitude = lastLoc.longitude
                            viewModel.updateLokasiUser(userLatitude, userLongitude)
                        }
                    }
                }
            }
    }

    private fun bukaKameraSelfie() {
        val cameraPermission = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
        if (cameraPermission == PackageManager.PERMISSION_GRANTED) {
            takePictureLauncher.launch(null)
        } else {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 101)
        }
    }

    private fun prosesAbsensiDenganFoto(bitmap: Bitmap) {
        val targetLokasi = viewModel.lokasiSekolah.value
        val latToUse = if (userLatitude != 0.0) userLatitude else (targetLokasi?.latitude ?: 0.0)
        val lonToUse = if (userLongitude != 0.0) userLongitude else (targetLokasi?.longitude ?: 0.0)

        if (isAbsenMasukAction) {
            viewModel.lakukanAbsenMasuk(latToUse, lonToUse, bitmap) { sukses, pesan ->
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_LONG).show()
                if (sukses) {
                    val user = viewModel.currentUser.value
                    val siswaId = user?.nis?.ifEmpty { user.uid } ?: ""
                    if (siswaId.isNotEmpty()) {
                        viewModel.muatAbsensiSiswaHariIni(siswaId)
                    }
                }
            }
        } else {
            viewModel.lakukanAbsenPulang(latToUse, lonToUse, bitmap) { sukses, pesan ->
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_LONG).show()
                if (sukses) {
                    val user = viewModel.currentUser.value
                    val siswaId = user?.nis?.ifEmpty { user.uid } ?: ""
                    if (siswaId.isNotEmpty()) {
                        viewModel.muatAbsensiSiswaHariIni(siswaId)
                    }
                }
            }
        }
    }

    private fun tampilkanDialogAjukanIzin() {
        val user = viewModel.currentUser.value ?: return
        val dialogBinding = DialogIzinSakitBinding.inflate(layoutInflater)
        dialogBinding.tvDialogIzinSiswaInfo.text = "Siswa: ${user.nama} (Kelas ${user.kelasId} / NIS: ${user.nis})"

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

                val siswaModel = Siswa(
                    siswaId = user.nis.ifEmpty { user.uid },
                    nis = user.nis,
                    nama = user.nama,
                    kelasId = user.kelasId,
                    uid = user.uid
                )

                viewModel.ajukanIzinSakit(siswaModel, status, keterangan) { sukses, pesan ->
                    Toast.makeText(requireContext(), pesan, Toast.LENGTH_LONG).show()
                    if (sukses) {
                        viewModel.muatAbsensiSiswaHariIni(siswaModel.siswaId)
                        dialog.dismiss()
                    }
                }
            }
        }

        dialog.show()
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
        clockRunnable?.let { clockHandler.removeCallbacks(it) }
        _binding = null
    }
}
