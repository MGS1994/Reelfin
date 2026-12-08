package com.reelfin.android.data

import com.google.gson.annotations.SerializedName

data class PublicSystemInfo(
    @SerializedName("ServerName") val serverName: String = "Jellyfin Server",
    @SerializedName("Version") val version: String = "10.x",
    @SerializedName("Id") val id: String = ""
)

data class AuthRequest(
    @SerializedName("Username") val username: String,
    @SerializedName("Pw") val password: String
)

data class AuthResponse(
    @SerializedName("AccessToken") val accessToken: String,
    @SerializedName("User") val user: JellyfinUser
)

data class JellyfinUser(
    @SerializedName("Id") val id: String,
    @SerializedName("Name") val name: String
)

data class QuickConnectResult(
    @SerializedName("Secret") val secret: String = "",
    @SerializedName("Code") val code: String = "",
    @SerializedName("Authenticated") val authenticated: Boolean = false
)

data class QuickConnectAuthRequest(
    @SerializedName("Secret") val secret: String
)

data class ItemsResponse(
    @SerializedName("Items") val items: List<JellyfinItem> = emptyList()
)

data class JellyfinItem(
    @SerializedName("Id") val id: String,
    @SerializedName("Name") val name: String,
    @SerializedName("Type") val type: String = "Movie",
    @SerializedName("Overview") val overview: String? = null,
    @SerializedName("ProductionYear") val productionYear: Int? = null,
    @SerializedName("OfficialRating") val officialRating: String? = null,
    @SerializedName("CommunityRating") val communityRating: Float? = null,
    @SerializedName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerializedName("Genres") val genres: List<String> = emptyList(),
    @SerializedName("SeriesId") val seriesId: String? = null,
    @SerializedName("SeriesName") val seriesName: String? = null,
    @SerializedName("ParentIndexNumber") val seasonNumber: Int? = null,
    @SerializedName("IndexNumber") val episodeNumber: Int? = null,
    @SerializedName("ImageTags") val imageTags: Map<String, String>? = null,
    @SerializedName("BackdropImageTags") val backdropImageTags: List<String>? = null,
    @SerializedName("UserData") val userData: UserItemData? = null
) {
    val runtimeSeconds: Long
        get() = (runTimeTicks ?: 0L) / 10_000_000L

    val playbackPositionSeconds: Long
        get() = (userData?.playbackPositionTicks ?: 0L) / 10_000_000L
}

data class UserItemData(
    @SerializedName("PlaybackPositionTicks") val playbackPositionTicks: Long = 0L,
    @SerializedName("PlayedPercentage") val playedPercentage: Double = 0.0,
    @SerializedName("IsFavorite") val isFavorite: Boolean = false,
    @SerializedName("Played") val played: Boolean = false
)

data class PlaybackProgressPayload(
    @SerializedName("ItemId") val itemId: String,
    @SerializedName("PositionTicks") val positionTicks: Long,
    @SerializedName("IsPaused") val isPaused: Boolean,
    @SerializedName("PlayMethod") val playMethod: String = "DirectStream",
    @SerializedName("CanSeek") val canSeek: Boolean = true
)

data class ServerSession(
    val serverUrl: String,
    val serverName: String,
    val userId: String,
    val username: String,
    val accessToken: String,
    val deviceId: String
)
