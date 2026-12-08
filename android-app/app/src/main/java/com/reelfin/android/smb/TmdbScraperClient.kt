package com.reelfin.android.smb

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class TmdbSearchResponse(
    @SerializedName("results") val results: List<TmdbSearchItem> = emptyList()
)

data class TmdbSearchItem(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("title") val title: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Float? = null
) {
    val displayTitle: String get() = title ?: name ?: "Untitled"
    val releaseYear: Int? get() = (releaseDate ?: firstAirDate)?.take(4)?.toIntOrNull()
}

data class TmdbGenre(
    @SerializedName("name") val name: String = ""
)

data class TmdbCastMember(
    @SerializedName("name") val name: String = "",
    @SerializedName("character") val character: String? = null
)

data class TmdbCredits(
    @SerializedName("cast") val cast: List<TmdbCastMember> = emptyList()
)

data class TmdbMovieDetail(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("title") val title: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Float? = null,
    @SerializedName("genres") val genres: List<TmdbGenre> = emptyList(),
    @SerializedName("credits") val credits: TmdbCredits? = null
)

data class TmdbTvDetail(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null,
    @SerializedName("backdrop_path") val backdropPath: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("vote_average") val voteAverage: Float? = null,
    @SerializedName("genres") val genres: List<TmdbGenre> = emptyList(),
    @SerializedName("credits") val credits: TmdbCredits? = null
)

data class TmdbEpisodeDetail(
    @SerializedName("name") val name: String? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("still_path") val stillPath: String? = null,
    @SerializedName("vote_average") val voteAverage: Float? = null
)

interface TmdbApiService {
    @GET("search/movie")
    suspend fun searchMovie(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("year") year: Int? = null
    ): TmdbSearchResponse

    @GET("movie/{movieId}")
    suspend fun getMovieDetails(
        @Path("movieId") movieId: Int,
        @Query("api_key") apiKey: String,
        @Query("append_to_response") append: String = "credits"
    ): TmdbMovieDetail

    @GET("search/tv")
    suspend fun searchTv(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("first_air_date_year") year: Int? = null
    ): TmdbSearchResponse

    @GET("tv/{tvId}")
    suspend fun getTvDetails(
        @Path("tvId") tvId: Int,
        @Query("api_key") apiKey: String,
        @Query("append_to_response") append: String = "credits"
    ): TmdbTvDetail

    @GET("tv/{tvId}/season/{season}/episode/{episode}")
    suspend fun getEpisodeDetails(
        @Path("tvId") tvId: Int,
        @Path("season") season: Int,
        @Path("episode") episode: Int,
        @Query("api_key") apiKey: String
    ): TmdbEpisodeDetail
}

object TmdbScraperClient {
    private val service: TmdbApiService by lazy {
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://api.themoviedb.org/3/")
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TmdbApiService::class.java)
    }

    fun posterUrl(path: String?): String? =
        path?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" }

    fun backdropUrl(path: String?): String? =
        path?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w1280$it" }

    suspend fun searchCandidates(
        apiKey: String,
        query: String,
        isTv: Boolean,
        year: Int? = null
    ): List<TmdbSearchItem> {
        if (apiKey.isBlank() || query.isBlank()) return emptyList()
        return runCatching {
            if (isTv) {
                service.searchTv(apiKey, query, year).results.ifEmpty {
                    if (year != null) service.searchTv(apiKey, query, null).results else emptyList()
                }
            } else {
                service.searchMovie(apiKey, query, year).results.ifEmpty {
                    if (year != null) service.searchMovie(apiKey, query, null).results else emptyList()
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchMovieDetail(apiKey: String, tmdbId: Int): TmdbMovieDetail? {
        if (apiKey.isBlank()) return null
        return runCatching { service.getMovieDetails(tmdbId, apiKey) }.getOrNull()
    }

    suspend fun fetchTvDetail(apiKey: String, tmdbId: Int): TmdbTvDetail? {
        if (apiKey.isBlank()) return null
        return runCatching { service.getTvDetails(tmdbId, apiKey) }.getOrNull()
    }

    suspend fun fetchEpisodeDetail(
        apiKey: String,
        tvId: Int,
        season: Int,
        episode: Int
    ): TmdbEpisodeDetail? {
        if (apiKey.isBlank()) return null
        return runCatching { service.getEpisodeDetails(tvId, season, episode, apiKey) }.getOrNull()
    }
}
