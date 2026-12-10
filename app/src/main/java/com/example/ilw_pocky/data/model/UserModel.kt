package com.example.ilw_pocky.data.model


data class UserModel(
    val id: Long? = null,
    val nama_lengkap: String,
    val email: String,
    val username: String,
    val password: String,
    val role: String? = null,
    val status: String? = null,
    val created_at: String? = null
)

// Model khusus untuk EDIT pengguna (Manajemen Pengguna).
data class UserUpdateModel(
    val nama_lengkap: String,
    val email: String,
    val username: String,
    val role: String? = null,
    val status: String? = null,
    val password: String? = null
)

// Pilihan role & status yang dipakai di aplikasi
const val ROLE_PEMILIK = "pemilik_kebun"
const val ROLE_KARYAWAN = "karyawan"
const val ROLE_SUPPLIER = "supplier"
const val STATUS_AKTIF = "aktif"
const val STATUS_NONAKTIF = "nonaktif"

// Mengubah nilai role di database menjadi teks yang enak dibaca
fun namaRole(role: String?): String = when (role) {
    ROLE_KARYAWAN -> "Karyawan"
    ROLE_SUPPLIER -> "Supplier"
    else -> "Pemilik Kebun"
}
