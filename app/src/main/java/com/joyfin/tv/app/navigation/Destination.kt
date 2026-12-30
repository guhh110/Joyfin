package com.joyfin.tv.app.navigation

import androidx.navigation3.runtime.NavKey
import com.joyfin.tv.data.model.LibraryId
import kotlinx.serialization.Serializable

@Serializable
sealed interface Destination : NavKey {
    @Serializable data object Home : Destination

    @Serializable data class Library(val libraryId: LibraryId) : Destination

    @Serializable data object Search : Destination

    @Serializable data class Detail(val mediaId: String) : Destination

    @Serializable data class Player(val episodeId: String) : Destination
}
