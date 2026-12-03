package com.smpn2wanadadi.sihadir.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.smpn2wanadadi.sihadir.databinding.ItemResetPasswordBinding
import com.smpn2wanadadi.sihadir.model.ResetPasswordRequest

class ResetPasswordAdapter(
    private var requests: List<ResetPasswordRequest>,
    private val onSelesaikanClick: (ResetPasswordRequest) -> Unit
) : RecyclerView.Adapter<ResetPasswordAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemResetPasswordBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemResetPasswordBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val req = requests[position]
        with(holder.binding) {
            tvResetItemNisEmail.text = req.nisOrEmail
            tvResetItemWaktu.text = "${req.tanggal}, ${req.jam}"
            val catatan = if (req.catatan.isNotEmpty()) "Catatan: ${req.catatan}" else "Tidak ada catatan tambahan"
            tvResetItemCatatan.text = catatan

            if (req.status == "Selesai") {
                btnSelesaikanReset.visibility = View.GONE
            } else {
                btnSelesaikanReset.visibility = View.VISIBLE
                btnSelesaikanReset.setOnClickListener { onSelesaikanClick(req) }
            }
        }
    }

    override fun getItemCount(): Int = requests.size

    fun updateData(newList: List<ResetPasswordRequest>) {
        requests = newList
        notifyDataSetChanged()
    }
}
