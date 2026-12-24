package com.example.ilw_pocky.pengajuan_barang

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.ilw_pocky.data.model.PengajuanModel
import com.example.ilw_pocky.data.model.namaStatus
import com.example.ilw_pocky.databinding.ItemPengajuanBinding

class PengajuanAdapter(
    private var listPengajuan: List<PengajuanModel>,
    private val onItemClick: (PengajuanModel) -> Unit
) : RecyclerView.Adapter<PengajuanAdapter.PengajuanViewHolder>() {

    inner class PengajuanViewHolder(val binding: ItemPengajuanBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PengajuanViewHolder {
        val binding = ItemPengajuanBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PengajuanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PengajuanViewHolder, position: Int) {
        val item = listPengajuan[position]
        val context = holder.itemView.context

        with(holder.binding) {
            tvKodePengajuan.text = item.kode_pesanan
            tvNamaBarangPengajuan.text = item.nama_barang
            tvSupplierPengajuan.text = "Supplier: ${item.nama_supplier}"
            tvJumlahPengajuan.text = "${item.jumlah} Unit"
            tvTanggalPengajuan.text = "Dibuat: ${formatTanggal(item.created_at)}"

            // Warna badge mengikuti status pengajuan
            tvStatusBadge.text = namaStatus(item.status)
            tvStatusBadge.setTextColor(ContextCompat.getColor(context, warnaStatus(item.status)))

            // Klik kartu -> detail pengajuan tampil di Bottom Sheet
            root.setOnClickListener { onItemClick(item) }
        }
    }

    override fun getItemCount(): Int = listPengajuan.size

    fun updateData(newList: List<PengajuanModel>) {
        listPengajuan = newList
        notifyDataSetChanged()
    }
}
