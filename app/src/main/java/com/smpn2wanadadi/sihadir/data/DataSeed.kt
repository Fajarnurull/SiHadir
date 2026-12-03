package com.smpn2wanadadi.sihadir.data

import com.google.firebase.firestore.FirebaseFirestore
import com.smpn2wanadadi.sihadir.model.*
import kotlinx.coroutines.tasks.await

/**
 * Data awal (seeding) presensi dan master data siswa resmi SMP Negeri 2 Wanadadi.
 * Berisi 216 siswa riil sesuai lampiran presensi kelas 9A s/d 9G.
 */
object DataSeed {

    data class RawSiswa(val nis: String, val nisn: String, val nama: String, val jk: String)

    private val siswa9A = listOf(
        RawSiswa("7547", "0121071409", "ADINDA ZIVANNA YASMINE", "P"),
        RawSiswa("7549", "0113429999", "AFAN FADLIYANTO", "L"),
        RawSiswa("7566", "3114280076", "ALTHAF ZAHIRULOH", "L"),
        RawSiswa("7567", "0118428622", "ALVAIRA XAVI PURNAMA", "P"),
        RawSiswa("7574", "3111911337", "ANNISA AYATUL HUSNA", "P"),
        RawSiswa("7584", "0104110635", "ARKI KIANU HERIYANTO", "L"),
        RawSiswa("7591", "0125834417", "ATIKA RINA WULANDARI", "P"),
        RawSiswa("7594", "0111309502", "AZALEA ANINDHITA WILLY", "P"),
        RawSiswa("7626", "0116538720", "EZY GUSTI PRATAMA", "L"),
        RawSiswa("7629", "0129705618", "FANELA DEWI ARIANTA", "P"),
        RawSiswa("7644", "3125344474", "GALIH HAKAM FAOZI", "L"),
        RawSiswa("7649", "3129672828", "HANNAN MAULANA", "L"),
        RawSiswa("7657", "0113175190", "ILHAM HAFIZ HAKIKI", "L"),
        RawSiswa("7668", "0125733320", "KELVIN EMILIO ANANTA", "L"),
        RawSiswa("7669", "0111282856", "KEYSA NURWAHYUNI NGAINDIRA", "P"),
        RawSiswa("7675", "0128879761", "MADA ALIF TONI", "L"),
        RawSiswa("7682", "0116340665", "MOHAMAD RUSLAN ANHAR", "L"),
        RawSiswa("7697", "0112227819", "MUTIA KANA SIBILA PUTRI", "P"),
        RawSiswa("7708", "0126272407", "NOVAL DAVINO PRAMUDITO", "L"),
        RawSiswa("7712", "0122563763", "NUR LIDYASTUTI", "P"),
        RawSiswa("7713", "0119298854", "OKTAVIA MARSYA INDAH SYAHFITRI", "P"),
        RawSiswa("7721", "0125030860", "RAIHAN RESTU DARMAWAN", "L"),
        RawSiswa("7730", "0124048014", "RENITA INDRIYANI", "P"),
        RawSiswa("7732", "0127143481", "REVAN RAZA ALAMSYAH", "L"),
        RawSiswa("7736", "0112832401", "RINJANI AISSYA SHAHDEWI", "P"),
        RawSiswa("7739", "0114691875", "ROZAQ MAULANA SYA'BAN", "L"),
        RawSiswa("7751", "0109806811", "SINTA FITRI", "P"),
        RawSiswa("7752", "0127829528", "SYAFA KARUNIA PUTRI", "P"),
        RawSiswa("7755", "3109265386", "TALITA SILVIANA DWI NOVITA", "P"),
        RawSiswa("7759", "0112628440", "TRISNA ANJANI", "P"),
        RawSiswa("7771", "0112240848", "ZHENITA OKTARINA CHRISTANTI", "P"),
    )

