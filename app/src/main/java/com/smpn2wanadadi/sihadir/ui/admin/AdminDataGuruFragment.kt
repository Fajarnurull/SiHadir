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
import com.smpn2wanadadi.sihadir.databinding.DialogTambahGuruBinding
import com.smpn2wanadadi.sihadir.databinding.FragmentAdminDataGuruBinding
import com.smpn2wanadadi.sihadir.model.GuruPiket
import com.smpn2wanadadi.sihadir.ui.adapter.GuruPiketAdapter
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class AdminDataGuruFragment : Fragment() {

    private var _binding: FragmentAdminDataGuruBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private lateinit var adapter: GuruPiketAdapter
    private var semuaGuru: List<GuruPiket> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDataGuruBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupRecyclerView()
        viewModel.muatDaftarGuruPiket()

        viewModel.daftarGuru.observe(viewLifecycleOwner) { list ->
            semuaGuru = list
            filterGuru(binding.etCariGuru.text?.toString() ?: "")
        }

        binding.etCariGuru.doAfterTextChanged { text ->
            filterGuru(text?.toString() ?: "")
        }

        binding.fabTambahGuru.setOnClickListener {
            tampilkanDialogTambahUbahGuru(null)
        }
    }

    private fun setupRecyclerView() {
        adapter = GuruPiketAdapter(
            daftarGuru = emptyList(),
            onEditClick = { guru -> tampilkanDialogTambahUbahGuru(guru) },
            onHapusClick = { guru -> konfirmasiHapusGuru(guru) }
        )
        binding.rvGuru.layoutManager = LinearLayoutManager(requireContext())
        binding.rvGuru.adapter = adapter
    }

    private fun filterGuru(query: String) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            semuaGuru
        } else {
            semuaGuru.filter {
                it.nama.lowercase().contains(q) ||
                        it.nip.lowercase().contains(q) ||
                        it.hariPiket.lowercase().contains(q) ||
                        it.mataPelajaran.lowercase().contains(q)
            }
        }
        adapter.updateData(filtered)
        binding.tvEmptyGuru.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun tampilkanDialogTambahUbahGuru(guruEdit: GuruPiket?) {
        val dialogBinding = DialogTambahGuruBinding.inflate(layoutInflater)
        val isEdit = guruEdit != null

        if (isEdit) {
            dialogBinding.tvDialogGuruTitle.text = "Ubah Data Guru Piket"
            dialogBinding.etDialogGuruNip.setText(guruEdit!!.nip)
            dialogBinding.etDialogGuruNama.setText(guruEdit.nama)
            dialogBinding.etDialogGuruHari.setText(guruEdit.hariPiket)
            dialogBinding.etDialogGuruMapel.setText(guruEdit.mataPelajaran)
            dialogBinding.etDialogGuruEmail.setText(guruEdit.email)
            dialogBinding.etDialogGuruNohp.setText(guruEdit.noHp)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.simpan, null)
            .setNegativeButton(R.string.batal, null)
            .create()

        dialog.setOnShowListener {
            val btnSimpan = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btnSimpan.setOnClickListener {
                val nip = dialogBinding.etDialogGuruNip.text?.toString()?.trim() ?: ""
                val nama = dialogBinding.etDialogGuruNama.text?.toString()?.trim() ?: ""
                val hari = dialogBinding.etDialogGuruHari.text?.toString()?.trim() ?: "Senin"
                val mapel = dialogBinding.etDialogGuruMapel.text?.toString()?.trim() ?: ""
                val email = dialogBinding.etDialogGuruEmail.text?.toString()?.trim() ?: ""
                val nohp = dialogBinding.etDialogGuruNohp.text?.toString()?.trim() ?: ""

                if (nama.isEmpty()) {
                    Toast.makeText(requireContext(), "Nama Guru tidak boleh kosong", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val guruBaru = GuruPiket(
                    id = guruEdit?.id ?: "",
                    nip = nip,
                    nama = nama,
                    hariPiket = hari,
                    mataPelajaran = mapel,
                    email = email,
                    noHp = nohp
                )

                viewModel.simpanGuruPiket(guruBaru) { sukses, pesan ->
                    Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                    if (sukses) {
                        dialog.dismiss()
                    }
                }
            }
        }

        dialog.show()
    }

    private fun konfirmasiHapusGuru(guru: GuruPiket) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Guru Piket")
            .setMessage("Apakah Anda yakin ingin menghapus data ${guru.nama}?")
            .setPositiveButton(R.string.hapus) { _, _ ->
                viewModel.hapusGuruPiket(guru.id) { sukses, pesan ->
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
