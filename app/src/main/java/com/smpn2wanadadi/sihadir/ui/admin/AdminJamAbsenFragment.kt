package com.smpn2wanadadi.sihadir.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.smpn2wanadadi.sihadir.databinding.FragmentAdminJamAbsenBinding
import com.smpn2wanadadi.sihadir.model.JamAbsen
import com.smpn2wanadadi.sihadir.util.DateUtil
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class AdminJamAbsenFragment : Fragment() {

    private var _binding: FragmentAdminJamAbsenBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private var jamMulaiMasuk = "06:00"
    private var jamTepatWaktu = "07:00"
    private var jamTutupMasuk = "08:00"
    private var jamMulaiPulang = "14:00"
    private var jamTutupPulang = "16:00"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminJamAbsenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        viewModel.jamAbsen.observe(viewLifecycleOwner) { jam ->
            jamMulaiMasuk = jam.jamMasukMulai
            jamTepatWaktu = jam.jamBatasTepatWaktu
            jamTutupMasuk = jam.jamMasukTutup
            jamMulaiPulang = jam.jamPulangMulai
            jamTutupPulang = jam.jamPulangTutup

            binding.tvJamMulaiMasuk.text = jamMulaiMasuk
            binding.tvJamTepatWaktu.text = jamTepatWaktu
            binding.tvJamTutupMasuk.text = jamTutupMasuk
            binding.tvJamMulaiPulang.text = jamMulaiPulang
            binding.tvJamTutupPulang.text = jamTutupPulang

            binding.switchLiburSekolah.isChecked = jam.isLiburSekolah
            binding.etKeteranganLibur.setText(jam.keteranganLibur)
        }

        binding.cardJamMulaiMasuk.setOnClickListener {
            bukaTimePicker("Jam Mulai Absen Masuk", jamMulaiMasuk) { hasil ->
                jamMulaiMasuk = hasil
                binding.tvJamMulaiMasuk.text = hasil
            }
        }

        binding.cardJamTepatWaktu.setOnClickListener {
            bukaTimePicker("Batas Jam Tepat Waktu", jamTepatWaktu) { hasil ->
                jamTepatWaktu = hasil
                binding.tvJamTepatWaktu.text = hasil
            }
        }

        binding.cardJamTutupMasuk.setOnClickListener {
            bukaTimePicker("Jam Tutup Absen Masuk", jamTutupMasuk) { hasil ->
                jamTutupMasuk = hasil
                binding.tvJamTutupMasuk.text = hasil
            }
        }

        binding.cardJamMulaiPulang.setOnClickListener {
            bukaTimePicker("Jam Mulai Absen Pulang", jamMulaiPulang) { hasil ->
                jamMulaiPulang = hasil
                binding.tvJamMulaiPulang.text = hasil
                // Jika jam mulai pulang lebih lambat atau sama dengan jam tutup, sesuaikan otomatis ke 23:59
                if (DateUtil.waktuSebelumAtauSama(jamTutupPulang, jamMulaiPulang)) {
                    jamTutupPulang = "23:59"
                    binding.tvJamTutupPulang.text = jamTutupPulang
                }
            }
        }

        binding.cardJamTutupPulang.setOnClickListener {
            bukaTimePicker("Jam Tutup Absen Pulang", jamTutupPulang) { hasil ->
                jamTutupPulang = hasil
                binding.tvJamTutupPulang.text = hasil
            }
        }

        binding.btnResetJamStandar.setOnClickListener {
            jamMulaiMasuk = "06:00"
            jamTepatWaktu = "07:00"
            jamTutupMasuk = "08:00"
            jamMulaiPulang = "14:00"
            jamTutupPulang = "16:00"

            binding.tvJamMulaiMasuk.text = jamMulaiMasuk
            binding.tvJamTepatWaktu.text = jamTepatWaktu
            binding.tvJamTutupMasuk.text = jamTutupMasuk
            binding.tvJamMulaiPulang.text = jamMulaiPulang
            binding.tvJamTutupPulang.text = jamTutupPulang

            Toast.makeText(requireContext(), "Jadwal diatur ke jam asli sekolah (Pulang: 14:00 - 16:00). Silakan simpan.", Toast.LENGTH_SHORT).show()
        }

        binding.btnSimpanJam.setOnClickListener {
            val isLibur = binding.switchLiburSekolah.isChecked
            val ketLibur = binding.etKeteranganLibur.text?.toString()?.trim() ?: "Libur Sekolah / Tanggal Merah"

            if (DateUtil.waktuSebelumAtauSama(jamTutupMasuk, jamMulaiMasuk)) {
                Toast.makeText(requireContext(), "Jam tutup absen masuk harus lebih akhir dari jam mulai masuk.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (DateUtil.waktuSebelumAtauSama(jamTutupPulang, jamMulaiPulang)) {
                Toast.makeText(requireContext(), "Jam tutup absen pulang harus lebih akhir dari jam mulai pulang.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val updateJam = JamAbsen(
                jamMasukMulai = jamMulaiMasuk,
                jamBatasTepatWaktu = jamTepatWaktu,
                jamMasukTutup = jamTutupMasuk,
                jamPulangMulai = jamMulaiPulang,
                jamPulangTutup = jamTutupPulang,
                isLiburSekolah = isLibur,
                keteranganLibur = if (ketLibur.isNotEmpty()) ketLibur else "Libur Sekolah / Tanggal Merah"
            )
            viewModel.simpanJamAbsen(updateJam) { sukses, pesan ->
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_LONG).show()
                if (sukses) {
                    parentFragmentManager.popBackStack()
                }
            }
        }
    }

    private fun bukaTimePicker(judul: String, waktuSaatIni: String, onWaktuDipilih: (String) -> Unit) {
        val parts = waktuSaatIni.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 7
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(hour)
            .setMinute(minute)
            .setTitleText(judul)
            .build()

        picker.addOnPositiveButtonClickListener {
            val formatWaktu = String.format("%02d:%02d", picker.hour, picker.minute)
            onWaktuDipilih(formatWaktu)
        }

        picker.show(childFragmentManager, "MaterialTimePicker")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
