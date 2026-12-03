package com.smpn2wanadadi.sihadir.data

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sihadir_session", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_REMEMBER_ME = "remember_me"
        private const val KEY_UID = "uid"
        private const val KEY_EMAIL = "email"
        private const val KEY_IDENTIFIER = "identifier"
        private const val KEY_NAMA = "nama"
        private const val KEY_ROLE = "role"
        private const val KEY_KELAS_ID = "kelas_id"
        private const val KEY_NIS = "nis"
        private const val KEY_NO_HP = "no_hp"
    }

    var rememberMe: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER_ME, false)
        set(value) = prefs.edit().putBoolean(KEY_REMEMBER_ME, value).apply()

    var savedIdentifier: String
        get() = prefs.getString(KEY_IDENTIFIER, "") ?: ""
        set(value) = prefs.edit().putString(KEY_IDENTIFIER, value).apply()

    fun simpanSesi(
        uid: String,
        email: String,
        nama: String,
        role: String,
        kelasId: String = "",
        nis: String = "",
        noHp: String = ""
    ) {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_UID, uid)
            .putString(KEY_EMAIL, email)
            .putString(KEY_NAMA, nama)
            .putString(KEY_ROLE, role)
            .putString(KEY_KELAS_ID, kelasId)
            .putString(KEY_NIS, nis)
            .putString(KEY_NO_HP, noHp)
            .apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    fun getUid(): String = prefs.getString(KEY_UID, "") ?: ""
    fun getEmail(): String = prefs.getString(KEY_EMAIL, "") ?: ""
    fun getNama(): String = prefs.getString(KEY_NAMA, "") ?: ""
    fun getRole(): String = prefs.getString(KEY_ROLE, "") ?: ""
    fun getKelasId(): String = prefs.getString(KEY_KELAS_ID, "") ?: ""
    fun getNis(): String = prefs.getString(KEY_NIS, "") ?: ""
    fun getNoHp(): String = prefs.getString(KEY_NO_HP, "") ?: ""

    fun clearSession() {
        val keepRemember = rememberMe
        val keepIdentifier = savedIdentifier
        prefs.edit().clear().apply()
        if (keepRemember) {
            rememberMe = true
            savedIdentifier = keepIdentifier
        }
    }
}
