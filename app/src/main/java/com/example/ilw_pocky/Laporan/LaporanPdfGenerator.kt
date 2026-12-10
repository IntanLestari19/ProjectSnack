package com.example.ilw_pocky.Laporan

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.ContextCompat
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.model.BATAS_STOK_MENIPIS
import com.example.ilw_pocky.data.model.LaporanModel
import java.io.OutputStream

/*
 * Membuat file PDF Laporan Barang Masuk & Keluar
 * menggunakan PdfDocument bawaan Android (tanpa library tambahan).
 * Ukuran kertas A4 landscape (842 x 595 point).
 */
object LaporanPdfGenerator {

    private const val LEBAR = 842
    private const val TINGGI = 595
    private const val MARGIN = 20f
    private const val TINGGI_BARIS = 20f

    // Judul kolom tabel & lebarnya (total = 802 = lebar kertas - margin kiri kanan)
    private val judulKolom = listOf(
        "No", "Tanggal", "ID SKU", "Nama Barang", "Kategori",
        "Masuk", "Keluar", "Stok Akhir", "Status", "Keterangan"
    )
    private val lebarKolom = listOf(28f, 70f, 55f, 150f, 70f, 50f, 50f, 60f, 65f, 204f)

    fun buatPdf(
        context: Context,
        output: OutputStream,
        data: List<LaporanModel>,
        infoFilter: String,
        tanggalDownload: String
    ) {
        val warnaUtama = ContextCompat.getColor(context, R.color.logo_biru_tua)

        val paintJudul = Paint().apply {
            color = warnaUtama
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val paintSubjudul = Paint().apply {
            color = Color.DKGRAY
            textSize = 9f
        }
        val paintHeaderTabel = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val paintIsi = Paint().apply {
            color = Color.BLACK
            textSize = 8.5f
        }
        val paintKotakHeader = Paint().apply { color = warnaUtama }
        val paintKotakSelang = Paint().apply { color = Color.rgb(240, 245, 250) }
        val paintGaris = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 0.5f
        }

        val pdf = PdfDocument()
        var nomorHalaman = 0
        lateinit var halaman: PdfDocument.Page
        lateinit var canvas: Canvas
        var y = 0f

        // Membuka halaman baru + menggambar judul kolom tabel
        fun halamanBaru() {
            nomorHalaman++
            val info = PdfDocument.PageInfo.Builder(LEBAR, TINGGI, nomorHalaman).create()
            halaman = pdf.startPage(info)
            canvas = halaman.canvas
            y = MARGIN

            if (nomorHalaman == 1) {
                // Kop laporan hanya di halaman pertama
                canvas.drawText("LAPORAN BARANG MASUK & KELUAR", MARGIN, y + 14f, paintJudul)
                y += 30f
                canvas.drawText("Palmventory - Sistem Manajemen Inventaris Kebun Sawit", MARGIN, y, paintSubjudul)
                y += 13f
                canvas.drawText(infoFilter, MARGIN, y, paintSubjudul)
                y += 13f
                canvas.drawText("Diunduh pada: $tanggalDownload", MARGIN, y, paintSubjudul)
                y += 14f
            }

            // Baris judul kolom
            canvas.drawRect(MARGIN, y, LEBAR - MARGIN, y + TINGGI_BARIS, paintKotakHeader)
            var x = MARGIN
            judulKolom.forEachIndexed { i, judul ->
                canvas.drawText(judul, x + 3f, y + 13f, paintHeaderTabel)
                x += lebarKolom[i]
            }
            y += TINGGI_BARIS
        }

        fun tutupHalaman() {
            canvas.drawText("Halaman $nomorHalaman", LEBAR - MARGIN - 50f, TINGGI - 10f, paintSubjudul)
            pdf.finishPage(halaman)
        }

        halamanBaru()

        if (data.isEmpty()) {
            canvas.drawText("Tidak ada data laporan.", MARGIN + 3f, y + 14f, paintIsi)
            y += TINGGI_BARIS
        }

        data.forEachIndexed { index, item ->
            // Pindah halaman jika baris berikutnya tidak muat
            if (y + TINGGI_BARIS > TINGGI - 30f) {
                tutupHalaman()
                halamanBaru()
            }

            if (index % 2 == 1) {
                canvas.drawRect(MARGIN, y, LEBAR - MARGIN, y + TINGGI_BARIS, paintKotakSelang)
            }

            val stokAkhir = item.stok_akhir ?: 0
            val isiKolom = listOf(
                (index + 1).toString(),
                item.tanggal ?: "-",
                item.id_sku,
                item.barang?.nama_barang ?: "-",
                item.barang?.kategori ?: "-",
                if (item.barang_masuk > 0) "+${item.barang_masuk}" else "-",
                if (item.barang_keluar > 0) "-${item.barang_keluar}" else "-",
                stokAkhir.toString(),
                if (stokAkhir <= BATAS_STOK_MENIPIS) "MENIPIS" else "TERSEDIA",
                item.keterangan?.ifBlank { "-" } ?: "-"
            )

            var x = MARGIN
            isiKolom.forEachIndexed { i, teks ->
                canvas.drawText(potongTeks(teks, paintIsi, lebarKolom[i] - 6f), x + 3f, y + 13f, paintIsi)
                x += lebarKolom[i]
            }
            canvas.drawLine(MARGIN, y + TINGGI_BARIS, LEBAR - MARGIN, y + TINGGI_BARIS, paintGaris)
            y += TINGGI_BARIS
        }

        // Ringkasan di bawah tabel
        if (y + 50f > TINGGI - 30f) {
            tutupHalaman()
            halamanBaru()
        }
        y += 18f
        val totalMasuk = data.sumOf { it.barang_masuk }
        val totalKeluar = data.sumOf { it.barang_keluar }
        canvas.drawText("Jumlah data: ${data.size} transaksi", MARGIN, y, paintIsi)
        y += 13f
        canvas.drawText("Total barang masuk: $totalMasuk Unit", MARGIN, y, paintIsi)
        y += 13f
        canvas.drawText("Total barang keluar: $totalKeluar Unit", MARGIN, y, paintIsi)

        tutupHalaman()
        pdf.writeTo(output)
        pdf.close()
    }

    // Memotong teks yang terlalu panjang agar tidak keluar dari kolom
    private fun potongTeks(teks: String, paint: Paint, lebarMaks: Float): String {
        if (paint.measureText(teks) <= lebarMaks) return teks
        var hasil = teks
        while (hasil.isNotEmpty() && paint.measureText("$hasil...") > lebarMaks) {
            hasil = hasil.dropLast(1)
        }
        return "$hasil..."
    }
}
