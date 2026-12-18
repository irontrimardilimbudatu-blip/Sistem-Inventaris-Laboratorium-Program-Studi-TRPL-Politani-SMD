package com.example.data.remote

import android.content.Context
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ApiResponse<T>(
    val success: Boolean = false,
    val message: String = "",
    val data: T? = null
)

@JsonClass(generateAdapter = true)
data class PingData(
    val database: String = "",
    val timestamp: Long = 0L
)

@JsonClass(generateAdapter = true)
data class RemoteUserDto(
    @Json(name = "google_uid") val googleUid: String = "",
    val email: String = "",
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "identity_number") val identityNumber: String = "-",
    val role: String = "MAHASISWA",
    @Json(name = "campus_name") val campusName: String = "Politeknik Pertanian Negeri Samarinda",
    val username: String? = null,
    @Json(name = "photo_url") val photoUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class CampusAuthRequest(
    val action: String,
    @Json(name = "campus_name") val campusName: String,
    val username: String,
    val password: String,
    @Json(name = "full_name") val fullName: String? = null,
    @Json(name = "identity_number") val identityNumber: String? = null,
    val email: String? = null,
    val role: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoteItemDto(
    val id: Long = 0,
    val code: String = "",
    val name: String = "",
    val specification: String = "",
    val category: String = "ALAT",
    val unit: String = "Unit",
    @Json(name = "total_stock") val totalStock: Int = 0,
    @Json(name = "available_stock") val availableStock: Int = 0,
    @Json(name = "damaged_count") val damagedCount: Int = 0,
    @Json(name = "lost_count") val lostCount: Int = 0,
    val location: String = "Lab TRPL",
    @Json(name = "image_key") val imageKey: String = "img_item_01"
)

@JsonClass(generateAdapter = true)
data class RemoteLoanDto(
    val id: Long = 0,
    @Json(name = "transaction_code") val transactionCode: String = "",
    @Json(name = "item_id") val itemId: Long = 0,
    @Json(name = "item_code") val itemCode: String = "",
    @Json(name = "item_name") val itemName: String = "",
    @Json(name = "item_category") val itemCategory: String = "ALAT",
    @Json(name = "item_unit") val itemUnit: String = "Unit",
    @Json(name = "borrower_uid") val borrowerUid: String = "",
    @Json(name = "borrower_email") val borrowerEmail: String = "",
    @Json(name = "borrower_name") val borrowerName: String = "",
    @Json(name = "borrower_identity") val borrowerIdentity: String = "",
    @Json(name = "borrower_role") val borrowerRole: String = "MAHASISWA",
    val quantity: Int = 0,
    @Json(name = "borrow_date_millis") val borrowDateMillis: Long = 0,
    @Json(name = "expected_return_date_millis") val expectedReturnDateMillis: Long? = null,
    @Json(name = "actual_return_date_millis") val actualReturnDateMillis: Long? = null,
    val purpose: String = "",
    val status: String = "MENUNGGU_VERIFIKASI",
    @Json(name = "rejection_reason") val rejectionReason: String? = null,
    @Json(name = "verified_by") val verifiedBy: String? = null,
    @Json(name = "verified_at_millis") val verifiedAtMillis: Long? = null,
    @Json(name = "picked_up_recorded_by") val pickedUpRecordedBy: String? = null,
    @Json(name = "picked_up_at_millis") val pickedUpAtMillis: Long? = null,
    @Json(name = "return_condition") val returnCondition: String = "BELUM_DIKEMBALIKAN",
    @Json(name = "condition_note") val conditionNote: String? = null,
    @Json(name = "inspected_by") val inspectedBy: String? = null,
    @Json(name = "created_at_millis") val createdAtMillis: Long = 0
)

@JsonClass(generateAdapter = true)
data class LoanActionRequest(
    val action: String,
    @Json(name = "transaction_id") val transactionId: Long? = null,
    @Json(name = "item_id") val itemId: Long? = null,
    @Json(name = "borrower_uid") val borrowerUid: String? = null,
    @Json(name = "borrower_email") val borrowerEmail: String? = null,
    @Json(name = "borrower_name") val borrowerName: String? = null,
    @Json(name = "borrower_identity") val borrowerIdentity: String? = null,
    @Json(name = "borrower_role") val borrowerRole: String? = null,
    val quantity: Int? = null,
    @Json(name = "borrow_date_millis") val borrowDateMillis: Long? = null,
    @Json(name = "expected_return_date_millis") val expectedReturnDateMillis: Long? = null,
    val purpose: String? = null,
    @Json(name = "actor_name") val actorName: String? = null,
    val reason: String? = null,
    @Json(name = "return_condition") val returnCondition: String? = null,
    @Json(name = "condition_note") val conditionNote: String? = null
)

interface LaragonApiService {
    @GET("ping.php")
    suspend fun ping(): ApiResponse<PingData>

    @GET("auth_google.php")
    suspend fun getUser(@Query("google_uid") googleUid: String): ApiResponse<RemoteUserDto>

    @POST("auth_google.php")
    suspend fun syncGoogleUser(@Body user: RemoteUserDto): ApiResponse<RemoteUserDto>

    @POST("auth_campus.php")
    suspend fun campusAuth(@Body request: CampusAuthRequest): ApiResponse<RemoteUserDto>

    @GET("items.php")
    suspend fun getItems(): ApiResponse<List<RemoteItemDto>>

    @POST("items.php")
    suspend fun saveItem(@Body item: RemoteItemDto): ApiResponse<RemoteItemDto>

    @DELETE("items.php")
    suspend fun deleteItem(@Query("id") id: Long): ApiResponse<Any?>

    @GET("loans.php")
    suspend fun getLoans(): ApiResponse<List<RemoteLoanDto>>

    @POST("loans.php")
    suspend fun performLoanAction(@Body request: LoanActionRequest): ApiResponse<RemoteLoanDto?>
}

object LaragonConfigStore {
    private const val PREF_NAME = "labtrpl_laragon_prefs"
    private const val KEY_BASE_URL = "laragon_base_url"
    const val DEFAULT_BASE_URL = "http://10.0.2.2/labtrpl/api/"

    fun getBaseUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        return normalizeUrl(raw)
    }

    fun saveBaseUrl(context: Context, url: String): String {
        val normalized = normalizeUrl(url)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BASE_URL, normalized)
            .apply()
        return normalized
    }

    private fun normalizeUrl(url: String): String {
        val trimmed = url.trim().ifBlank { DEFAULT_BASE_URL }
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "http://$trimmed"
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    fun createService(baseUrl: String): LaragonApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl(normalizeUrl(baseUrl))
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(LaragonApiService::class.java)
    }
}
