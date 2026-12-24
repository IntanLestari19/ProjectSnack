package com.example.ilw_pocky.Home

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.UserModel
import com.example.ilw_pocky.databinding.ActivityRegisBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class RegisActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = getString(R.string.title_regis)
            subtitle = getString(R.string.app_sawit)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        // 1. Ambil email dari Intent (dikirim dari InputEmailActivity)
        val passedEmail = intent.getStringExtra("EXTRA_EMAIL") ?: ""
        if (passedEmail.isNotEmpty()) {
            binding.etEmail.setText(passedEmail)
            binding.etEmail.isEnabled = false
            binding.etEmail.isFocusable = false
        }

        // 2. Tombol Registrasi Ditekan
        binding.btnRegis.setOnClickListener {
            val nama = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            // Validasi input
            when {
                nama.isEmpty() || email.isEmpty() || username.isEmpty() || password.isEmpty() -> {
                    tampilkanPesan("Validasi Gagal", "Semua field wajib diisi!")
                }
                username.contains(" ") -> {
                    tampilkanPesan("Validasi Gagal", "Username tidak boleh mengandung spasi!")
                }
                password.length < 6 -> {
                    tampilkanPesan("Validasi Gagal", "Password minimal 6 karakter!")
                }
                else -> {
                    // Data valid -> simpan ke tabel users di Supabase
                    registerAkun(nama, email, username, password)
                }
            }
        }

        // 3. Tombol / Teks Masuk Ditekan -> Kembali ke Halaman Login
        binding.tvToLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }
    }

    // Proses register ke Supabase menggunakan Coroutine (Pertemuan 12)
    private fun registerAkun(nama: String, email: String, username: String, password: String) {
        binding.btnRegis.isEnabled = false

        lifecycleScope.launch {
            try {
                // Memanggil SERVICE cekUsername -> pastikan username belum dipakai
                val userSama = SupabaseApiClient.apiService.cekUsername("eq.$username")
                if (userSama.isNotEmpty()) {
                    tampilkanPesan("Registrasi Gagal", "Username sudah digunakan, silakan pakai username lain.")
                    return@launch
                }

                // Memanggil SERVICE cekEmail -> pastikan email belum dipakai
                val emailSama = SupabaseApiClient.apiService.cekEmail("eq.$email")
                if (emailSama.isNotEmpty()) {
                    tampilkanPesan("Registrasi Gagal", "Email sudah terdaftar, silakan login.")
                    return@launch
                }

                // Memanggil SERVICE register -> insert akun baru ke tabel users
                // (kolom role tidak dikirim, otomatis terisi "pemilik_kebun")
                val userBaru = UserModel(
                    nama_lengkap = nama,
                    email = email,
                    username = username,
                    password = password
                )
                SupabaseApiClient.apiService.register(userBaru)

                // Tampilkan informasi "Registrasi Berhasil" lalu ke halaman Login
                MaterialAlertDialogBuilder(this@RegisActivity)
                    .setTitle("Informasi")
                    .setMessage("Registrasi Berhasil, silakan login.")
                    .setCancelable(false)
                    .setPositiveButton("OK") { _, _ ->
                        val intent = Intent(this@RegisActivity, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(intent)
                        finish()
                    }
                    .show()
            } catch (e: Exception) {
                tampilkanPesan(
                    "Registrasi Gagal",
                    "Tidak dapat terhubung ke server. Periksa koneksi internet.\n(${e.message})"
                )
            } finally {
                binding.btnRegis.isEnabled = true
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
