package com.smpn2wanadadi.sihadir.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.smpn2wanadadi.sihadir.BuildConfig
import com.smpn2wanadadi.sihadir.MainActivity
import com.smpn2wanadadi.sihadir.databinding.FragmentSplashBinding
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.root)

        // Tampilkan versi aplikasi dan copyright
        binding.tvVersion.text = "SiHadir V${BuildConfig.VERSION_NAME}"
        binding.tvCopyright.text = getString(com.smpn2wanadadi.sihadir.R.string.app_copyright)

        // Cek sesi login otomatis setelah 1.5 detik
        Handler(Looper.getMainLooper()).postDelayed({
            if (!isAdded) return@postDelayed
            val activity = activity as? MainActivity ?: return@postDelayed

            if (viewModel.muatSesiTersimpan()) {
                val user = viewModel.currentUser.value
                val role = user?.role ?: "siswa"
                activity.navigateToDashboardByRole(role)
            } else {
                activity.navigateTo(LoginFragment(), addToBackStack = false)
            }
        }, 1500)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
