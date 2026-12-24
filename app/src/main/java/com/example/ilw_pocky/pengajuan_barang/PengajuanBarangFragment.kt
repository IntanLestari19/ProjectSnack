package com.example.ilw_pocky.pengajuan_barang

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.api.SupabaseApiClient
import com.example.ilw_pocky.data.model.PengajuanModel
import com.example.ilw_pocky.data.model.PengajuanStatusModel
import com.example.ilw_pocky.data.model.STATUS_DIBATALKAN
import com.example.ilw_pocky.data.model.STATUS_DITOLAK
import com.example.ilw_pocky.data.model.STATUS_MENUNGGU
import com.example.ilw_pocky.data.model.STATUS_SELESAI
import com.example.ilw_pocky.data.model.namaStatus
import com.example.ilw_pocky.databinding.FragmentPengajuanBarangBinding
import com.example.ilw_pocky.databinding.BottomSheetDetailPengajuanBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

// Daftar pengajuan barang (pesanan ke supplier) milik pemilik kebun
class PengajuanBarangFragment : Fragment() {

    private var _binding: FragmentPengajuanBarangBinding? = null
    private val binding get() = _binding!!

    // Data pengajuan diambil dari tabel "pesanan_supplier" di Supabase
    private var semuaPengajuan = listOf<PengajuanModel>()

    private lateinit var pengajuanAdapter: PengajuanAdapter
    private lateinit var ringkasanAdapter: RingkasanStatusAdapter

