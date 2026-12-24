package com.example.ilw_pocky.Home

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.ilw_pocky.BaseActivity
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.STATUS_NONAKTIF
import com.example.ilw_pocky.databinding.ActivityLoginBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = getString(R.string.title_login)
            subtitle = getString(R.string.app_sawit)
            setDisplayHomeAsUpEnabled(false)
            setDisplayShowHomeEnabled(false)
        }

        // Klik Tombol Register With Gmail
        binding.btnRegisterGmail.setOnClickListener {
            val intent = Intent(this, InputEmailActivity::class.java)
            startActivity(intent)
        }

        // Klik Tombol Login
        binding.btnLogin.setOnClickListener {
            val username = binding.etName.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                tampilkanPesan("Login Gagal", "Username dan Password wajib diisi!")
            } else {
                loginAkun(username, password)
            }
        }

        binding.tvToRegis.setOnClickListener {
            val intent = Intent(this, RegisActivity::class.java)
            startActivity(intent)
        }

        // Teks Lupa kata sandi -> halaman Lupa Kata Sandi
        binding.tvForgot.setOnClickListener {
            val intent = Intent(this, LupaPasswordActivity::class.java)
            startActivity(intent)
        }
    }

    // Cek username & password ke tabel users di Supabase
    private fun loginAkun(username: String, password: String) {
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            try {
                // Memanggil SERVICE login -> hanya akun role pemilik_kebun yang boleh masuk
                val hasil = SupabaseApiClient.apiService.login(
                    username = "eq.$username",
                    password = "eq.$password",
                    role = "eq.pemilik_kebun"
                )

                if (hasil.isNotEmpty() && hasil[0].status == STATUS_NONAKTIF) {
                    // Akun dinonaktifkan lewat Manajemen Pengguna -> tidak boleh masuk
                    tampilkanPesan("Login Gagal", "Akun ini sedang nonaktif.")
                } else if (hasil.isNotEmpty()) {
                    val user = hasil[0]

                    // Simpan status login ke SharedPreferences (Pertemuan 6)
                    val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
                    val editor = sharedPref.edit()
                    editor.putBoolean("isLogin", true)
                    editor.putString("username", user.username)
                    editor.putString("nama", user.nama_lengkap)
                    editor.apply()

                    startActivity(Intent(this@LoginActivity, BaseActivity::class.java))
                    finish()
                } else {
                    tampilkanPesan("Login Gagal", "Username atau Password salah!")
                }
            } catch (e: Exception) {
                tampilkanPesan(
                    "Login Gagal",
                    "Tidak dapat terhubung ke server. Periksa koneksi internet.\n(${e.message})"
                )
            } finally {
                binding.btnLogin.isEnabled = true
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
}
