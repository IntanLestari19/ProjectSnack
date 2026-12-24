package com.example.ilw_pocky.akun_saya

import android.content.Context
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.STATUS_NONAKTIF
import com.example.ilw_pocky.data.model.namaRole
import com.example.ilw_pocky.databinding.ActivityAkunSayaBinding
import com.example.ilw_pocky.pengajuan_barang.formatTanggal
import kotlinx.coroutines.launch

// Halaman informasi akun yang sedang login (hanya menampilkan data)
class AkunSayaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAkunSayaBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAkunSayaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Akun Saya"
            subtitle = getString(R.string.app_sawit)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }
    }

    // Data dimuat ulang setiap halaman tampil (misal setelah akun diedit di menu Pengguna)
    override fun onResume() {
        super.onResume()
        loadAkun()
    }

    // READ: ambil data akun berdasarkan username yang tersimpan saat Login
    private fun loadAkun() {
        val sharedPref = getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val usernameLogin = sharedPref.getString("username", "") ?: ""

        lifecycleScope.launch {
            try {
                // Memanggil SERVICE cekUsername untuk mengambil data akun sendiri
                val akun = SupabaseApiClient.apiService.cekUsername("eq.$usernameLogin").firstOrNull()
                if (akun == null) {
                    Toast.makeText(this@AkunSayaActivity, "Data akun tidak ditemukan", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                binding.tvNamaAkun.text = akun.nama_lengkap
                binding.tvRoleAkun.text = namaRole(akun.role)
                binding.tvEmailAkun.text = akun.email
                binding.tvUsernameAkun.text = "@${akun.username}"
                binding.tvTerdaftarAkun.text = formatTanggal(akun.created_at)

                // Status aktif hijau, nonaktif abu-abu
                if (akun.status == STATUS_NONAKTIF) {
                    binding.tvStatusAkun.text = "Nonaktif"
                    binding.tvStatusAkun.setTextColor(ContextCompat.getColor(this@AkunSayaActivity, R.color.text_gray))
                } else {
                    binding.tvStatusAkun.text = "Aktif"
                    binding.tvStatusAkun.setTextColor(ContextCompat.getColor(this@AkunSayaActivity, R.color.logo_hijau))
                }
            } catch (e: Exception) {
                Toast.makeText(this@AkunSayaActivity, "Gagal memuat data akun", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
