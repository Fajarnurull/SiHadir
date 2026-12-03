package com.smpn2wanadadi.sihadir.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.smpn2wanadadi.sihadir.data.DataSeed
import com.smpn2wanadadi.sihadir.data.FirebaseRepository
import com.smpn2wanadadi.sihadir.data.SessionManager
import com.smpn2wanadadi.sihadir.model.*
import com.smpn2wanadadi.sihadir.util.DateUtil
import com.smpn2wanadadi.sihadir.util.LocationUtil
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FirebaseRepository()
    val sessionManager = SessionManager(application)

    // Sesi & Profil User
    private val _currentUser = MutableLiveData<User?>()
    val currentUser: LiveData<User?> = _currentUser

    // Pengaturan
    private val _lokasiSekolah = MutableLiveData<LokasiSekolah>()
    val lokasiSekolah: LiveData<LokasiSekolah> = _lokasiSekolah

    private val _profilSekolah = MutableLiveData<ProfilSekolah>()
    val profilSekolah: LiveData<ProfilSekolah> = _profilSekolah

    private val _jamAbsen = MutableLiveData<JamAbsen>()
    val jamAbsen: LiveData<JamAbsen> = _jamAbsen

    // Master Data
    private val _daftarKelas = MutableLiveData<List<Kelas>>()
    val daftarKelas: LiveData<List<Kelas>> = _daftarKelas

    private val _daftarSiswa = MutableLiveData<List<Siswa>>()
    val daftarSiswa: LiveData<List<Siswa>> = _daftarSiswa

    private val _daftarGuru = MutableLiveData<List<GuruPiket>>()
    val daftarGuru: LiveData<List<GuruPiket>> = _daftarGuru

    // Absensi Hari Ini
    private val _absensiHariIni = MutableLiveData<List<Absensi>>()
    val absensiHariIni: LiveData<List<Absensi>> = _absensiHariIni

    private val _absensiSiswaHariIni = MutableLiveData<Absensi?>()
    val absensiSiswaHariIni: LiveData<Absensi?> = _absensiSiswaHariIni

    private val _rekapHariIni = MutableLiveData<RekapAbsensi>()
    val rekapHariIni: LiveData<RekapAbsensi> = _rekapHariIni

    // Permintaan Reset Password
    private val _resetRequests = MutableLiveData<List<ResetPasswordRequest>>()
    val resetRequests: LiveData<List<ResetPasswordRequest>> = _resetRequests

    // Status Lokasi Siswa
    private val _jarakKeSekolah = MutableLiveData<Double>(0.0)
    val jarakKeSekolah: LiveData<Double> = _jarakKeSekolah

    private val _dalamRadius = MutableLiveData<Boolean>(false)
    val dalamRadius: LiveData<Boolean> = _dalamRadius

    // Status Operasi UI
    private val _isLoading = MutableLiveData<Boolean>(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _pesanError = MutableLiveData<String?>()
    val pesanError: LiveData<String?> = _pesanError

    private val _pesanSukses = MutableLiveData<String?>()
    val pesanSukses: LiveData<String?> = _pesanSukses

    init {
        // Jalankan seeding data awal dan muat konfigurasi sekolah
        viewModelScope.launch {
            try {
                DataSeed.inisialisasiDataAwal(com.google.firebase.firestore.FirebaseFirestore.getInstance())
            } catch (_: Exception) {}
            muatPengaturanSekolah()
        }
    }

    fun bersihkanPesan() {
        _pesanError.value = null
        _pesanSukses.value = null
    }

    // === LOGIN & SESI ===

    fun login(identifier: String, kataSandi: String, ingatSaya: Boolean, onSelesai: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        bersihkanPesan()
        viewModelScope.launch {
            try {
                val user = repository.login(identifier, kataSandi)
                _currentUser.value = user

                if (user.role == "admin") {
                    try {
                        DataSeed.inisialisasiDataAwal(com.google.firebase.firestore.FirebaseFirestore.getInstance())
                    } catch (_: Exception) {}
                }
                muatPengaturanSekolah()

                sessionManager.rememberMe = ingatSaya
                sessionManager.savedIdentifier = if (ingatSaya) identifier else ""
                sessionManager.simpanSesi(
                    uid = user.uid,
                    email = user.email,
                    nama = user.nama,
                    role = user.role,
                    kelasId = user.kelasId,
                    nis = user.nis,
                    noHp = user.noHp
                )

                _isLoading.value = false
                onSelesai(true, null)
            } catch (e: Exception) {
                _isLoading.value = false
                val pesan = terjemahkanErrorFirebase(e)
                _pesanError.value = pesan
                onSelesai(false, pesan)
            }
        }
    }

    private fun terjemahkanErrorFirebase(e: Exception): String {
        val msg = e.message ?: return "Login gagal. Silakan coba beberapa saat lagi."
        return when {
            msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
            msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
            msg.contains("provider is disabled", ignoreCase = true) ||
            msg.contains("malformed or has expired", ignoreCase = true) ||
            msg.contains("credential is incorrect", ignoreCase = true) ->
                "Login gagal: Email/Password belum diaktifkan di Firebase Console atau akun belum dibuat. Buka menu Authentication > Sign-in method > aktifkan Email/Password."
            msg.contains("PERMISSION_DENIED", ignoreCase = true) ||
            msg.contains("permission-denied", ignoreCase = true) ->
                "Izin database ditolak. Pastikan Firestore dibuat dalam 'Test mode' atau aturan akses telah disesuaikan."
            msg.contains("API key not valid", ignoreCase = true) ->
                "API Key Firebase belum valid. Pastikan file google-services.json berasal dari proyek Firebase yang aktif."
            msg.contains("network error", ignoreCase = true) ||
            msg.contains("timeout", ignoreCase = true) ->
                "Koneksi internet terputus. Pastikan perangkat terhubung ke internet."
            msg.contains("The email address is badly formatted", ignoreCase = true) ->
                "Format NIS/NIP atau Email tidak valid."
            msg.contains("Kata sandi salah", ignoreCase = true) ||
            msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ->
                "Kata sandi salah atau akun belum sesuai. Silakan periksa kembali."
            else -> msg
        }
    }

    fun muatSesiTersimpan(): Boolean {
        if (sessionManager.isLoggedIn()) {
            val user = User(
                uid = sessionManager.getUid(),
                email = sessionManager.getEmail(),
                nama = sessionManager.getNama(),
                role = sessionManager.getRole(),
                kelasId = sessionManager.getKelasId(),
                nis = sessionManager.getNis(),
                noHp = sessionManager.getNoHp()
            )
            _currentUser.value = user
            return true
        }
        return false
    }

    fun logout() {
        repository.logout()
        sessionManager.clearSession()
        _currentUser.value = null
    }

    fun kirimPermintaanResetPassword(nisOrEmail: String, catatan: String, onResult: (Boolean, String) -> Unit) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val req = ResetPasswordRequest(
                    nisOrEmail = nisOrEmail.trim(),
                    nama = nisOrEmail.trim(),
                    tanggal = DateUtil.getTanggalHariIni(),
                    jam = DateUtil.getJamSekarang(),
                    catatan = catatan.trim(),
                    status = "Pending"
                )
                repository.kirimPermintaanResetPassword(req)
                _isLoading.value = false
                onResult(true, "Permintaan reset password berhasil dikirim ke Admin.")
            } catch (e: Exception) {
                _isLoading.value = false
                onResult(false, e.message ?: "Gagal mengirim permintaan.")
            }
        }
    }

    // === PENGATURAN SEKOLAH & LOKASI ===

    fun muatPengaturanSekolah() {
        viewModelScope.launch {
            try {
                _lokasiSekolah.value = repository.getLokasiSekolah()
                _profilSekolah.value = repository.getProfilSekolah()
                val loadedJam = repository.getJamAbsen()
                // Jika sebelumnya tersimpan jam uji coba 00:00 - 23:59, langsung kembalikan ke jam asli sekolah (14:00 - 16:00)
                if (loadedJam.jamPulangMulai == "00:00" && loadedJam.jamPulangTutup == "23:59") {
                    val jamAsli = loadedJam.copy(jamPulangMulai = "14:00", jamPulangTutup = "16:00")
                    repository.simpanJamAbsen(jamAsli)
                    _jamAbsen.value = jamAsli
                } else {
                    _jamAbsen.value = loadedJam
                }
            } catch (_: Exception) {}
        }
    }

    fun simpanLokasiSekolah(lokasi: LokasiSekolah, onResult: (Boolean, String) -> Unit) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                repository.simpanLokasiSekolah(lokasi)
                _lokasiSekolah.value = lokasi
                _isLoading.value = false
                onResult(true, "Lokasi sekolah berhasil diperbarui.")
            } catch (e: Exception) {
                _isLoading.value = false
                onResult(false, e.message ?: "Gagal memperbarui lokasi.")
            }
        }
    }

    fun simpanProfilSekolah(profil: ProfilSekolah, onResult: (Boolean, String) -> Unit) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                repository.simpanProfilSekolah(profil)
                _profilSekolah.value = profil
                _isLoading.value = false
                onResult(true, "Profil sekolah berhasil diperbarui.")
            } catch (e: Exception) {
                _isLoading.value = false
                onResult(false, e.message ?: "Gagal memperbarui profil sekolah.")
            }
        }
    }

    fun simpanJamAbsen(jam: JamAbsen, onResult: (Boolean, String) -> Unit) {
        // Validasi urutan waktu: masuk mulai < batas tepat waktu < tutup masuk, pulang mulai < pulang tutup
        if (!DateUtil.waktuSebelum(jam.jamMasukMulai, jam.jamBatasTepatWaktu)) {
            onResult(false, "Jam mulai masuk harus lebih awal dari batas jam tepat waktu.")
            return
        }
        if (!DateUtil.waktuSebelum(jam.jamBatasTepatWaktu, jam.jamMasukTutup)) {
            onResult(false, "Batas tepat waktu harus lebih awal dari jam tutup masuk.")
            return
        }
        if (!DateUtil.waktuSebelum(jam.jamPulangMulai, jam.jamPulangTutup)) {
            onResult(false, "Jam mulai pulang harus lebih awal dari jam tutup pulang.")
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            try {
                repository.simpanJamAbsen(jam)
                _jamAbsen.value = jam
                _isLoading.value = false
                onResult(true, "Pengaturan jam absen berhasil disimpan.")
            } catch (e: Exception) {
                _isLoading.value = false
                onResult(false, e.message ?: "Gagal menyimpan jam absen.")
            }
        }
    }

    // === MASTER DATA ===

    fun muatDaftarKelas() {
        viewModelScope.launch {
            try {
                _daftarKelas.value = repository.getDaftarKelas()
            } catch (_: Exception) {}
        }
    }

    fun simpanKelas(kelas: Kelas, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.simpanKelas(kelas)
                muatDaftarKelas()
                onResult(true, "Data kelas berhasil disimpan.")
            } catch (e: Exception) {
                onResult(false, e.message ?: "Gagal menyimpan data kelas.")
            }
        }
    }

    fun hapusKelas(kelasId: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.hapusKelas(kelasId)
                muatDaftarKelas()
                onResult(true, "Data kelas berhasil dihapus.")
            } catch (e: Exception) {
                onResult(false, e.message ?: "Gagal menghapus kelas.")
            }
        }
    }

    fun muatDaftarSiswa(kelasId: String? = null) {
        viewModelScope.launch {
            try {
                _daftarSiswa.value = repository.getDaftarSiswa(kelasId)
            } catch (_: Exception) {}
        }
    }

    fun simpanSiswa(siswa: Siswa, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.simpanSiswa(siswa)
                muatDaftarSiswa(siswa.kelasId.ifEmpty { null })
                onResult(true, "Data siswa berhasil disimpan.")
            } catch (e: Exception) {
                onResult(false, e.message ?: "Gagal menyimpan data siswa.")
            }
        }
    }

    fun sinkronisasiSiswaDariPdf(onResult: (Boolean, String) -> Unit) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                repository.sinkronisasiSiswaDariPdf()
                muatDaftarSiswa()
                _isLoading.value = false
                onResult(true, "Berhasil menyinkronkan 216 data siswa resmi dari lampiran presensi.")
            } catch (e: Exception) {
                _isLoading.value = false
                onResult(false, e.message ?: "Gagal menyinkronkan data siswa.")
            }
        }
    }

    fun hapusSiswa(siswaId: String, kelasId: String? = null, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.hapusSiswa(siswaId)
                muatDaftarSiswa(kelasId)
                onResult(true, "Data siswa berhasil dihapus.")
            } catch (e: Exception) {
                onResult(false, e.message ?: "Gagal menghapus siswa.")
            }
        }
    }

    fun muatDaftarGuruPiket() {
        viewModelScope.launch {
            try {
                _daftarGuru.value = repository.getDaftarGuruPiket()
            } catch (_: Exception) {}
        }
    }

    fun simpanGuruPiket(guru: GuruPiket, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.simpanGuruPiket(guru)
                muatDaftarGuruPiket()
                onResult(true, "Data guru piket berhasil disimpan.")
            } catch (e: Exception) {
                onResult(false, e.message ?: "Gagal menyimpan guru piket.")
            }
        }
    }

    fun hapusGuruPiket(id: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.hapusGuruPiket(id)
                muatDaftarGuruPiket()
                onResult(true, "Data guru piket berhasil dihapus.")
            } catch (e: Exception) {
                onResult(false, e.message ?: "Gagal menghapus guru piket.")
            }
        }
    }

    fun muatResetPasswordRequests() {
        viewModelScope.launch {
            try {
                _resetRequests.value = repository.getDaftarResetPasswordRequests()
            } catch (_: Exception) {}
        }
    }

    fun selesaikanResetPasswordRequest(id: String) {
        viewModelScope.launch {
            try {
                repository.selesaikanResetPasswordRequest(id)
                muatResetPasswordRequests()
            } catch (_: Exception) {}
        }
    }

    // === LOKASI & GPS TRACKING ===

    fun updateLokasiUser(userLat: Double, userLon: Double) {
        val targetLokasi = _lokasiSekolah.value ?: LokasiSekolah()
        val jarak = LocationUtil.hitungJarak(
            userLat, userLon,
            targetLokasi.latitude, targetLokasi.longitude
        )
        _jarakKeSekolah.value = jarak
        _dalamRadius.value = targetLokasi.modeBebasLokasi || (jarak <= targetLokasi.radius)
    }

    /**
     * Memperbarui titik koordinat sekolah ke lokasi GPS pengguna saat ini secara instan,
     * sehingga pengguna yang sedang berada di luar sekolah dapat langsung presensi.
     */
    fun setLokasiKePosisiSekarang(lat: Double, lon: Double, onResult: (Boolean, String) -> Unit) {
        val current = _lokasiSekolah.value ?: LokasiSekolah()
        val updated = current.copy(
            latitude = lat,
            longitude = lon,
            alamatSekolah = "Titik GPS Saat Ini (${String.format(java.util.Locale.US, "%.5f, %.5f", lat, lon)})"
        )
        simpanLokasiSekolah(updated) { sukses, pesan ->
            if (sukses) {
                updateLokasiUser(lat, lon)
            }
            onResult(sukses, pesan)
        }
    }

    /**
     * Mengaktifkan atau menonaktifkan Mode Bebas Lokasi (Bypass Radius).
     * Jika aktif, presensi dapat dilakukan dari lokasi manapun tanpa ditolak jarak.
     */
    fun toggleModeBebasLokasi(aktif: Boolean, onResult: (Boolean, String) -> Unit) {
        val current = _lokasiSekolah.value ?: LokasiSekolah()
        val updated = current.copy(modeBebasLokasi = aktif)
        simpanLokasiSekolah(updated) { sukses, pesan ->
            if (sukses) {
                _dalamRadius.value = aktif || ((_jarakKeSekolah.value ?: 999.0) <= updated.radius)
            }
            onResult(sukses, pesan)
        }
    }

    // === PRESENSI & ABSENSI SISWA ===

    fun muatAbsensiSiswaHariIni(siswaId: String) {
        val tgl = DateUtil.getTanggalHariIni()
        viewModelScope.launch {
            try {
                _absensiSiswaHariIni.value = repository.getAbsensiSiswaHariIni(tgl, siswaId)
            } catch (_: Exception) {}
        }
    }

    fun muatAbsensiHariIniSemua(kelasId: String? = null) {
        val tgl = DateUtil.getTanggalHariIni()
        viewModelScope.launch {
            try {
                val list = repository.getAbsensiHariIni(tgl, kelasId)
                _absensiHariIni.value = list

                // Hitung rekap
                val semuaSiswa = repository.getDaftarSiswa(kelasId)
                val totalSiswa = semuaSiswa.size
                var hadir = 0
                var terlambat = 0
                var izin = 0
                var sakit = 0
                var alpa = 0

                val absensiMap = list.associateBy { it.siswaId }
                for (s in semuaSiswa) {
                    val abs = absensiMap[s.nis] ?: absensiMap[s.siswaId]
                    when (abs?.status) {
                        "Hadir" -> hadir++
                        "Terlambat" -> terlambat++
                        "Izin" -> izin++
                        "Sakit" -> sakit++
                        "Alpa" -> alpa++
                        else -> {
                            // Belum absen
                        }
                    }
                }
                val belumAbsen = totalSiswa - (hadir + terlambat + izin + sakit + alpa)

                _rekapHariIni.value = RekapAbsensi(
                    totalSiswa = totalSiswa,
                    totalHadir = hadir,
                    totalTerlambat = terlambat,
                    totalIzin = izin,
                    totalSakit = sakit,
                    totalAlpa = alpa,
                    totalBelumAbsen = belumAbsen.coerceAtLeast(0)
                )
            } catch (_: Exception) {}
        }
    }

    /**
     * Melakukan Absen Masuk untuk Siswa.
     * Mengikuti aturan otomatis:
     * - Cek radius lokasi
     * - Sebelum jamMasukMulai: ditolak
     * - Antara jamMasukMulai s.d. jamBatasTepatWaktu: status "Hadir"
     * - Setelah jamBatasTepatWaktu s.d. jamMasukTutup: status "Terlambat"
     * - Setelah jamMasukTutup: ditolak (harus lapor Guru Piket)
     */
    fun lakukanAbsenMasuk(
        userLat: Double,
        userLon: Double,
        selfieBitmap: Bitmap?,
        onResult: (Boolean, String) -> Unit
    ) {
        val user = _currentUser.value ?: run {
            onResult(false, "Pengguna belum login.")
            return
        }
        val targetLokasi = _lokasiSekolah.value ?: LokasiSekolah()
        val jarak = LocationUtil.hitungJarak(userLat, userLon, targetLokasi.latitude, targetLokasi.longitude)
        if (!targetLokasi.modeBebasLokasi && jarak > targetLokasi.radius) {
            val jarakFormat = LocationUtil.formatJarak(jarak)
            onResult(false, "Anda berada di luar radius sekolah ($jarakFormat). Presensi ditolak.")
            return
        }

        val jam = _jamAbsen.value ?: JamAbsen()
        if (jam.isLiburSekolah) {
            onResult(false, "Hari ini presensi dinonaktifkan / libur sekolah (${jam.keteranganLibur.ifEmpty { "Presensi OFF" }}).")
            return
        }

        val jamMenitSekarang = DateUtil.getJamMenitSekarang()

        if (DateUtil.waktuSebelum(jamMenitSekarang, jam.jamMasukMulai)) {
            onResult(false, "Presensi dibuka pukul ${jam.jamMasukMulai}.")
            return
        }

        val batasTepatWaktu = jam.jamBatasTepatWaktu.ifEmpty { "07:00" }
        val status = when {
            DateUtil.waktuSebelumAtauSama(jamMenitSekarang, batasTepatWaktu) -> "Hadir"
            DateUtil.waktuSebelumAtauSama(jamMenitSekarang, jam.jamMasukTutup) -> "Terlambat"
            else -> {
                onResult(false, "Presensi masuk telah ditutup pukul ${jam.jamMasukTutup}. Silakan melapor ke Guru Piket.")
                return
            }
        }

        val keteranganOtomatis = if (status == "Terlambat") {
            "Terlambat masuk pukul $jamMenitSekarang (lewat pukul $batasTepatWaktu)"
        } else {
            ""
        }

        _isLoading.value = true
        viewModelScope.launch {
            try {
                val tgl = DateUtil.getTanggalHariIni()
                val siswaId = user.nis.ifEmpty { user.uid }
                var fotoUrl = ""

                if (selfieBitmap != null) {
                    fotoUrl = repository.uploadFoto(selfieBitmap, "masuk_${tgl}_${siswaId}")
                }

                val docId = "${tgl}_${siswaId}"
                val absensi = Absensi(
                    absensiId = docId,
                    siswaId = siswaId,
                    nama = user.nama,
                    kelasId = user.kelasId,
                    tanggal = tgl,
                    jamMasuk = DateUtil.getJamSekarang(),
                    status = status,
                    keterangan = keteranganOtomatis,
                    latitudeMasuk = userLat,
                    longitudeMasuk = userLon,
                    dalamRadius = true,
                    fotoMasukUrl = fotoUrl,
                    uid = user.uid
                )
                repository.simpanAbsenMasuk(absensi)
                _absensiSiswaHariIni.value = absensi
                _isLoading.value = false
                val pesanStatus = if (status == "Terlambat") {
                    "Absen masuk berhasil dengan status: Terlambat ($keteranganOtomatis)."
                } else {
                    "Absen masuk berhasil dengan status: Hadir tepat waktu."
                }
                onResult(true, pesanStatus)
            } catch (e: Exception) {
                _isLoading.value = false
                onResult(false, e.message ?: "Gagal menyimpan presensi.")
            }
        }
    }

    /**
     * Melakukan Absen Pulang untuk Siswa.
     * Dapat dilakukan di antara rentang jamPulangMulai s.d. jamPulangTutup.
     * Jika siswa belum absen masuk di pagi hari, tetap dapat melakukan absen pulang secara aman.
     */
    fun lakukanAbsenPulang(
        userLat: Double,
        userLon: Double,
        selfieBitmap: Bitmap?,
        onResult: (Boolean, String) -> Unit
    ) {
        val user = _currentUser.value ?: run {
            onResult(false, "Pengguna belum login.")
            return
        }

        val tgl = DateUtil.getTanggalHariIni()
        val siswaId = user.nis.ifEmpty { user.uid }
        val docId = "${tgl}_${siswaId}"

        val absensiHariIni = _absensiSiswaHariIni.value
        if (absensiHariIni != null && absensiHariIni.jamPulang.isNotEmpty()) {
            onResult(false, "Anda sudah melakukan absen pulang hari ini pukul ${absensiHariIni.jamPulang}.")
            return
        }

        val targetLokasi = _lokasiSekolah.value ?: LokasiSekolah()
        val latToUse = if (userLat == 0.0 && targetLokasi.modeBebasLokasi) targetLokasi.latitude else userLat
        val lonToUse = if (userLon == 0.0 && targetLokasi.modeBebasLokasi) targetLokasi.longitude else userLon
        val jarak = LocationUtil.hitungJarak(latToUse, lonToUse, targetLokasi.latitude, targetLokasi.longitude)
        if (!targetLokasi.modeBebasLokasi && jarak > targetLokasi.radius) {
            val jarakFormat = LocationUtil.formatJarak(jarak)
            onResult(false, "Anda berada di luar radius sekolah ($jarakFormat). Presensi pulang ditolak.")
            return
        }

        val jam = _jamAbsen.value ?: JamAbsen()
        if (jam.isLiburSekolah) {
            onResult(false, "Hari ini presensi dinonaktifkan / libur sekolah (${jam.keteranganLibur.ifEmpty { "Presensi OFF" }}).")
            return
        }

        val jamMenitSekarang = DateUtil.getJamMenitSekarang()

        if (DateUtil.waktuSebelum(jamMenitSekarang, jam.jamPulangMulai)) {
            onResult(false, "Absen pulang baru dibuka pukul ${jam.jamPulangMulai}.")
            return
        }

        if (DateUtil.waktuSesudah(jamMenitSekarang, jam.jamPulangTutup)) {
            onResult(false, "Batas absen pulang telah berakhir pada pukul ${jam.jamPulangTutup}.")
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            try {
                var fotoUrl = ""
                if (selfieBitmap != null) {
                    fotoUrl = repository.uploadFoto(selfieBitmap, "pulang_${tgl}_${siswaId}")
                }

                val jamPulang = DateUtil.getJamSekarang()
                val targetDocId = if (!absensiHariIni?.absensiId.isNullOrEmpty()) absensiHariIni!!.absensiId else docId

                val targetAbsensi = absensiHariIni ?: Absensi(
                    absensiId = targetDocId,
                    siswaId = siswaId,
                    nama = user.nama,
                    kelasId = user.kelasId,
                    namaKelas = user.kelasId,
                    tanggal = tgl,
                    jamMasuk = "-",
                    status = "Hadir",
                    keterangan = "Absen Pulang Langsung",
                    latitudeMasuk = latToUse,
                    longitudeMasuk = lonToUse,
                    dalamRadius = true,
                    uid = user.uid
                )

                repository.simpanAbsenPulang(
                    absensiId = targetDocId,
                    jamPulang = jamPulang,
                    lat = latToUse,
                    lon = lonToUse,
                    fotoPulangUrl = fotoUrl,
                    fallbackAbsensi = targetAbsensi
                )

                val updatedAbsensi = targetAbsensi.copy(
                    absensiId = targetDocId,
                    jamPulang = jamPulang,
                    latitudePulang = latToUse,
                    longitudePulang = lonToUse,
                    fotoPulangUrl = fotoUrl
                )
                _absensiSiswaHariIni.value = updatedAbsensi
                _isLoading.value = false
                onResult(true, "Absen pulang berhasil dicatat pukul $jamPulang.")
            } catch (e: Exception) {
                _isLoading.value = false
                onResult(false, e.message ?: "Gagal menyimpan presensi pulang.")
            }
        }
    }

    /**
     * Mencatat izin atau sakit (oleh Guru Piket untuk siswa manapun, atau oleh Siswa untuk dirinya).
     */
    fun ajukanIzinSakit(
        siswa: Siswa,
        status: String, // "Izin" atau "Sakit"
        keterangan: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (keterangan.trim().isEmpty()) {
            onResult(false, "Keterangan wajib diisi.")
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            try {
                val tgl = DateUtil.getTanggalHariIni()
                val absensi = Absensi(
                    siswaId = siswa.nis.ifEmpty { siswa.siswaId },
                    nama = siswa.nama,
                    kelasId = siswa.kelasId,
                    namaKelas = siswa.namaKelas,
                    tanggal = tgl,
                    jamMasuk = "-",
                    jamPulang = "-",
                    status = status,
                    keterangan = keterangan.trim(),
                    dalamRadius = true,
                    uid = siswa.uid
                )
                repository.catatIzinSakit(absensi)
                _isLoading.value = false
                onResult(true, "Presensi $status untuk ${siswa.nama} berhasil dicatat.")
            } catch (e: Exception) {
                _isLoading.value = false
                onResult(false, e.message ?: "Gagal mencatat izin/sakit.")
            }
        }
    }

    // Ubah profil & password
    fun updateProfilUser(nama: String, noHp: String, onResult: (Boolean, String) -> Unit) {
        val user = _currentUser.value ?: return
        val updated = user.copy(nama = nama.trim(), noHp = noHp.trim())
        viewModelScope.launch {
            try {
                repository.updateProfilUser(updated)
                _currentUser.value = updated
                sessionManager.simpanSesi(
                    uid = updated.uid,
                    email = updated.email,
                    nama = updated.nama,
                    role = updated.role,
                    kelasId = updated.kelasId,
                    nis = updated.nis,
                    noHp = updated.noHp
                )
                onResult(true, "Profil berhasil diperbarui.")
            } catch (e: Exception) {
                onResult(false, e.message ?: "Gagal memperbarui profil.")
            }
        }
    }

    fun ubahKataSandi(kataSandiBaru: String, onResult: (Boolean, String) -> Unit) {
        if (kataSandiBaru.length < 6) {
            onResult(false, "Kata sandi minimal 6 karakter.")
            return
        }
        viewModelScope.launch {
            try {
                repository.ubahKataSandi(kataSandiBaru)
                onResult(true, "Kata sandi berhasil diubah.")
            } catch (e: Exception) {
                onResult(false, e.message ?: "Gagal mengubah kata sandi.")
            }
        }
    }
}
