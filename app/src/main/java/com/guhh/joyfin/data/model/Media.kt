package com.guhh.joyfin.data.model

@kotlinx.serialization.Serializable
data class LibraryId(val id: String, val name: String) {
    companion object {
        val Anime = LibraryId("anime", "日番")
        val Animation = LibraryId("animation", "国漫")
        val Series = LibraryId("series", "欧美剧")
        val entries = listOf(Anime, Animation, Series)
    }
}

data class Episode(
    val id: String,
    val seasonId: String,
    val number: Int,
    val title: String,
    val minutes: Int = 56,
    val image: String? = null,
    val watched: Boolean = false,
    val durationMs: Long = minutes * 60_000L,
    val positionMs: Long = 0,
)

data class Season(
    val id: String,
    val number: Int,
    val episodes: List<Episode>,
    val poster: String? = null,
)

data class CastMember(val name: String, val role: String, val image: String)

data class Media(
    val id: String,
    val libraryId: LibraryId,
    val title: String,
    val originalTitle: String,
    val synopsis: String,
    val year: Int,
    val rating: Double = 0.0,
    val tagline: String = synopsis,
    val image: String? = null,
    val quality: String? = null,
    val progress: Int = 0,
    val seasons: List<Season>,
    val resumeEpisodeId: String?,
    val is4k: Boolean = false,
    val addedOrder: Int = 0,
    val recommendationOrder: Int = Int.MAX_VALUE,
    val cast: List<CastMember> = emptyList(),
    val favorite: Boolean = false,
    val kind: String = "Series",
    val playableId: String? = null,
    val durationMs: Long = 0,
    val positionMs: Long = 0,
    val watched: Boolean = false,
    val audioDescription: String? = null,
    val seasonCount: Int = seasons.size,
    val addedAt: String = "",
    val poster: String? = null,
) {
    val resumeEpisode: Episode?
        get() = seasons.flatMap { it.episodes }.find { it.id == resumeEpisodeId }

    val startEpisode: Episode?
        get() =
            resumeEpisode
                ?: seasons.firstNotNullOfOrNull { it.episodes.firstOrNull() }
                ?: playableId?.let {
                    Episode(
                        it,
                        "",
                        0,
                        title,
                        (durationMs / 60_000).toInt(),
                        image,
                        watched,
                        durationMs,
                        positionMs,
                    )
                }
}
