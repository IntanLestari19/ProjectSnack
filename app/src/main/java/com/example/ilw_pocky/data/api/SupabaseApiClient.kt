package com.example.ilw_pocky.data.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
object SupabaseApiClient {
    // Project URL Supabase
    const val BASE_URL = "https://lcpajbcpohzstjzvsfnf.supabase.co/rest/v1/"

    // link key dari Supabase
    const val API_KEY = "sb_publishable_0UVnLP5e1cSVTu8jJClrrA_A--t6D8s"
    // Nama schema khusus project Palmventory
    const val SCHEMA = "palmventory"

    // Supabase Storage: tempat menyimpan file foto barang
    const val STORAGE_URL = "https://lcpajbcpohzstjzvsfnf.supabase.co/storage/v1/object/"
    const val BUCKET_FOTO = "foto-barang"

    // Alamat untuk meng-upload foto ke bucket
    fun urlUploadFoto(namaFile: String): String = "$STORAGE_URL$BUCKET_FOTO/$namaFile"

    // Alamat publik foto (disimpan ke kolom image_url, lalu dimuat oleh Glide)
    fun urlPublikFoto(namaFile: String): String = "${STORAGE_URL}public/$BUCKET_FOTO/$namaFile"

    val apiService: SupabaseApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApiService::class.java)
    }
}
