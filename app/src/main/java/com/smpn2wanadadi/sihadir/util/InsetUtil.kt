package com.smpn2wanadadi.sihadir.util

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * Utilitas untuk menangani Window Insets sistem (Edge-to-Edge pada Android 15 / targetSdk 35+).
 * Memastikan toolbar, header, dan elemen atas tidak bertabrakan dengan status bar / notch perangkat.
 */
object InsetUtil {

    /**
     * Menambahkan padding atas otomatis sesuai tinggi Status Bar sistem.
     */
    fun applyStatusBarPadding(view: View) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val statusBars = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            windowInsets
        }
        if (view.isAttachedToWindow) {
            ViewCompat.requestApplyInsets(view)
        } else {
            view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    ViewCompat.requestApplyInsets(v)
                }
                override fun onViewDetachedFromWindow(v: View) {}
            })
        }
    }

    /**
     * Menambahkan padding bawah otomatis sesuai tinggi Navigation Bar sistem.
     */
    fun applyNavigationBarPadding(view: View) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val navBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.updatePadding(bottom = navBars.bottom)
            windowInsets
        }
        if (view.isAttachedToWindow) {
            ViewCompat.requestApplyInsets(view)
        }
    }
}
