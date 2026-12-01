package dev.joyfin.ui.features.detail.tv

import dev.joyfin.browse.DetailUiState
import dev.joyfin.data.Person

internal fun moviePersonFocusKey(person: Person) = "movie:person:${person.id}:${person.name}:${person.role}"

internal fun tvMovieSections(ui: DetailUiState): List<String> = buildList {
    add("introduction")
    if (!ui.item?.people.isNullOrEmpty() || ui.busy && !ui.ready) add("people")
    if (showTvDetailRelated(ui)) add("related")
}

internal fun tvMovieSectionForTarget(target: String): String? = when {
    target == "header:media-info" -> "introduction"
    target.startsWith("header:") -> null
    target.startsWith("movie:person:") || target == "movie:empty:people" -> "people"
    target.startsWith("movie:related:") || target == "movie:empty:related" -> "related"
    else -> "introduction"
}

internal fun tvMovieEntryTarget(ui: DetailUiState, section: String): String = when (section) {
    "people" -> ui.item?.people?.firstOrNull()?.let(::moviePersonFocusKey) ?: "movie:empty:people"
    "related" -> ui.related.firstOrNull()?.let { "movie:related:${it.id}" }
        ?: "movie:related:retry".takeIf { ui.relatedLoad.error != null }
        ?: "movie:empty:related"
    else -> "detail:play"
}
