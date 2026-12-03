package com.smpn2wanadadi.sihadir.ui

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
import com.smpn2wanadadi.sihadir.databinding.DialogLupaPasswordBinding
import com.smpn2wanadadi.sihadir.databinding.FragmentLoginBinding
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Terapkan insets status bar agar tidak bertabrakan di bagian atas
        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.headerLayout)

        // Tampilkan versi aplikasi dan copyright
        binding.tvLoginVersion.text = "SiHadir V${BuildConfig.VERSION_NAME}"
        binding.tvLoginCopyright.text = getString(com.smpn2wanadadi.sihadir.R.string.app_copyright)


        // Cek data ingat saya
        if (viewModel.sessionManager.rememberMe) {
            binding.cbRememberMe.isChecked = true
            binding.etIdentifier.setText(viewModel.sessionManager.savedIdentifier)
        }

        binding.btnLogin.setOnClickListener {
            prosesLogin()
        }

        binding.tvForgotPassword.setOnClickListener {
            tampilkanDialogLupaPassword()
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressLogin.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnLogin.isEnabled = !loading
        }

        viewModel.pesanError.observe(viewLifecycleOwner) { error ->
            if (!error.isNullOrEmpty()) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                viewModel.bersihkanPesan()
            }
        }
    }

    private fun prosesLogin() {
        val identifier = binding.etIdentifier.text?.toString()?.trim() ?: ""
        val password = binding.etPassword.text?.toString()?.trim() ?: ""

        if (identifier.isEmpty()) {
            binding.tilIdentifier.error = getString(R.string.error_empty_identifier)
            return
        } else {
            binding.tilIdentifier.error = null
        }

        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.error_empty_password)
            return
        } else {
            binding.tilPassword.error = null
        }

        val ingatSaya = binding.cbRememberMe.isChecked

        viewModel.login(identifier, password, ingatSaya) { sukses, _ ->
            if (sukses) {
                val role = viewModel.currentUser.value?.role ?: "siswa"
                (activity as? MainActivity)?.navigateToDashboardByRole(role)
            }
        }
    }

    private fun tampilkanDialogLupaPassword() {
        val dialogBinding = DialogLupaPasswordBinding.inflate(layoutInflater)

        // Isi default identifier jika user sudah mengisi di form
        val currentInput = binding.etIdentifier.text?.toString()?.trim() ?: ""
        if (currentInput.isNotEmpty()) {
            dialogBinding.etDialogResetIdentifier.setText(currentInput)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.btn_send_request, null)
            .setNegativeButton(R.string.batal, null)
            .create()

        dialog.setOnShowListener {
            val btnKirim = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btnKirim.setOnClickListener {
                val identifier = dialogBinding.etDialogResetIdentifier.text?.toString()?.trim() ?: ""
                val catatan = dialogBinding.etDialogResetCatatan.text?.toString()?.trim() ?: ""

                if (identifier.isEmpty()) {
                    Toast.makeText(requireContext(), "NIS / NIP / Email wajib diisi", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                viewModel.kirimPermintaanResetPassword(identifier, catatan) { sukses, pesan ->
                    Toast.makeText(requireContext(), pesan, Toast.LENGTH_LONG).show()
                    if (sukses) {
                        dialog.dismiss()
                    }
                }
            }
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
