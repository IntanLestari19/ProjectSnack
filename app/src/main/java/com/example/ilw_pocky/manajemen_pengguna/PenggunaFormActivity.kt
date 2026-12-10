package com.example.ilw_pocky.manajemen_pengguna

import android.os.Bundle
import android.util.Patterns
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.ROLE_KARYAWAN
import com.example.ilw_pocky.data.model.ROLE_PEMILIK
import com.example.ilw_pocky.data.model.ROLE_SUPPLIER
import com.example.ilw_pocky.data.model.STATUS_AKTIF
import com.example.ilw_pocky.data.model.STATUS_NONAKTIF
import com.example.ilw_pocky.data.model.UserModel
import com.example.ilw_pocky.data.model.UserUpdateModel
import com.example.ilw_pocky.databinding.ActivityPenggunaFormBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import retrofit2.HttpException

// Form untuk TAMBAH (Create) dan EDIT (Update) data pengguna
class PenggunaFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPenggunaFormBinding

    // true jika form dibuka dari tombol Edit
    private var isEdit = false

    // Data dari Intent saat Edit
    private var idPengguna: Long = -1L
    private var roleLama: String? = null
    private var akunSendiri = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPenggunaFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isEdit = intent.getStringExtra("EXTRA_MODE") == "EDIT"

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = if (isEdit) "Edit Pengguna" else "Tambah Pengguna"
            subtitle = getString(R.string.app_sawit)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        if (isEdit) {
            isiDataEdit()
        }

        binding.btnSimpanPengguna.setOnClickListener {
            simpanPengguna()
        }
    }

    // Mengisi form dengan data pengguna yang dikirim lewat Intent (Pertemuan 4)
    private fun isiDataEdit() {
        binding.tvJudulForm.text = "Edit Pengguna"

        idPengguna = intent.getLongExtra("EXTRA_ID", -1L)
        roleLama = intent.getStringExtra("EXTRA_ROLE")
        akunSendiri = intent.getBooleanExtra("EXTRA_AKUN_SENDIRI", false)

        binding.etNama.setText(intent.getStringExtra("EXTRA_NAMA"))
        binding.etEmail.setText(intent.getStringExtra("EXTRA_EMAIL"))
        binding.etUsername.setText(intent.getStringExtra("EXTRA_USERNAME"))

        // Password tidak ditampilkan, cukup diisi jika ingin diganti
        binding.tilPassword.hint = "Password baru"
        binding.tilPassword.helperText = "Kosongkan jika password tidak diubah"

        // Role
        when (roleLama) {
            ROLE_SUPPLIER -> binding.chipSupplier.isChecked = true
            ROLE_KARYAWAN -> binding.chipKaryawan.isChecked = true
            else -> {
                // Akun pemilik kebun: role dikunci, tidak bisa diubah jadi karyawan/supplier
                binding.chipPemilik.visibility = View.VISIBLE
                binding.chipPemilik.isChecked = true
                binding.chipKaryawan.isEnabled = false
                binding.chipSupplier.isEnabled = false
            }
        }

        // Status
        if (intent.getStringExtra("EXTRA_STATUS") == STATUS_NONAKTIF) {
            binding.chipNonaktif.isChecked = true
        } else {
            binding.chipAktif.isChecked = true
        }

        // Akun yang sedang login: status dikunci agar admin tidak menonaktifkan dirinya sendiri
        if (akunSendiri) {
            binding.chipAktif.isEnabled = false
            binding.chipNonaktif.isEnabled = false
            binding.tvInfoForm.text = "Ini akun Anda. Role dan status tidak dapat diubah."
        } else {
            binding.tvInfoForm.text = "Akun nonaktif tidak dapat dipakai untuk login."
        }
    }

    private fun simpanPengguna() {
        val nama = binding.etNama.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        val role = when {
            binding.chipSupplier.isChecked -> ROLE_SUPPLIER
            binding.chipPemilik.isChecked -> ROLE_PEMILIK
            else -> ROLE_KARYAWAN
        }
        val status = if (binding.chipNonaktif.isChecked) STATUS_NONAKTIF else STATUS_AKTIF

        // Bersihkan pesan error sebelumnya
        binding.tilNama.error = null
        binding.tilEmail.error = null
        binding.tilUsername.error = null
        binding.tilPassword.error = null

        // Validasi input
        when {
            nama.isEmpty() -> { binding.tilNama.error = "Nama wajib diisi"; return }
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                binding.tilEmail.error = "Format email tidak valid"; return
            }
            username.isEmpty() || username.contains(" ") -> {
                binding.tilUsername.error = "Username wajib diisi & tanpa spasi"; return
            }
            // Saat Tambah password wajib, saat Edit boleh kosong
            !isEdit && password.length < 6 -> {
                binding.tilPassword.error = "Password minimal 6 karakter"; return
            }
            isEdit && password.isNotEmpty() && password.length < 6 -> {
                binding.tilPassword.error = "Password minimal 6 karakter"; return
            }
        }

        binding.btnSimpanPengguna.isEnabled = false

        lifecycleScope.launch {
            try {
                // Memanggil SERVICE cekUsername -> username tidak boleh dipakai akun lain
                val usernameSama = SupabaseApiClient.apiService.cekUsername("eq.$username")
                if (usernameSama.any { it.id != idPengguna }) {
                    binding.tilUsername.error = "Username sudah dipakai"
                    return@launch
                }

                // Memanggil SERVICE cekEmail -> email tidak boleh dipakai akun lain
                val emailSama = SupabaseApiClient.apiService.cekEmail("eq.$email")
                if (emailSama.any { it.id != idPengguna }) {
                    binding.tilEmail.error = "Email sudah dipakai"
                    return@launch
                }

                if (isEdit) {
                    // UPDATE -> Memanggil SERVICE updatePengguna
                    val dataBaru = UserUpdateModel(
                        nama_lengkap = nama,
                        email = email,
                        username = username,
                        role = if (roleLama == ROLE_PEMILIK || roleLama == null) null else role,
                        status = if (akunSendiri) null else status,
                        password = password.ifEmpty { null }
                    )
                    SupabaseApiClient.apiService.updatePengguna("eq.$idPengguna", dataBaru)
                    // Jika yang diedit akun sendiri, data login di SharedPreferences ikut diperbarui
                    if (akunSendiri) {
                        getSharedPreferences("user_pref", MODE_PRIVATE).edit()
                            .putString("username", username)
                            .putString("nama", nama)
                            .apply()
                    }
                    Toast.makeText(this@PenggunaFormActivity, "Data pengguna berhasil diperbarui", Toast.LENGTH_SHORT).show()
                } else {
                    // CREATE -> Memanggil SERVICE tambahPengguna
                    val penggunaBaru = UserModel(
                        nama_lengkap = nama,
                        email = email,
                        username = username,
                        password = password,
                        role = role,
                        status = status
                    )
                    SupabaseApiClient.apiService.tambahPengguna(penggunaBaru)
                    Toast.makeText(this@PenggunaFormActivity, "Pengguna berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                }
                finish()
            } catch (e: HttpException) {
                // 409 = data bentrok (username/email unique sudah dipakai)
                val pesan = if (e.code() == 409) "Username atau email sudah dipakai."
                else "Gagal menyimpan data (kode ${e.code()})."
                tampilkanPesan("Gagal Menyimpan", pesan)
            } catch (e: Exception) {
                tampilkanPesan(
                    "Gagal Menyimpan",
                    "Tidak dapat terhubung ke server. Periksa koneksi internet.\n(${e.message})"
                )
            } finally {
                binding.btnSimpanPengguna.isEnabled = true
            }
        }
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