    private val siswa9B = listOf(
        RawSiswa("7551", "0121635176", "AFFAN AL MALIKA PUTRA SILOTOMO", "L"),
        RawSiswa("7552", "3118420324", "AFIF MAULANA", "L"),
        RawSiswa("7555", "0116638550", "AGUNG SUSANTO", "L"),
        RawSiswa("7558", "0107484158", "AIDA NUR FADILLAH", "P"),
        RawSiswa("7572", "0121343712", "ANISA AMELIA", "P"),
        RawSiswa("7575", "0111461098", "ANUGERAH SATRIO", "L"),
        RawSiswa("7585", "0121030117", "ARLAN ADHI SAPUTRA", "L"),
        RawSiswa("7588", "0114331565", "ASYIFA OKTA NUR AZIZAH", "P"),
        RawSiswa("7595", "0116602694", "'AZIZAH SURYO GHASSANI", "P"),
        RawSiswa("7630", "0112472471", "FARA OKTA REFIANI", "P"),
        RawSiswa("7634", "3120845168", "FAUZAN WAFI FATHURAHMAN", "L"),
        RawSiswa("7638", "0113633667", "FERA OKTI SAPUTRI", "P"),
        RawSiswa("7643", "0115370865", "FURQON SAPUTRA", "L"),
        RawSiswa("7650", "0117195504", "HARDIAN TINA OKI BUDI PRAWITA", "P"),
        RawSiswa("7656", "0117353616", "IBNU FATIR RAHMAN", "L"),
        RawSiswa("7661", "3127364504", "INTAN DWI ANUGRAH", "P"),
        RawSiswa("7665", "0126420070", "IQMAL DWI CAHYO", "L"),
        RawSiswa("7670", "0118382266", "KINAR ARIMBI OKTAVIANI", "P"),
        RawSiswa("7679", "3115543840", "MIRZA NUR AMALIA", "P"),
        RawSiswa("7680", "0112871561", "MOCHAMMAD GUSTI ARYA", "L"),
        RawSiswa("7688", "0128617214", "MUHAMMAD ALFARIZI KURNIAWAN", "L"),
        RawSiswa("7696", "0123803414", "MUNSIDA FIZA LATHIFAH", "P"),
        RawSiswa("7702", "0116043591", "NATHANIELA PUTRI RAMADHANI", "P"),
        RawSiswa("7704", "3129944808", "NAURA ADONIA FARREN", "P"),
        RawSiswa("7710", "0113776701", "NUR AKHMAD FITRIYADI", "L"),
        RawSiswa("7740", "0116744349", "SAGITA LAURA", "P"),
        RawSiswa("7746", "0121766723", "SETIA NUR AZIZAH", "P"),
        RawSiswa("7758", "3107476987", "TRI SEPTIYA NINGSIH", "P"),
        RawSiswa("7762", "0122002584", "VEBRIYAN ZULKARNAIN", "L"),
        RawSiswa("7772", "3112584692", "ZULFIKAR MA'RIFATUL KHOLIQ", "L"),
    )

    private val siswa9C = listOf(
        RawSiswa("7546", "0118195499", "ABDURAHMAN IKHSAN", "L"),
        RawSiswa("7553", "0125475018", "AFIKA AUFA AZKIYA", "P"),
        RawSiswa("7561", "0121895280", "ALDIANSAH", "L"),
        RawSiswa("7569", "0116155137", "ANDI PURWANTO", "L"),
        RawSiswa("7577", "0112210277", "ARBA REKHAN NURALAM", "L"),
        RawSiswa("7582", "0111355678", "ARKAN ABIYAN SETIAWAN", "L"),
        RawSiswa("7583", "3126418770", "ARKANIA CALISTA SABILA", "P"),
        RawSiswa("7589", "3118077793", "ATHAN KENZI YORA", "L"),
        RawSiswa("7593", "0116235598", "AYU RAHMAWATI", "P"),
        RawSiswa("7603", "3127210202", "BAYU TRI JATMIKO", "L"),
        RawSiswa("7612", "0115227017", "DEWI OKTA CAHYANI", "P"),
        RawSiswa("7624", "0106999557", "EVA PERMANA SARI", "P"),
        RawSiswa("7632", "3127661136", "FARECHAN", "L"),
        RawSiswa("7635", "3126422394", "FAYOLA HAIDE MARTA", "P"),
        RawSiswa("7641", "0112294312", "FIRMANTA KHASDA NUGRAHA", "L"),
        RawSiswa("7651", "0121736613", "HAYFA ARDHYA YANUARDI", "P"),
        RawSiswa("7671", "0117372107", "LETA DWI AGUNG KANIA", "P"),
        RawSiswa("7691", "0118992107", "MUHAMMAD NAUFAL AKMAL RAIS", "L"),
        RawSiswa("7695", "0118201640", "MUNAZZAH FARHANA SALSABILA", "P"),
        RawSiswa("7700", "0111169973", "NAJWA MAILLIN TSABITA", "P"),
        RawSiswa("7711", "0092285007", "NUR FITRIYANI", "P"),
        RawSiswa("7714", "0119799723", "OKTAVIAN DIKI PRATAMA", "L"),
        RawSiswa("7719", "0128938764", "RAFKA ENGGAL BUDI SAPUTRA", "L"),
        RawSiswa("7724", "3122720542", "RANGGA ADITIA PUTERA PRATAMA", "L"),
        RawSiswa("7729", "0112056131", "RENI MIANA RUMATIGA", "P"),
        RawSiswa("7737", "3128350025", "ROBITH ALIYUDIN", "L"),
        RawSiswa("7744", "0116250345", "SANIA DWI ANUGRAH", "P"),
        RawSiswa("7757", "0105953082", "TRI ANJAR NUGROHO", "L"),
        RawSiswa("7760", "0119826369", "TYAS NUR RAMADANI", "P"),
        RawSiswa("7763", "3111034581", "VELIA OSTA ALISKA", "P"),
    )

