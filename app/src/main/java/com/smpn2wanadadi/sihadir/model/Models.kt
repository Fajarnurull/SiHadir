package com.smpn2wanadadi.sihadir.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class User(
    @DocumentId
    val uid: String = "",
    val nama: String = "",
    val email: String = "",
    val role: String = "siswa", // admin, guru, siswa
    val kelasId: String = "",
    val nis: String = "",
    val noHp: String = ""
)

@IgnoreExtraProperties
data class Kelas(
    @DocumentId
    val kelasId: String = "",
    val namaKelas: String = "",
    val waliKelas: String = "",
    val tahunAjaran: String = "2026/2027",
    val jumlahSiswa: Int = 0
)

@IgnoreExtraProperties
data class Siswa(
    @DocumentId
    val siswaId: String = "", // Diambil dari NIS (misal: 7547)
    val nis: String = "",
    val nisn: String = "", // 10 digit NISN (misal: 0121071409)
    val nama: String = "",
    val kelasId: String = "",
    val namaKelas: String = "",
    val jenisKelamin: String = "L", // L / P
    val tempatLahir: String = "",
    val tanggalLahir: String = "",
    val alamat: String = "",
    val noHp: String = "",
    val uid: String = ""
)

@IgnoreExtraProperties
data class Absensi(
    @DocumentId
    val absensiId: String = "", // format: yyyy-MM-dd_siswaId
    val siswaId: String = "",
    val nama: String = "",
    val kelasId: String = "",
    val namaKelas: String = "",
    val tanggal: String = "", // yyyy-MM-dd
    val jamMasuk: String = "", // HH:mm:ss
    val jamPulang: String = "", // HH:mm:ss
    val status: String = "Hadir", // Hadir, Terlambat, Izin, Sakit, Alpa
    val keterangan: String = "",
    val latitudeMasuk: Double = 0.0,
    val longitudeMasuk: Double = 0.0,
    val latitudePulang: Double = 0.0,
    val longitudePulang: Double = 0.0,
    val dalamRadius: Boolean = true,
    val fotoMasukUrl: String = "",
    val fotoPulangUrl: String = "",
    val uid: String = ""
)

@IgnoreExtraProperties
data class GuruPiket(
    @DocumentId
    val id: String = "",
    val nip: String = "",
    val nama: String = "",
    val email: String = "",
    val noHp: String = "",
    val hariPiket: String = "", // Senin, Selasa, dll.
    val mataPelajaran: String = ""
)

@IgnoreExtraProperties
data class LokasiSekolah(
    val latitude: Double = -7.3656,
    val longitude: Double = 109.6361,
    val radius: Double = 100.0, // dalam meter
    val alamatSekolah: String = "Jalan Raya Timur Wanadadi Km. 1, Wanadadi, Banjarnegara, Jawa Tengah",
    val modeBebasLokasi: Boolean = false // Jika true, presensi diizinkan dari mana saja (luar sekolah/pengujian)
)

@IgnoreExtraProperties
data class ProfilSekolah(
    val namaSekolah: String = "SMP Negeri 2 Wanadadi",
    val npsn: String = "20303975",
    val alamat: String = "Jalan Raya Timur Wanadadi Km. 1, Wanadadi",
    val akreditasi: String = "A",
    val email: String = "smpn2wanadadi@gmail.com",
    val telepon: String = "(0286) 3300123",
    val kepalaSekolah: String = "Drs. H. Sukamto, M.Pd.",
    val nipKepalaSekolah: String = "196805121994121002"
)

@IgnoreExtraProperties
data class JamAbsen(
    val jamMasukMulai: String = "06:00",
    val jamBatasTepatWaktu: String = "07:00",
    val jamMasukTutup: String = "08:00",
    val jamPulangMulai: String = "14:00",
    val jamPulangTutup: String = "16:00",
    val isLiburSekolah: Boolean = false, // Setting Off saat libur
    val keteranganLibur: String = "Libur Sekolah / Tanggal Merah"
)

@IgnoreExtraProperties
data class ResetPasswordRequest(
    @DocumentId
    val id: String = "",
    val nisOrEmail: String = "",
    val nama: String = "",
    val kelas: String = "",
    val tanggal: String = "",
    val jam: String = "",
    val catatan: String = "",
    val status: String = "Pending" // Pending, Selesai
)

// Model rekap statistik untuk tampilan laporan & dashboard
data class RekapAbsensi(
    val totalSiswa: Int = 0,
    val totalHadir: Int = 0,
    val totalTerlambat: Int = 0,
    val totalIzin: Int = 0,
    val totalSakit: Int = 0,
    val totalAlpa: Int = 0,
    val totalBelumAbsen: Int = 0
) {
    val totalMasuk: Int get() = totalHadir + totalTerlambat
    val totalTercatat: Int get() = totalMasuk + totalIzin + totalSakit + totalAlpa
    val persentaseKehadiran: Double
        get() = if (totalSiswa > 0) {
            val hadirCount = (totalHadir + totalTerlambat).toDouble()
            (hadirCount / totalSiswa.toDouble()) * 100.0
        } else 0.0
}

data class RekapSiswaPeriode(
    val siswa: Siswa,
    val jumlahHadir: Int = 0,
    val jumlahTerlambat: Int = 0,
    val jumlahIzin: Int = 0,
    val jumlahSakit: Int = 0,
    val jumlahAlpa: Int = 0,
    val totalHari: Int = 0,
    val absensiList: List<Absensi> = emptyList()
) {
    val persentase: Double
        get() = if (totalHari > 0) {
            ((jumlahHadir + jumlahTerlambat).toDouble() / totalHari.toDouble()) * 100.0
        } else 0.0
}
