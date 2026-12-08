package com.reelfin.android.smb

import android.content.Context
import com.hierynomus.smbj.share.DiskShare
import com.reelfin.android.data.PersonInfo
import com.reelfin.android.data.SmbShareConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class SmbScrapeProgress(
    val isRunning: Boolean = false,
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val currentLabel: String = ""
)

/**
 * Nova-style hybrid media scraper for SMB shares:
 * 1. Walks indexed SMB folders up to depth 4 (skipping sample/extras clips).
 * 2. Reads local .nfo XML and caches local folder posters/fanart if present.
 * 3. Enriches with TMDB metadata/artwork when a TMDB API key is configured.
 * 4. Persists all items in SmbCatalogDatabase for instant offline-ready library startup.
 */
object SmbLibraryScraper {

    suspend fun scrapeIndexedFolder(
        context: Context,
        share: SmbShareConfig,
        folder: IndexedSmbFolder,
        tmdbApiKey: String,
        db: SmbCatalogDatabase,
        onProgress: (SmbScrapeProgress) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val artDir = File(context.filesDir, "smb_art").apply { mkdirs() }
        val discovered = mutableListOf<Pair<SmbRemoteEntry, List<SmbRemoteEntry>>>()

        val client = SmbClientManager.createClient()
        try {
            val connection = client.connect(share.host.trim(), share.port)
            connection.use { conn ->
                val session = conn.authenticate(SmbClientManager.buildAuth(share))
                session.use { sess ->
                    val diskShare = sess.connectShare(share.shareName.trim()) as? DiskShare
                        ?: return@withContext 0
                    diskShare.use { ds ->
                        collectVideosRecursive(
                            diskShare = ds,
                            currentPath = SmbClientManager.sanitizeRelativePath(folder.folderPath),
                            depth = 0,
                            out = discovered
                        )

                        val total = discovered.size
                        val tvDetailCache = mutableMapOf<String, TmdbTvDetail?>()
                        var count = 0

                        for ((video, siblings) in discovered) {
                            count++
                            onProgress(
                                SmbScrapeProgress(
                                    isRunning = true,
                                    scannedCount = count,
                                    totalCount = total,
                                    currentLabel = video.name
                                )
                            )

                            val parentName = SmbClientManager.parentPath(video.relativePath)
                                .substringAfterLast('\\', "")
                            val parsed = MediaFilenameParser.parse(video.name, parentName, folder.mediaKind)

                            // 1. Check adjacent .nfo file (video stem .nfo, movie.nfo, or tvshow.nfo)
                            val videoStem = video.name.substringBeforeLast('.').lowercase()
                            val nfoEntry = siblings.firstOrNull {
                                it.isNfo && it.name.substringBeforeLast('.').lowercase() == videoStem
                            } ?: siblings.firstOrNull {
                                it.isNfo && (it.name.equals("movie.nfo", true) || it.name.equals("tvshow.nfo", true))
                            }
                            val nfo = nfoEntry?.let { entry ->
                                SmbClientManager.readSmallFileOnShare(ds, entry.relativePath, maxBytes = 1024 * 1024)
                                    ?.let { MediaFilenameParser.parseNfoXml(it) }
                            }

                            // 2. Check & cache local artwork in same SMB directory
                            var posterUrl = cacheLocalArtwork(
                                ds, share.id, siblings, artDir,
                                preferredNames = listOf(
                                    "$videoStem-poster",
                                    "$videoStem",
                                    "poster",
                                    "folder",
                                    "cover"
                                )
                            )
                            var backdropUrl = cacheLocalArtwork(
                                ds, share.id, siblings, artDir,
                                preferredNames = listOf(
                                    "$videoStem-fanart",
                                    "$videoStem-backdrop",
                                    "fanart",
                                    "backdrop"
                                )
                            )

                            var title = nfo?.title ?: parsed.cleanTitle
                            var seriesTitle = if (parsed.isEpisode) {
                                nfo?.seriesTitle ?: parsed.cleanTitle
                            } else null
                            var year = nfo?.year ?: parsed.year
                            var overview = nfo?.overview
                            var rating = nfo?.rating
                            var genres = nfo?.genres ?: emptyList()
                            var cast = nfo?.cast ?: emptyList()
                            var tmdbId = nfo?.tmdbId
                            var matchSource = if (nfo != null) "NFO" else "FILENAME"

                            // 3. TMDB Online Enrichment (if user configured a TMDB API key)
                            if (tmdbApiKey.isNotBlank()) {
                                if (parsed.isEpisode) {
                                    val showQuery = seriesTitle ?: parsed.cleanTitle
                                    val cacheKey = "${showQuery.lowercase()}_${year ?: 0}"
                                    val tvDetail = tvDetailCache.getOrPut(cacheKey) {
                                        val best = TmdbScraperClient.searchCandidates(tmdbApiKey, showQuery, isTv = true, year = year)
                                            .firstOrNull()
                                        best?.let { TmdbScraperClient.fetchTvDetail(tmdbApiKey, it.id) }
                                    }
                                    if (tvDetail != null) {
                                        tmdbId = tvDetail.id
                                        seriesTitle = tvDetail.name ?: seriesTitle
                                        year = year ?: tvDetail.firstAirDate?.take(4)?.toIntOrNull()
                                        if (genres.isEmpty()) genres = tvDetail.genres.map { it.name }
                                        if (cast.isEmpty()) {
                                            cast = tvDetail.credits?.cast.orEmpty().take(8).map {
                                                PersonInfo(name = it.name, role = it.character, type = "Actor")
                                            }
                                        }
                                        if (posterUrl == null) posterUrl = TmdbScraperClient.posterUrl(tvDetail.posterPath)
                                        if (backdropUrl == null) backdropUrl = TmdbScraperClient.backdropUrl(tvDetail.backdropPath)

                                        val sNum = nfo?.seasonNumber ?: parsed.seasonNumber ?: 1
                                        val eNum = nfo?.episodeNumber ?: parsed.episodeNumber ?: 1
                                        val epDetail = TmdbScraperClient.fetchEpisodeDetail(tmdbApiKey, tvDetail.id, sNum, eNum)
                                        title = epDetail?.name?.takeIf { it.isNotBlank() }
                                            ?: nfo?.title
                                            ?: "Episode $eNum"
                                        overview = overview ?: epDetail?.overview ?: tvDetail.overview
                                        rating = rating ?: epDetail?.voteAverage ?: tvDetail.voteAverage
                                        if (epDetail?.stillPath != null) {
                                            backdropUrl = TmdbScraperClient.backdropUrl(epDetail.stillPath)
                                        }
                                        matchSource = "TMDB"
                                    }
                                } else {
                                    val candidateId = tmdbId ?: TmdbScraperClient.searchCandidates(
                                        apiKey = tmdbApiKey,
                                        query = title,
                                        isTv = false,
                                        year = year
                                    ).firstOrNull()?.id

                                    val movieDetail = candidateId?.let {
                                        TmdbScraperClient.fetchMovieDetail(tmdbApiKey, it)
                                    }
                                    if (movieDetail != null) {
                                        tmdbId = movieDetail.id
                                        title = movieDetail.title ?: title
                                        year = year ?: movieDetail.releaseDate?.take(4)?.toIntOrNull()
                                        overview = overview ?: movieDetail.overview
                                        rating = rating ?: movieDetail.voteAverage
                                        if (genres.isEmpty()) genres = movieDetail.genres.map { it.name }
                                        if (cast.isEmpty()) {
                                            cast = movieDetail.credits?.cast.orEmpty().take(8).map {
                                                PersonInfo(name = it.name, role = it.character, type = "Actor")
                                            }
                                        }
                                        if (posterUrl == null) posterUrl = TmdbScraperClient.posterUrl(movieDetail.posterPath)
                                        if (backdropUrl == null) backdropUrl = TmdbScraperClient.backdropUrl(movieDetail.backdropPath)
                                        matchSource = "TMDB"
                                    }
                                }
                            }

                            val seriesKey = if (parsed.isEpisode) {
                                "smb_series:${(seriesTitle ?: parsed.cleanTitle).lowercase().trim()}"
                            } else null

                            val record = SmbMediaRecord(
                                id = SmbCatalogDatabase.makeItemId(share.id, video.relativePath),
                                shareId = share.id,
                                relativePath = video.relativePath,
                                fileName = video.name,
                                title = title,
                                mediaType = if (parsed.isEpisode) "Episode" else "Movie",
                                seriesKey = seriesKey,
                                seriesTitle = seriesTitle,
                                seasonNumber = nfo?.seasonNumber ?: parsed.seasonNumber,
                                episodeNumber = nfo?.episodeNumber ?: parsed.episodeNumber,
                                year = year,
                                overview = overview,
                                rating = rating,
                                genres = genres,
                                cast = cast,
                                posterUrl = posterUrl,
                                backdropUrl = backdropUrl ?: posterUrl,
                                resolution = parsed.resolution,
                                tmdbId = tmdbId,
                                matchSource = matchSource,
                                updatedMs = System.currentTimeMillis()
                            )
                            db.upsertMediaItem(record)
                        }

                        db.upsertIndexedFolder(folder.copy(lastScannedMs = System.currentTimeMillis()))
                        total
                    }
                }
            }
        } finally {
            runCatching { client.close() }
            onProgress(SmbScrapeProgress(isRunning = false))
        }
    }

