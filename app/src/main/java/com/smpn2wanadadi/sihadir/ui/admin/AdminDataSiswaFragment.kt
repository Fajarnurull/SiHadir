package com.smpn2wanadadi.sihadir.ui.admin

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.smpn2wanadadi.sihadir.R
import com.smpn2wanadadi.sihadir.databinding.DialogTambahSiswaBinding
import com.smpn2wanadadi.sihadir.databinding.FragmentAdminDataSiswaBinding
import com.smpn2wanadadi.sihadir.model.Siswa
import com.smpn2wanadadi.sihadir.ui.adapter.SiswaAdapter
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class AdminDataSiswaFragment : Fragment() {

    private var _binding: FragmentAdminDataSiswaBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private lateinit var adapter: SiswaAdapter
    private var semuaSiswa: List<Siswa> = emptyList()
    private var filterKelasAktif: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDataSiswaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupRecyclerView()
        viewModel.muatDaftarSiswa()

        viewModel.daftarSiswa.observe(viewLifecycleOwner) { list ->
            semuaSiswa = list
            filterSiswa(binding.etCariSiswa.text?.toString() ?: "")
        }

        binding.etCariSiswa.doAfterTextChanged { text ->
            filterSiswa(text?.toString() ?: "")
        }

        binding.btnSyncSiswaPdf.setOnClickListener {
            konfirmasiSinkronisasiPdf()
        }

        setupChipFilter()

        binding.fabTambahSiswa.setOnClickListener {
            tampilkanDialogTambahUbahSiswa(null)
        }
    }

    private fun konfirmasiSinkronisasiPdf() {
        AlertDialog.Builder(requireContext())
            .setTitle("Sinkronkan Data Siswa dari PDF")
            .setMessage("Apakah Anda ingin menyinkronkan ulang 216 data siswa resmi kelas 9A s/d 9G dari lampiran dokumen presensi?")
            .setPositiveButton("Ya, Sinkronkan") { _, _ ->
                viewModel.sinkronisasiSiswaDariPdf { sukses, pesan ->
                    Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.batal, null)
            .show()
    }

    private fun setupRecyclerView() {
        adapter = SiswaAdapter(
            daftarSiswa = emptyList(),
            onEditClick = { siswa -> tampilkanDialogTambahUbahSiswa(siswa) },
            onHapusClick = { siswa -> konfirmasiHapusSiswa(siswa) }
        )
        binding.rvSiswa.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSiswa.adapter = adapter
    }

    private fun setupChipFilter() {
        binding.chipGroupSiswaKelas.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: R.id.chip_siswa_semua
            filterKelasAktif = when (checkedId) {
                R.id.chip_siswa_9a -> "9A"
                R.id.chip_siswa_9b -> "9B"
                R.id.chip_siswa_9c -> "9C"
                R.id.chip_siswa_9d -> "9D"
                R.id.chip_siswa_9e -> "9E"
                R.id.chip_siswa_9f -> "9F"
                R.id.chip_siswa_9g -> "9G"
                else -> null
            }
            filterSiswa(binding.etCariSiswa.text?.toString() ?: "")
        }
    }

    private fun filterSiswa(query: String) {
        val q = query.trim().lowercase()
        var filtered = semuaSiswa

        if (!filterKelasAktif.isNullOrEmpty()) {
            filtered = filtered.filter { it.kelasId.equals(filterKelasAktif, ignoreCase = true) }
        }

        if (q.isNotEmpty()) {
            filtered = filtered.filter {
                it.nama.lowercase().contains(q) ||
                        it.nis.lowercase().contains(q) ||
                        it.nisn.lowercase().contains(q) ||
                        it.alamat.lowercase().contains(q)
            }
        }

        adapter.updateData(filtered)
        val kelasLabel = if (filterKelasAktif.isNullOrEmpty()) "Semua Kelas" else "Kelas $filterKelasAktif"
        binding.tvTotalSiswaCount.text = "Menampilkan ${filtered.size} Siswa ($kelasLabel)"
        binding.tvEmptySiswa.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun tampilkanDialogTambahUbahSiswa(siswaEdit: Siswa?) {
        val dialogBinding = DialogTambahSiswaBinding.inflate(layoutInflater)
        val isEdit = siswaEdit != null

        // Siapkan opsi dropdown kelas
        val listKelas = listOf("9A", "9B", "9C", "9D", "9E", "9F", "9G")
        val kelasAdapter = android.widget.ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, listKelas)
        dialogBinding.etDialogSiswaKelas.setAdapter(kelasAdapter)

        if (isEdit) {
            dialogBinding.tvDialogSiswaTitle.text = "Ubah Data Siswa"
            dialogBinding.etDialogSiswaNis.setText(siswaEdit!!.nis)
            dialogBinding.etDialogSiswaNis.isEnabled = false // NIS tidak boleh diubah
            dialogBinding.etDialogSiswaNisn.setText(siswaEdit.nisn)
            dialogBinding.etDialogSiswaNama.setText(siswaEdit.nama)
            dialogBinding.etDialogSiswaKelas.setText(siswaEdit.kelasId, false)
            if (siswaEdit.jenisKelamin == "P") {
                dialogBinding.rbJkP.isChecked = true
            } else {
                dialogBinding.rbJkL.isChecked = true
            }
            dialogBinding.etDialogSiswaTempatLahir.setText(siswaEdit.tempatLahir)
            dialogBinding.etDialogSiswaTanggalLahir.setText(siswaEdit.tanggalLahir)
            dialogBinding.etDialogSiswaAlamat.setText(siswaEdit.alamat)
            dialogBinding.etDialogSiswaNohp.setText(siswaEdit.noHp)
        } else {
            dialogBinding.tvDialogSiswaTitle.text = "Tambah Data Siswa"
            val defaultKelas = filterKelasAktif ?: "9A"
            dialogBinding.etDialogSiswaKelas.setText(defaultKelas, false)
            dialogBinding.etDialogSiswaTempatLahir.setText("Banjarnegara")
        }

        val dialog = android.app.Dialog(requireContext())
        dialog.setContentView(dialogBinding.root)
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        dialogBinding.btnDialogBatal.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnDialogSimpan.setOnClickListener {
            val nis = dialogBinding.etDialogSiswaNis.text?.toString()?.trim() ?: ""
            val nisn = dialogBinding.etDialogSiswaNisn.text?.toString()?.trim() ?: ""
            val nama = dialogBinding.etDialogSiswaNama.text?.toString()?.trim() ?: ""
            val kelas = dialogBinding.etDialogSiswaKelas.text?.toString()?.trim() ?: ""
            val jk = if (dialogBinding.rbJkP.isChecked) "P" else "L"
            val tempatLahir = dialogBinding.etDialogSiswaTempatLahir.text?.toString()?.trim() ?: ""
            val tanggalLahir = dialogBinding.etDialogSiswaTanggalLahir.text?.toString()?.trim() ?: ""
            val alamat = dialogBinding.etDialogSiswaAlamat.text?.toString()?.trim() ?: ""
            val nohp = dialogBinding.etDialogSiswaNohp.text?.toString()?.trim() ?: ""

            if (nis.isEmpty()) {
                Toast.makeText(requireContext(), "NIS Siswa tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (nama.isEmpty()) {
                Toast.makeText(requireContext(), "Nama Siswa tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (kelas.isEmpty()) {
                Toast.makeText(requireContext(), "Kelas tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val siswaBaru = Siswa(
                siswaId = nis,
                nis = nis,
                nisn = nisn,
                nama = nama,
                kelasId = kelas,
                namaKelas = "Kelas $kelas",
                jenisKelamin = jk,
                tempatLahir = tempatLahir,
                tanggalLahir = tanggalLahir,
                alamat = alamat,
                noHp = nohp
            )

            viewModel.simpanSiswa(siswaBaru) { sukses, pesan ->
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                if (sukses) {
                    dialog.dismiss()
                }
            }
        }

        dialog.show()
    }

    private fun konfirmasiHapusSiswa(siswa: Siswa) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Siswa")
            .setMessage("Apakah Anda yakin ingin menghapus data ${siswa.nama} (NIS: ${siswa.nis})?")
            .setPositiveButton(R.string.hapus) { _, _ ->
                viewModel.hapusSiswa(siswa.siswaId, filterKelasAktif) { sukses, pesan ->
                    Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.batal, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
