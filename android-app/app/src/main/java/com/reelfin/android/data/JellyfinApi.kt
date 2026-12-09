package com.reelfin.android.data

import android.net.Uri
import com.reelfin.android.BuildConfig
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
        @Query("Limit") limit: Int = 15,
        @Query("MediaTypes") mediaTypes: String = "Video",
        @Query("Fields") fields: String = "Overview,Genres,MediaSources,Chapters"
    ): ItemsResponse

    @GET("Shows/NextUp")
    suspend fun getNextUpItems(
        @Header("Authorization") authHeader: String,
        @Query("UserId") userId: String,
        @Query("Limit") limit: Int = 15,
        @Query("Fields") fields: String = "Overview,Genres,MediaSources,Chapters"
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
        @Query("Limit") limit: Int = 120,
        @Query("Fields") fields: String = "Overview,Genres,MediaSources,Chapters,People,Taglines,DateCreated"
    ): ItemsResponse

    @GET("Users/{userId}/Items")
    suspend fun getCollections(
        @Header("Authorization") authHeader: String,
        @Path("userId") userId: String,
        @Query("Recursive") recursive: Boolean = true,
        @Query("IncludeItemTypes") includeItemTypes: String = "BoxSet",
        @Query("SortBy") sortBy: String = "SortName",
        @Query("SortOrder") sortOrder: String = "Ascending",
        @Query("Limit") limit: Int = 60,
        @Query("Fields") fields: String = "Overview,Genres,DateCreated,ChildCount,ImageTags"
    ): ItemsResponse

    @GET("Users/{userId}/Items")
    suspend fun getCollectionItems(
        @Header("Authorization") authHeader: String,
        @Path("userId") userId: String,
        @Query("ParentId") parentId: String,
        @Query("SortBy") sortBy: String = "PremiereDate,ProductionYear,SortName",
        @Query("SortOrder") sortOrder: String = "Ascending",
        @Query("Limit") limit: Int = 100,
        @Query("Fields") fields: String = "Overview,Genres,MediaSources,Chapters,People,Taglines,DateCreated"
    ): ItemsResponse

    @GET("MediaSegments/{itemId}")
    suspend fun getMediaSegments(
        @Header("Authorization") authHeader: String,
        @Path("itemId") itemId: String
    ): MediaSegmentsResponse

    @GET("Users/{userId}/Items/{itemId}")
    suspend fun getItemDetail(
        @Header("Authorization") authHeader: String,
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
        @Query("Fields") fields: String = "Overview,Genres,MediaSources,Chapters,People,Taglines"
    ): JellyfinItem

    @GET("Shows/{seriesId}/Seasons")
    suspend fun getSeriesSeasons(
        @Header("Authorization") authHeader: String,
        @Path("seriesId") seriesId: String,
        @Query("UserId") userId: String,
        @Query("Fields") fields: String = "Overview,ImageTags"
    ): ItemsResponse

    @GET("Shows/{seriesId}/Episodes")
    suspend fun getSeriesEpisodes(
        @Header("Authorization") authHeader: String,
        @Path("seriesId") seriesId: String,
        @Query("UserId") userId: String,
        @Query("SeasonId") seasonId: String? = null,
        @Query("Fields") fields: String = "Overview,MediaSources,Chapters,Genres,ImageTags"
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

    @POST("Users/{userId}/PlayedItems/{itemId}")
    suspend fun markPlayed(
        @Header("Authorization") authHeader: String,
        @Path("userId") userId: String,
        @Path("itemId") itemId: String
    )

    @DELETE("Users/{userId}/PlayedItems/{itemId}")
    suspend fun markUnplayed(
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
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
        val uri = Uri.parse(withScheme)
        require(uri.scheme == "http" || uri.scheme == "https") {
            "Only http:// and https:// server addresses are supported."
        }
        return withScheme
    }

    fun authHeader(deviceId: String, token: String? = null): String {
        return buildString {
            append("""MediaBrowser Client="ReelFin Android", Device="Android", DeviceId="$deviceId", Version="${BuildConfig.VERSION_NAME}"""")
            if (!token.isNullOrBlank()) {
                append(""", Token="$token"""")
            }
        }
    }

    fun createService(serverUrl: String): JellyfinService {
        val normalized = normalizeUrl(serverUrl) + "/"
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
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
        return when {
            !item.backdropImageTags.isNullOrEmpty() ->
                "${session.serverUrl}/Items/${item.id}/Images/Backdrop/0?fillWidth=1280&quality=88&api_key=$encodedToken"
            !item.parentBackdropItemId.isNullOrBlank() && !item.parentBackdropImageTags.isNullOrEmpty() ->
                "${session.serverUrl}/Items/${item.parentBackdropItemId}/Images/Backdrop/0?fillWidth=1280&quality=88&api_key=$encodedToken"
            else -> posterUrl(session, item)
        }
    }

    fun logoUrl(session: ServerSession, item: JellyfinItem): String {
        val encodedToken = Uri.encode(session.accessToken)
        return when {
            !item.imageTags?.get("Logo").isNullOrBlank() ->
                "${session.serverUrl}/Items/${item.id}/Images/Logo?maxWidth=480&quality=90&api_key=$encodedToken"
            !item.parentLogoItemId.isNullOrBlank() && !item.parentLogoImageTag.isNullOrBlank() ->
                "${session.serverUrl}/Items/${item.parentLogoItemId}/Images/Logo?maxWidth=480&quality=90&api_key=$encodedToken"
            else -> ""
        }
    }

    fun directStreamUrl(session: ServerSession, item: JellyfinItem): String {
        val sourceId = Uri.encode(item.primaryMediaSource?.id?.takeIf { it.isNotBlank() } ?: item.id)
        val encodedToken = Uri.encode(session.accessToken)
        return "${session.serverUrl}/Videos/${item.id}/stream?static=true&MediaSourceId=$sourceId&api_key=$encodedToken"
    }

    fun hlsStreamUrl(
        session: ServerSession,
        item: JellyfinItem,
        maxBitrate: Int = 14_000_000,
        audioStreamIndex: Int? = null
    ): String {
        val sourceId = Uri.encode(item.primaryMediaSource?.id?.takeIf { it.isNotBlank() } ?: item.id)
        val encodedToken = Uri.encode(session.accessToken)
        val encodedDevice = Uri.encode(session.deviceId)
        val audioParam = if (audioStreamIndex != null) "&AudioStreamIndex=$audioStreamIndex" else ""
        return "${session.serverUrl}/Videos/${item.id}/master.m3u8?MediaSourceId=$sourceId&VideoCodec=hevc,h264,vp9,av1&AudioCodec=aac,mp3,opus&TranscodingMaxAudioChannels=6&SegmentContainer=mp4&MaxStreamingBitrate=$maxBitrate&DeviceId=$encodedDevice$audioParam&api_key=$encodedToken"
    }

    fun subtitleVttUrl(
        session: ServerSession,
        item: JellyfinItem,
        subtitleIndex: Int
    ): String {
        val sourceId = Uri.encode(item.primaryMediaSource?.id?.takeIf { it.isNotBlank() } ?: item.id)
        val encodedToken = Uri.encode(session.accessToken)
        return "${session.serverUrl}/Videos/${item.id}/$sourceId/Subtitles/$subtitleIndex/Stream.vtt?api_key=$encodedToken"
    }
}
