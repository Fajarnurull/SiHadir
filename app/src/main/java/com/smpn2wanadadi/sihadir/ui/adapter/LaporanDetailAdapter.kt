package com.smpn2wanadadi.sihadir.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.smpn2wanadadi.sihadir.R
import com.smpn2wanadadi.sihadir.databinding.ItemLaporanSiswaBinding
import com.smpn2wanadadi.sihadir.model.Absensi
import com.smpn2wanadadi.sihadir.model.RekapSiswaPeriode
import com.smpn2wanadadi.sihadir.model.Siswa

sealed class LaporanItem {
    data class Harian(
        val siswa: Siswa,
        val absensi: Absensi?,
        val no: Int,
        val isLibur: Boolean = false,
        val keteranganLibur: String = ""
    ) : LaporanItem()
    data class Periode(val rekap: RekapSiswaPeriode, val no: Int) : LaporanItem()
}

class LaporanDetailAdapter(
    private var items: List<LaporanItem>,
    private val onItemClick: ((LaporanItem) -> Unit)? = null
) : RecyclerView.Adapter<LaporanDetailAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemLaporanSiswaBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLaporanSiswaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        with(holder.binding) {
            when (item) {
                is LaporanItem.Harian -> {
                    tvLapItemNo.text = "${item.no}."
                    tvLapItemNama.text = item.siswa.nama
                    val nisnStr = if (item.siswa.nisn.isNotEmpty()) "  |  NISN: ${item.siswa.nisn}" else ""
                    tvLapItemNis.text = "NIS: ${item.siswa.nis}$nisnStr  |  Kelas ${item.siswa.kelasId}"

                    val abs = item.absensi
                    if (abs != null) {
                        tvLapItemStatusOrPersen.text = abs.status
                        when (abs.status) {
                            "Hadir" -> {
                                tvLapItemStatusOrPersen.setBackgroundResource(R.drawable.bg_chip_hadir)
                                tvLapItemStatusOrPersen.setTextColor(ContextCompat.getColor(context, R.color.status_hadir))
                            }
                            "Terlambat" -> {
                                tvLapItemStatusOrPersen.setBackgroundResource(R.drawable.bg_chip_terlambat)
                                tvLapItemStatusOrPersen.setTextColor(ContextCompat.getColor(context, R.color.status_terlambat))
                            }
                            "Izin" -> {
                                tvLapItemStatusOrPersen.setBackgroundResource(R.drawable.bg_chip_izin)
                                tvLapItemStatusOrPersen.setTextColor(ContextCompat.getColor(context, R.color.status_izin))
                            }
                            "Sakit" -> {
                                tvLapItemStatusOrPersen.setBackgroundResource(R.drawable.bg_chip_sakit)
                                tvLapItemStatusOrPersen.setTextColor(ContextCompat.getColor(context, R.color.status_sakit))
                            }
                            else -> {
                                tvLapItemStatusOrPersen.setBackgroundResource(R.drawable.bg_chip_alpa)
                                tvLapItemStatusOrPersen.setTextColor(ContextCompat.getColor(context, R.color.status_alpa))
                            }
                        }

                        val masuk = if (abs.jamMasuk.isNotEmpty()) abs.jamMasuk else "-"
                        val pulang = if (abs.jamPulang.isNotEmpty()) abs.jamPulang else "-"
                        tvLapItemDetail.text = "Masuk: $masuk  |  Pulang: $pulang"

                        val keteranganTampil = when {
                            abs.status == "Terlambat" -> {
                                if (abs.keterangan.isNotEmpty()) abs.keterangan else "Terlambat (Masuk setelah pukul 07:00)"
                            }
                            abs.keterangan.isNotEmpty() -> abs.keterangan
                            else -> ""
                        }

                        if (keteranganTampil.isNotEmpty()) {
                            tvLapItemKeterangan.visibility = View.VISIBLE
                            tvLapItemKeterangan.text = "Keterangan: $keteranganTampil"
                        } else {
                            tvLapItemKeterangan.visibility = View.GONE
                        }
                    } else if (item.isLibur) {
                        tvLapItemStatusOrPersen.text = "Libur"
                        tvLapItemStatusOrPersen.setBackgroundResource(R.drawable.bg_chip_izin)
                        tvLapItemStatusOrPersen.setTextColor(ContextCompat.getColor(context, R.color.status_izin))
                        tvLapItemDetail.text = item.keteranganLibur.ifEmpty { "Libur Sekolah / Tanggal Merah (Presensi OFF)" }
                        tvLapItemKeterangan.visibility = View.GONE
                    } else {
                        tvLapItemStatusOrPersen.text = "Alpa"
                        tvLapItemStatusOrPersen.setBackgroundResource(R.drawable.bg_chip_alpa)
                        tvLapItemStatusOrPersen.setTextColor(ContextCompat.getColor(context, R.color.status_alpa))
                        tvLapItemDetail.text = "Tidak hadir tanpa keterangan"
                        tvLapItemKeterangan.visibility = View.GONE
                    }
                }
                is LaporanItem.Periode -> {
                    val r = item.rekap
                    tvLapItemNo.text = "${item.no}."
                    tvLapItemNama.text = r.siswa.nama
                    val nisnStr = if (r.siswa.nisn.isNotEmpty()) "  |  NISN: ${r.siswa.nisn}" else ""
                    tvLapItemNis.text = "NIS: ${r.siswa.nis}$nisnStr  |  Kelas ${r.siswa.kelasId}"

                    val persenStr = String.format("%.0f%%", r.persentase)
                    tvLapItemStatusOrPersen.text = persenStr
                    tvLapItemStatusOrPersen.setBackgroundResource(R.drawable.bg_chip_hadir)
                    tvLapItemStatusOrPersen.setTextColor(ContextCompat.getColor(context, R.color.primary))

                    tvLapItemDetail.text = "Hadir: ${r.jumlahHadir}  |  Terlambat: ${r.jumlahTerlambat}  |  Izin: ${r.jumlahIzin}  |  Sakit: ${r.jumlahSakit}  |  Alpa: ${r.jumlahAlpa}"
                    tvLapItemKeterangan.visibility = View.GONE
                }
            }

            root.setOnClickListener {
                onItemClick?.invoke(item)
            }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<LaporanItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}
