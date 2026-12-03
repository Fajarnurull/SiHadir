package com.smpn2wanadadi.sihadir.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.smpn2wanadadi.sihadir.databinding.ItemGuruPiketBinding
import com.smpn2wanadadi.sihadir.model.GuruPiket

class GuruPiketAdapter(
    private var daftarGuru: List<GuruPiket>,
    private val onEditClick: (GuruPiket) -> Unit,
    private val onHapusClick: (GuruPiket) -> Unit
) : RecyclerView.Adapter<GuruPiketAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemGuruPiketBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemGuruPiketBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val guru = daftarGuru[position]
        with(holder.binding) {
            tvItemGuruNama.text = guru.nama
            tvItemGuruHari.text = guru.hariPiket
            val nipText = if (guru.nip.isNotEmpty()) guru.nip else "-"
            tvItemGuruNipMapel.text = "NIP: $nipText  |  ${guru.mataPelajaran}"
            tvItemGuruKontak.text = "${guru.noHp}  |  ${guru.email}"

            btnEditGuru.setOnClickListener { onEditClick(guru) }
            btnHapusGuru.setOnClickListener { onHapusClick(guru) }
        }
    }

    override fun getItemCount(): Int = daftarGuru.size

    fun updateData(newList: List<GuruPiket>) {
        daftarGuru = newList
        notifyDataSetChanged()
    }
}