    private val siswa9D = listOf(
        RawSiswa("7559", "0104831009", "AISYAH NOVIYANTI", "P"),
        RawSiswa("7564", "0113433931", "ALFIN DWI MAULANA", "L"),
        RawSiswa("7571", "3115601728", "ANGGUN SHERIL NOVARINI", "P"),
        RawSiswa("7578", "3126502278", "ARDI BAKTI MAULANA", "L"),
        RawSiswa("8002", "0122370439", "ATHAKHIAR NADIF ARRIFIN", "L"),
        RawSiswa("7590", "0105861220", "ATHE RIZKY NOFRIYANI", "P"),
        RawSiswa("7596", "0109715321", "AZKA ADJI PANGESTU", "L"),
        RawSiswa("7606", "3129091310", "CHANDRA YOGI PRATAMA", "L"),
        RawSiswa("7614", "0119605912", "DHANI AGUS SETIAWAN", "L"),
        RawSiswa("7616", "0116766259", "DIASKA NOVAN TRIATMAJA", "L"),
        RawSiswa("7619", "3110937243", "DZIKRI ARDIANSAH", "L"),
        RawSiswa("7628", "3118390393", "FAIZAL ABDUL FIKRI", "L"),
        RawSiswa("7636", "0126546778", "FEBRYANA TIRTA MAULIDA", "P"),
        RawSiswa("7637", "0124154866", "FELICIA MEISYA ZAHRA", "P"),
        RawSiswa("7642", "3117792972", "FRISKA AULIA RAMADANI", "P"),
        RawSiswa("7646", "0125971553", "GINGGA ANASTASYA PRAMUDITA", "P"),
        RawSiswa("7648", "0117126014", "HANA AISH SALMA", "P"),
        RawSiswa("7654", "0123855308", "HESTI NUR FADILAH", "P"),
        RawSiswa("7672", "3112036621", "LOLITA", "P"),
        RawSiswa("7678", "0117582876", "MIRZA AFKA ABBASY", "L"),
        RawSiswa("7685", "0111840905", "MUFTIA NURAISYAH", "P"),
        RawSiswa("7686", "3122063903", "MUHAMAD YUSUF", "L"),
        RawSiswa("7690", "3123700233", "MUHAMMAD LUTFAN AL AKROM", "L"),
        RawSiswa("7698", "0121298642", "NAFEZZA ATHIF FAOZAN", "L"),
        RawSiswa("7703", "3124614159", "NAUFALYN FIQRIA RABBANI", "P"),
        RawSiswa("7706", "0114896181", "NISWATUN ASSYIFA", "P"),
        RawSiswa("7718", "0119997365", "RAFIKA ADINNA SARI", "P"),
        RawSiswa("7726", "0112393797", "RAYYAN RAKHA NUGRAHA", "L"),
        RawSiswa("7731", "0121528016", "RENO KHARIS ERLANGGA", "L"),
        RawSiswa("7743", "0123118758", "SALWA AUDRY NAFEEZA", "P"),
        RawSiswa("7765", "0119520936", "WISNU ULUNG SETIAJI", "L"),
    )

