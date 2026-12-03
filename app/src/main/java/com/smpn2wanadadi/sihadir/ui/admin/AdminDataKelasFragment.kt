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
import com.smpn2wanadadi.sihadir.databinding.DialogTambahKelasBinding
import com.smpn2wanadadi.sihadir.databinding.FragmentAdminDataKelasBinding
import com.smpn2wanadadi.sihadir.model.Kelas
import com.smpn2wanadadi.sihadir.ui.adapter.KelasAdapter
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class AdminDataKelasFragment : Fragment() {

    private var _binding: FragmentAdminDataKelasBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private lateinit var adapter: KelasAdapter
    private var semuaKelas: List<Kelas> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDataKelasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupRecyclerView()
        viewModel.muatDaftarKelas()

        viewModel.daftarKelas.observe(viewLifecycleOwner) { list ->
            semuaKelas = list
            filterKelas(binding.etCariKelas.text?.toString() ?: "")
        }

        binding.etCariKelas.doAfterTextChanged { text ->
            filterKelas(text?.toString() ?: "")
        }

        binding.fabTambahKelas.setOnClickListener {
            tampilkanDialogTambahUbahKelas(null)
        }
    }

    private fun setupRecyclerView() {
        adapter = KelasAdapter(
            daftarKelas = emptyList(),
            onEditClick = { kelas -> tampilkanDialogTambahUbahKelas(kelas) },
            onHapusClick = { kelas -> konfirmasiHapusKelas(kelas) }
        )
        binding.rvKelas.layoutManager = LinearLayoutManager(requireContext())
        binding.rvKelas.adapter = adapter
    }

    private fun filterKelas(query: String) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            semuaKelas
        } else {
            semuaKelas.filter {
                it.namaKelas.lowercase().contains(q) ||
                        it.kelasId.lowercase().contains(q) ||
                        it.waliKelas.lowercase().contains(q)
            }
        }
        adapter.updateData(filtered)
        binding.tvEmptyKelas.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun tampilkanDialogTambahUbahKelas(kelasEdit: Kelas?) {
        val dialogBinding = DialogTambahKelasBinding.inflate(layoutInflater)
        val isEdit = kelasEdit != null

        if (isEdit) {
            dialogBinding.tvDialogKelasTitle.text = "Ubah Data Kelas"
            dialogBinding.etDialogKelasId.setText(kelasEdit!!.kelasId)
            dialogBinding.etDialogKelasId.isEnabled = false // ID tidak boleh diubah
            dialogBinding.etDialogNamaKelas.setText(kelasEdit.namaKelas)
            dialogBinding.etDialogWaliKelas.setText(kelasEdit.waliKelas)
            dialogBinding.etDialogTahunAjaran.setText(kelasEdit.tahunAjaran)
            dialogBinding.etDialogJumlahSiswa.setText(kelasEdit.jumlahSiswa.toString())
        }

        val dialog = android.app.Dialog(requireContext())
        dialog.setContentView(dialogBinding.root)
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        dialogBinding.btnDialogKelasBatal.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnDialogKelasSimpan.setOnClickListener {
            val id = dialogBinding.etDialogKelasId.text?.toString()?.trim() ?: ""
            val nama = dialogBinding.etDialogNamaKelas.text?.toString()?.trim() ?: ""
            val wali = dialogBinding.etDialogWaliKelas.text?.toString()?.trim() ?: ""
            val ta = dialogBinding.etDialogTahunAjaran.text?.toString()?.trim() ?: "2026/2027"
            val jml = dialogBinding.etDialogJumlahSiswa.text?.toString()?.toIntOrNull() ?: 32

            if (id.isEmpty()) {
                Toast.makeText(requireContext(), "ID Kelas tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (nama.isEmpty()) {
                Toast.makeText(requireContext(), "Nama Kelas tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val kelasBaru = Kelas(
                kelasId = id,
                namaKelas = nama,
                waliKelas = wali,
                tahunAjaran = ta,
                jumlahSiswa = jml
            )

            viewModel.simpanKelas(kelasBaru) { sukses, pesan ->
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                if (sukses) {
                    dialog.dismiss()
                }
            }
        }

        dialog.show()
    }

    private fun konfirmasiHapusKelas(kelas: Kelas) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Kelas")
            .setMessage("Apakah Anda yakin ingin menghapus ${kelas.namaKelas}?")
            .setPositiveButton(R.string.hapus) { _, _ ->
                viewModel.hapusKelas(kelas.kelasId) { sukses, pesan ->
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
