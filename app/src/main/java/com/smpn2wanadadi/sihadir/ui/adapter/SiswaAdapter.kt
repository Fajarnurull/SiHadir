package com.smpn2wanadadi.sihadir.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.smpn2wanadadi.sihadir.databinding.ItemSiswaBinding
import com.smpn2wanadadi.sihadir.model.Siswa

class SiswaAdapter(
    private var daftarSiswa: List<Siswa>,
    private val onEditClick: (Siswa) -> Unit,
    private val onHapusClick: (Siswa) -> Unit
) : RecyclerView.Adapter<SiswaAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemSiswaBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSiswaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val siswa = daftarSiswa[position]
        with(holder.binding) {
            tvItemSiswaNama.text = siswa.nama
            tvItemSiswaJk.text = siswa.jenisKelamin
            val nisInfo = if (siswa.nisn.isNotEmpty()) "NIS: ${siswa.nis}  |  NISN: ${siswa.nisn}" else "NIS: ${siswa.nis}"
            tvItemSiswaNisKelas.text = "$nisInfo  |  Kelas ${siswa.kelasId}"
            val alamatText = if (siswa.alamat.isNotEmpty()) siswa.alamat else "Alamat belum diisi"
            tvItemSiswaAlamat.text = alamatText

            btnEditSiswa.setOnClickListener { onEditClick(siswa) }
            btnHapusSiswa.setOnClickListener { onHapusClick(siswa) }
        }
    }

    override fun getItemCount(): Int = daftarSiswa.size

    fun updateData(newList: List<Siswa>) {
        daftarSiswa = newList
        notifyDataSetChanged()
    }
}
