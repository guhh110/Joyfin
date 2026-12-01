package dev.joyfin.ui.features.detail.tv

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.focusable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.joyfin.browse.DetailUiState
import dev.joyfin.browse.data
import dev.joyfin.ui.components.*
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.features.detail.components.*
import dev.joyfin.ui.interaction.*
import dev.joyfin.ui.model.ArtworkSource

/** Full viewport stages, with explicit focus handoff instead of implicit bring-into-view. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TvSeriesDetailLayout(content: SeriesOverviewContent, modifier: Modifier = Modifier,
    interactionBlocked: Boolean = false) {
    HeroBackdrop(content.ui.item, content.images, 0.dp, modifier.fillMaxSize().testTag("detail:hero")) {
        TvDetailPager(content.ui.visit, tvSeriesSections(content.ui), content.focus,
            ::tvSeriesSectionForTarget, { tvSeriesEntryTarget(content.ui, it) }, "series", interactionBlocked,
            mergeExtras = content.ui.relatedLoad.error == null,
            rememberSelection = { it != "series:season" },
            verticalTarget = { key, target, selections ->
                val episodes = content.ui.series?.episodes?.data.orEmpty()
                when {
                    key == Key.DirectionUp && target.startsWith("series:preview:") -> "series:season"
                    key == Key.DirectionDown && target == "series:season" && episodes.isNotEmpty() ->
                        selections["episodes"]?.takeIf { saved -> episodes.any { "series:preview:${it.id}" == saved } }
                            ?: "series:preview:${(episodes.firstOrNull { !it.played } ?: episodes.first()).id}"
                    else -> null
                }
            }) { section ->
            when (section) {
                "introduction" -> TvSeriesIntroductionStage(content)
                "episodes" -> SeriesEpisodesSection(content)
                "extras" -> TvDetailExtras(people = {
                    SeriesPeopleSection(content, compact = true)
                    if (content.ui.item?.people.isNullOrEmpty()) SeriesEmptyFocus("people", content)
                }) { width ->
                    SeriesRelatedSection(content, width)
                    if (content.ui.related.isEmpty() && content.ui.relatedLoad.error == null)
                        SeriesEmptyFocus("related", content)
                }
                "people" -> {
                    SeriesPeopleSection(content)
                    if (content.ui.item?.people.isNullOrEmpty()) SeriesEmptyFocus("people", content)
                }
                "related" -> {
                    val width = minOf(164.dp, ((maxHeight - 100.dp * LocalDensity.current.fontScale) / 1.5f).coerceAtLeast(96.dp))
                    SeriesRelatedSection(content, width)
                    if (content.ui.related.isEmpty() && content.ui.relatedLoad.error == null)
                        SeriesEmptyFocus("related", content)
                }
            }
        }
    }
}
@Composable
private fun SeriesEmptyFocus(section: String, content: SeriesOverviewContent) {
    // A non-actionable semantic anchor lets loading/empty pages retain remote navigation.
    Box(Modifier.fillMaxWidth().height(1.dp).seriesFocus("series:empty:$section", content.focus)
        .semantics { contentDescription = if (section == "people") "演员与主创加载中" else "相似作品暂无内容" }
        .focusable())
}

@Composable
private fun TvSeriesIntroductionStage(content: SeriesOverviewContent) {
    val gutter = LocalDeviceLayout.current.gutter
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = gutter, vertical = 0.dp), contentAlignment = Alignment.CenterStart) {
        val available = maxHeight / LocalDensity.current.fontScale
        Column(Modifier.fillMaxWidth(.46f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TvSeriesIntroduction(content.ui, content.images, available)
            if (content.feedback.isNotBlank()) SeriesOverviewFeedback(content)
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SeriesPlayAction(content, Modifier.widthIn(min = 144.dp).fillMaxHeight(), Glyph.Play)
                SeriesFavoriteAction(content, Modifier.fillMaxHeight())
            }
            SeriesOverviewError(content)
        }
    }
}

@Composable
private fun TvSeriesIntroduction(ui: DetailUiState, images: ArtworkSource, available: Dp) {
    val media = ui.item
    val compact = available < 330.dp
    if (media?.name.isNullOrBlank())
        SkeletonBlock(Modifier.fillMaxWidth(.7f).height(if (compact) 40.dp else 56.dp))
    else MediaTitle(media, images, large = !compact, maxLines = if (compact) 1 else 2,
        logoWidth = 420.dp, logoHeight = if (compact) 40.dp else 88.dp)
    if (media != null) {
        if (!compact && !hasMediaLogo(media, images) && media.originalTitle.isNotBlank() && media.originalTitle != media.name)
            Caption(media.originalTitle, maxLines = 1)
        if (available > 220.dp) MediaMetadata(media)
    }
    if (available > 260.dp) {
        if (ui.busy && media?.overview.isNullOrBlank()) SkeletonText(lines = if (compact) 2 else 3)
        else Caption(media?.overview.orEmpty().ifBlank { "暂无剧情简介" }, maxLines = if (compact) 2 else 3)
    }
}
