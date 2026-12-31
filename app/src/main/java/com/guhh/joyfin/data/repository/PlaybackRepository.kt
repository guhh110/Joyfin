package com.guhh.joyfin.data.repository

import android.media.MediaCodecList
import com.guhh.joyfin.data.model.Episode
import com.guhh.joyfin.data.model.Media
import com.guhh.joyfin.data.remote.JellyfinConnection
import com.guhh.joyfin.data.remote.ServerSession
import com.guhh.joyfin.data.remote.objects
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

data class PlaybackTrack(
    val id: String,
    val index: Int,
    val title: String,
    val type: String,
    val codec: String,
    val external: Boolean = false,
    val url: String? = null,
)

data class PlaybackPlan(
    val itemId: String,
    val media: Media,
    val episode: Episode,
    val queue: List<Episode>,
    val uri: String,
    val sourceId: String,
    val sessionId: String,
    val method: String,
    val tracks: List<PlaybackTrack>,
    val video: String,
    val audio: String,
    val bitrate: Long,
    val identity: ServerSession,
)

@Singleton
class PlaybackRepository
@Inject
constructor(private val api: JellyfinConnection, private val media: MediaRepository) {
    suspend fun resolve(requestedId: String, original: Boolean): PlaybackPlan {
        val identity = requireNotNull(api.session.value)
        val user = identity.userId
        var item = api.request("Users/$user/Items/$requestedId")
        if (item.optString("Type") == "Series") {
            val detail = media.getDetailStream(requestedId).first() ?: error("找不到播放项目")
            val playable = detail.startEpisode ?: error("此系列暂无可播放剧集")
            item = api.request("Users/$user/Items/${playable.id}")
        }
        val id = item.getString("Id")
        val parentId = item.optString("SeriesId").takeIf { it.isNotEmpty() } ?: id
        val detail = media.getDetailStream(parentId).first() ?: error("找不到播放项目")
        val queue =
            detail.seasons
                .sortedBy { it.number }
                .flatMap { it.episodes.sortedBy { e -> e.number } }
                .ifEmpty { listOfNotNull(detail.startEpisode) }
        val episode = queue.find { it.id == id } ?: error("找不到剧集")
        val decoders =
            MediaCodecList(MediaCodecList.REGULAR_CODECS)
                .codecInfos
                .filter { !it.isEncoder }
                .flatMap { it.supportedTypes.toList() }
        val codecs =
            listOf(
                    "h264" to "video/avc",
                    "hevc" to "video/hevc",
                    "vp8" to "video/x-vnd.on2.vp8",
                    "vp9" to "video/x-vnd.on2.vp9",
                    "av1" to "video/av01",
                )
                .filter { (_, mime) -> decoders.any { it.equals(mime, true) } }
                .joinToString(",") { it.first }
        val profile =
            JSONObject()
                .put("Name", "Joyfin TV")
                .put("MaxStreamingBitrate", if (original) 120_000_000 else 12_000_000)
                .put(
                    "DirectPlayProfiles",
                    JSONArray()
                        .put(
                            JSONObject()
                                .put("Type", "Video")
                                .put("Container", "mkv,mp4,mov,webm")
                                .put(
                                    "VideoCodec",
                                    codecs,
                                )
                                .put("AudioCodec", "aac,mp3,opus,vorbis,flac")
                        ),
                )
                .put(
                    "TranscodingProfiles",
                    JSONArray()
                        .put(
                            JSONObject()
                                .put("Type", "Video")
                                .put("Context", "Streaming")
                                .put("Protocol", "hls")
                                .put("Container", "ts")
                                .put("VideoCodec", "h264")
                                .put("AudioCodec", "aac")
                                .put("MaxAudioChannels", "2")
                                .put("MinSegments", 1)
                                .put("BreakOnNonKeyFrames", true)
                        ),
                )
                .put(
                    "SubtitleProfiles",
                    JSONArray()
                        .put(JSONObject().put("Format", "srt").put("Method", "External"))
                        .put(JSONObject().put("Format", "ass").put("Method", "External"))
                        .put(JSONObject().put("Format", "ssa").put("Method", "External"))
                        .put(JSONObject().put("Format", "ass").put("Method", "Embed"))
                        .put(JSONObject().put("Format", "ssa").put("Method", "Embed"))
                        .put(JSONObject().put("Format", "subrip").put("Method", "Embed")),
                )
        val info =
            api.request(
                "Items/$id/PlaybackInfo",
                mapOf("UserId" to user),
                JSONObject()
                    .put("UserId", user)
                    .put("DeviceProfile", profile)
                    .put("IsPlayback", true)
                    .put("StartTimeTicks", episode.positionMs * 10000)
                    .put("AutoOpenLiveStream", true),
            )
        val source = info.objects("MediaSources").firstOrNull() ?: error("服务器没有可播放的媒体源")
        val sourceId = source.getString("Id")
        val session = info.optString("PlaySessionId")
        val direct = source.optBoolean("SupportsDirectPlay", false)
        val transcoding =
            source.optString("TranscodingUrl").takeIf { it.isNotBlank() && it != "null" }
        val stream = source.optString("DirectStreamUrl").takeIf { it.isNotBlank() && it != "null" }
        val method =
            if (direct) "直接播放"
            else if (stream != null) "直接串流"
            else if (transcoding != null) "转码播放" else error("设备与媒体格式不兼容")
        val url =
            when {
                direct ->
                    api.url(
                        "Videos/$id/stream",
                        mapOf("Static" to true, "MediaSourceId" to sourceId),
                    )
                stream != null -> absolute(stream)
                else -> absolute(requireNotNull(transcoding))
            }
        val tracks =
            source
                .objects("MediaStreams")
                .filter { it.optString("Type") in listOf("Audio", "Subtitle") }
                .map { s ->
                    val index = s.optInt("Index")
                    val external = s.optBoolean("IsExternal")
                    val codec = s.optString("Codec")
                    PlaybackTrack(
                        "$sourceId:$index",
                        index,
                        s.optString("DisplayTitle", s.optString("Language", "未知")),
                        s.optString("Type"),
                        codec,
                        external,
                        if (external && s.optString("Type") == "Subtitle")
                            api.url(
                                "Videos/$id/$sourceId/Subtitles/$index/Stream.${if(codec=="subrip")"srt" else codec}"
                            )
                        else null,
                    )
                }
        val video = source.objects("MediaStreams").find { it.optString("Type") == "Video" }
        val audio = source.objects("MediaStreams").find { it.optString("Type") == "Audio" }
        return PlaybackPlan(
            id,
            detail,
            episode,
            queue,
            url,
            sourceId,
            session,
            method,
            tracks,
            video?.let {
                it.optString("Codec").uppercase() +
                    " · " +
                    it.optInt("Width") +
                    " × " +
                    it.optInt("Height") +
                    " · " +
                    it.optString("VideoRangeType")
            } ?: "未知",
            audio?.optString("DisplayTitle") ?: "无音轨",
            source.optLong("Bitrate"),
            identity,
        )
    }

    private fun absolute(path: String) =
        if (path.startsWith("http")) path
        else requireNotNull(api.session.value).url + "/" + path.trimStart('/')

    suspend fun report(plan: PlaybackPlan, position: Long, paused: Boolean, event: String) {
        if (api.session.value != plan.identity) return
        api.request(
            "Sessions/Playing" +
                when (event) {
                    "start" -> ""
                    "stop" -> "/Stopped"
                    else -> "/Progress"
                },
            body =
                JSONObject()
                    .put("ItemId", plan.itemId)
                    .put("MediaSourceId", plan.sourceId)
                    .put("PlaySessionId", plan.sessionId)
                    .put("PositionTicks", position * 10000)
                    .put("IsPaused", paused)
                    .put("CanSeek", true)
                    .put(
                        "PlayMethod",
                        if (plan.method == "转码播放") "Transcode"
                        else if (plan.method == "直接串流") "DirectStream" else "DirectPlay",
                    ),
        )
        if (event == "stop") media.refresh()
    }
}
