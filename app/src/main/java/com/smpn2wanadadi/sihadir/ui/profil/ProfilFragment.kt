package com.smpn2wanadadi.sihadir.ui.profil

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.smpn2wanadadi.sihadir.BuildConfig
import com.smpn2wanadadi.sihadir.MainActivity
import com.smpn2wanadadi.sihadir.R
import com.smpn2wanadadi.sihadir.databinding.FragmentProfilBinding
import com.smpn2wanadadi.sihadir.ui.LoginFragment
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class ProfilFragment : Fragment() {

    private var _binding: FragmentProfilBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        // Tampilkan versi aplikasi dan copyright
        binding.tvProfilVersion.text = "SiHadir V${BuildConfig.VERSION_NAME}"
        binding.tvProfilCopyright.text = getString(com.smpn2wanadadi.sihadir.R.string.app_copyright)

        viewModel.currentUser.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                binding.etProfilNama.setText(user.nama)
                binding.etProfilEmail.setText(user.email)
                binding.etProfilNohp.setText(user.noHp)

                val roleDisplay = when (user.role.lowercase()) {
                    "admin" -> "Administrator Sekolah"
                    "guru" -> "Guru Piket"
                    else -> "Siswa (NIS: ${user.nis} | Kelas ${user.kelasId})"
                }
                binding.tvProfilRoleInfo.text = "Peran: $roleDisplay"
            }
        }

        binding.btnSimpanProfil.setOnClickListener {
            val nama = binding.etProfilNama.text?.toString()?.trim() ?: ""
            val noHp = binding.etProfilNohp.text?.toString()?.trim() ?: ""

            if (nama.isEmpty()) {
                Toast.makeText(requireContext(), "Nama tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.updateProfilUser(nama, noHp) { sukses, pesan ->
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnGantiPassword.setOnClickListener {
            val p1 = binding.etPasswordBaru.text?.toString()?.trim() ?: ""
            val p2 = binding.etKonfirmasiPassword.text?.toString()?.trim() ?: ""

            if (p1.isEmpty() || p2.isEmpty()) {
                Toast.makeText(requireContext(), "Kata sandi tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (p1 != p2) {
                Toast.makeText(requireContext(), "Konfirmasi kata sandi tidak cocok", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.ubahKataSandi(p1) { sukses, pesan ->
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_LONG).show()
                if (sukses) {
                    binding.etPasswordBaru.setText("")
                    binding.etKonfirmasiPassword.setText("")
                }
            }
        }

        binding.btnLogoutProfil.setOnClickListener {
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
