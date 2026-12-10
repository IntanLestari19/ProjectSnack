package com.example.ilw_pocky.manajemen_pengguna

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import com.example.ilw_pocky.R
import com.example.ilw_pocky.data.model.ROLE_KARYAWAN
import com.example.ilw_pocky.data.model.ROLE_SUPPLIER
import com.example.ilw_pocky.data.model.STATUS_NONAKTIF
import com.example.ilw_pocky.data.model.UserModel
import com.example.ilw_pocky.data.model.namaRole
import com.example.ilw_pocky.databinding.ItemPenggunaBinding

// Adapter ListView (ArrayAdapter) untuk daftar pengguna dari tabel users
class PenggunaAdapter(
    context: Context,
    private val daftarPengguna: MutableList<UserModel>,
    private val usernameLogin: String,
    private val onEditClick: (UserModel, Int) -> Unit,
    private val onHapusClick: (UserModel, Int) -> Unit,
    private val onItemClick: (UserModel) -> Unit
) : ArrayAdapter<UserModel>(context, 0, daftarPengguna) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val binding = ItemPenggunaBinding.inflate(
            LayoutInflater.from(context),
            parent,
            false
        )
        val view = binding.root
        val data = daftarPengguna[position]

        // Avatar inisial: huruf depan dari 2 kata pertama nama
        binding.tvInisial.text = buatInisial(data.nama_lengkap)

        // Warna lingkaran inisial sesuai role
        val warna = when (data.role) {
            ROLE_KARYAWAN -> R.color.logo_hijau
            ROLE_SUPPLIER -> R.color.logo_oranye
            else -> R.color.logo_biru_tua
        }
        binding.tvInisial.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(context, warna))

        // Akun yang sedang login diberi tanda "(Anda)"
        val akunSendiri = data.username == usernameLogin
        binding.tvNamaPengguna.text =
            if (akunSendiri) "${data.nama_lengkap} (Anda)" else data.nama_lengkap

        // Contoh tampilan: "Karyawan • Aktif"
        val status = if (data.status == STATUS_NONAKTIF) "Nonaktif" else "Aktif"
        binding.tvPeranStatus.text = "${namaRole(data.role)} • $status"

        // Akun yang sedang login tidak boleh dihapus, tombol Hapus disembunyikan
        binding.btnHapus.visibility = if (akunSendiri) View.GONE else View.VISIBLE

        // Aksi klik seluruh kartu
        view.setOnClickListener {
            onItemClick(data)
        }

        // Aksi klik tombol Edit
        binding.btnEdit.setOnClickListener {
            onEditClick(data, position)
        }

        // Aksi klik tombol Hapus
        binding.btnHapus.setOnClickListener {
            onHapusClick(data, position)
        }

        return view
    }

    // "Siti Rahma" -> "SR", "Budi" -> "B"
    private fun buatInisial(nama: String): String {
        return nama.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "?" }
    }
}
