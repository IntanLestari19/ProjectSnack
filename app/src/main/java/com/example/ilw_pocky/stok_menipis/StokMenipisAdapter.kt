package com.example.ilw_pocky.stok_menipis

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.model.BarangModel
import com.example.ilw_pocky.databinding.ItemStokMenipisBinding

class StokMenipisAdapter(
    private var listBarang: List<BarangModel>,
    private val onAjukanClick: (BarangModel) -> Unit
) : RecyclerView.Adapter<StokMenipisAdapter.StokViewHolder>() {

    inner class StokViewHolder(val binding: ItemStokMenipisBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StokViewHolder {
        val binding = ItemStokMenipisBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return StokViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StokViewHolder, position: Int) {
        val item = listBarang[position]
        val context = holder.itemView.context

        with(holder.binding) {
            tvNamaBarang.text = item.nama_barang
            tvSkuBarang.text = "ID SKU: ${item.id_sku}"
            tvKategoriBadge.text = item.kategori
            tvLokasiBarang.text = "Lokasi: ${item.lokasi_penyimpanan}"
            tvStokBarang.text = if (item.stok == 0) "Habis" else "${item.stok} Unit • Menipis"

            val isPupuk = item.kategori.equals("PUPUK", ignoreCase = true)
            val badgeColor = if (isPupuk) R.color.primary_blue else R.color.logo_hijau
            tvKategoriBadge.setTextColor(ContextCompat.getColor(context, badgeColor))

            // Foto barang dengan Glide, jika kosong tampil ikon kategori
            val ikonKategori = if (isPupuk) R.drawable.ic_pupuk else R.drawable.ic_alat
            Glide.with(context)
                .load(item.image_url?.ifBlank { null })
                .placeholder(ikonKategori)
                .error(ikonKategori)
                .fallback(ikonKategori)
                .into(imgBarang)

            btnAjukan.setOnClickListener { onAjukanClick(item) }
        }
    }

    override fun getItemCount(): Int = listBarang.size

    fun updateData(newList: List<BarangModel>) {
        listBarang = newList
        notifyDataSetChanged()
    }
}
