package com.example.ilw_pocky.pengajuan_barang

import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.model.STATUS_DIBATALKAN
import com.example.ilw_pocky.data.model.STATUS_DITOLAK
import com.example.ilw_pocky.data.model.STATUS_SELESAI
import java.text.SimpleDateFormat
import java.util.Locale

// Warna teks status dipakai di kartu, ringkasan, dan detail
fun warnaStatus(status: String?): Int = when (status) {
    STATUS_SELESAI -> R.color.logo_hijau
    STATUS_DITOLAK, STATUS_DIBATALKAN -> R.color.text_gray
    else -> R.color.logo_oranye
}

// "2026-12-24" -> "24 Des 2026"
fun formatTanggal(tanggal: String?): String {
    if (tanggal.isNullOrBlank()) return "-"
    return try {
        val dariDb = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(tanggal.take(10))
        SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(dariDb!!)
    } catch (e: Exception) {
        tanggal
    }
}
