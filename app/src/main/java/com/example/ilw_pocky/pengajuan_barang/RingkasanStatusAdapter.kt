package com.example.ilw_pocky.pengajuan_barang

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.ilw_pocky.R
import com.example.ilw_pocky.databinding.ItemRingkasanStatusBinding

// Satu kotak ringkasan: status (null = Semua), label, dan jumlah pengajuannya
data class RingkasanStatus(
    val status: String?,
    val label: String,
    val jumlah: Int
)

// Adapter RecyclerView mode Grid untuk ringkasan jumlah pengajuan per status
class RingkasanStatusAdapter(
    private var listRingkasan: List<RingkasanStatus>,
    private val onItemClick: (RingkasanStatus) -> Unit
) : RecyclerView.Adapter<RingkasanStatusAdapter.RingkasanViewHolder>() {

    // Status yang sedang dipilih sebagai filter (null = Semua)
    var statusDipilih: String? = null

    inner class RingkasanViewHolder(val binding: ItemRingkasanStatusBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RingkasanViewHolder {
        val binding = ItemRingkasanStatusBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return RingkasanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RingkasanViewHolder, position: Int) {
        val item = listRingkasan[position]
        val context = holder.itemView.context
        val warna = if (item.status == null) R.color.logo_biru_tua else warnaStatus(item.status)

        with(holder.binding) {
            tvJumlahStatus.text = item.jumlah.toString()
            tvJumlahStatus.setTextColor(ContextCompat.getColor(context, warna))
            tvLabelStatus.text = item.label

            // Kotak yang sedang dipilih diberi garis tepi sesuai warna status
            val dipilih = item.status == statusDipilih
            root.strokeColor = ContextCompat.getColor(context, if (dipilih) warna else R.color.stroke_slide1)
            val density = context.resources.displayMetrics.density
            root.strokeWidth = ((if (dipilih) 2 else 1) * density).toInt()
            root.setCardBackgroundColor(
                ContextCompat.getColor(context, if (dipilih) R.color.biru_muda else R.color.white)
            )

            root.setOnClickListener { onItemClick(item) }
        }
    }

    override fun getItemCount(): Int = listRingkasan.size

    fun updateData(newList: List<RingkasanStatus>) {
        listRingkasan = newList
        notifyDataSetChanged()
    }
}
