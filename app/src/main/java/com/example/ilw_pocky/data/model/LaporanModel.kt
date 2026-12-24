package com.example.ilw_pocky.data.model

data class LaporanModel(
    val id_laporan: Long? = null,
    // id_sku jadi kosong (null) jika barangnya sudah dihapus
    val id_sku: String? = null,
    val nama_barang: String? = null,
    val kategori: String? = null,
    val barang_masuk: Int = 0,
    val barang_keluar: Int = 0,
    val stok_akhir: Int? = null,
    val keterangan: String? = null,
    val tanggal: String? = null,
    val created_at: String? = null
)
