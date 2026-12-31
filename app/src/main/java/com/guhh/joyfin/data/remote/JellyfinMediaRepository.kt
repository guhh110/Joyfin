package com.guhh.joyfin.data.remote

import com.guhh.joyfin.data.model.*
import com.guhh.joyfin.data.repository.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.mapLatest
import org.json.JSONObject

internal fun JSONObject.items(): List<JSONObject> = objects("Items")

internal fun JSONObject.objects(key: String): List<JSONObject> =
    optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.orEmpty()

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class JellyfinMediaRepository
@Inject
constructor(private val api: JellyfinConnection, private val userMedia: UserMediaRepository) :
    MediaRepository {
    private val revision = MutableStateFlow(0)
    private val user
        get() = requireNotNull(api.session.value).userId

    private val fields =
        "Overview,MediaSources,MediaStreams,People,DateCreated,Genres,Taglines,ChildCount"

    suspend fun libraries(): List<LibraryId> =
        api.request("Users/$user/Views")
            .items()
            .filter { it.optString("CollectionType") in listOf("movies", "tvshows") }
            .map { LibraryId(it.getString("Id"), it.getString("Name")) }

    override fun getMediaStream() = revision.mapLatest { query(mapOf("Limit" to 24)).items }

    override fun getHomeStream() = revision.mapLatest {
        val latest =
            query(mapOf("Limit" to 24, "SortBy" to "DateCreated", "SortOrder" to "Descending"))
                .items
        val rated =
            query(mapOf("Limit" to 24, "SortBy" to "CommunityRating", "SortOrder" to "Descending"))
                .items
        val resume =
            api.request("Users/$user/Items/Resume", mapOf("Limit" to 16, "Fields" to fields))
                .items()
                .map { dto ->
                    if (dto.optString("Type") == "Episode") {
                        val series = api.request("Users/$user/Items/${dto.getString("SeriesId")}")
                        mapMedia(series)
                            .copy(
                                playableId = dto.getString("Id"),
                                positionMs =
                                    dto.optJSONObject("UserData")
                                        ?.optLong("PlaybackPositionTicks")
                                        ?.div(10000) ?: 0,
                                progress = progress(dto),
                                resumeEpisodeId = dto.getString("Id"),
                                seasons =
                                    listOf(
                                        Season(
                                            dto.optString("SeasonId"),
                                            dto.optInt("ParentIndexNumber"),
                                            listOf(mapEpisode(dto)),
                                        )
                                    ),
                            )
                    } else mapMedia(dto)
                }
        HomeFeed(
            (resume + latest).distinctBy { it.id }.take(7),
            resume.distinctBy { it.id },
            latest.distinctBy { it.id },
            rated.distinctBy { it.id },
        )
    }

    override fun searchStream(query: String) = revision.mapLatest {
        val direct = query(mapOf("SearchTerm" to query, "Limit" to 100)).items
        direct
    }

    override fun getDetailStream(id: String) = revision.mapLatest {
        val dto = api.request("Users/$user/Items/$id")
        var item = mapMedia(dto)
        if (item.kind == "Series") {
            val seasons =
                api.request("Shows/$id/Seasons", mapOf("UserId" to user, "Fields" to fields))
                    .items()
                    .map { s ->
                        val episodes =
                            api.request(
                                    "Shows/$id/Episodes",
                                    mapOf(
                                        "UserId" to user,
                                        "SeasonId" to s.getString("Id"),
                                        "Fields" to fields,
                                    ),
                                )
                                .items()
                                .map(::mapEpisode)
                        Season(
                            s.getString("Id"),
                            s.optInt("IndexNumber"),
                            episodes,
                            image(s, "Primary"),
                        )
                    }
            val resume =
                api.request("Users/$user/Items/Resume", mapOf("Limit" to 100, "Fields" to fields))
                    .items()
                    .firstOrNull { it.optString("SeriesId") == id }
            item =
                item.copy(
                    seasons = seasons,
                    resumeEpisodeId = resume?.getString("Id"),
                    progress = resume?.let(::progress) ?: 0,
                )
        }
        item
    }

    override suspend fun getLibraryPage(
        library: LibraryId,
        filter: String,
        ratingSort: Boolean,
        offset: Int,
    ): MediaPage {
        val options =
            mutableMapOf<String, Any?>(
                "ParentId" to library.id,
                "StartIndex" to offset,
                "Limit" to 32,
                "SortBy" to if (ratingSort) "CommunityRating" else "DateCreated",
                "SortOrder" to "Descending",
            )
        when (filter) {
            "Unwatched" -> options["IsPlayed"] = false
            "HighRating" -> options["MinCommunityRating"] = 8.7
            "FourKHdr" -> {
                options["MinWidth"] = 3840
            }
        }
        if (filter == "FourKHdr") {
            val matches = mutableListOf<Media>()
            var start = 0
            do {
                val page = query(options + mapOf("StartIndex" to start, "Limit" to 100))
                matches +=
                    page.items.filter { m ->
                        m.is4k && m.quality in listOf("HDR10", "Dolby Vision", "HLG")
                    }
                start += page.items.size
            } while (page.items.isNotEmpty() && start < page.total)
            return MediaPage(matches.drop(offset).take(32), matches.size)
        }
        return query(options)
    }

    private suspend fun query(options: Map<String, Any?>): MediaPage {
        val result =
            api.request(
                "Users/$user/Items",
                mapOf(
                    "Recursive" to true,
                    "IncludeItemTypes" to "Movie,Series",
                    "Fields" to fields,
                ) + options,
            )
        return MediaPage(result.items().map(::mapMedia), result.optInt("TotalRecordCount"))
    }

    override suspend fun refresh() {
        revision.value++
    }

    override suspend fun toggleFavorite(mediaId: String) {
        userMedia.toggleFavorite(mediaId)
        refresh()
    }

    private fun image(dto: JSONObject, type: String): String? {
        val id = dto.optString("Id")
        if (
            type == "Backdrop" &&
                dto.optJSONArray("BackdropImageTags")?.length() != 0 &&
                dto.has("BackdropImageTags")
        )
            return api.url("Items/$id/Images/Backdrop/0", mapOf("MaxWidth" to 1920))
        if (dto.optJSONObject("ImageTags")?.has(type) == true)
            return api.url("Items/$id/Images/$type", mapOf("MaxWidth" to 1280))
        return null
    }

    private fun progress(dto: JSONObject): Int {
        val duration = dto.optLong("RunTimeTicks")
        return if (duration > 0)
            ((dto.optJSONObject("UserData")?.optLong("PlaybackPositionTicks") ?: 0) * 100 /
                    duration)
                .toInt()
                .coerceIn(0, 100)
        else 0
    }

    private fun mapEpisode(dto: JSONObject) =
        Episode(
            dto.getString("Id"),
            dto.optString("SeasonId"),
            dto.optInt("IndexNumber"),
            dto.optString("Name"),
            (dto.optLong("RunTimeTicks") / 600000000).toInt(),
            image(dto, "Primary"),
            dto.optJSONObject("UserData")?.optBoolean("Played") ?: false,
            dto.optLong("RunTimeTicks") / 10000,
            (dto.optJSONObject("UserData")?.optLong("PlaybackPositionTicks") ?: 0) / 10000,
        )

    private fun mapMedia(dto: JSONObject): Media {
        val id = dto.getString("Id")
        val kind = dto.optString("Type")
        val sources = dto.objects("MediaSources")
        val streams =
            dto.objects("MediaStreams").ifEmpty {
                sources.firstOrNull()?.objects("MediaStreams").orEmpty()
            }
        val video = streams.find { it.optString("Type") == "Video" }
        val audio = streams.find { it.optString("Type") == "Audio" }
        val range = video?.optString("VideoRangeType")
        val quality =
            when {
                range?.contains("DOVI", true) == true -> "Dolby Vision"
                range?.contains("HDR10", true) == true -> "HDR10"
                range == "HLG" -> "HLG"
                else -> null
            }
        val userData = dto.optJSONObject("UserData")
        return Media(
            id,
            LibraryId("", ""),
            dto.optString("Name"),
            dto.optString("OriginalTitle").takeIf { it.isNotBlank() && it != "null" }
                ?: dto.optString("Name"),
            dto.optString("Overview"),
            dto.optInt("ProductionYear"),
            rating = if (dto.has("CommunityRating")) dto.optDouble("CommunityRating") else 0.0,
            tagline = dto.optJSONArray("Taglines")?.optString(0) ?: dto.optString("Overview"),
            image = image(dto, "Backdrop") ?: image(dto, "Primary"),
            quality = quality,
            progress = progress(dto),
            seasons = emptyList(),
            resumeEpisodeId = null,
            is4k = (video?.optInt("Width") ?: 0) >= 3840,
            cast =
                dto.objects("People").take(8).map {
                    CastMember(
                        it.optString("Name"),
                        it.optString("Role"),
                        if (it.has("PrimaryImageTag"))
                            api.url("Items/${it.optString("Id")}/Images/Primary")
                        else "",
                    )
                },
            favorite = userData?.optBoolean("IsFavorite") ?: false,
            kind = kind,
            playableId = if (kind == "Movie") id else null,
            durationMs = dto.optLong("RunTimeTicks") / 10000,
            positionMs = (userData?.optLong("PlaybackPositionTicks") ?: 0) / 10000,
            watched = userData?.optBoolean("Played") ?: false,
            audioDescription = audio?.optString("DisplayTitle"),
            seasonCount = dto.optInt("ChildCount"),
            addedAt = dto.optString("DateCreated"),
            poster = image(dto, "Primary"),
        )
    }
}
