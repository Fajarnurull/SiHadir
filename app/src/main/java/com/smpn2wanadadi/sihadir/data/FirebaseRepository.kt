package com.smpn2wanadadi.sihadir.data

import android.graphics.Bitmap
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.smpn2wanadadi.sihadir.model.*
import com.smpn2wanadadi.sihadir.util.DateUtil
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream

class FirebaseRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {

    // === AUTENTIKASI ===

    /**
     * Memproses login menggunakan NIS / NIP / Email.
     * NIS/NIP otomatis diubah menjadi format email domain sekolah.
     */
    suspend fun login(identifier: String, kataSandi: String): User {
        val cleanIdentifier = identifier.trim()
        val email = when {
            cleanIdentifier.contains("@") -> cleanIdentifier
            cleanIdentifier.all { it.isDigit() } -> "$cleanIdentifier@smpn2wanadadi.sch.id"
            else -> "$cleanIdentifier@smpn2wanadadi.sch.id"
        }

        // Autentikasi ke Firebase Authentication.
        // Jika akun belum terdaftar di Firebase Console, otomatis didaftarkan melalui Firebase Auth.
        val authResult = try {
            auth.signInWithEmailAndPassword(email, kataSandi).await()
        } catch (e: Exception) {
            val errMsg = e.message ?: ""
            val isNotFound = e is com.google.firebase.auth.FirebaseAuthInvalidUserException ||
                    e is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException ||
                    errMsg.contains("user-not-found", ignoreCase = true) ||
                    errMsg.contains("no user record", ignoreCase = true) ||
                    errMsg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
                    errMsg.contains("credential is incorrect", ignoreCase = true) ||
                    errMsg.contains("incorrect, malformed or has expired", ignoreCase = true)

            if (isNotFound) {
                try {
                    // Daftarkan akun baru ke Firebase Authentication (minimal 6 karakter)
                    val passToUse = if (kataSandi.length < 6) kataSandi.padEnd(6, '0') else kataSandi
                    auth.createUserWithEmailAndPassword(email, passToUse).await()
                } catch (createEx: Exception) {
                    val createMsg = createEx.message ?: ""
                    if (createEx is com.google.firebase.auth.FirebaseAuthUserCollisionException ||
                        createMsg.contains("email-already-in-use", ignoreCase = true)
                    ) {
                        throw Exception("Kata sandi salah. Silakan periksa kembali kata sandi Anda.")
                    } else {
                        throw createEx
                    }
                }
            } else {
                throw e
            }
        }

        val firebaseUser = authResult.user ?: throw Exception("Gagal mendapatkan akun pengguna dari Firebase")
        val uid = firebaseUser.uid

        // Ambil atau buat profil pengguna di koleksi Firestore 'users/{uid}'
        val userDoc = db.collection("users").document(uid).get().await()
        return if (userDoc.exists()) {
            userDoc.toObject(User::class.java) ?: User(uid = uid, email = email, role = "siswa")
        } else {
            // Tentukan role dasar
            val role = when {
                email.contains("admin") -> "admin"
                email.contains("piket") || email.contains("guru") || (cleanIdentifier.length >= 16 && cleanIdentifier.all { it.isDigit() }) -> "guru"
                else -> "siswa"
            }

            var namaUser = cleanIdentifier
            var kelasId = ""
            var nis = ""

            if (role == "admin") {
                namaUser = "Administrator SMPN 2 Wanadadi"
            } else if (role == "guru") {
                // Cari nama dari koleksi guruPiket jika ada
                try {
                    val guruDocs = db.collection("guruPiket").get().await()
                    val matchGuru = guruDocs.toObjects(GuruPiket::class.java).firstOrNull {
                        it.nip == cleanIdentifier || it.email.equals(email, ignoreCase = true)
                    }
                    if (matchGuru != null) {
                        namaUser = matchGuru.nama
                    } else {
                        namaUser = "Guru Piket ($cleanIdentifier)"
                    }
                } catch (_: Exception) {}
            } else {
                // Role siswa: hubungkan dengan data siswa yang sudah ada (bisa NIS 4 digit atau NISN 10 digit)
                nis = if (cleanIdentifier.all { it.isDigit() }) cleanIdentifier else ""
                if (nis.isNotEmpty()) {
                    try {
                        var siswaDoc = db.collection("siswa").document(nis).get().await()
                        if (!siswaDoc.exists()) {
                            val q = db.collection("siswa").whereEqualTo("nisn", nis).limit(1).get().await()
                            if (!q.isEmpty) {
                                siswaDoc = q.documents[0]
                            }
                        }
                        if (siswaDoc.exists()) {
                            val siswaObj = siswaDoc.toObject(Siswa::class.java)
                            if (siswaObj != null) {
                                namaUser = siswaObj.nama
                                kelasId = siswaObj.kelasId
                                nis = siswaObj.nis
                                db.collection("siswa").document(siswaObj.siswaId).update("uid", uid).await()
                            }
                        } else {
                            val seedMatch = DataSeed.generateSemuaSiswa().firstOrNull { it.nis == nis || it.nisn == nis }
                            if (seedMatch != null) {
                                namaUser = seedMatch.nama
                                kelasId = seedMatch.kelasId
                                nis = seedMatch.nis
                            }
                        }
                    } catch (_: Exception) {}
                }
            }

            val newUser = User(
                uid = uid,
                email = email,
                nama = namaUser,
                role = role,
                kelasId = kelasId,
                nis = nis
            )
            db.collection("users").document(uid).set(newUser).await()
            newUser
        }
    }


