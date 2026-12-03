package com.smpn2wanadadi.sihadir.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.smpn2wanadadi.sihadir.databinding.FragmentAdminProfilSekolahBinding
import com.smpn2wanadadi.sihadir.model.ProfilSekolah
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class AdminProfilSekolahFragment : Fragment() {

    private var _binding: FragmentAdminProfilSekolahBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminProfilSekolahBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        viewModel.profilSekolah.observe(viewLifecycleOwner) { sekolah ->
            binding.etNamaSekolah.setText(sekolah.namaSekolah)
            binding.etNpsn.setText(sekolah.npsn)
            binding.etAkreditasi.setText(sekolah.akreditasi)
            binding.etAlamatSekolah.setText(sekolah.alamat)
            binding.etEmailSekolah.setText(sekolah.email)
            binding.etTeleponSekolah.setText(sekolah.telepon)
            binding.etKepalaSekolah.setText(sekolah.kepalaSekolah)
            binding.etNipKepalaSekolah.setText(sekolah.nipKepalaSekolah)
        }

        binding.btnSimpanProfilSekolah.setOnClickListener {
            val updated = ProfilSekolah(
                namaSekolah = binding.etNamaSekolah.text?.toString()?.trim() ?: "SMP Negeri 2 Wanadadi",
                npsn = binding.etNpsn.text?.toString()?.trim() ?: "",
                akreditasi = binding.etAkreditasi.text?.toString()?.trim() ?: "A",
                alamat = binding.etAlamatSekolah.text?.toString()?.trim() ?: "",
                email = binding.etEmailSekolah.text?.toString()?.trim() ?: "",
                telepon = binding.etTeleponSekolah.text?.toString()?.trim() ?: "",
                kepalaSekolah = binding.etKepalaSekolah.text?.toString()?.trim() ?: "",
                nipKepalaSekolah = binding.etNipKepalaSekolah.text?.toString()?.trim() ?: ""
            )

            viewModel.simpanProfilSekolah(updated) { sukses, pesan ->
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_LONG).show()
                if (sukses) {
                    parentFragmentManager.popBackStack()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
