package com.guhh.joyfin.data.repository

import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.data.model.Media
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class HomeFeed(
    val featured: List<Media>,
    val resume: List<Media>,
    val latest: List<Media>,
    val rated: List<Media>,
)

data class MediaPage(val items: List<Media>, val total: Int)

interface MediaRepository {
    fun getMediaStream(): Flow<List<Media>>

    suspend fun toggleFavorite(mediaId: String)

    fun getHomeStream(): Flow<HomeFeed> =
        getMediaStream().map {
            HomeFeed(
                it,
                it.filter { m -> m.resumeEpisodeId != null },
                it.sortedByDescending { m -> m.addedOrder },
                it.sortedBy { m -> m.recommendationOrder },
            )
        }

    fun getDetailStream(id: String): Flow<Media?> =
        getMediaStream().map { it.find { m -> m.id == id } }

    fun searchStream(query: String): Flow<List<Media>> =
        getMediaStream().map {
            it.filter { m ->
                m.title.contains(query, true) || m.originalTitle.contains(query, true)
            }
        }

    suspend fun getLibraryPage(
        library: LibraryId,
        filter: String,
        ratingSort: Boolean,
        offset: Int,
    ): MediaPage {
        val filtered =
            getMediaStream().first().filter { media ->
                media.libraryId == library &&
                    when (filter) {
                        "Unwatched" -> !media.watched && media.progress == 0
                        "HighRating" -> media.rating >= 8.7
                        "FourKHdr" ->
                            media.is4k && media.quality in listOf("HDR10", "Dolby Vision", "HLG")
                        else -> true
                    }
            }
        val sorted =
            if (ratingSort) filtered.sortedByDescending { it.rating }
            else filtered.sortedByDescending { it.addedOrder }
        return MediaPage(sorted.drop(offset).take(32), sorted.size)
    }

    suspend fun refresh() {}
}
