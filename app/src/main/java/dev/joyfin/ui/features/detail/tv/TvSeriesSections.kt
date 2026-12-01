package dev.joyfin.ui.features.detail.tv

import dev.joyfin.browse.DetailUiState
import dev.joyfin.ui.interaction.seriesPersonFocusKey

internal fun tvSeriesSections(ui: DetailUiState): List<String> = buildList {
    add("introduction")
    add("episodes")
    if (!ui.item?.people.isNullOrEmpty() || ui.busy && !ui.ready) add("people")
    if (showTvDetailRelated(ui)) add("related")
}

internal fun tvSeriesSectionForTarget(target: String): String? = when {
    target.startsWith("header:") -> null
    target.startsWith("series:person:") || target == "series:empty:people" -> "people"
    target.startsWith("series:related:") || target == "series:empty:related" -> "related"
    target.startsWith("series:") -> "episodes"
    else -> "introduction"
}

internal fun tvSeriesEntryTarget(ui: DetailUiState, section: String): String = when (section) {
    "episodes" -> "series:season"
    "people" -> ui.item?.people?.firstOrNull()?.let(::seriesPersonFocusKey) ?: "series:empty:people"
    "related" -> ui.related.firstOrNull()?.let { "series:related:${it.id}" }
        ?: "series:related:retry".takeIf { ui.relatedLoad.error != null }
        ?: "series:empty:related"
    else -> "detail:play"
}