    private val siswa9E = listOf(
        RawSiswa("7554", "0121891080", "AFNAN MAULANA SYAFI", "L"),
        RawSiswa("7557", "0119461111", "AHNESTIA RAKHMA DIYANTI", "P"),
        RawSiswa("7565", "0127662950", "ALI GHUFRON", "L"),
        RawSiswa("7570", "3112677431", "ANGGUN ROURA A", "P"),
        RawSiswa("7579", "3101192808", "ARENO SUBEKTI", "L"),
        RawSiswa("7587", "0116820997", "ASYIFA NUR AMALIYAH PUTRI", "P"),
        RawSiswa("7592", "0111692661", "AYRUL FABIAN", "L"),
        RawSiswa("7602", "3117629708", "BAYU SATRIO", "L"),
        RawSiswa("7607", "0114322557", "CHELSIE KEIZHA RAMADHANI", "P"),
        RawSiswa("7611", "0116272024", "DEVI VIANITA SYAFITRI", "P"),
        RawSiswa("7618", "0109741509", "DISYAR ARIF PRADANA", "L"),
        RawSiswa("7620", "3115340408", "EKA PUTRI WULANDARI", "P"),
        RawSiswa("7621", "3111645767", "EKKY RADITYA ONE", "L"),
        RawSiswa("7639", "3126065813", "FERO DWI SAPUTRO", "L"),
        RawSiswa("7652", "0113595737", "HAZEL COLIN GHAZALI", "L"),
        RawSiswa("7658", "0129320114", "ILHAM RUDI APRILLIANSAH", "L"),
        RawSiswa("7666", "0111910008", "IRFA NURUL AENI", "P"),
        RawSiswa("7673", "0129962287", "LUVITA ANGGRAENI", "P"),
        RawSiswa("7674", "3113393451", "M. ARWI ABDUL MUSYAFI", "L"),
        RawSiswa("7684", "0124123287", "MOZZA ALFIANI HIDAYAT", "P"),
        RawSiswa("7692", "3113097375", "MUHAMMAD RAIHAN ZHAFIR", "L"),
        RawSiswa("7701", "0118952019", "NASWA RAHMAWATI", "P"),
        RawSiswa("7705", "0108845782", "NAZILAH SAFITRI", "P"),
        RawSiswa("7709", "0108205997", "NOVITA RIYANI", "P"),
        RawSiswa("7725", "0119978185", "RATIH NUR HAFISA", "P"),
        RawSiswa("7734", "3111562472", "RIFKI DZAKI KHOIRON", "L"),
        RawSiswa("7735", "0115313511", "RIFKI NAJWAN RAMADANI", "L"),
        RawSiswa("7738", "3114448922", "ROFIK FATHUROKHIM", "L"),
        RawSiswa("7745", "0112543319", "SETHELIA NESSA YUAN PRATAMA", "P"),
        RawSiswa("7749", "0128001036", "SHINTA NUR ALFIANI", "P"),
        RawSiswa("7767", "3114776168", "YAZIDAN BIL HUDAYA", "L"),
        RawSiswa("7769", "0126283069", "ZAHRA HABIBAH WULANDARI", "P"),
    )

