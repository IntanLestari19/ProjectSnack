package com.example.ilw_pocky.kelola_barang

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.BarangModel
import com.example.ilw_pocky.databinding.FragmentKelolaBarangBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

class KelolaBarangFragment : Fragment() {

    private var _binding: FragmentKelolaBarangBinding? = null
    private val binding get() = _binding!!

    // Data barang diambil dari tabel "barang" di Supabase
    private val daftarBarang = mutableListOf<BarangModel>()

    private var currentQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentKelolaBarangBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Kelola Barang"
        }

        setupTabsAndViewPager()
        setupSearch()

        // Tombol Tambah -> buka form tambah barang (CREATE)
        binding.btnTambahBarang.setOnClickListener {
            startActivity(Intent(requireContext(), BarangFormActivity::class.java))
        }
    }

    // Dipanggil setiap halaman tampil lagi
    override fun onResume() {
        super.onResume()
        loadBarang()
    }

    // READ: ambil semua data barang dari Supabase
    private fun loadBarang() {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE getBarang
                val data = SupabaseApiClient.apiService.getBarang("id_sku.asc")
                daftarBarang.clear()
                daftarBarang.addAll(data)

                if (_binding == null) return@launch
                setupStatistikDanBadge()
                notifyAllTabs()
            } catch (e: Exception) {
                context?.let { Toast.makeText(it, "Gagal memuat data barang", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    // UPDATE: buka form dengan membawa data barang yang dipilih (Intent putExtra)
    fun bukaFormEdit(barang: BarangModel) {
        val intent = Intent(requireContext(), BarangFormActivity::class.java)
        intent.putExtra("EXTRA_MODE", "EDIT")
        intent.putExtra("EXTRA_SKU", barang.id_sku)
        intent.putExtra("EXTRA_NAMA", barang.nama_barang)
        intent.putExtra("EXTRA_KATEGORI", barang.kategori)
        intent.putExtra("EXTRA_STOK", barang.stok)
        intent.putExtra("EXTRA_LOKASI", barang.lokasi_penyimpanan)
        intent.putExtra("EXTRA_KETERANGAN", barang.keterangan ?: "")
        intent.putExtra("EXTRA_IMAGE", barang.image_url ?: "")
        startActivity(intent)
    }

    // DELETE: konfirmasi dulu sebelum menghapus
    fun konfirmasiHapus(barang: BarangModel) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Barang")
            .setMessage(
                "Yakin ingin menghapus ${barang.nama_barang} (${barang.id_sku})?\n\n" +
                        "Riwayat laporan barang ini juga akan ikut terhapus."
            )
            .setPositiveButton("Ya") { dialog, _ ->
                hapusBarang(barang)
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun hapusBarang(barang: BarangModel) {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE hapusBarang
                val response = SupabaseApiClient.apiService.hapusBarang("eq.${barang.id_sku}")
                if (response.isSuccessful) {
                    _binding?.let {
                        Snackbar.make(it.root, "${barang.nama_barang} berhasil dihapus", Snackbar.LENGTH_SHORT).show()
                    }
                    loadBarang()
                } else {
                    context?.let { Toast.makeText(it, "Gagal menghapus barang", Toast.LENGTH_SHORT).show() }
                }
            } catch (e: Exception) {
                context?.let { Toast.makeText(it, "Gagal terhubung ke server", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun setupTabsAndViewPager() {
        val tabsAdapter = KelolaBarangTabsAdapter(this)
        binding.viewPagerBarang.adapter = tabsAdapter

        TabLayoutMediator(binding.tabLayoutBarang, binding.viewPagerBarang) { tab, position ->
            when (position) {
                0 -> {
                    tab.text = "Semua"
                    tab.icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_inventory)
                }
                1 -> {
                    tab.text = "Pupuk"
                    tab.icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_pupuk)
                }
                2 -> {
                    tab.text = "Alat Kerja"
                    tab.icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_alat)
                }
            }
        }.attach()
    }

    private fun setupSearch() {
        binding.searchViewBarang.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                currentQuery = query?.trim() ?: ""
                notifyAllTabs()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                currentQuery = newText?.trim() ?: ""
                notifyAllTabs()
                return true
            }
        })
    }

    fun getFilteredBarang(kategoriFilter: String): List<BarangModel> {
        val keyword = currentQuery.lowercase()
        return daftarBarang.filter { item ->
            val matchKategori = kategoriFilter == "SEMUA" ||
                    item.kategori.equals(kategoriFilter, ignoreCase = true)
            val matchSearch = keyword.isEmpty() ||
                    item.nama_barang.lowercase().contains(keyword) ||
                    item.id_sku.lowercase().contains(keyword)
            matchKategori && matchSearch
        }
    }

    private fun notifyAllTabs() {
        childFragmentManager.fragments.forEach { fragment ->
            if (fragment is TabBarangFragment) {
                fragment.refreshList()
            }
        }
    }

    private fun setupStatistikDanBadge() {
        binding.tvTotalJenisBarang.text = "${daftarBarang.size} Items"
        binding.tvTotalJumlahStok.text = "${daftarBarang.sumOf { it.stok }} Unit"

        val countSemua = daftarBarang.size
        val countPupuk = daftarBarang.count { it.kategori.equals("PUPUK", ignoreCase = true) }
        val countAlat = daftarBarang.count { it.kategori.equals("ALAT KERJA", ignoreCase = true) }

        binding.tabLayoutBarang.getTabAt(0)?.getOrCreateBadge()?.apply {
            isVisible = true
            number = countSemua
        }
        binding.tabLayoutBarang.getTabAt(1)?.getOrCreateBadge()?.apply {
            isVisible = true
            number = countPupuk
        }
        binding.tabLayoutBarang.getTabAt(2)?.getOrCreateBadge()?.apply {
            isVisible = true
            number = countAlat
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
