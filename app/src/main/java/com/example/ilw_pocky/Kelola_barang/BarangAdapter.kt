package com.example.ilw_pocky.kelola_barang

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.model.BATAS_STOK_MENIPIS
import com.example.ilw_pocky.data.model.BarangModel
import com.example.ilw_pocky.databinding.ItemBarangBinding

class BarangAdapter(
    private var listBarang: List<BarangModel>,
    private val onEditClick: (BarangModel) -> Unit,
    private val onHapusClick: (BarangModel) -> Unit
) : RecyclerView.Adapter<BarangAdapter.BarangViewHolder>() {

    inner class BarangViewHolder(val binding: ItemBarangBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BarangViewHolder {
        val binding = ItemBarangBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return BarangViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BarangViewHolder, position: Int) {
        val item = listBarang[position]
        val context = holder.itemView.context

        with(holder.binding) {
            tvNamaBarang.text = item.nama_barang
            tvSkuBarang.text = "ID SKU: ${item.id_sku}"
            tvKategoriBadge.text = item.kategori
            tvLokasiBarang.text = "Lokasi: ${item.lokasi_penyimpanan}"
            tvKeteranganBarang.text = "Keterangan: ${item.keterangan?.ifBlank { "-" } ?: "-"}"

            // Stok menipis ditandai warna oranye
            if (item.stok <= BATAS_STOK_MENIPIS) {
                tvStokBarang.text = "${item.stok} Unit • Menipis"
                tvStokBarang.setTextColor(ContextCompat.getColor(context, R.color.logo_oranye))
            } else {
                tvStokBarang.text = "${item.stok} Unit"
                tvStokBarang.setTextColor(ContextCompat.getColor(context, R.color.logo_biru_tua))
            }

            val isPupuk = item.kategori.equals("PUPUK", ignoreCase = true)
            val badgeColor = if (isPupuk) R.color.primary_blue else R.color.logo_hijau
            tvKategoriBadge.setTextColor(ContextCompat.getColor(context, badgeColor))

            // Gambar dari image_url dimuat dengan Glide.
            // Jika kosong / gagal dimuat -> tampil ikon sesuai kategori
            val ikonKategori = if (isPupuk) R.drawable.ic_pupuk else R.drawable.ic_alat
            Glide.with(context)
                .load(item.image_url?.ifBlank { null })
                .placeholder(ikonKategori)
                .error(ikonKategori)
                .fallback(ikonKategori)
                .into(imgBarang)

            root.setOnClickListener {
                Toast.makeText(context, "Anda memilih ${item.nama_barang} (${item.id_sku})", Toast.LENGTH_SHORT).show()
            }

            // Aksi Edit & Hapus diteruskan ke KelolaBarangFragment
            btnEditBarang.setOnClickListener { onEditClick(item) }
            btnHapusBarang.setOnClickListener { onHapusClick(item) }
        }
    }

    override fun getItemCount(): Int = listBarang.size

    fun updateData(newList: List<BarangModel>) {
        listBarang = newList
        notifyDataSetChanged()
    }
}