    private val siswa9F = listOf(
        RawSiswa("7560", "0102877390", "AL KAFLI AINUN FAKHIHA NUTFAH", "L"),
        RawSiswa("7568", "0119202207", "AMELIA DWI CAHYANI", "P"),
        RawSiswa("7576", "3111700454", "ANUGRAH ROMADHON PRATAMA", "L"),
        RawSiswa("7580", "0115861614", "ARIANTI DESTIANA FADHILAH", "P"),
        RawSiswa("7586", "3120641551", "ARSENIO RAZKA RAMADHAN", "L"),
        RawSiswa("7598", "0119850151", "AZRIL RAFA ALFAREZA PUTRA", "L"),
        RawSiswa("7601", "0125413574", "BAYU PUTRA RAFFANDI", "L"),
        RawSiswa("7605", "0111205063", "CARISSA ZITA AFIFAH", "P"),
        RawSiswa("7610", "0119274138", "DENA DWI PRASASTI", "P"),
        RawSiswa("7613", "0112219621", "DHAIFINA NAJLA PRAMITHA", "P"),
        RawSiswa("7615", "0102079044", "DHEZA SADANA ARISAF", "L"),
        RawSiswa("7622", "0129393468", "EMBUN TRIANA PUTRI", "P"),
        RawSiswa("7623", "3112106756", "ERLAND FAITH ALFADILLAH", "L"),
        RawSiswa("7631", "0125888411", "FARDHATUL ASSAFA NGAISAH", "P"),
        RawSiswa("7633", "0114412791", "FATIH ADI PRATAMA", "L"),
        RawSiswa("7653", "0114845360", "HENDRA SETIO BUDIONO", "L"),
        RawSiswa("7659", "3122555371", "ILZAM NURIL KAFI", "L"),
        RawSiswa("7660", "0129199526", "INKA KIREINA FIRLY", "P"),
        RawSiswa("7667", "3111989967", "JANETA ELYSIA ARYANDA", "P"),
        RawSiswa("7683", "0102279594", "MONICA SHELLI EFFELIN", "P"),
        RawSiswa("7687", "0115964506", "MUHAMAD ZAINI SAFI ZAM ZAM", "L"),
        RawSiswa("7694", "0115112482", "MUHAMMAD RIZQI HARJUNA", "L"),
        RawSiswa("7699", "0118117275", "NAFIDZA AYNUR SAFITRI", "P"),
        RawSiswa("7707", "0129911809", "NOVA ANDRIANI", "P"),
        RawSiswa("7716", "0112425674", "RAFAEL GAVRA DWITAMA", "L"),
        RawSiswa("7717", "0116300530", "RAFAEL MUHAMAD NUR AZIZ", "L"),
        RawSiswa("7727", "0123130761", "RENDY ARYA SAPUTRA", "L"),
        RawSiswa("7733", "3115998719", "REZKY RAMADHANSYAH", "L"),
        RawSiswa("7748", "3117860789", "SHIFARA AQILA PUTRI", "P"),
        RawSiswa("7753", "0113163600", "SYARIF HIDAYATULOH", "L"),
        RawSiswa("7761", "3129674647", "UMMU NA'IMAH", "P"),
        RawSiswa("7766", "0122485607", "YAHYA ADI PRATAMA", "L"),
        RawSiswa("7768", "0128780459", "ZAHRA FADHILATUN NISA", "P"),
    )

    private val siswa9G = listOf(
        RawSiswa("7548", "3114740141", "ADITYA PUTRI KHOIRUNISA", "P"),
        RawSiswa("7562", "0118634530", "ALENA MURTININGRUM", "P"),
        RawSiswa("7563", "0112311546", "ALFIAN ADHE RIZKI", "L"),
        RawSiswa("7573", "0125052597", "ANISA PRATAMA", "P"),
        RawSiswa("7581", "0112585674", "ARKAAN BACHTIAR", "L"),
        RawSiswa("7597", "3119669309", "AZKA SATYA DWI FALAH", "L"),
        RawSiswa("7600", "0117987634", "BAYU LEKSANA PUTRA", "L"),
        RawSiswa("7604", "0125724939", "CAMELIA NAFISAH", "P"),
        RawSiswa("7608", "0126607687", "DAFI NURLIYANSYAH", "L"),
        RawSiswa("7609", "0128548786", "DEDE KURNIA", "L"),
        RawSiswa("7617", "0122192085", "DINIATI ROHMAH", "P"),
        RawSiswa("7625", "0127223439", "EVAN NAUFAL ARYATAMA", "L"),
        RawSiswa("7627", "0114843614", "FAHRI ARDIANSYAH", "L"),
        RawSiswa("7645", "0067260076", "GHINA QOTRUNNADA ALYAA RAHMA", "P"),
        RawSiswa("7647", "3117181076", "HAFSYAH CHERYL ARVIA", "P"),
        RawSiswa("7655", "0111158540", "HUSNA RAHMA WATI", "P"),
        RawSiswa("7662", "0114430493", "IQBAL FALIH ATHALLAH", "L"),
        RawSiswa("7676", "0126398234", "MAULIDYA FITRIANI", "P"),
        RawSiswa("7689", "0113244550", "MUHAMMAD CHOLINE JULYANSYAH", "L"),
        RawSiswa("7720", "3110859546", "RAHIEL CHAURA SYAKIB MUHENDRO", "L"),
        RawSiswa("7723", "0122226213", "RAMDAN MAULANA ROZAQ", "L"),
        RawSiswa("7728", "0111611784", "RENDY PRANATA", "L"),
        RawSiswa("7741", "0127959598", "SALSA NAILA PUTRI", "P"),
        RawSiswa("7747", "0127328706", "SHAKA ESSA ARDIANSYAH", "L"),
        RawSiswa("7750", "3126802465", "SHOVIA NAILA FARCHATI", "P"),
        RawSiswa("7754", "0119937515", "SYIFA BATRISYIA", "P"),
        RawSiswa("7756", "3114923097", "TEGAR WIJAKSONO", "L"),
        RawSiswa("7770", "0127690866", "ZAID MUNIR SULTHONI", "L"),
        RawSiswa("7677", "0115390669", "MIDWAN ROMADHON", "L"),
    )

