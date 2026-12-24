package com.example.ilw_pocky.pengajuan_barang

import android.os.Bundle
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.PengajuanModel
import com.example.ilw_pocky.data.model.ROLE_SUPPLIER
import com.example.ilw_pocky.data.model.STATUS_MENUNGGU
import com.example.ilw_pocky.data.model.STATUS_NONAKTIF
import com.example.ilw_pocky.data.model.UserModel
import com.example.ilw_pocky.databinding.ActivityPengajuanFormBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Form untuk TAMBAH (Create) dan EDIT (Update) pengajuan barang ke supplier
class PengajuanFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPengajuanFormBinding

    // true jika form dibuka dari tombol Edit
    private var isEdit = false
    private var idPengajuan: Long = -1L
    private var kodeLama: String? = null

    // Supplier dipilih dari dropdown (akun dengan role supplier)
    private var daftarSupplier = listOf<UserModel>()
    private var supplierDipilih: UserModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPengajuanFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isEdit = intent.getStringExtra("EXTRA_MODE") == "EDIT"

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = if (isEdit) "Edit Pengajuan" else "Buat Pengajuan"
            subtitle = getString(R.string.app_sawit)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        if (isEdit) {
            isiDataEdit()
        } else {
            // Dari halaman Stok Menipis: nama barang langsung terisi
            binding.etNamaBarang.setText(intent.getStringExtra("EXTRA_BARANG"))
        }

        // Supplier dipilih dari dropdown -> simpan data supplier yang dipilih
        binding.etSupplier.setOnItemClickListener { _, _, posisi, _ ->
            supplierDipilih = daftarSupplier[posisi]
            binding.tilSupplier.error = null
        }

        binding.etNamaBarang.doAfterTextChanged {
            binding.tilNamaBarang.error = null
        }

        binding.btnSimpanPengajuan.setOnClickListener {
            simpanPengajuan()
        }

        loadData()
    }

    // Mengisi form dengan data pengajuan yang dikirim lewat Intent
    private fun isiDataEdit() {
        binding.tvJudulForm.text = "Edit Pengajuan"
        idPengajuan = intent.getLongExtra("EXTRA_ID", -1L)
        kodeLama = intent.getStringExtra("EXTRA_KODE")

        // false: teks diisi tanpa membuka daftar dropdown
        binding.etSupplier.setText(intent.getStringExtra("EXTRA_SUPPLIER"), false)
        binding.etNamaBarang.setText(intent.getStringExtra("EXTRA_BARANG"))
        binding.etJumlah.setText(intent.getIntExtra("EXTRA_JUMLAH", 0).toString())
        binding.etCatatan.setText(intent.getStringExtra("EXTRA_CATATAN"))
    }

    // READ: ambil daftar supplier dari Supabase
    private fun loadData() {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE getSupplier (supplier nonaktif tidak ditampilkan)
                daftarSupplier = SupabaseApiClient.apiService
                    .getSupplier("eq.$ROLE_SUPPLIER", "nama_lengkap.asc")
                    .filter { it.status != STATUS_NONAKTIF }

                // Nama supplier dimasukkan ke dropdown lewat ArrayAdapter
                val namaSupplier = daftarSupplier.map { it.nama_lengkap }
                val adapter = ArrayAdapter(
                    this@PengajuanFormActivity,
                    android.R.layout.simple_list_item_1,
                    namaSupplier
                )
                binding.etSupplier.setAdapter(adapter)

                if (daftarSupplier.isEmpty()) {
                    binding.tilSupplier.helperText =
                        "Belum ada akun supplier. Tambahkan dulu di menu Pengguna dengan role Supplier."
                }

                // Saat Edit: tandai supplier lama sebagai pilihan
                if (isEdit) {
                    val idSupplier = intent.getLongExtra("EXTRA_SUPPLIER_ID", -1L)
                    supplierDipilih = daftarSupplier.find { it.id == idSupplier }
                }
            } catch (e: Exception) {
                Toast.makeText(this@PengajuanFormActivity, "Gagal memuat supplier: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun simpanPengajuan() {
        val supplier = supplierDipilih
        val nama = binding.etNamaBarang.text.toString().trim()
        val jumlah = binding.etJumlah.text.toString().trim().toIntOrNull() ?: 0
        val catatan = binding.etCatatan.text.toString().trim()

        // Bersihkan pesan error sebelumnya
        binding.tilSupplier.error = null
        binding.tilNamaBarang.error = null
        binding.tilJumlah.error = null

        // Validasi input
        when {
            supplier == null -> { binding.tilSupplier.error = "Pilih supplier"; return }
            nama.isEmpty() -> { binding.tilNamaBarang.error = "Nama barang wajib diisi"; return }
            jumlah <= 0 -> { binding.tilJumlah.error = "Jumlah minimal 1"; return }
        }

        val pengajuan = PengajuanModel(
            kode_pesanan = kodeLama ?: buatKodePengajuan(),
            supplier_id = supplier!!.id,
            nama_supplier = supplier.nama_lengkap,
            nama_barang = nama,
            jumlah = jumlah,
            catatan = catatan.ifEmpty { null },
            status = if (isEdit) null else STATUS_MENUNGGU
        )

        binding.btnSimpanPengajuan.isEnabled = false

        lifecycleScope.launch {
            try {
                if (isEdit) {
                    // UPDATE -> Memanggil SERVICE updatePengajuan
                    SupabaseApiClient.apiService.updatePengajuan("eq.$idPengajuan", pengajuan)
                    Toast.makeText(this@PengajuanFormActivity, "Pengajuan berhasil diperbarui", Toast.LENGTH_SHORT).show()
                } else {
                    // CREATE -> Memanggil SERVICE tambahPengajuan
                    SupabaseApiClient.apiService.tambahPengajuan(pengajuan)
                    Toast.makeText(this@PengajuanFormActivity, "Pengajuan berhasil dibuat", Toast.LENGTH_SHORT).show()
                }
                finish()
            } catch (e: Exception) {
                tampilkanPesan(
                    "Gagal Menyimpan",
                    "Tidak dapat menyimpan pengajuan. Periksa koneksi internet.\n(${e.message})"
                )
            } finally {
                binding.btnSimpanPengajuan.isEnabled = true
            }
        }
    }

    // Contoh kode: PO-261224-093512
    private fun buatKodePengajuan(): String {
        return "PO-" + SimpleDateFormat("yyMMdd-HHmmss", Locale.US).format(Date())
    }

    private fun tampilkanPesan(judul: String, pesan: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(judul)
            .setMessage(pesan)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
