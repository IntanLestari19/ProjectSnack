package com.example.ilw_pocky.manajemen_pengguna

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.STATUS_NONAKTIF
import com.example.ilw_pocky.data.model.UserModel
import com.example.ilw_pocky.data.model.namaRole
import com.example.ilw_pocky.databinding.FragmentManajemenPenggunaBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class ManajemenPenggunaFragment : Fragment() {
    private var _binding: FragmentManajemenPenggunaBinding? = null
    private val binding get() = _binding!!

    // Data pengguna diambil dari tabel "users" di Supabase
    private val daftarPengguna = mutableListOf<UserModel>()

    private lateinit var adapter: PenggunaAdapter

    // Username akun yang sedang login (dari SharedPreferences saat Login)
    private var usernameLogin = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentManajemenPenggunaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Manajemen Pengguna"
        }

        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        usernameLogin = sharedPref.getString("username", "") ?: ""

        adapter = PenggunaAdapter(
            context = requireContext(),
            daftarPengguna = daftarPengguna,
            usernameLogin = usernameLogin,
            onEditClick = { pengguna, _ ->
                bukaFormEdit(pengguna)
            },
            onHapusClick = { pengguna, _ ->
                konfirmasiHapus(pengguna)
            },
            onItemClick = { pengguna ->
                val status = if (pengguna.status == STATUS_NONAKTIF) "Nonaktif" else "Aktif"
                Snackbar.make(
                    binding.root,
                    "${pengguna.nama_lengkap} • @${pengguna.username} • ${namaRole(pengguna.role)} • $status",
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        )

        binding.listViewPengguna.adapter = adapter
        // Jika list kosong, ListView otomatis menampilkan teks ini
        binding.listViewPengguna.emptyView = binding.tvPenggunaKosong

        // Tombol Tambah -> buka form tambah pengguna (CREATE)
        binding.btnTambahPengguna.setOnClickListener {
            startActivity(Intent(requireContext(), PenggunaFormActivity::class.java))
        }
    }

    // Dipanggil setiap halaman tampil lagi (misal setelah kembali dari form)
    override fun onResume() {
        super.onResume()
        loadPengguna()
    }

    // READ: ambil semua data pengguna dari Supabase
    private fun loadPengguna() {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE getPengguna
                val data = SupabaseApiClient.apiService.getPengguna("created_at.asc")
                daftarPengguna.clear()
                daftarPengguna.addAll(data)
                if (_binding == null) return@launch
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                context?.let { Toast.makeText(it, "Gagal memuat data pengguna", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    // UPDATE: buka form dengan membawa data pengguna yang dipilih (Intent putExtra)
    private fun bukaFormEdit(pengguna: UserModel) {
        val intent = Intent(requireContext(), PenggunaFormActivity::class.java)
        intent.putExtra("EXTRA_MODE", "EDIT")
        intent.putExtra("EXTRA_ID", pengguna.id ?: -1L)
        intent.putExtra("EXTRA_NAMA", pengguna.nama_lengkap)
        intent.putExtra("EXTRA_EMAIL", pengguna.email)
        intent.putExtra("EXTRA_USERNAME", pengguna.username)
        intent.putExtra("EXTRA_ROLE", pengguna.role)
        intent.putExtra("EXTRA_STATUS", pengguna.status)
        intent.putExtra("EXTRA_AKUN_SENDIRI", pengguna.username == usernameLogin)
        startActivity(intent)
    }

    // DELETE: konfirmasi dulu sebelum menghapus
    private fun konfirmasiHapus(pengguna: UserModel) {
        // Pengaman tambahan: akun sendiri tidak boleh dihapus
        if (pengguna.username == usernameLogin) {
            Snackbar.make(binding.root, "Akun yang sedang dipakai tidak dapat dihapus", Snackbar.LENGTH_SHORT).show()
            return
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Pengguna")
            .setMessage("Yakin ingin menghapus akun ${pengguna.nama_lengkap} (@${pengguna.username})?")
            .setPositiveButton("Ya") { dialog, _ ->
                hapusPengguna(pengguna)
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun hapusPengguna(pengguna: UserModel) {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE hapusPengguna
                val response = SupabaseApiClient.apiService.hapusPengguna("eq.${pengguna.id}")
                if (response.isSuccessful) {
                    _binding?.let {
                        Snackbar.make(it.root, "${pengguna.nama_lengkap} berhasil dihapus", Snackbar.LENGTH_SHORT).show()
                    }
                    loadPengguna()
                } else {
                    context?.let { Toast.makeText(it, "Gagal menghapus pengguna", Toast.LENGTH_SHORT).show() }
                }
            } catch (e: Exception) {
                context?.let { Toast.makeText(it, "Gagal terhubung ke server", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
