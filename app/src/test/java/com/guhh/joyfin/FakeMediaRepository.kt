package com.guhh.joyfin

import com.guhh.joyfin.data.model.Episode
import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.data.model.Media
import com.guhh.joyfin.data.model.Season
import com.guhh.joyfin.data.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

class FakeMediaRepository : MediaRepository {
    val items = MutableStateFlow(listOf(sampleMedia))
    var fail = false
    var favoriteFails = false

    override suspend fun toggleFavorite(mediaId: String) {
        if (favoriteFails) error("Favorite write failed")
        items.update { catalog ->
            catalog.map { if (it.id == mediaId) it.copy(favorite = !it.favorite) else it }
        }
    }

    override fun getMediaStream(): Flow<List<Media>> = flow {
        if (fail) error("Test data source unavailable")
        items.collect { emit(it) }
    }

    companion object {
        val sampleMedia =
            Media(
                "series",
                LibraryId.Series,
                "测试剧集",
                "Sample",
                "",
                2026,
                seasons =
                    listOf(
                        Season("s1", 1, listOf(Episode("e1", "s1", 1, "第一集"))),
                        Season("s2", 2, listOf(Episode("e2", "s2", 1, "新季度"))),
                    ),
                resumeEpisodeId = "e1",
            )
    }
}
