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

data class MediaSourceInfo(
    @SerializedName("Id") val id: String = "",
    @SerializedName("Bitrate") val bitrate: Long? = null,
    @SerializedName("Container") val container: String? = null,
    @SerializedName("MediaStreams") val mediaStreams: List<MediaStreamInfo> = emptyList()
)

data class MediaStreamInfo(
    @SerializedName("Index") val index: Int = 0,
    @SerializedName("Type") val type: String = "",
    @SerializedName("DisplayTitle") val displayTitle: String? = null,
    @SerializedName("Language") val language: String? = null,
    @SerializedName("Codec") val codec: String? = null,
    @SerializedName("Channels") val channels: Int? = null,
    @SerializedName("Height") val height: Int? = null,
    @SerializedName("IsDefault") val isDefault: Boolean = false,
    @SerializedName("IsTextSubtitleStream") val isTextSubtitleStream: Boolean = true
)

data class ChapterInfo(
    @SerializedName("Name") val name: String? = null,
    @SerializedName("StartPositionTicks") val startPositionTicks: Long = 0L
) {
    val startSeconds: Long get() = startPositionTicks / 10_000_000L
}

data class PersonInfo(
    @SerializedName("Id") val id: String? = null,
    @SerializedName("Name") val name: String = "",
    @SerializedName("Role") val role: String? = null,
    @SerializedName("Type") val type: String? = null
)

data class JellyfinItem(
    @SerializedName("Id") val id: String,
    @SerializedName("Name") val name: String,
    @SerializedName("Type") val type: String = "Movie",
    @SerializedName("Overview") val overview: String? = null,
    @SerializedName("Taglines") val taglines: List<String>? = null,
    @SerializedName("ProductionYear") val productionYear: Int? = null,
    @SerializedName("OfficialRating") val officialRating: String? = null,
    @SerializedName("CommunityRating") val communityRating: Float? = null,
    @SerializedName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerializedName("Genres") val genres: List<String> = emptyList(),
    @SerializedName("SeriesId") val seriesId: String? = null,
    @SerializedName("SeriesName") val seriesName: String? = null,
    @SerializedName("SeasonId") val seasonId: String? = null,
    @SerializedName("ParentIndexNumber") val seasonNumber: Int? = null,
    @SerializedName("IndexNumber") val episodeNumber: Int? = null,
    @SerializedName("ImageTags") val imageTags: Map<String, String>? = null,
    @SerializedName("BackdropImageTags") val backdropImageTags: List<String>? = null,
    @SerializedName("ParentBackdropItemId") val parentBackdropItemId: String? = null,
    @SerializedName("ParentBackdropImageTags") val parentBackdropImageTags: List<String>? = null,
    @SerializedName("ParentLogoItemId") val parentLogoItemId: String? = null,
    @SerializedName("ParentLogoImageTag") val parentLogoImageTag: String? = null,
    @SerializedName("MediaSources") val mediaSources: List<MediaSourceInfo>? = null,
    @SerializedName("Chapters") val chapters: List<ChapterInfo>? = null,
    @SerializedName("People") val people: List<PersonInfo>? = null,
    @SerializedName("UserData") val userData: UserItemData? = null
) {
    val runtimeSeconds: Long
        get() = (runTimeTicks ?: 0L) / 10_000_000L

    val playbackPositionSeconds: Long
        get() = (userData?.playbackPositionTicks ?: 0L) / 10_000_000L

    val primaryMediaSource: MediaSourceInfo?
        get() = mediaSources?.firstOrNull()

    val audioStreams: List<MediaStreamInfo>
        get() = primaryMediaSource?.mediaStreams?.filter { it.type == "Audio" } ?: emptyList()

    val subtitleStreams: List<MediaStreamInfo>
        get() = primaryMediaSource?.mediaStreams?.filter { it.type == "Subtitle" && it.isTextSubtitleStream } ?: emptyList()

    val resolutionLabel: String?
        get() {
            val h = primaryMediaSource?.mediaStreams?.firstOrNull { it.type == "Video" }?.height ?: return null
            return when {
                h >= 2000 -> "4K"
                h >= 1000 -> "1080p"
                h >= 700 -> "720p"
                else -> "${h}p"
            }
        }
}

data class UserItemData(
    @SerializedName("PlaybackPositionTicks") val playbackPositionTicks: Long = 0L,
    @SerializedName("PlayedPercentage") val playedPercentage: Double = 0.0,
    @SerializedName("IsFavorite") val isFavorite: Boolean = false,
    @SerializedName("Played") val played: Boolean = false
)

data class PlaybackProgressPayload(
    @SerializedName("ItemId") val itemId: String,
    @SerializedName("MediaSourceId") val mediaSourceId: String,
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