    private val desaWanadadi = listOf(
        "Wanadadi RT 01 RW 01", "Wanadadi RT 02 RW 01", "Wanadadi RT 03 RW 02", "Wanadadi RT 04 RW 02",
        "Karangjambe RT 01 RW 02", "Karangjambe RT 02 RW 03", "Lemahjaya RT 01 RW 01", "Lemahjaya RT 03 RW 02",
        "Medayu RT 02 RW 01", "Medayu RT 01 RW 03", "Kandangwangi RT 02 RW 02", "Kandangwangi RT 03 RW 01",
        "Tapen RT 01 RW 01", "Tapen RT 02 RW 02", "Kasilib RT 03 RW 01", "Linggasari RT 01 RW 02"
    )

    /**
     * Menghasilkan data 216 siswa riil kelas 9 (9A-9G) sesuai lampiran presensi resmi.
     */
    fun generateSemuaSiswa(): List<Siswa> {
        val list = ArrayList<Siswa>(216)
        val kelasMap = mapOf(
            "9A" to siswa9A,
            "9B" to siswa9B,
            "9C" to siswa9C,
            "9D" to siswa9D,
            "9E" to siswa9E,
            "9F" to siswa9F,
            "9G" to siswa9G
        )

        for ((kelasId, daftar) in kelasMap) {
            val namaKelas = "Kelas $kelasId"
            daftar.forEachIndexed { index, raw ->
                val tglLahir = String.format("2011-%02d-%02d", ((index % 12) + 1), ((index % 28) + 1))
                val alamat = desaWanadadi[index % desaWanadadi.size]
                val noHp = "0821" + String.format("%08d", (raw.nis.toIntOrNull() ?: 7000) * 100 + index + 1)

                list.add(
                    Siswa(
                        siswaId = raw.nis,
                        nis = raw.nis,
                        nisn = raw.nisn,
                        nama = raw.nama,
                        kelasId = kelasId,
                        namaKelas = namaKelas,
                        jenisKelamin = raw.jk,
                        tempatLahir = "Banjarnegara",
                        tanggalLahir = tglLahir,
                        alamat = alamat,
                        noHp = noHp
                    )
                )
            }
        }
        return list
    }