    /**
     * Re-matches a single SMB Movie or all episodes of an SMB Series to a user-chosen TMDB result ("Fix Match").
     */
    suspend fun applyManualTmdbMatch(
        tmdbApiKey: String,
        candidate: TmdbSearchItem,
        isTv: Boolean,
        targetRecord: SmbMediaRecord?,
        targetSeriesKey: String?,
        db: SmbCatalogDatabase
    ) = withContext(Dispatchers.IO) {
        if (!isTv && targetRecord != null) {
            val detail = TmdbScraperClient.fetchMovieDetail(tmdbApiKey, candidate.id)
            val updated = targetRecord.copy(
                title = detail?.title ?: candidate.displayTitle,
                year = detail?.releaseDate?.take(4)?.toIntOrNull() ?: candidate.releaseYear,
                overview = detail?.overview ?: candidate.overview,
                rating = detail?.voteAverage ?: candidate.voteAverage,
                genres = detail?.genres?.map { it.name }.orEmpty(),
                cast = detail?.credits?.cast.orEmpty().take(8).map {
                    PersonInfo(name = it.name, role = it.character, type = "Actor")
                },
                posterUrl = TmdbScraperClient.posterUrl(detail?.posterPath ?: candidate.posterPath),
                backdropUrl = TmdbScraperClient.backdropUrl(detail?.backdropPath ?: candidate.backdropPath),
                tmdbId = candidate.id,
                matchSource = "TMDB",
                updatedMs = System.currentTimeMillis()
            )
            db.replaceMetadata(updated)
        } else if (isTv && targetSeriesKey != null) {
            val tvDetail = TmdbScraperClient.fetchTvDetail(tmdbApiKey, candidate.id)
            val newSeriesTitle = tvDetail?.name ?: candidate.displayTitle
            val newSeriesKey = "smb_series:${newSeriesTitle.lowercase().trim()}"
            val episodes = db.getAllMediaItems().filter { it.seriesKey == targetSeriesKey }
            for (ep in episodes) {
                val epDetail = TmdbScraperClient.fetchEpisodeDetail(
                    tmdbApiKey,
                    candidate.id,
                    ep.seasonNumber ?: 1,
                    ep.episodeNumber ?: 1
                )
                db.replaceMetadata(
                    ep.copy(
                        seriesKey = newSeriesKey,
                        seriesTitle = newSeriesTitle,
                        title = epDetail?.name?.takeIf { it.isNotBlank() } ?: ep.title,
                        year = tvDetail?.firstAirDate?.take(4)?.toIntOrNull() ?: candidate.releaseYear,
                        overview = epDetail?.overview ?: tvDetail?.overview ?: candidate.overview,
                        rating = epDetail?.voteAverage ?: tvDetail?.voteAverage ?: candidate.voteAverage,
                        genres = tvDetail?.genres?.map { it.name }.orEmpty(),
                        cast = tvDetail?.credits?.cast.orEmpty().take(8).map {
                            PersonInfo(name = it.name, role = it.character, type = "Actor")
                        },
                        posterUrl = TmdbScraperClient.posterUrl(tvDetail?.posterPath ?: candidate.posterPath),
                        backdropUrl = TmdbScraperClient.backdropUrl(epDetail?.stillPath ?: tvDetail?.backdropPath ?: candidate.backdropPath),
                        tmdbId = candidate.id,
                        matchSource = "TMDB",
                        updatedMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private fun collectVideosRecursive(
        diskShare: DiskShare,
        currentPath: String,
        depth: Int,
        out: MutableList<Pair<SmbRemoteEntry, List<SmbRemoteEntry>>>
    ) {
        if (depth > 4) return
        val entries = SmbClientManager.listDirectoryOnShare(diskShare, currentPath)
        val videos = entries.filter { entry ->
            entry.isVideo &&
                entry.sizeBytes > 15L * 1024L * 1024L &&
                !entry.name.lowercase().contains("sample")
        }
        videos.forEach { video -> out.add(video to entries) }

        entries.filter { it.isDirectory }.forEach { dir ->
            val lower = dir.name.lowercase()
            if (lower !in setOf("subs", "subtitles", "extras", "featurettes", "sample", ".trash")) {
                collectVideosRecursive(diskShare, dir.relativePath, depth + 1, out)
            }
        }
    }

    private fun cacheLocalArtwork(
        diskShare: DiskShare,
        shareId: String,
        siblings: List<SmbRemoteEntry>,
        artDir: File,
        preferredNames: List<String>
    ): String? {
        val images = siblings.filter { it.isImage }
        if (images.isEmpty()) return null
        val match = preferredNames.firstNotNullOfOrNull { target ->
            images.firstOrNull { it.name.substringBeforeLast('.').lowercase() == target }
        } ?: return null

        val localFile = File(artDir, "${shareId.take(8)}_${match.relativePath.hashCode()}.${match.extension}")
        if (localFile.exists() && localFile.length() > 0L) {
            return localFile.toURI().toString()
        }
        val bytes = SmbClientManager.readSmallFileOnShare(diskShare, match.relativePath, maxBytes = 4 * 1024 * 1024)
            ?: return null
        localFile.writeBytes(bytes)
        return localFile.toURI().toString()
    }
}
