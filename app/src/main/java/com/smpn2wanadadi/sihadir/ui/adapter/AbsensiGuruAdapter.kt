package com.smpn2wanadadi.sihadir.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.smpn2wanadadi.sihadir.R
import com.smpn2wanadadi.sihadir.databinding.ItemAbsensiHariIniBinding
import com.smpn2wanadadi.sihadir.model.Absensi
import com.smpn2wanadadi.sihadir.model.Siswa

data class ItemAbsensiGuru(
    val siswa: Siswa,
    val absensi: Absensi?
)

class AbsensiGuruAdapter(
    private var items: List<ItemAbsensiGuru>,
    private val onCatatIzinClick: (Siswa) -> Unit
) : RecyclerView.Adapter<AbsensiGuruAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAbsensiHariIniBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAbsensiHariIniBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val siswa = item.siswa
        val abs = item.absensi
        val context = holder.itemView.context

        with(holder.binding) {
            tvAbsNama.text = siswa.nama
            tvAbsNisKelas.text = "NIS: ${siswa.nis}  |  Kelas ${siswa.kelasId}"

            if (abs != null) {
                tvAbsStatusChip.text = abs.status
                btnAksiCatatIzin.visibility = View.GONE

                when (abs.status) {
                    "Hadir" -> {
                        tvAbsStatusChip.setBackgroundResource(R.drawable.bg_chip_hadir)
                        tvAbsStatusChip.setTextColor(ContextCompat.getColor(context, R.color.status_hadir))
                        val pulangText = if (abs.jamPulang.isNotEmpty()) abs.jamPulang else "Belum Pulang"
                        tvAbsWaktuKeterangan.text = "Masuk: ${abs.jamMasuk}  |  Pulang: $pulangText"
                    }
                    "Terlambat" -> {
                        tvAbsStatusChip.setBackgroundResource(R.drawable.bg_chip_terlambat)
                        tvAbsStatusChip.setTextColor(ContextCompat.getColor(context, R.color.status_terlambat))
                        val pulangText = if (abs.jamPulang.isNotEmpty()) abs.jamPulang else "Belum Pulang"
                        val ketLate = if (abs.keterangan.isNotEmpty()) " (${abs.keterangan})" else " (lewat 07:00)"
                        tvAbsWaktuKeterangan.text = "Masuk: ${abs.jamMasuk}$ketLate  |  Pulang: $pulangText"
                    }
                    "Izin" -> {
                        tvAbsStatusChip.setBackgroundResource(R.drawable.bg_chip_izin)
                        tvAbsStatusChip.setTextColor(ContextCompat.getColor(context, R.color.status_izin))
                        tvAbsWaktuKeterangan.text = "Ket: ${abs.keterangan.ifEmpty { "Izin" }}"
                    }
                    "Sakit" -> {
                        tvAbsStatusChip.setBackgroundResource(R.drawable.bg_chip_sakit)
                        tvAbsStatusChip.setTextColor(ContextCompat.getColor(context, R.color.status_sakit))
                        tvAbsWaktuKeterangan.text = "Ket: ${abs.keterangan.ifEmpty { "Sakit" }}"
                    }
                    else -> {
                        tvAbsStatusChip.setBackgroundResource(R.drawable.bg_chip_alpa)
                        tvAbsStatusChip.setTextColor(ContextCompat.getColor(context, R.color.status_alpa))
                        tvAbsWaktuKeterangan.text = "Tidak hadir tanpa keterangan"
                    }
                }
            } else {
                tvAbsStatusChip.text = "Belum Absen"
                tvAbsStatusChip.setBackgroundResource(R.drawable.bg_chip_alpa)
                tvAbsStatusChip.setTextColor(ContextCompat.getColor(context, R.color.status_alpa))
                tvAbsWaktuKeterangan.text = "Belum melakukan presensi masuk"
                btnAksiCatatIzin.visibility = View.VISIBLE
                btnAksiCatatIzin.setOnClickListener { onCatatIzinClick(siswa) }
            }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<ItemAbsensiGuru>) {
        items = newItems
        notifyDataSetChanged()
    }
}
