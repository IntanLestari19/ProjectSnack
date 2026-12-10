package com.example.ilw_pocky.data.model

data class LaporanModel(
    val id_laporan: Long? = null,
    val id_sku: String,
    val barang_masuk: Int = 0,
    val barang_keluar: Int = 0,
    val stok_akhir: Int? = null,
    val keterangan: String? = null,
    val tanggal: String? = null,
    val created_at: String? = null,

    // Data barang yang ikut diambil lewat relasi id_sku

    val barang: BarangRingkasModel? = null
)

// Sebagian kolom tabel barang yang ditampilkan di Laporan
data class BarangRingkasModel(
    val nama_barang: String? = null,
    val kategori: String? = null,
    val stok: Int? = null
)
