package com.smpn2wanadadi.sihadir

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.smpn2wanadadi.sihadir.databinding.ActivityMainBinding
import com.smpn2wanadadi.sihadir.ui.LoginFragment
import com.smpn2wanadadi.sihadir.ui.SplashFragment
import com.smpn2wanadadi.sihadir.ui.admin.AdminDashboardFragment
import com.smpn2wanadadi.sihadir.ui.guru.GuruDashboardFragment
import com.smpn2wanadadi.sihadir.ui.siswa.SiswaDashboardFragment
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()

    private val inactivityHandler = Handler(Looper.getMainLooper())
    private var lastActiveTime: Long = System.currentTimeMillis()

    companion object {
        // Otomatis logout ketika tidak digunakan selama 10 menit (600.000 ms)
        private const val INACTIVITY_TIMEOUT_MS = 10 * 60 * 1000L
    }

    private val inactivityRunnable = Runnable {
        pemicuOtomatisLogout()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Pastikan insets diteruskan ke fragment anak secara presisi
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.fragmentContainer) { _, insets ->
            insets
        }

        // Pantau status login untuk mengatur timer tidak aktif
        viewModel.currentUser.observe(this) { user ->
            if (user != null) {
                resetInactivityTimer()
            } else {
                inactivityHandler.removeCallbacks(inactivityRunnable)
            }
        }

        if (savedInstanceState == null) {
            navigateTo(SplashFragment(), addToBackStack = false)
        }
    }

    /**
     * Dijalankan setiap kali ada interaksi sentuhan atau input dari pengguna.
     */
    override fun onUserInteraction() {
        super.onUserInteraction()
        if (viewModel.currentUser.value != null) {
            resetInactivityTimer()
        }
    }

    override fun onResume() {
        super.onResume()
        if (viewModel.currentUser.value != null) {
            val selisih = System.currentTimeMillis() - lastActiveTime
            if (selisih >= INACTIVITY_TIMEOUT_MS) {
                pemicuOtomatisLogout()
            } else {
                resetInactivityTimer()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        lastActiveTime = System.currentTimeMillis()
        inactivityHandler.removeCallbacks(inactivityRunnable)
    }

    private fun resetInactivityTimer() {
        lastActiveTime = System.currentTimeMillis()
        inactivityHandler.removeCallbacks(inactivityRunnable)
        if (viewModel.currentUser.value != null) {
            inactivityHandler.postDelayed(inactivityRunnable, INACTIVITY_TIMEOUT_MS)
        }
    }

    /**
     * Mengeksekusi logout otomatis saat aplikasi tidak digunakan melampaui batas waktu.
     */
    private fun pemicuOtomatisLogout() {
        if (isFinishing || isDestroyed) return

        if (viewModel.currentUser.value != null) {
            viewModel.logout()
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            navigateTo(LoginFragment(), addToBackStack = false)
            Toast.makeText(
                this,
                "Sesi Anda telah berakhir otomatis karena tidak ada aktivitas selama 10 menit.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    /**
     * Navigasi antar Fragment tanpa menggunakan XML Navigation Graph.
     */
    fun navigateTo(fragment: Fragment, addToBackStack: Boolean = true) {
        val transaction = supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)

        if (addToBackStack) {
            transaction.addToBackStack(null)
        }
        transaction.commit()
    }

    /**
     * Mengarahkan pengguna langsung ke Dashboard sesuai dengan peran (role).
     */
    fun navigateToDashboardByRole(role: String) {
        // Bersihkan seluruh backstack saat kembali ke dashboard
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)

        val targetFragment: Fragment = when (role.lowercase()) {
            "admin" -> AdminDashboardFragment()
            "guru" -> GuruDashboardFragment()
            else -> SiswaDashboardFragment()
        }

        navigateTo(targetFragment, addToBackStack = false)
    }
}
