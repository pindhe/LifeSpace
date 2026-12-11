package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class LoginRequest(val email: String, val password: String)

@JsonClass(generateAdapter = true)
data class RegisterRequest(val full_name: String, val email: String, val password: String)

@JsonClass(generateAdapter = true)
data class JwtTokenResponse(val access: String, val refresh: String)

@JsonClass(generateAdapter = true)
data class RemoteTaskDto(
    val id: String,
    val title: String,
    val description: String = "",
    val priority: String = "MEDIUM",
    val status: String = "PENDING",
    val updated_at: Long = 0L
)

@JsonClass(generateAdapter = true)
data class RemoteNoteDto(
    val id: String,
    val title: String,
    val content: String = "",
    val folder_name: String = "General",
    val is_pinned: Boolean = false,
    val is_favorite: Boolean = false,
    val is_archived: Boolean = false,
    val updated_at: Long = 0L
)

@JsonClass(generateAdapter = true)
data class RemoteEventDto(
    val id: String,
    val title: String,
    val description: String = "",
    val date_epoch_day: Long,
    val start_time_minutes: Int,
    val end_time_minutes: Int,
    val updated_at: Long = 0L
)

@JsonClass(generateAdapter = true)
data class RemoteHabitDto(
    val id: String,
    val name: String,
    val description: String = "",
    val category: String = "Health",
    val target_per_day: Int = 1,
    val updated_at: Long = 0L
)

interface DjangoSyncApi {
    @POST("/api/v1/auth/login/")
    suspend fun login(@Body request: LoginRequest): Response<JwtTokenResponse>

    @POST("/api/v1/auth/register/")
    suspend fun register(@Body request: RegisterRequest): Response<JwtTokenResponse>

    @GET("/api/v1/tasks/")
    suspend fun getTasks(@Header("Authorization") bearer: String): Response<List<RemoteTaskDto>>

    @POST("/api/v1/tasks/")
    suspend fun createTask(@Header("Authorization") bearer: String, @Body task: RemoteTaskDto): Response<RemoteTaskDto>

    @PATCH("/api/v1/tasks/{id}/")
    suspend fun updateTask(@Header("Authorization") bearer: String, @Path("id") id: String, @Body task: RemoteTaskDto): Response<RemoteTaskDto>

    @DELETE("/api/v1/tasks/{id}/")
    suspend fun deleteTask(@Header("Authorization") bearer: String, @Path("id") id: String): Response<Unit>

    @POST("/api/v1/notes/")
    suspend fun createNote(@Header("Authorization") bearer: String, @Body note: RemoteNoteDto): Response<RemoteNoteDto>

    @PATCH("/api/v1/notes/{id}/")
    suspend fun updateNote(@Header("Authorization") bearer: String, @Path("id") id: String, @Body note: RemoteNoteDto): Response<RemoteNoteDto>

    @DELETE("/api/v1/notes/{id}/")
    suspend fun deleteNote(@Header("Authorization") bearer: String, @Path("id") id: String): Response<Unit>

    @POST("/api/v1/calendar/")
    suspend fun createEvent(@Header("Authorization") bearer: String, @Body event: RemoteEventDto): Response<RemoteEventDto>

    @DELETE("/api/v1/calendar/{id}/")
    suspend fun deleteEvent(@Header("Authorization") bearer: String, @Path("id") id: String): Response<Unit>

    @POST("/api/v1/habits/")
    suspend fun createHabit(@Header("Authorization") bearer: String, @Body habit: RemoteHabitDto): Response<RemoteHabitDto>

    @DELETE("/api/v1/habits/{id}/")
    suspend fun deleteHabit(@Header("Authorization") bearer: String, @Path("id") id: String): Response<Unit>
}

object SyncApiFactory {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun create(baseUrl: String): DjangoSyncApi {
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        val client = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(DjangoSyncApi::class.java)
    }
}