    suspend fun inisialisasiDataAwal(db: FirebaseFirestore) {
        try {
            // 1. Pengaturan Lokasi Sekolah
            val lokasiDoc = db.collection("pengaturan").document("lokasiSekolah").get().await()
            if (!lokasiDoc.exists()) {
                val lokasi = LokasiSekolah(
                    latitude = -7.3656,
                    longitude = 109.6361,
                    radius = 100.0,
                    alamatSekolah = "Jalan Raya Timur Wanadadi Km. 1, Wanadadi, Banjarnegara, Jawa Tengah"
                )
                db.collection("pengaturan").document("lokasiSekolah").set(lokasi).await()
            }

            // 2. Pengaturan Profil Sekolah
            val sekolahDoc = db.collection("pengaturan").document("sekolah").get().await()
            if (!sekolahDoc.exists()) {
                val sekolah = ProfilSekolah(
                    namaSekolah = "SMP Negeri 2 Wanadadi",
                    npsn = "20303975",
                    alamat = "Jalan Raya Timur Wanadadi Km. 1, Wanadadi",
                    akreditasi = "A",
                    email = "smpn2wanadadi@gmail.com",
                    telepon = "(0286) 3300123",
                    kepalaSekolah = "Drs. H. Sukamto, M.Pd.",
                    nipKepalaSekolah = "196805121994121002"
                )
                db.collection("pengaturan").document("sekolah").set(sekolah).await()
            }

            // 3. Pengaturan Jam Absen
            val jamDoc = db.collection("pengaturan").document("jamAbsen").get().await()
            if (!jamDoc.exists()) {
                val jam = JamAbsen(
                    jamMasukMulai = "06:00",
                    jamBatasTepatWaktu = "07:00",
                    jamMasukTutup = "08:00",
                    jamPulangMulai = "14:00",
                    jamPulangTutup = "16:00"
                )
                db.collection("pengaturan").document("jamAbsen").set(jam).await()
            }

            // 4. Data 7 Kelas (9A sampai 9G) dengan jumlah siswa riil dari PDF
            val daftarKelas = listOf(
                Kelas("9A", "Kelas 9A", "Budi Santoso, S.Pd.", "2026/2027", 31),
                Kelas("9B", "Kelas 9B", "Siti Aminah, S.Pd.", "2026/2027", 30),
                Kelas("9C", "Kelas 9C", "Ahmad Fauzi, M.Pd.", "2026/2027", 30),
                Kelas("9D", "Kelas 9D", "Sri Wahyuni, S.Pd.", "2026/2027", 31),
                Kelas("9E", "Kelas 9E", "Tri Wibowo, S.Pd.", "2026/2027", 32),
                Kelas("9F", "Kelas 9F", "Dewi Lestari, S.Pd.", "2026/2027", 33),
                Kelas("9G", "Kelas 9G", "Heri Setiawan, S.Pd.", "2026/2027", 29)
            )
            for (k in daftarKelas) {
                db.collection("kelas").document(k.kelasId).set(k).await()
            }

            // 5. Data Guru Piket
            val guruSnapshot = db.collection("guruPiket").limit(1).get().await()
            if (guruSnapshot.isEmpty) {
                val daftarGuru = listOf(
                    GuruPiket("G01", "198001012005011005", "Agus Supriyanto, S.Pd.", "agus.piket@smpn2wanadadi.sch.id", "081234567890", "Senin", "Matematika"),
                    GuruPiket("G02", "198203152006042010", "Nur Hasanah, S.Pd.", "nur.piket@smpn2wanadadi.sch.id", "081234567891", "Selasa", "Bahasa Indonesia"),
                    GuruPiket("G03", "197908202003121008", "Bambang Irawan, S.Pd.", "bambang.piket@smpn2wanadadi.sch.id", "081234567892", "Rabu", "Ilmu Pengetahuan Alam"),
                    GuruPiket("G04", "198511252009022015", "Rina Kartika, M.Pd.", "rina.piket@smpn2wanadadi.sch.id", "081234567893", "Kamis", "Bahasa Inggris"),
                    GuruPiket("G05", "198306102008011012", "Joko Prasetyo, S.Pd.", "joko.piket@smpn2wanadadi.sch.id", "081234567894", "Jumat", "Pendidikan Agama"),
                    GuruPiket("G06", "198704042010012018", "Endang Susilowati, S.Pd.", "endang.piket@smpn2wanadadi.sch.id", "081234567895", "Sabtu", "Pendidikan Jasmani")
                )
                for (g in daftarGuru) {
                    db.collection("guruPiket").document(g.id).set(g).await()
                }
            }

            // 6. Sinkronisasi Data 216 Siswa Riil dari PDF
            val semuaSiswa = generateSemuaSiswa()
            val batch = db.batch()
            for (s in semuaSiswa) {
                val docRef = db.collection("siswa").document(s.siswaId)
                batch.set(docRef, s)
            }
            batch.commit().await()
        } catch (_: Exception) {
            // Abaikan kesalahan seeding jika offline
        }
    }
}
