package com.example.ilw_pocky.data.model

// Batas stok yang dianggap "menipis"
const val BATAS_STOK_MENIPIS = 10

data class BarangModel(
    val id_sku: String,
    val nama_barang: String,
    val kategori: String,
    val stok: Int,
    val lokasi_penyimpanan: String,
    val keterangan: String? = null,
    val image_url: String? = null,
    val created_at: String? = null
)
