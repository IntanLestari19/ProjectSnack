package com.example.ilw_pocky.kelola_barang

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.BarangModel
import com.example.ilw_pocky.data.model.LaporanModel
import com.example.ilw_pocky.databinding.ActivityBarangFormBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import retrofit2.HttpException
import java.util.Calendar
import java.util.Locale

// Form untuk TAMBAH (Create) dan EDIT (Update) data barang
class BarangFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBarangFormBinding

    // true jika form dibuka dari tombol Edit
    private var isEdit = false

    // Foto baru yang dipilih dari galeri (belum di-upload)
    private var fotoBaruUri: Uri? = null

    // Alamat foto yang sudah tersimpan sebelumnya (saat Edit)
    private var imageUrlLama: String? = null

    // true jika admin menekan "Hapus Foto"
    private var hapusFoto = false

    // Pemilih foto bawaan Android (Photo Picker), tidak perlu izin akses galeri
    private val pilihFotoLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                fotoBaruUri = uri
                hapusFoto = false
                tampilkanPreviewFoto()
            }
        }

    // Kode kamera
    private var currentPhotoUri: Uri? = null

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                currentPhotoUri?.let { uri ->
                    fotoBaruUri = uri
                    hapusFoto = false
                    tampilkanPreviewFoto()
                    sendBroadcast(Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, uri))
                }
            } else {
                // batal foto, hapus file kosong
                currentPhotoUri?.let { contentResolver.delete(it, null, null) }
            }
        }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                openCamera()
            } else {
                Toast.makeText(this, "Izin kamera diperlukan", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBarangFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isEdit = intent.getStringExtra("EXTRA_MODE") == "EDIT"

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = if (isEdit) "Edit Barang" else "Tambah Barang"
            subtitle = getString(R.string.app_sawit)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        if (isEdit) {
            isiDataEdit()
        } else {
            tampilkanSkuOtomatis()
        }

        // Tombol kamera
        binding.btnAmbilFoto.setOnClickListener {
            if (hasCameraPermission()) {
                openCamera()
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        // Tombol galeri
        binding.btnPilihFoto.setOnClickListener {
            pilihFotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        // Tombol Hapus Foto -> barang kembali memakai ikon kategori
        binding.btnHapusFoto.setOnClickListener {
            fotoBaruUri = null
            hapusFoto = true
            tampilkanPreviewFoto()
        }

        // Jika kategori diganti & belum ada foto, ikon pratinjau ikut berganti
        binding.chipGroupKategori.setOnCheckedStateChangeListener { _, _ ->
            tampilkanPreviewFoto()
        }

        binding.btnSimpanBarang.setOnClickListener {
            simpanBarang()
        }

        tampilkanPreviewFoto()
    }

    // Mode Tambah: ID SKU tidak diketik admin, tetapi dibuat otomatis
    private fun tampilkanSkuOtomatis() {
        binding.etSku.isEnabled = false
        binding.tilSku.helperText = "ID SKU dibuat otomatis oleh sistem"
        binding.etSku.setText("Membuat ID...")

        lifecycleScope.launch {
            try {
                binding.etSku.setText(buatSkuBaru())
            } catch (e: Exception) {
                // Jika gagal, ID tetap dibuat ulang saat tombol Simpan ditekan
                binding.etSku.setText("Otomatis saat disimpan")
            }
        }
    }

    // Membuat ID SKU baru: melanjutkan nomor BRG terbesar di tabel barang
    // contoh: BRG02, BRG03, BRG04 sudah ada -> ID baru = BRG05
    private suspend fun buatSkuBaru(): String {
        // Memanggil SERVICE getBarang untuk melihat ID SKU yang sudah dipakai
        val semuaBarang = SupabaseApiClient.apiService.getBarang("id_sku.asc")
        val nomorTerbesar = semuaBarang
            .mapNotNull { Regex("^BRG(\\d+)$").find(it.id_sku)?.groupValues?.get(1)?.toIntOrNull() }
            .maxOrNull() ?: 0
        return "BRG" + (nomorTerbesar + 1).toString().padStart(2, '0')
    }

    // Mengisi form dengan data barang yang dikirim lewat Intent (Pertemuan 4)
    private fun isiDataEdit() {
        binding.tvJudulForm.text = "Edit Barang"

        binding.etSku.setText(intent.getStringExtra("EXTRA_SKU"))
        // ID SKU adalah primary key, jadi tidak boleh diubah saat edit
        binding.etSku.isEnabled = false
        binding.tilSku.helperText = "ID SKU tidak dapat diubah"

        binding.etNama.setText(intent.getStringExtra("EXTRA_NAMA"))
        binding.etStok.setText(intent.getIntExtra("EXTRA_STOK", 0).toString())
        binding.tilAlasanStok.visibility = View.VISIBLE
        binding.etLokasi.setText(intent.getStringExtra("EXTRA_LOKASI"))
        binding.etKeterangan.setText(intent.getStringExtra("EXTRA_KETERANGAN"))
        imageUrlLama = intent.getStringExtra("EXTRA_IMAGE")

        val kategori = intent.getStringExtra("EXTRA_KATEGORI") ?: "PUPUK"
        if (kategori.equals("ALAT KERJA", ignoreCase = true)) {
            binding.chipAlatKerja.isChecked = true
        } else {
            binding.chipPupuk.isChecked = true
        }
    }

    // Menampilkan pratinjau foto dengan Glide (Pertemuan 10 & 12)
    private fun tampilkanPreviewFoto() {
        val ikonKategori =
            if (binding.chipAlatKerja.isChecked) R.drawable.ic_alat else R.drawable.ic_pupuk
        val img = binding.imgPreviewFoto
        val adaFoto = fotoBaruUri != null || (!hapusFoto && !imageUrlLama.isNullOrBlank())

        when {
            // 1. Ada foto baru
            fotoBaruUri != null -> {
                aturTampilanFoto(img, adaFoto = true)
                Glide.with(this)
                    .load(fotoBaruUri)
                    .placeholder(ikonKategori)
                    .error(ikonKategori)
                    .into(img)
                binding.tvInfoFoto.text = "Foto baru siap, akan di-upload saat Simpan"
            }

            // 2. Barang sudah punya foto tersimpan (mode Edit)
            !hapusFoto && !imageUrlLama.isNullOrBlank() -> {
                aturTampilanFoto(img, adaFoto = true)
                Glide.with(this)
                    .load(imageUrlLama)
                    .placeholder(ikonKategori)
                    .error(ikonKategori)
                    .into(img)
                binding.tvInfoFoto.text = "Foto tersimpan"
            }

            // 3. Belum ada foto -> tampil ikon kategori
            else -> {
                Glide.with(this).clear(img)
                aturTampilanFoto(img, adaFoto = false)
                img.setImageResource(ikonKategori)
                binding.tvInfoFoto.text = "Belum ada foto, akan tampil ikon kategori"
            }
        }

        binding.btnAmbilFoto.text = if (adaFoto) "Foto Ulang" else "Ambil Foto"
        binding.btnHapusFoto.visibility = if (adaFoto) View.VISIBLE else View.GONE
    }

    // Foto ditampilkan penuh, ikon ditampilkan kecil di tengah
    private fun aturTampilanFoto(img: ImageView, adaFoto: Boolean) {
        val jarak = if (adaFoto) 0 else (24 * resources.displayMetrics.density).toInt()
        img.setPadding(jarak, jarak, jarak, jarak)
        img.scaleType = if (adaFoto) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
    }

    private fun simpanBarang() {
        // Saat Edit, ID SKU diambil dari form (tidak bisa diubah)
        val skuEdit = binding.etSku.text.toString().trim().uppercase()
        val nama = binding.etNama.text.toString().trim()
        val stokText = binding.etStok.text.toString().trim()
        val lokasi = binding.etLokasi.text.toString().trim()
        val keterangan = binding.etKeterangan.text.toString().trim()
        val alasanStok = binding.etAlasanStok.text.toString().trim()
        val kategori = if (binding.chipAlatKerja.isChecked) "ALAT KERJA" else "PUPUK"

        // Hapus pesan error sebelumnya
        binding.tilSku.error = null
        binding.tilNama.error = null
        binding.tilStok.error = null
        binding.tilLokasi.error = null

        // Validasi input
        var valid = true
        if (nama.isEmpty()) {
            binding.tilNama.error = "Nama barang wajib diisi"
            valid = false
        }
        val stok = stokText.toIntOrNull()
        if (stok == null || stok < 0) {
            binding.tilStok.error = "Stok wajib diisi angka 0 atau lebih"
            valid = false
        }
        if (lokasi.isEmpty()) {
            binding.tilLokasi.error = "Lokasi penyimpanan wajib diisi"
            valid = false
        }
        if (!valid || stok == null) return

        binding.btnSimpanBarang.isEnabled = false
        binding.btnSimpanBarang.text = "Menyimpan..."

        lifecycleScope.launch {
            try {
                val sku = if (isEdit) skuEdit else buatSkuBaru()

                // 1. Tentukan alamat foto yang akan disimpan ke kolom image_url
                val fotoBaru = fotoBaruUri
                val imageUrl = when {
                    fotoBaru != null -> uploadFoto(sku, fotoBaru)
                    hapusFoto -> ""
                    else -> imageUrlLama ?: ""
                }

                val barang = BarangModel(
                    id_sku = sku,
                    nama_barang = nama,
                    kategori = kategori,
                    stok = stok,
                    lokasi_penyimpanan = lokasi,
                    keterangan = keterangan,
                    image_url = imageUrl
                )

                // 2. Simpan data barang ke tabel, lalu catat perubahan stok ke Laporan
                var laporanTercatat = true
                if (isEdit) {
                    // Stok sebelum diubah (diambil dari data terbaru di Supabase)
                    // Memanggil SERVICE getBarangBySku
                    val stokSebelum = SupabaseApiClient.apiService
                        .getBarangBySku("eq.$sku").firstOrNull()?.stok
                        ?: intent.getIntExtra("EXTRA_STOK", stok)

                    // Memanggil SERVICE updateBarang (UPDATE)
                    SupabaseApiClient.apiService.updateBarang("eq.$sku", barang)

                    // Jika stok berubah -> selisihnya otomatis tercatat di Laporan
                    val selisih = stok - stokSebelum
                    if (selisih != 0) {
                        laporanTercatat = catatLaporanOtomatis(
                            sku = sku,
                            namaBarang = nama,
                            kategori = kategori,
                            masuk = if (selisih > 0) selisih else 0,
                            keluar = if (selisih < 0) -selisih else 0,
                            stokAkhir = stok,
                            keterangan = alasanStok.ifEmpty { "Perubahan stok melalui Kelola Barang" }
                        )
                    }
                    Toast.makeText(this@BarangFormActivity, "Data barang berhasil diperbarui", Toast.LENGTH_SHORT).show()
                } else {
                    // Memanggil SERVICE tambahBarang (CREATE)
                    SupabaseApiClient.apiService.tambahBarang(barang)

                    // Stok awal barang baru otomatis tercatat sebagai barang masuk
                    if (stok > 0) {
                        laporanTercatat = catatLaporanOtomatis(
                            sku = sku,
                            namaBarang = nama,
                            kategori = kategori,
                            masuk = stok,
                            keluar = 0,
                            stokAkhir = stok,
                            keterangan = "Stok awal barang baru"
                        )
                    }
                    Toast.makeText(this@BarangFormActivity, "Barang baru $sku berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                }

                if (!laporanTercatat) {
                    Toast.makeText(
                        this@BarangFormActivity,
                        "Perhatian: barang tersimpan, tetapi laporan gagal dicatat",
                        Toast.LENGTH_LONG
                    ).show()
                }
                // Kembali ke Kelola Barang, data dimuat ulang di onResume()
                finish()
            } catch (e: UploadFotoException) {
                tampilkanPesan(e.message ?: "Gagal meng-upload foto.")
            } catch (e: HttpException) {
                // 409 = ID SKU sudah ada di tabel (primary key bentrok)
                val pesan = if (e.code() == 409) {
                    "ID SKU sudah dipakai barang lain. Silakan tekan Simpan sekali lagi."
                } else {
                    "Gagal menyimpan data (kode ${e.code()})."
                }
                tampilkanPesan(pesan)
            } catch (e: Exception) {
                tampilkanPesan("Tidak dapat terhubung ke server. Periksa koneksi internet.")
            } finally {
                binding.btnSimpanBarang.isEnabled = true
                binding.btnSimpanBarang.text = "Simpan Data"
            }
        }
    }

    // Mencatat barang masuk/keluar ke tabel laporan secara otomatis
    // (Laporan tidak diisi manual, tetapi dari perubahan stok di Kelola Barang)
    private suspend fun catatLaporanOtomatis(
        sku: String,
        namaBarang: String,
        kategori: String,
        masuk: Int,
        keluar: Int,
        stokAkhir: Int,
        keterangan: String
    ): Boolean {
        return try {
            val laporan = LaporanModel(
                id_sku = sku,
                nama_barang = namaBarang,
                kategori = kategori,
                barang_masuk = masuk,
                barang_keluar = keluar,
                stok_akhir = stokAkhir,
                keterangan = keterangan,
                tanggal = tanggalHariIni()
            )
            // Memanggil SERVICE tambahLaporan
            SupabaseApiClient.apiService.tambahLaporan(laporan)
            true
        } catch (e: Exception) {
            false
        }
    }

    // Tanggal hari ini sesuai jam HP, format kolom date Supabase: yyyy-MM-dd
    private fun tanggalHariIni(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US, "%04d-%02d-%02d",
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    // Upload foto ke Supabase Storage, lalu kembalikan alamat publiknya
    private suspend fun uploadFoto(sku: String, uri: Uri): String {
        // Baca isi file foto dari galeri
        val tipeFile = contentResolver.getType(uri) ?: "image/jpeg"
        val isiFoto = withContext(Dispatchers.IO) {
            contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } ?: throw UploadFotoException("Foto tidak dapat dibaca. Coba pilih foto lain.")

        // Nama file unik: kode SKU + waktu upload (agar tidak menimpa foto lain)
        val ekstensi = if (tipeFile.contains("png")) "png" else "jpg"
        val namaFile = "${sku}_${System.currentTimeMillis()}.$ekstensi"

        // Isi file foto yang dikirim (tipe file dikirim lewat header Content-Type)
        val bodyFoto = object : RequestBody() {
            override fun contentType(): MediaType? = null
            override fun contentLength(): Long = isiFoto.size.toLong()
            override fun writeTo(sink: BufferedSink) {
                sink.write(isiFoto)
            }
        }

        // Memanggil SERVICE uploadFoto
        val response = SupabaseApiClient.apiService.uploadFoto(
            url = SupabaseApiClient.urlUploadFoto(namaFile),
            contentType = tipeFile,
            foto = bodyFoto
        )

        if (!response.isSuccessful) {
            val detail = response.errorBody()?.string() ?: ""
            throw UploadFotoException("Gagal meng-upload foto (kode ${response.code()}).\n$detail")
        }

        // Alamat publik foto -> disimpan ke kolom image_url
        return SupabaseApiClient.urlPublikFoto(namaFile)
    }

    private fun tampilkanPesan(pesan: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Gagal Menyimpan")
            .setMessage(pesan)
            .setPositiveButton("OK", null)
            .show()
    }

    // Tombol back di Toolbar
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    // Error khusus saat upload foto gagal
    // Fungsi kamera
    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun openCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        currentPhotoUri = createGalleryPhotoUri()
        intent.putExtra(MediaStore.EXTRA_OUTPUT, currentPhotoUri)
        cameraLauncher.launch(intent)
    }

    private fun createGalleryPhotoUri(): Uri {
        val folderName = "Palmventory"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "IMG_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            // Android 10 ke atas
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/${folderName}")
            }
        }
        return contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw RuntimeException("Gagal membuat URI MediaStore")
    }

    private class UploadFotoException(pesan: String) : Exception(pesan)
}
