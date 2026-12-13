package com.example.ilw_pocky.Laporan

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.LaporanModel
import com.example.ilw_pocky.databinding.DialogQrLaporanBinding
import com.example.ilw_pocky.databinding.FragmentLaporanBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class LaporanFragment : Fragment() {

    private var _binding: FragmentLaporanBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: LaporanAdapter

    // Semua data laporan dari Supabase & data yang sedang tampil (sudah difilter)
    private val daftarLaporan = mutableListOf<LaporanModel>()
    private var dataTampil: List<LaporanModel> = emptyList()

    // Filter yang sedang dipilih admin
    private var keyword = ""
    private var filterJenis = "SEMUA"          // SEMUA / MASUK / KELUAR
    private var tanggalMulai: String? = null    // format yyyy-MM-dd
    private var tanggalSelesai: String? = null

    // Dialog "simpan file" bawaan Android untuk menyimpan PDF (tidak perlu izin penyimpanan)
    private val simpanPdfLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
            if (uri != null) tulisPdf(uri)
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLaporanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Laporan"
        }

        // Setup RecyclerView + Adapter
        adapter = LaporanAdapter(emptyList())
        binding.rvLaporan.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLaporan.adapter = adapter

        // Pencarian berdasarkan nama barang / ID SKU
        binding.etCariLaporan.doAfterTextChanged { text ->
            keyword = text?.toString()?.trim() ?: ""
            tampilkanData()
        }

        // Filter jenis transaksi menggunakan ChipGroup (Pertemuan 10)
        binding.chipGroupJenis.setOnCheckedStateChangeListener { _, checkedIds ->
            filterJenis = when (checkedIds.firstOrNull()) {
                R.id.chipMasuk -> "MASUK"
                R.id.chipKeluar -> "KELUAR"
                else -> "SEMUA"
            }
            tampilkanData()
        }

        // Filter rentang tanggal
        binding.btnFilterTanggal.setOnClickListener { pilihRentangTanggal() }
        binding.btnResetTanggal.setOnClickListener {
            tanggalMulai = null
            tanggalSelesai = null
            binding.btnFilterTanggal.text = "📅 Semua"
            binding.btnResetTanggal.visibility = View.GONE
            tampilkanData()
        }

        // Download laporan (PDF) sesuai filter yang sedang aktif
        binding.btnPrintLaporan.setOnClickListener { downloadLaporan() }
        binding.btnQrLaporan.setOnClickListener { buatQrLaporan() }
    }

    // Data dimuat ulang setiap halaman tampil
    override fun onResume() {
        super.onResume()
        loadLaporan()
    }

    // READ: ambil semua laporan + nama & kategori barang (relasi id_sku)
    private fun loadLaporan() {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE getLaporan
                val data = SupabaseApiClient.apiService.getLaporan(
                    select = "*,barang(nama_barang,kategori,stok)",
                    order = "tanggal.desc,id_laporan.desc"
                )
                daftarLaporan.clear()
                daftarLaporan.addAll(data)
                tampilkanData()
            } catch (e: Exception) {
                context?.let {
                    Toast.makeText(it, "Gagal memuat data laporan", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Menampilkan data sesuai pencarian, jenis, dan rentang tanggal
    private fun tampilkanData() {
        if (_binding == null) return

        val kata = keyword.lowercase()
        dataTampil = daftarLaporan.filter { item ->
            val namaBarang = item.barang?.nama_barang?.lowercase() ?: ""
            val cocokCari = kata.isEmpty() ||
                    namaBarang.contains(kata) ||
                    item.id_sku.lowercase().contains(kata)
            val cocokJenis = when (filterJenis) {
                "MASUK" -> item.barang_masuk > 0
                "KELUAR" -> item.barang_keluar > 0
                else -> true
            }
            // Tanggal berformat yyyy-MM-dd sehingga bisa dibandingkan langsung
            val tanggal = item.tanggal ?: ""
            val cocokTanggal = (tanggalMulai == null || tanggal >= tanggalMulai!!) &&
                    (tanggalSelesai == null || tanggal <= tanggalSelesai!!)
            cocokCari && cocokJenis && cocokTanggal
        }

        adapter.updateData(dataTampil)
        binding.tvJumlahLaporan.text = "${dataTampil.size} DATA"
        binding.tvLaporanKosong.visibility = if (dataTampil.isEmpty()) View.VISIBLE else View.GONE
    }

    // Memilih rentang tanggal dengan MaterialDatePicker
    private fun pilihRentangTanggal() {
        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText("Pilih Rentang Tanggal Laporan")
            // pop-up
            .setTheme(com.google.android.material.R.style.ThemeOverlay_Material3_MaterialCalendar)
            .build()

        picker.addOnPositiveButtonClickListener { pilihan ->
            val formatDb = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val mulai = pilihan.first
            val selesai = pilihan.second
            if (mulai != null && selesai != null) {
                tanggalMulai = formatDb.format(Date(mulai))
                tanggalSelesai = formatDb.format(Date(selesai))
                val formatTampil = SimpleDateFormat("d MMM", Locale("id", "ID")).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                binding.btnFilterTanggal.text =
                    "📅 ${formatTampil.format(Date(mulai))} – ${formatTampil.format(Date(selesai))}"
                binding.btnResetTanggal.visibility = View.VISIBLE
                tampilkanData()
            }
        }
        picker.show(childFragmentManager, "rentang_tanggal")
    }

    // Tombol Download Laporan ditekan -> tampilkan dialog simpan file PDF
    private fun downloadLaporan() {
        if (dataTampil.isEmpty()) {
            Toast.makeText(requireContext(), "Tidak ada data laporan untuk di-download", Toast.LENGTH_SHORT).show()
            return
        }
        val jenis = when (filterJenis) {
            "MASUK" -> "Barang_Masuk"
            "KELUAR" -> "Barang_Keluar"
            else -> "Semua_Barang"
        }
        val hariIni = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        simpanPdfLauncher.launch("Laporan_${jenis}_$hariIni.pdf")
    }

    // Menulis isi PDF ke file yang dipilih admin
    private fun tulisPdf(uri: Uri) {
        val ctx = context ?: return
        val dataPdf = dataTampil
        val infoFilter = buatInfoFilter()
        val waktuDownload = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date())

        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    ctx.contentResolver.openOutputStream(uri)?.use { output ->
                        LaporanPdfGenerator.buatPdf(ctx, output, dataPdf, infoFilter, waktuDownload)
                    }
                }
                _binding?.let {
                    Snackbar.make(it.root, "Laporan berhasil di-download", Snackbar.LENGTH_LONG)
                        .setAction("Buka") { bukaPdf(uri) }
                        .show()
                }
            } catch (e: Exception) {
                Toast.makeText(ctx, "Gagal membuat file PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Kode QR: buat PDF -> upload -> link jadi QR
    private fun buatQrLaporan() {
        if (dataTampil.isEmpty()) {
            Toast.makeText(requireContext(), "Tidak ada data laporan", Toast.LENGTH_SHORT).show()
            return
        }
        val ctx = requireContext()
        val dataPdf = dataTampil
        val infoFilter = buatInfoFilter()
        val waktu = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).format(Date())
        val jenis = when (filterJenis) {
            "MASUK" -> "Barang_Masuk"
            "KELUAR" -> "Barang_Keluar"
            else -> "Semua_Barang"
        }
        val namaFile = "laporan/Laporan_${jenis}_${System.currentTimeMillis()}.pdf"

        binding.btnQrLaporan.isEnabled = false
        Snackbar.make(binding.root, "Menyiapkan QR laporan...", Snackbar.LENGTH_SHORT).show()

        lifecycleScope.launch {
            try {
                val isiPdf = withContext(Dispatchers.IO) {
                    ByteArrayOutputStream().use { output ->
                        LaporanPdfGenerator.buatPdf(ctx, output, dataPdf, infoFilter, waktu)
                        output.toByteArray()
                    }
                }
                val bodyPdf = object : RequestBody() {
                    override fun contentType(): MediaType? = null
                    override fun contentLength(): Long = isiPdf.size.toLong()
                    override fun writeTo(sink: BufferedSink) {
                        sink.write(isiPdf)
                    }
                }

                // Memanggil SERVICE uploadFoto (dipakai untuk file PDF)
                val response = SupabaseApiClient.apiService.uploadFoto(
                    url = SupabaseApiClient.urlUploadFoto(namaFile),
                    contentType = "application/pdf",
                    foto = bodyPdf
                )
                if (!response.isSuccessful) {
                    Toast.makeText(ctx, "Gagal upload laporan (kode ${response.code()})", Toast.LENGTH_LONG).show()
                    return@launch
                }

                val link = SupabaseApiClient.urlPublikFoto(namaFile)
                val qr = withContext(Dispatchers.Default) { createQR(link) }
                tampilkanQr(qr, link)
            } catch (e: Exception) {
                Toast.makeText(ctx, "Gagal membuat QR, periksa koneksi internet", Toast.LENGTH_SHORT).show()
            } finally {
                _binding?.btnQrLaporan?.isEnabled = true
            }
        }
    }

    private fun createQR(text: String): Bitmap {
        val writer = QRCodeWriter()
        val matrix = writer.encode(
            text,
            BarcodeFormat.QR_CODE,
            500,
            500,
            mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")
        )
        return Bitmap.createBitmap(500, 500, Bitmap.Config.RGB_565).apply {
            for (x in 0 until 500) {
                for (y in 0 until 500) {
                    setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
        }
    }

    private fun tampilkanQr(qr: Bitmap, link: String) {
        if (_binding == null) return
        val dialogBinding = DialogQrLaporanBinding.inflate(layoutInflater)
        dialogBinding.ivQrLaporan.setImageBitmap(qr)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("QR Laporan")
            .setView(dialogBinding.root)
            .setPositiveButton("Tutup", null)
            .setNeutralButton("Bagikan Link") { _, _ ->
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Laporan Palmventory: $link")
                }
                startActivity(Intent.createChooser(share, "Bagikan link laporan"))
            }
            .show()
    }

    // Keterangan filter yang ikut dicetak di PDF
    private fun buatInfoFilter(): String {
        val jenis = when (filterJenis) {
            "MASUK" -> "Barang Masuk"
            "KELUAR" -> "Barang Keluar"
            else -> "Semua (Masuk & Keluar)"
        }
        val cari = keyword.ifEmpty { "-" }
        val tanggal = if (tanggalMulai != null) "$tanggalMulai s/d $tanggalSelesai" else "Semua tanggal"
        return "Jenis: $jenis   |   Pencarian: $cari   |   Tanggal: $tanggal"
    }

    // Membuka PDF yang sudah di-download dengan aplikasi pembaca PDF di HP
    private fun bukaPdf(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(requireContext(), "Tidak ada aplikasi pembuka PDF di HP ini", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
