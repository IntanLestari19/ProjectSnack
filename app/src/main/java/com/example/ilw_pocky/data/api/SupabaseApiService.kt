package com.example.ilw_pocky.data.api

import com.example.ilw_pocky.data.model.BarangModel
import com.example.ilw_pocky.data.model.LaporanModel
import com.example.ilw_pocky.data.model.PengajuanModel
import com.example.ilw_pocky.data.model.PengajuanStatusModel
import com.example.ilw_pocky.data.model.UserModel
import com.example.ilw_pocky.data.model.UserUpdateModel
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url
interface SupabaseApiService {

    // SERVICE: cekUsername
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Accept-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @GET("users")
    suspend fun cekUsername(
        @Query("username") username: String
    ): List<UserModel>

    // SERVICE: cekEmail
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Accept-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @GET("users")
    suspend fun cekEmail(
        @Query("email") email: String
    ): List<UserModel>

    // SERVICE: register
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}",
        "Prefer: return=representation"
    )
    @POST("users")
    suspend fun register(
        @Body user: UserModel
    ): List<UserModel>

    // SERVICE: login
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Accept-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @GET("users")
    suspend fun login(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("role") role: String
    ): List<UserModel>

    // SERVICE: tambahPengguna
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}",
        "Prefer: return=representation"
    )
    @POST("users")
    suspend fun tambahPengguna(
        @Body user: UserModel
    ): List<UserModel>

    // SERVICE: getPengguna
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Accept-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @GET("users")
    suspend fun getPengguna(
        @Query("order") order: String
    ): List<UserModel>

    // SERVICE: updatePengguna
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}",
        "Prefer: return=representation"
    )
    @PATCH("users")
    suspend fun updatePengguna(
        @Query("id") id: String,
        @Body user: UserUpdateModel
    ): List<UserModel>

    // SERVICE: hapusPengguna
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @DELETE("users")
    suspend fun hapusPengguna(
        @Query("id") id: String
    ): Response<Unit>

    // SERVICE: getBarang
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Accept-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @GET("barang")
    suspend fun getBarang(
        @Query("order") order: String
    ): List<BarangModel>

    // SERVICE: getBarangBySku
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Accept-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @GET("barang")
    suspend fun getBarangBySku(
        @Query("id_sku") idSku: String
    ): List<BarangModel>

    // SERVICE: tambahBarang
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}",
        "Prefer: return=representation"
    )
    @POST("barang")
    suspend fun tambahBarang(
        @Body barang: BarangModel
    ): List<BarangModel>

    // SERVICE: updateBarang -> PATCH
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}",
        "Prefer: return=representation"
    )
    @PATCH("barang")
    suspend fun updateBarang(
        @Query("id_sku") idSku: String,
        @Body barang: BarangModel
    ): List<BarangModel>

    // SERVICE: uploadFoto -> POST
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Authorization: Bearer ${SupabaseApiClient.API_KEY}"
    )
    @POST
    suspend fun uploadFoto(
        @Url url: String,
        @Header("Content-Type") contentType: String,
        @Body foto: RequestBody
    ): Response<Unit>

    // SERVICE: hapusBarang -> DELETE
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @DELETE("barang")
    suspend fun hapusBarang(
        @Query("id_sku") idSku: String
    ): Response<Unit>

    // SERVICE: getLaporan
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Accept-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @GET("laporan")
    suspend fun getLaporan(
        @Query("select") select: String,
        @Query("order") order: String
    ): List<LaporanModel>

    // SERVICE: tambahLaporan -> POST /laporan
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}",
        "Prefer: return=representation"
    )
    @POST("laporan")
    suspend fun tambahLaporan(
        @Body laporan: LaporanModel
    ): List<LaporanModel>

    // SERVICE: getSupplier -> pengguna dengan role supplier
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Accept-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @GET("users")
    suspend fun getSupplier(
        @Query("role") role: String,
        @Query("order") order: String
    ): List<UserModel>

    // SERVICE: getPengajuan
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Accept-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @GET("pesanan_supplier")
    suspend fun getPengajuan(
        @Query("order") order: String
    ): List<PengajuanModel>

    // SERVICE: tambahPengajuan -> POST
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}",
        "Prefer: return=representation"
    )
    @POST("pesanan_supplier")
    suspend fun tambahPengajuan(
        @Body pengajuan: PengajuanModel
    ): List<PengajuanModel>

    // SERVICE: updatePengajuan -> PATCH (edit data pengajuan)
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}",
        "Prefer: return=representation"
    )
    @PATCH("pesanan_supplier")
    suspend fun updatePengajuan(
        @Query("id") id: String,
        @Body pengajuan: PengajuanModel
    ): List<PengajuanModel>

    // SERVICE: updateStatusPengajuan -> PATCH (ubah status saja)
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}",
        "Prefer: return=representation"
    )
    @PATCH("pesanan_supplier")
    suspend fun updateStatusPengajuan(
        @Query("id") id: String,
        @Body status: PengajuanStatusModel
    ): List<PengajuanModel>

    // SERVICE: hapusPengajuan -> DELETE
    @Headers(
        "apikey: ${SupabaseApiClient.API_KEY}",
        "Content-Profile: ${SupabaseApiClient.SCHEMA}"
    )
    @DELETE("pesanan_supplier")
    suspend fun hapusPengajuan(
        @Query("id") id: String
    ): Response<Unit>
}