    fun logout() {
        auth.signOut()
    }

    fun getCurrentUid(): String? = auth.currentUser?.uid

    suspend fun getProfilUser(uid: String): User? {
        val doc = db.collection("users").document(uid).get().await()
        return if (doc.exists()) doc.toObject(User::class.java) else null
    }

    suspend fun updateProfilUser(user: User) {
        db.collection("users").document(user.uid).set(user).await()
    }

    suspend fun ubahKataSandi(kataSandiBaru: String) {
        val currentUser = auth.currentUser ?: throw Exception("Sesi pengguna tidak ditemukan")
        currentUser.updatePassword(kataSandiBaru).await()
    }

    // === PENGATURAN ===

    suspend fun getLokasiSekolah(): LokasiSekolah {
        val doc = db.collection("pengaturan").document("lokasiSekolah").get().await()
        return if (doc.exists()) doc.toObject(LokasiSekolah::class.java) ?: LokasiSekolah() else LokasiSekolah()
    }

    suspend fun simpanLokasiSekolah(lokasi: LokasiSekolah) {
        db.collection("pengaturan").document("lokasiSekolah").set(lokasi).await()
    }

    suspend fun getProfilSekolah(): ProfilSekolah {
        val doc = db.collection("pengaturan").document("sekolah").get().await()
        return if (doc.exists()) doc.toObject(ProfilSekolah::class.java) ?: ProfilSekolah() else ProfilSekolah()
    }

    suspend fun simpanProfilSekolah(profil: ProfilSekolah) {
        db.collection("pengaturan").document("sekolah").set(profil).await()
    }

    suspend fun getJamAbsen(): JamAbsen {
        val doc = db.collection("pengaturan").document("jamAbsen").get().await()
        return if (doc.exists()) doc.toObject(JamAbsen::class.java) ?: JamAbsen() else JamAbsen()
    }

    suspend fun simpanJamAbsen(jam: JamAbsen) {
        db.collection("pengaturan").document("jamAbsen").set(jam).await()
    }

    // === MASTER DATA KELAS ===

    suspend fun getDaftarKelas(): List<Kelas> {
        val snapshot = db.collection("kelas").get().await()
        return snapshot.toObjects(Kelas::class.java).sortedBy { it.kelasId }
    }

    suspend fun simpanKelas(kelas: Kelas) {
        db.collection("kelas").document(kelas.kelasId).set(kelas).await()
    }

    suspend fun hapusKelas(kelasId: String) {
        db.collection("kelas").document(kelasId).delete().await()
    }

    // === MASTER DATA SISWA ===

