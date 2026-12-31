package com.guhh.joyfin.data.demo

import com.guhh.joyfin.data.model.CastMember
import com.guhh.joyfin.data.model.Episode
import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.data.model.Media
import com.guhh.joyfin.data.model.Season
import com.guhh.joyfin.data.repository.MediaRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class DemoMediaRepository @Inject constructor() : MediaRepository {
    private val catalog = MutableStateFlow(prototypeCatalog())

    override fun getMediaStream() = catalog.asStateFlow()

    override suspend fun toggleFavorite(mediaId: String) {
        catalog.update { items ->
            items.map { if (it.id == mediaId) it.copy(favorite = !it.favorite) else it }
        }
    }
}

private fun prototypeCatalog() =
    listOf(
        show(
            "severance",
            0,
            "人生切割术",
            "Severance",
            2022,
            8.7,
            2,
            "episode-0-14",
            "Dolby Vision",
            42,
            3,
            0,
            2,
            "工作与生活之间，藏着另一个你。",
            "马克接受了“切割”手术，将工作与生活的记忆彻底分离。当一位神秘同事出现在工作之外，他开始怀疑这份看似完美的平衡。",
        ),
        show(
            "silo",
            1,
            "羊毛战记",
            "Silo",
            2023,
            8.2,
            2,
            "episode-1-0",
            "HDR10",
            63,
            5,
            2,
            6,
            "地下之外，世界究竟是什么模样？",
            "在一个危机四伏的未来，人类生活在地下深处的巨大筒仓里。工程师朱丽叶循着线索，追查这座封闭世界不允许被问起的秘密。",
        ),
        show(
            "last-of-us",
            2,
            "最后生还者",
            "The Last of Us",
            2023,
            9.0,
            1,
            "episode-2-0",
            "Dolby Vision",
            26,
            2,
            5,
            1,
            "在世界尽头，找到彼此。",
            "文明崩塌二十年后，乔尔接下护送少女艾莉穿越隔离区的任务。一段横跨荒野与废墟的旅程，让两个孤独的灵魂建立起难以割舍的羁绊。",
        ),
        show(
            "bear",
            3,
            "熊家餐馆",
            "The Bear",
            2022,
            8.6,
            3,
            "episode-3-0",
            "HDR10",
            76,
            6,
            1,
            4,
            "每一道菜，都是一次重新开始。",
            "年轻厨师卡米回到芝加哥，接手家族留下的三明治店。他与个性鲜明的厨房伙伴，在忙乱的日常中寻找重新开始的可能。",
        ),
        show(
            "slow-horses",
            4,
            "流人",
            "Slow Horses",
            2022,
            8.5,
            4,
            "episode-4-0",
            "Dolby Vision",
            0,
            1,
            6,
            5,
            "被遗忘的特工，从不按常理出牌。",
            "一群被情报机构边缘化的特工，在杰克逊·兰姆的带领下处理无人问津的任务。一场意外危机，让这支不被期待的团队重新走到风暴中心。",
        ),
        show(
            "dark",
            5,
            "暗黑",
            "Dark",
            2017,
            8.9,
            3,
            "episode-5-0",
            "HDR10",
            0,
            1,
            3,
            0,
            "终点，也是起点。",
            "一名孩子的失踪打破了温登小镇的平静。四个家庭的秘密与命运交错，过去、现在与未来之间的界线逐渐变得模糊。",
        ),
        show(
            "for-all-mankind",
            6,
            "为全人类",
            "For All Mankind",
            2019,
            8.6,
            4,
            "episode-6-0",
            "Dolby Vision",
            0,
            1,
            4,
            3,
            "如果太空竞赛从未结束。",
            "宇航员、工程师与他们的家人，在另一条历史轨迹上不断挑战边界，也承担探索带来的代价。",
        ),
    )

private val severanceTitles =
    listOf(
        listOf("地狱好消息", "半循环", "永远", "真实的你", "视线与设计", "捉迷藏", "挑衅爵士", "晚餐是什么？", "我们是谁"),
        listOf(
            "你好，柯贝尔女士",
            "再见，塞尔维格太太",
            "谁还活着？",
            "沃伊的峡谷",
            "特洛伊的木马",
            "阿提拉",
            "赤赫布里的秘密",
            "甜蜜维特里奥尔",
            "合规",
            "冷港",
        ),
    )
private val runtimes =
    listOf(
        listOf(57, 53, 56, 46, 43, 40, 49, 46, 40),
        listOf(57, 47, 53, 51, 49, 50, 50, 37, 44, 76),
    )
private val severanceCast =
    listOf(
        CastMember("Adam Scott", "马克", "person-0"),
        CastMember("Tramell Tillman", "米尔奇克", "person-1"),
        CastMember("Britt Lower", "赫莉", "person-2"),
        CastMember("Zach Cherry", "迪伦", "person-3"),
    )

private fun show(
    slug: String,
    artIndex: Int,
    title: String,
    originalTitle: String,
    year: Int,
    rating: Double,
    seasonCount: Int,
    backdrop: String,
    quality: String,
    progress: Int,
    resumeNumber: Int,
    addedOrder: Int,
    recommendationOrder: Int,
    tagline: String,
    synopsis: String,
): Media {
    val id = "demo:$slug"
    val severance = slug == "severance"
    return Media(
        id,
        LibraryId.Series,
        title,
        originalTitle,
        synopsis,
        year,
        seasons =
            (1..seasonCount).map { number ->
                val seasonId = "$id:s$number"
                val titles =
                    if (severance) severanceTitles[number - 1]
                    else listOf(tagline, "新的线索", "风暴将至", "另一条路", "未解之谜", "回到起点")
                Season(
                    seasonId,
                    number,
                    titles.mapIndexed { index, episodeTitle ->
                        Episode(
                            "$seasonId:e${index + 1}",
                            seasonId,
                            index + 1,
                            episodeTitle,
                            runtimes[(number - 1).coerceAtMost(1)][index],
                            if (severance) "episode-0-${index + if (number == 2) 9 else 0}"
                            else backdrop,
                            watched = number == 1 && progress > 0 && index < 2,
                        )
                    },
                    poster = if (severance) "season-0-$number" else "poster-$artIndex",
                )
            },
        resumeEpisodeId = if (progress > 0) "$id:s1:e$resumeNumber" else null,
        rating = rating,
        tagline = tagline,
        image = backdrop,
        quality = quality,
        is4k = true,
        progress = progress,
        addedOrder = addedOrder,
        recommendationOrder = recommendationOrder,
        cast = if (severance) severanceCast else emptyList(),
    )
}
