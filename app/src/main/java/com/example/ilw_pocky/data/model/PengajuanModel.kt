package com.example.ilw_pocky.data.model

// Data pengajuan barang (pesanan ke supplier), tabel "pesanan_supplier"
data class PengajuanModel(
    val id: Long? = null,
    val kode_pesanan: String,
    val supplier_id: Long? = null,
    val nama_supplier: String,
    // Nama barang diketik sendiri oleh admin (barang yang dibeli dari supplier)
    val nama_barang: String,
    val jumlah: Int,
    val catatan: String? = null,
    val status: String? = null,
    val alasan: String? = null,
    val created_at: String? = null
)

// Model khusus untuk mengubah status pengajuan
data class PengajuanStatusModel(
    val status: String,
    val alasan: String? = null
)

// Status pengajuan: menunggu -> selesai / ditolak / dibatalkan
const val STATUS_MENUNGGU = "menunggu"
const val STATUS_SELESAI = "selesai"
const val STATUS_DITOLAK = "ditolak"
const val STATUS_DIBATALKAN = "dibatalkan"

// Mengubah nilai status di database menjadi teks yang enak dibaca
fun namaStatus(status: String?): String = when (status) {
    STATUS_SELESAI -> "Selesai"
    STATUS_DITOLAK -> "Tidak Diterima"
    STATUS_DIBATALKAN -> "Dibatalkan"
    else -> "Menunggu"
}