    suspend fun getDaftarSiswa(kelasId: String? = null): List<Siswa> {
        return try {
            val query = if (kelasId.isNullOrEmpty()) {
                db.collection("siswa")
            } else {
                db.collection("siswa").whereEqualTo("kelasId", kelasId)
            }
            val snapshot = query.get().await()
            val list = snapshot.toObjects(Siswa::class.java).sortedBy { it.nis }
            val minExpected = if (kelasId.isNullOrEmpty()) 216 else 28
            if (list.size < minExpected) {
                // Lengkapi data agar setiap kelas sesuai data siswa riil lampiran presensi (216 siswa)
                val seed = DataSeed.generateSemuaSiswa()
                val mapSiswa = list.associateBy { it.nis }.toMutableMap()
                for (s in seed) {
                    if (!mapSiswa.containsKey(s.nis)) {
                        mapSiswa[s.nis] = s
                    }
                }
                val merged = mapSiswa.values.toList()
                if (kelasId.isNullOrEmpty()) {
                    merged.sortedBy { it.nis }
                } else {
                    merged.filter { it.kelasId.equals(kelasId, ignoreCase = true) }.sortedBy { it.nis }
                }
            } else {
                list
            }
        } catch (_: Exception) {
            val seed = DataSeed.generateSemuaSiswa()
            if (kelasId.isNullOrEmpty()) {
                seed.sortedBy { it.nis }
            } else {
                seed.filter { it.kelasId.equals(kelasId, ignoreCase = true) }.sortedBy { it.nis }
            }
        }
    }

    suspend fun getSiswaByNis(nis: String): Siswa? {
        return try {
            val doc = db.collection("siswa").document(nis).get().await()
            if (doc.exists()) doc.toObject(Siswa::class.java)
            else {
                val q = db.collection("siswa").whereEqualTo("nisn", nis).limit(1).get().await()
                if (!q.isEmpty) q.documents[0].toObject(Siswa::class.java)
                else DataSeed.generateSemuaSiswa().firstOrNull { it.nis == nis || it.nisn == nis }
            }
        } catch (_: Exception) {
            DataSeed.generateSemuaSiswa().firstOrNull { it.nis == nis || it.nisn == nis }
        }
    }

    suspend fun sinkronisasiSiswaDariPdf() {
        val semuaSiswa = DataSeed.generateSemuaSiswa()
        val batch = db.batch()
        for (s in semuaSiswa) {
            val docRef = db.collection("siswa").document(s.siswaId)
            batch.set(docRef, s)
        }
        batch.commit().await()
    }

    suspend fun simpanSiswa(siswa: Siswa) {
        val id = if (siswa.siswaId.isNotEmpty()) siswa.siswaId else siswa.nis
        db.collection("siswa").document(id).set(siswa.copy(siswaId = id)).await()
    }

    suspend fun hapusSiswa(siswaId: String) {
        db.collection("siswa").document(siswaId).delete().await()
    }

    // === MASTER DATA GURU PIKET ===

    suspend fun getDaftarGuruPiket(): List<GuruPiket> {
        val snapshot = db.collection("guruPiket").get().await()
        return snapshot.toObjects(GuruPiket::class.java).sortedBy { it.hariPiket }
    }

    suspend fun simpanGuruPiket(guru: GuruPiket) {
        val id = if (guru.id.isNotEmpty()) guru.id else db.collection("guruPiket").document().id
        db.collection("guruPiket").document(id).set(guru.copy(id = id)).await()
    }

    suspend fun hapusGuruPiket(id: String) {
        db.collection("guruPiket").document(id).delete().await()
    }

    // === PRESENSI & ABSENSI ===

    suspend fun getAbsensiHariIni(tanggal: String, kelasId: String? = null): List<Absensi> {
        val query = if (kelasId.isNullOrEmpty()) {
            db.collection("absensi").whereEqualTo("tanggal", tanggal)
        } else {
            db.collection("absensi")
                .whereEqualTo("tanggal", tanggal)
                .whereEqualTo("kelasId", kelasId)
        }
        val snapshot = query.get().await()
        return snapshot.toObjects(Absensi::class.java)
    }

    suspend fun getAbsensiSiswaHariIni(tanggal: String, siswaId: String): Absensi? {
        val docId = "${tanggal}_${siswaId}"
        val doc = db.collection("absensi").document(docId).get().await()
        return if (doc.exists()) doc.toObject(Absensi::class.java) else null
    }

    suspend fun getAbsensiSiswaRange(
        siswaId: String,
        tanggalMulai: String,
        tanggalSelesai: String
    ): List<Absensi> {
        val snapshot = db.collection("absensi")
            .whereEqualTo("siswaId", siswaId)
            .whereGreaterThanOrEqualTo("tanggal", tanggalMulai)
            .whereLessThanOrEqualTo("tanggal", tanggalSelesai)
            .get().await()
        return snapshot.toObjects(Absensi::class.java).sortedBy { it.tanggal }
    }

