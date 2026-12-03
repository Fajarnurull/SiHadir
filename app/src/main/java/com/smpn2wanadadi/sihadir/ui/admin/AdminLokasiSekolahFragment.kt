package com.smpn2wanadadi.sihadir.ui.admin

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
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
import com.smpn2wanadadi.sihadir.databinding.FragmentAdminLokasiSekolahBinding
import com.smpn2wanadadi.sihadir.model.LokasiSekolah
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class AdminLokasiSekolahFragment : Fragment() {

    private var _binding: FragmentAdminLokasiSekolahBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val requestLocationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
            val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

            if (fineLocationGranted || coarseLocationGranted) {
                ambilLokasiPerangkat()
            } else {
                Toast.makeText(requireContext(), "Izin lokasi diperlukan untuk mengambil koordinat GPS", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminLokasiSekolahBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        viewModel.lokasiSekolah.observe(viewLifecycleOwner) { lokasi ->
            binding.etLatitude.setText(lokasi.latitude.toString())
            binding.etLongitude.setText(lokasi.longitude.toString())
            binding.etRadius.setText(lokasi.radius.toInt().toString())
            binding.etAlamat.setText(lokasi.alamatSekolah)
            binding.switchModeBebasLokasi.isChecked = lokasi.modeBebasLokasi
        }

        binding.btnAmbilLokasiSaatIni.setOnClickListener {
            cekIzinDanAmbilLokasi(terapkanLangsung = false)
        }

        binding.btnTerapkanLokasiSekarang.setOnClickListener {
            cekIzinDanAmbilLokasi(terapkanLangsung = true)
        }

        binding.switchModeBebasLokasi.setOnCheckedChangeListener { _, isChecked ->
            viewModel.toggleModeBebasLokasi(isChecked) { sukses, pesan ->
                if (sukses) {
                    val statusText = if (isChecked) "Mode Bebas Radius diaktifkan! Presensi diizinkan dari mana saja." else "Mode Bebas Radius dinonaktifkan."
                    Toast.makeText(requireContext(), statusText, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnSimpanLokasi.setOnClickListener {
            val lat = binding.etLatitude.text?.toString()?.toDoubleOrNull() ?: 0.0
            val lon = binding.etLongitude.text?.toString()?.toDoubleOrNull() ?: 0.0
            val radius = binding.etRadius.text?.toString()?.toDoubleOrNull() ?: 100.0
            val alamat = binding.etAlamat.text?.toString()?.trim() ?: ""
            val bebas = binding.switchModeBebasLokasi.isChecked

            val lokasiBaru = LokasiSekolah(
                latitude = lat,
                longitude = lon,
                radius = radius,
                alamatSekolah = alamat,
                modeBebasLokasi = bebas
            )
            viewModel.simpanLokasiSekolah(lokasiBaru) { sukses, pesan ->
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_LONG).show()
                if (sukses) {
                    parentFragmentManager.popBackStack()
                }
            }
        }
    }

    private var actionTerapkanLangsung = false

    private fun cekIzinDanAmbilLokasi(terapkanLangsung: Boolean = false) {
        actionTerapkanLangsung = terapkanLangsung
        val fineGranted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted) {
            ambilLokasiPerangkat(terapkanLangsung)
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
    private fun ambilLokasiPerangkat(terapkanLangsung: Boolean = false) {
        Toast.makeText(requireContext(), "Mendeteksi koordinat GPS saat ini...", Toast.LENGTH_SHORT).show()
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    prosesHasilLokasi(location.latitude, location.longitude, terapkanLangsung)
                } else {
                    fusedLocationClient.lastLocation.addOnSuccessListener { lastLoc ->
                        if (lastLoc != null) {
                            prosesHasilLokasi(lastLoc.latitude, lastLoc.longitude, terapkanLangsung)
                        } else {
                            Toast.makeText(requireContext(), "Gagal mendeteksi lokasi. Pastikan GPS perangkat aktif.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Gagal mengambil lokasi: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun prosesHasilLokasi(lat: Double, lon: Double, terapkanLangsung: Boolean) {
        binding.etLatitude.setText(lat.toString())
        binding.etLongitude.setText(lon.toString())

        if (terapkanLangsung) {
            viewModel.setLokasiKePosisiSekarang(lat, lon) { sukses, pesan ->
                if (sukses) {
                    Toast.makeText(requireContext(), "Berhasil! Titik sekolah disetel ke lokasi Anda saat ini ($lat, $lon).", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(requireContext(), "Koordinat berhasil diperbarui dari GPS.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
