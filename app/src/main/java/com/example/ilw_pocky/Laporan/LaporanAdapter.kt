package com.example.ilw_pocky.Laporan

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.model.BATAS_STOK_MENIPIS
import com.example.ilw_pocky.data.model.LaporanModel
import com.example.ilw_pocky.databinding.ItemLaporanBinding

// Adapter RecyclerView untuk menampilkan riwayat laporan (pola Pertemuan 11 & 13)
// Laporan hanya untuk dilihat, tidak ada aksi Edit/Hapus
class LaporanAdapter(
    private var listLaporan: List<LaporanModel>
) : RecyclerView.Adapter<LaporanAdapter.LaporanViewHolder>() {

    inner class LaporanViewHolder(val binding: ItemLaporanBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LaporanViewHolder {
        val binding = ItemLaporanBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return LaporanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LaporanViewHolder, position: Int) {
        val item = listLaporan[position]
        val context = holder.itemView.context
        val isMasuk = item.barang_masuk > 0

        with(holder.binding) {
            // Nama & kategori diambil dari relasi tabel barang
            tvNamaLaporan.text = item.barang?.nama_barang ?: item.id_sku
            tvSkuLaporan.text = "ID SKU: ${item.id_sku} • ${item.barang?.kategori ?: "-"}"

            // Aksi barang: +jumlah (masuk, hijau) atau -jumlah (keluar, oranye)
            if (isMasuk) {
                tvAksiLaporan.text = "+${item.barang_masuk}"
                tvAksiLaporan.setTextColor(ContextCompat.getColor(context, R.color.logo_hijau))
            } else {
                tvAksiLaporan.text = "-${item.barang_keluar}"
                tvAksiLaporan.setTextColor(ContextCompat.getColor(context, R.color.logo_oranye))
            }

            val jenis = if (isMasuk) "Barang Masuk" else "Barang Keluar"
            tvTanggalLaporan.text = "Tanggal: ${item.tanggal ?: "-"} • $jenis"

            // Status dihitung dari stok akhir (tidak disimpan di database)
            val stokAkhir = item.stok_akhir ?: 0
            tvStokAkhirLaporan.text = "Stok Akhir: $stokAkhir Unit"
            if (stokAkhir <= BATAS_STOK_MENIPIS) {
                tvStatusLaporan.text = "MENIPIS"
                tvStatusLaporan.setTextColor(ContextCompat.getColor(context, R.color.logo_oranye))
            } else {
                tvStatusLaporan.text = "TERSEDIA"
                tvStatusLaporan.setTextColor(ContextCompat.getColor(context, R.color.logo_hijau))
            }

            val keterangan = item.keterangan
            if (keterangan.isNullOrBlank()) {
                tvKeteranganLaporan.visibility = View.GONE
            } else {
                tvKeteranganLaporan.visibility = View.VISIBLE
                tvKeteranganLaporan.text = "Keterangan: $keterangan"
            }
        }
    }

    override fun getItemCount(): Int = listLaporan.size

    fun updateData(newList: List<LaporanModel>) {
        listLaporan = newList
        notifyDataSetChanged()
    }
}
