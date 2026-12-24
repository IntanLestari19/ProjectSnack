package com.example.ilw_pocky.stok_menipis

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.BATAS_STOK_MENIPIS
import com.example.ilw_pocky.databinding.ActivityStokMenipisBinding
import com.example.ilw_pocky.pengajuan_barang.PengajuanFormActivity
import kotlinx.coroutines.launch

// Daftar barang yang stoknya menipis (stok <= BATAS_STOK_MENIPIS)
class StokMenipisActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStokMenipisBinding
    private lateinit var adapter: StokMenipisAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStokMenipisBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Monitoring Stok"
            subtitle = getString(R.string.app_sawit)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        // Tombol Ajukan -> buka form pengajuan, nama barang sudah terisi
        adapter = StokMenipisAdapter(emptyList()) { barang ->
            val intent = Intent(this, PengajuanFormActivity::class.java)
            intent.putExtra("EXTRA_BARANG", barang.nama_barang)
            startActivity(intent)
        }
        binding.rvStokMenipis.layoutManager = LinearLayoutManager(this)
        binding.rvStokMenipis.adapter = adapter
        binding.rvStokMenipis.isNestedScrollingEnabled = false
    }

    // Data dimuat ulang setiap halaman tampil (misal setelah stok diubah)
    override fun onResume() {
        super.onResume()
        loadStokMenipis()
    }

    // READ: ambil barang dari Supabase, lalu ambil yang stoknya menipis
    private fun loadStokMenipis() {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE getBarang (urut dari stok paling sedikit)
                val semuaBarang = SupabaseApiClient.apiService.getBarang("stok.asc")
                val stokMenipis = semuaBarang.filter { it.stok <= BATAS_STOK_MENIPIS }

                adapter.updateData(stokMenipis)
                binding.tvJumlahMenipis.text =
                    "${stokMenipis.size} barang dengan stok $BATAS_STOK_MENIPIS unit ke bawah"
                binding.tvStokAman.visibility = if (stokMenipis.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                Toast.makeText(this@StokMenipisActivity, "Gagal memuat data stok", Toast.LENGTH_SHORT).show()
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
