package com.example.ilw_pocky.Home

import android.os.Bundle
import android.util.Patterns
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.UserModel
import com.example.ilw_pocky.data.model.UserUpdateModel
import com.example.ilw_pocky.databinding.ActivityLupaPasswordBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

// Lupa kata sandi: cek username & email, lalu buat password baru
class LupaPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLupaPasswordBinding

    // Akun yang username & email-nya cocok
    private var akunDitemukan: UserModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLupaPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Lupa Kata Sandi"
            subtitle = getString(R.string.app_sawit)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        binding.btnCekAkun.setOnClickListener {
            cekAkun()
        }

        binding.btnSimpanPassword.setOnClickListener {
            simpanPassword()
        }
    }

    // Tahap 1: cek username & email ke tabel users
    private fun cekAkun() {
        val username = binding.etUsername.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()

        // Bersihkan pesan error sebelumnya
        binding.tilUsername.error = null
        binding.tilEmail.error = null

        // Validasi input
        when {
            username.isEmpty() -> { binding.tilUsername.error = "Username wajib diisi"; return }
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                binding.tilEmail.error = "Format email tidak valid"; return
            }
        }

        binding.btnCekAkun.isEnabled = false

        lifecycleScope.launch {
            try {
                // Memanggil SERVICE cekUsername
                val akun = SupabaseApiClient.apiService.cekUsername("eq.$username").firstOrNull()

                when {
                    akun == null -> binding.tilUsername.error = "Username tidak terdaftar"
                    !akun.email.equals(email, ignoreCase = true) ->
                        binding.tilEmail.error = "Email tidak sesuai dengan username"
                    else -> {
                        // Akun cocok -> kunci kolom tahap 1, tampilkan kolom password baru
                        akunDitemukan = akun
                        binding.etUsername.isEnabled = false
                        binding.etEmail.isEnabled = false
                        binding.btnCekAkun.visibility = View.GONE
                        binding.layoutPasswordBaru.visibility = View.VISIBLE
                        binding.tvInfoForm.text = "Akun ditemukan. Silakan buat password baru."
                    }
                }
            } catch (e: Exception) {
                tampilkanPesan(
                    "Gagal",
                    "Tidak dapat terhubung ke server. Periksa koneksi internet.\n(${e.message})"
                )
            } finally {
                binding.btnCekAkun.isEnabled = true
            }
        }
    }

    // Tahap 2: simpan password baru
    private fun simpanPassword() {
        val akun = akunDitemukan ?: return
        val password = binding.etPassword.text.toString().trim()
        val konfirmasi = binding.etKonfirmasi.text.toString().trim()

        // Bersihkan pesan error sebelumnya
        binding.tilPassword.error = null
        binding.tilKonfirmasi.error = null

        // Validasi input
        when {
            password.length < 6 -> { binding.tilPassword.error = "Password minimal 6 karakter"; return }
            password != konfirmasi -> { binding.tilKonfirmasi.error = "Password tidak sama"; return }
        }

        binding.btnSimpanPassword.isEnabled = false

        lifecycleScope.launch {
            try {
                // Memanggil SERVICE updatePengguna (hanya password yang diganti)
                val dataBaru = UserUpdateModel(
                    nama_lengkap = akun.nama_lengkap,
                    email = akun.email,
                    username = akun.username,
                    password = password
                )
                SupabaseApiClient.apiService.updatePengguna("eq.${akun.id}", dataBaru)

                Toast.makeText(this@LupaPasswordActivity, "Password berhasil diganti, silakan login", Toast.LENGTH_LONG).show()
                finish()
            } catch (e: Exception) {
                tampilkanPesan(
                    "Gagal Menyimpan",
                    "Tidak dapat terhubung ke server. Periksa koneksi internet.\n(${e.message})"
                )
            } finally {
                binding.btnSimpanPassword.isEnabled = true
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