    suspend fun getAbsensiKelasRange(
        kelasId: String,
        tanggalMulai: String,
        tanggalSelesai: String
    ): List<Absensi> {
        val snapshot = db.collection("absensi")
            .whereEqualTo("kelasId", kelasId)
            .whereGreaterThanOrEqualTo("tanggal", tanggalMulai)
            .whereLessThanOrEqualTo("tanggal", tanggalSelesai)
            .get().await()
        return snapshot.toObjects(Absensi::class.java).sortedBy { it.tanggal }
    }

    suspend fun simpanAbsenMasuk(absensi: Absensi) {
        val docId = "${absensi.tanggal}_${absensi.siswaId}"
        db.collection("absensi").document(docId).set(absensi.copy(absensiId = docId)).await()
    }

    suspend fun simpanAbsenPulang(
        absensiId: String,
        jamPulang: String,
        lat: Double,
        lon: Double,
        fotoPulangUrl: String,
        fallbackAbsensi: Absensi? = null
    ) {
        val docId = when {
            absensiId.trim().isNotEmpty() -> absensiId.trim()
            fallbackAbsensi != null && fallbackAbsensi.tanggal.isNotEmpty() && fallbackAbsensi.siswaId.isNotEmpty() ->
                "${fallbackAbsensi.tanggal}_${fallbackAbsensi.siswaId}"
            else -> "${DateUtil.getTanggalHariIni()}_unknown"
        }

        val updates = mutableMapOf<String, Any>(
            "absensiId" to docId,
            "jamPulang" to jamPulang,
            "latitudePulang" to lat,
            "longitudePulang" to lon,
            "fotoPulangUrl" to fotoPulangUrl
        )

        if (fallbackAbsensi != null) {
            if (fallbackAbsensi.siswaId.isNotEmpty()) updates["siswaId"] = fallbackAbsensi.siswaId
            if (fallbackAbsensi.nama.isNotEmpty()) updates["nama"] = fallbackAbsensi.nama
            if (fallbackAbsensi.kelasId.isNotEmpty()) updates["kelasId"] = fallbackAbsensi.kelasId
            if (fallbackAbsensi.namaKelas.isNotEmpty()) updates["namaKelas"] = fallbackAbsensi.namaKelas
            if (fallbackAbsensi.tanggal.isNotEmpty()) updates["tanggal"] = fallbackAbsensi.tanggal
            if (fallbackAbsensi.status.isNotEmpty()) updates["status"] = fallbackAbsensi.status
            if (fallbackAbsensi.keterangan.isNotEmpty()) updates["keterangan"] = fallbackAbsensi.keterangan
            if (fallbackAbsensi.uid.isNotEmpty()) updates["uid"] = fallbackAbsensi.uid
            if (fallbackAbsensi.jamMasuk.isNotEmpty()) updates["jamMasuk"] = fallbackAbsensi.jamMasuk
        }

        db.collection("absensi").document(docId).set(updates, SetOptions.merge()).await()
    }

    suspend fun catatIzinSakit(absensi: Absensi) {
        val docId = "${absensi.tanggal}_${absensi.siswaId}"
        db.collection("absensi").document(docId).set(absensi.copy(absensiId = docId)).await()
    }

    // === UPLOAD FOTO STORAGE ===

    suspend fun uploadFoto(bitmap: Bitmap, namaPath: String): String {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 75, baos)
        val data = baos.toByteArray()

        val ref = storage.reference.child("selfie/$namaPath.jpg")
        ref.putBytes(data).await()
        return ref.downloadUrl.await().toString()
    }

    // === PERMINTAAN RESET PASSWORD ===

    suspend fun kirimPermintaanResetPassword(request: ResetPasswordRequest) {
        val docRef = db.collection("resetPasswordRequests").document()
        docRef.set(request.copy(id = docRef.id)).await()
    }

    suspend fun getDaftarResetPasswordRequests(): List<ResetPasswordRequest> {
        val snapshot = db.collection("resetPasswordRequests").get().await()
        return snapshot.toObjects(ResetPasswordRequest::class.java).sortedByDescending { it.tanggal + it.jam }
    }

    suspend fun selesaikanResetPasswordRequest(id: String) {
        db.collection("resetPasswordRequests").document(id)
            .update("status", "Selesai").await()
    }
}
