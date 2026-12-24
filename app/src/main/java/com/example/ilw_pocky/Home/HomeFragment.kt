package com.example.ilw_pocky.Home

import android.content.Context.MODE_PRIVATE
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ilw_pocky.Home.info.InfoPalmventoryActivity
import com.example.ilw_pocky.R
import com.example.ilw_pocky.akun_saya.AkunSayaActivity
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.BarangModel
import com.example.ilw_pocky.databinding.FragmentHomeBinding
import com.example.ilw_pocky.stok_menipis.StokMenipisActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup Toolbar judul & subtitle
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = getString(R.string.app_sawit)
            subtitle = getString(R.string.tagline)
        }

        // ethas untuk slide info
        setHasOptionsMenu(true)

        // Akses SharedPreferences
        val sharedPref = requireContext().getSharedPreferences("user_pref", MODE_PRIVATE)

        // Tombol ke AlatPanenActivity (WebView)
        binding.btnWeb.setOnClickListener {
            startActivity(Intent(requireContext(), AlatPanenActivity::class.java))
        }

        // Kartu Monitoring Stok -> halaman Stok Menipis
        binding.cardMonitoringStok.setOnClickListener {
            startActivity(Intent(requireContext(), StokMenipisActivity::class.java))
        }

        // Kartu menu lain -> pindah ke tab di navigasi bawah
        binding.cardPengajuanBarang.setOnClickListener { bukaTab(R.id.pengajuan_barang) }
        binding.cardPengelolaanBarang.setOnClickListener { bukaTab(R.id.kelola_barang) }
        binding.cardLaporan.setOnClickListener { bukaTab(R.id.laporan) }

        // Tombol Logout
        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Apakah kamu yakin ingin keluar?")
                .setPositiveButton("Ya") { dialog, _ ->
                    sharedPref.edit().clear().apply()
                    dialog.dismiss()
                    requireActivity().finish()
                }
                .setNegativeButton("Batal") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
        }
    }

    // Grafik dimuat ulang setiap Home tampil, jadi ikut berubah setelah stok diedit
    override fun onResume() {
        super.onResume()
        loadGrafikStok()
    }

    // READ: ambil data barang dari Supabase untuk grafik stok
    private fun loadGrafikStok() {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE getBarang (urut dari stok terbanyak)
                val semuaBarang = SupabaseApiClient.apiService.getBarang("stok.desc")
                // Ditampilkan 6 barang saja agar nama di sumbu X tidak berdesakan
                setupBarChart(semuaBarang.take(6))
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal memuat grafik stok", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupBarChart(dataBarang: List<BarangModel>) {

        // 1. BarEntry (x = index, y = stok)
        val entries = ArrayList<BarEntry>()
        dataBarang.forEachIndexed { index, barang ->
            entries.add(BarEntry(index.toFloat(), barang.stok.toFloat()))
        }

        // 2. Dataset + styling
        val dataSet = BarDataSet(entries, getString(R.string.chart_label)).apply {
            color = ContextCompat.getColor(requireContext(), R.color.primary_blue)
            valueTextColor = ContextCompat.getColor(requireContext(), R.color.text_black)
            valueTextSize = 11f
        }

        // 3. Pasang ke chart
        val barData = BarData(dataSet).apply { barWidth = 0.5f }

        binding.barChartBarang.apply {
            data = barData

            description.isEnabled = false
            setFitBars(true)
            setDrawGridBackground(false)
            setScaleEnabled(false)
            setPinchZoom(false)
            legend.textColor = ContextCompat.getColor(requireContext(), R.color.text_gray)

            // Sumbu X: nama barang
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                valueFormatter = IndexAxisValueFormatter(dataBarang.map { it.nama_barang })
                granularity = 1f
                labelCount = dataBarang.size
                setDrawGridLines(false)
                textSize = 10f
                textColor = ContextCompat.getColor(requireContext(), R.color.text_black)
            }

            // Sumbu Y
            axisLeft.apply {
                axisMinimum = 0f
                textColor = ContextCompat.getColor(requireContext(), R.color.text_gray)
            }
            axisRight.isEnabled = false

            animateY(1000)
            invalidate()
        }
    }

    // Memilih menu di Bottom Navigation, halaman ikut berganti
    private fun bukaTab(idMenu: Int) {
        val navBawah = requireActivity().findViewById<BottomNavigationView>(R.id.bottom_nav_view)
        navBawah.selectedItemId = idMenu
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.home_toolbar_menu, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_akun -> {
                startActivity(Intent(requireContext(), AkunSayaActivity::class.java))
                true
            }
            R.id.action_profil -> {
                startActivity(Intent(requireContext(), ProfilActivity::class.java))
                true
            }
            R.id.action_info -> {
                val intent = Intent(requireContext(), InfoPalmventoryActivity::class.java)
                startActivity(intent)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}