    // Filter status dari kotak ringkasan (null = Semua)
    private var filterStatus: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPengajuanBarangBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Pengajuan Barang"
        }

        // RecyclerView mode Grid: ringkasan jumlah pengajuan per status
        ringkasanAdapter = RingkasanStatusAdapter(emptyList()) { ringkasan ->
            filterStatus = ringkasan.status
            tampilkanData()
        }
        binding.rvRingkasanStatus.layoutManager = GridLayoutManager(requireContext(), 5)
        binding.rvRingkasanStatus.adapter = ringkasanAdapter
        binding.rvRingkasanStatus.isNestedScrollingEnabled = false

        // RecyclerView daftar pengajuan
        pengajuanAdapter = PengajuanAdapter(emptyList()) { pengajuan ->
            tampilkanDetail(pengajuan)
        }
        binding.rvPengajuan.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPengajuan.adapter = pengajuanAdapter
        binding.rvPengajuan.isNestedScrollingEnabled = false

        // Tombol Buat Pengajuan -> buka form (CREATE)
        binding.btnTambahPengajuan.setOnClickListener {
            startActivity(Intent(requireContext(), PengajuanFormActivity::class.java))
        }
    }

    // Dipanggil setiap halaman tampil lagi (misal setelah kembali dari form)
    override fun onResume() {
        super.onResume()
        loadPengajuan()
    }

    // READ: ambil semua data pengajuan dari Supabase
    private fun loadPengajuan() {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE getPengajuan
                semuaPengajuan = SupabaseApiClient.apiService.getPengajuan("created_at.desc")
                tampilkanData()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal memuat data pengajuan", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Menghitung ringkasan status lalu menampilkan daftar sesuai filter
    private fun tampilkanData() {
        fun hitung(status: String) = semuaPengajuan.count { (it.status ?: STATUS_MENUNGGU) == status }

        ringkasanAdapter.statusDipilih = filterStatus
        ringkasanAdapter.updateData(
            listOf(
                RingkasanStatus(null, "Semua", semuaPengajuan.size),
                RingkasanStatus(STATUS_MENUNGGU, "Menunggu", hitung(STATUS_MENUNGGU)),
                RingkasanStatus(STATUS_SELESAI, "Selesai", hitung(STATUS_SELESAI)),
                RingkasanStatus(STATUS_DITOLAK, "Ditolak", hitung(STATUS_DITOLAK)),
                RingkasanStatus(STATUS_DIBATALKAN, "Batal", hitung(STATUS_DIBATALKAN))
            )
        )

        val dataTampil = if (filterStatus == null) semuaPengajuan
        else semuaPengajuan.filter { (it.status ?: STATUS_MENUNGGU) == filterStatus }

        binding.tvJudulDaftar.text =
            if (filterStatus == null) "Daftar Pengajuan • Semua" else "Daftar Pengajuan • ${namaStatus(filterStatus)}"
        pengajuanAdapter.updateData(dataTampil)
        binding.tvPengajuanKosong.visibility = if (dataTampil.isEmpty()) View.VISIBLE else View.GONE
    }

    // Detail pengajuan ditampilkan di Bottom Sheet, tombol aksi menyesuaikan status
    private fun tampilkanDetail(pengajuan: PengajuanModel) {
        val dialog = BottomSheetDialog(requireContext())
        val sheet = BottomSheetDetailPengajuanBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val status = pengajuan.status ?: STATUS_MENUNGGU
        sheet.tvKodeDetail.text = pengajuan.kode_pesanan
        sheet.tvStatusDetail.text = namaStatus(status)
        sheet.tvStatusDetail.setTextColor(ContextCompat.getColor(requireContext(), warnaStatus(status)))
        sheet.tvBarangDetail.text = pengajuan.nama_barang
        sheet.tvSupplierDetail.text = pengajuan.nama_supplier
        sheet.tvJumlahDetail.text = "${pengajuan.jumlah} Unit"
        sheet.tvCatatanDetail.text = pengajuan.catatan?.ifBlank { "-" } ?: "-"
        sheet.tvDibuatDetail.text = formatTanggal(pengajuan.created_at)

        // Alasan hanya tampil jika pengajuan dibatalkan / tidak diterima
        if (pengajuan.alasan.isNullOrBlank()) {
            sheet.layoutAlasan.visibility = View.GONE
        } else {
            sheet.tvAlasanDetail.text = pengajuan.alasan
        }

        // Konfirmasi Terima hanya selama pengajuan masih menunggu
        if (status == STATUS_MENUNGGU) {
            sheet.btnAksiUtama.text = "Konfirmasi Terima"
            sheet.btnAksiUtama.setOnClickListener {
                dialog.dismiss()
                konfirmasiTerima(pengajuan)
            }
        } else {
            sheet.btnAksiUtama.visibility = View.GONE
        }

        // Edit & Batalkan hanya selama pengajuan masih menunggu
        val masihMenunggu = status == STATUS_MENUNGGU
        sheet.btnEditPengajuan.visibility = if (masihMenunggu) View.VISIBLE else View.GONE
        sheet.btnBatalkanPengajuan.visibility = if (masihMenunggu) View.VISIBLE else View.GONE

        // Hapus hanya untuk pengajuan yang sudah selesai / batal / ditolak
        val sudahBerakhir = status == STATUS_SELESAI || status == STATUS_DIBATALKAN || status == STATUS_DITOLAK
        sheet.btnHapusPengajuan.visibility = if (sudahBerakhir) View.VISIBLE else View.GONE

        sheet.btnEditPengajuan.setOnClickListener {
            dialog.dismiss()
            bukaFormEdit(pengajuan)
        }
        sheet.btnBatalkanPengajuan.setOnClickListener {
            dialog.dismiss()
            mintaAlasan("Batalkan Pengajuan", "Alasan pembatalan") { alasan ->
                ubahStatus(pengajuan, STATUS_DIBATALKAN, alasan)
            }
        }
        sheet.btnHapusPengajuan.setOnClickListener {
            dialog.dismiss()
            konfirmasiHapus(pengajuan)
        }

        dialog.show()
    }

    // UPDATE: buka form dengan membawa data pengajuan yang dipilih (Intent putExtra)
    private fun bukaFormEdit(pengajuan: PengajuanModel) {
        val intent = Intent(requireContext(), PengajuanFormActivity::class.java)
        intent.putExtra("EXTRA_MODE", "EDIT")
        intent.putExtra("EXTRA_ID", pengajuan.id ?: -1L)
        intent.putExtra("EXTRA_KODE", pengajuan.kode_pesanan)
        intent.putExtra("EXTRA_SUPPLIER_ID", pengajuan.supplier_id ?: -1L)
        intent.putExtra("EXTRA_SUPPLIER", pengajuan.nama_supplier)
        intent.putExtra("EXTRA_BARANG", pengajuan.nama_barang)
        intent.putExtra("EXTRA_JUMLAH", pengajuan.jumlah)
        intent.putExtra("EXTRA_CATATAN", pengajuan.catatan)
        startActivity(intent)
    }

    // UPDATE status: menunggu -> diproses -> dikirim -> sampai, atau dibatalkan
    private fun ubahStatus(pengajuan: PengajuanModel, statusBaru: String, alasan: String?) {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE updateStatusPengajuan
                SupabaseApiClient.apiService.updateStatusPengajuan(
                    "eq.${pengajuan.id}",
                    PengajuanStatusModel(status = statusBaru, alasan = alasan)
                )
                Snackbar.make(binding.root, "Status ${pengajuan.kode_pesanan}: ${namaStatus(statusBaru)}", Snackbar.LENGTH_SHORT).show()
                loadPengajuan()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal mengubah status", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Barang sudah sampai: diterima (stok bertambah) atau tidak diterima (isi alasan)
    private fun konfirmasiTerima(pengajuan: PengajuanModel) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Konfirmasi Penerimaan")
            .setMessage("Apakah ${pengajuan.jumlah} unit ${pengajuan.nama_barang} dari ${pengajuan.nama_supplier} diterima?")
            .setPositiveButton("Diterima") { dialog, _ ->
                terimaBarang(pengajuan)
                dialog.dismiss()
            }
            .setNegativeButton("Tidak Diterima") { dialog, _ ->
                dialog.dismiss()
                mintaAlasan("Barang Tidak Diterima", "Alasan tidak diterima") { alasan ->
                    ubahStatus(pengajuan, STATUS_DITOLAK, alasan)
                }
            }
            .setNeutralButton("Batal", null)
            .show()
    }

    // Diterima -> stok barang ditambah, tercatat di Laporan, status menjadi Selesai
    // Barang diterima -> pengajuan Selesai.
    // Stok tidak bertambah otomatis: admin menginput sendiri di Kelola Barang
    private fun terimaBarang(pengajuan: PengajuanModel) {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE updateStatusPengajuan -> Selesai
                SupabaseApiClient.apiService.updateStatusPengajuan(
                    "eq.${pengajuan.id}",
                    PengajuanStatusModel(status = STATUS_SELESAI)
                )
                Snackbar.make(
                    binding.root,
                    "Pengajuan selesai. Input ${pengajuan.nama_barang} di Kelola Barang.",
                    Snackbar.LENGTH_LONG
                ).show()
                loadPengajuan()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal mengonfirmasi penerimaan", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Dialog berisi kolom isian alasan (pembatalan / tidak diterima)
    private fun mintaAlasan(judul: String, hint: String, onSimpan: (String) -> Unit) {
        val input = EditText(requireContext()).apply {
            this.hint = hint
            setPadding(48, 32, 48, 32)
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(judul)
            .setView(input)
            .setPositiveButton("Simpan") { dialog, _ ->
                val alasan = input.text.toString().trim()
                if (alasan.isEmpty()) {
                    Toast.makeText(requireContext(), "Alasan wajib diisi", Toast.LENGTH_SHORT).show()
                } else {
                    onSimpan(alasan)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    // DELETE: konfirmasi dulu sebelum menghapus
    private fun konfirmasiHapus(pengajuan: PengajuanModel) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Pengajuan")
            .setMessage("Yakin ingin menghapus pengajuan ${pengajuan.kode_pesanan}?")
            .setPositiveButton("Ya") { dialog, _ ->
                hapusPengajuan(pengajuan)
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun hapusPengajuan(pengajuan: PengajuanModel) {
        lifecycleScope.launch {
            try {
                // Memanggil SERVICE hapusPengajuan
                val response = SupabaseApiClient.apiService.hapusPengajuan("eq.${pengajuan.id}")
                if (response.isSuccessful) {
                    Snackbar.make(binding.root, "Pengajuan ${pengajuan.kode_pesanan} berhasil dihapus", Snackbar.LENGTH_SHORT).show()
                    loadPengajuan()
                } else {
                    Toast.makeText(requireContext(), "Gagal menghapus pengajuan", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal terhubung ke server", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
