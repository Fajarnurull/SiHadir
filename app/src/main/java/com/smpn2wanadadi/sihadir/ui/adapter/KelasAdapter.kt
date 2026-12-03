package com.smpn2wanadadi.sihadir.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.smpn2wanadadi.sihadir.databinding.ItemKelasBinding
import com.smpn2wanadadi.sihadir.model.Kelas

class KelasAdapter(
    private var daftarKelas: List<Kelas>,
    private val onEditClick: (Kelas) -> Unit,
    private val onHapusClick: (Kelas) -> Unit
) : RecyclerView.Adapter<KelasAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemKelasBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemKelasBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val kelas = daftarKelas[position]
        with(holder.binding) {
            tvItemNamaKelas.text = kelas.namaKelas
            tvItemWaliKelas.text = if (kelas.waliKelas.isNotEmpty()) "Wali Kelas: ${kelas.waliKelas}" else "Wali Kelas: -"
            tvItemInfoKelas.text = "${kelas.jumlahSiswa} Siswa  |  ${kelas.tahunAjaran}"

            btnEditKelas.setOnClickListener { onEditClick(kelas) }
            btnHapusKelas.setOnClickListener { onHapusClick(kelas) }
        }
    }

    override fun getItemCount(): Int = daftarKelas.size

    fun updateData(newList: List<Kelas>) {
        daftarKelas = newList
        notifyDataSetChanged()
    }
}
