package com.reelfin.android.data

import android.net.Uri
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface JellyfinService {
    @GET("System/Info/Public")
    suspend fun getPublicInfo(
        @Header("Authorization") authHeader: String
    ): PublicSystemInfo

    @POST("Users/AuthenticateByName")
    suspend fun authenticateByName(
        @Header("Authorization") authHeader: String,
        @Body body: AuthRequest
    ): AuthResponse

    @POST("QuickConnect/Initiate")
    suspend fun initiateQuickConnect(
        @Header("Authorization") authHeader: String
    ): QuickConnectResult

    @GET("QuickConnect/Connect")
    suspend fun checkQuickConnect(
        @Header("Authorization") authHeader: String,
        @Query("secret") secret: String
    ): QuickConnectResult

    @POST("Users/AuthenticateWithQuickConnect")
    suspend fun authenticateQuickConnect(
        @Header("Authorization") authHeader: String,
        @Body body: QuickConnectAuthRequest
    ): AuthResponse

    @GET("Users/{userId}/Items/Resume")
    suspend fun getResumeItems(
        @Header("Authorization") authHeader: String,
        @Path("userId") userId: String,
        @Query("Limit") limit: Int = 12,
        @Query("MediaTypes") mediaTypes: String = "Video",
        @Query("Fields") fields: String = "Overview,Genres,MediaSources"
    ): ItemsResponse

    @GET("Users/{userId}/Items")
    suspend fun getLibraryItems(
        @Header("Authorization") authHeader: String,
        @Path("userId") userId: String,
        @Query("Recursive") recursive: Boolean = true,
        @Query("IncludeItemTypes") includeItemTypes: String = "Movie,Series",
        @Query("SortBy") sortBy: String = "DateCreated",
        @Query("SortOrder") sortOrder: String = "Descending",
        @Query("SearchTerm") searchTerm: String? = null,
        @Query("Limit") limit: Int = 60,
        @Query("Fields") fields: String = "Overview,Genres,MediaSources"
    ): ItemsResponse

    @GET("Shows/{seriesId}/Episodes")
    suspend fun getSeriesEpisodes(
        @Header("Authorization") authHeader: String,
        @Path("seriesId") seriesId: String,
        @Query("UserId") userId: String,
        @Query("Fields") fields: String = "Overview,MediaSources"
    ): ItemsResponse

    @POST("Users/{userId}/FavoriteItems/{itemId}")
    suspend fun addFavorite(
        @Header("Authorization") authHeader: String,
        @Path("userId") userId: String,
        @Path("itemId") itemId: String
    )

    @DELETE("Users/{userId}/FavoriteItems/{itemId}")
    suspend fun removeFavorite(
        @Header("Authorization") authHeader: String,
        @Path("userId") userId: String,
        @Path("itemId") itemId: String
    )

    @POST("Sessions/Playing")
    suspend fun reportPlaybackStart(
        @Header("Authorization") authHeader: String,
        @Body payload: PlaybackProgressPayload
    )

    @POST("Sessions/Playing/Progress")
    suspend fun reportPlaybackProgress(
        @Header("Authorization") authHeader: String,
        @Body payload: PlaybackProgressPayload
    )

    @POST("Sessions/Playing/Stopped")
    suspend fun reportPlaybackStopped(
        @Header("Authorization") authHeader: String,
        @Body payload: PlaybackProgressPayload
    )
}

object JellyfinClient {
    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = Uri.parse(withScheme)
        require(uri.scheme == "http" || uri.scheme == "https") {
            "Only http:// and https:// server addresses are supported."
        }
        return withScheme
    }

    fun authHeader(deviceId: String, token: String? = null): String {
        val base = buildString {
            append("""MediaBrowser Client="ReelFin Android", Device="Android", DeviceId="$deviceId", Version="1.0.0"""")
            if (!token.isNullOrBlank()) {
                append(""", Token="$token"""")
            }
        }
        return base
    }

    fun createService(serverUrl: String): JellyfinService {
        val normalized = normalizeUrl(serverUrl) + "/"
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(JellyfinService::class.java)
    }

    fun posterUrl(session: ServerSession, item: JellyfinItem): String {
        val encodedToken = Uri.encode(session.accessToken)
        return "${session.serverUrl}/Items/${item.id}/Images/Primary?fillHeight=640&quality=90&api_key=$encodedToken"
    }

    fun backdropUrl(session: ServerSession, item: JellyfinItem): String {
        val encodedToken = Uri.encode(session.accessToken)
        return if (!item.backdropImageTags.isNullOrEmpty()) {
            "${session.serverUrl}/Items/${item.id}/Images/Backdrop/0?fillWidth=1280&quality=88&api_key=$encodedToken"
        } else {
            posterUrl(session, item)
        }
    }

    fun directStreamUrl(session: ServerSession, itemId: String): String {
        val encodedToken = Uri.encode(session.accessToken)
        return "${session.serverUrl}/Videos/$itemId/stream?static=true&api_key=$encodedToken"
    }

    fun hlsStreamUrl(session: ServerSession, itemId: String): String {
        val encodedToken = Uri.encode(session.accessToken)
        val encodedDevice = Uri.encode(session.deviceId)
        return "${session.serverUrl}/Videos/$itemId/master.m3u8?VideoCodec=h264&AudioCodec=aac&MaxStreamingBitrate=12000000&DeviceId=$encodedDevice&api_key=$encodedToken"
    }
}
