package com.guhh.joyfin.data.repository

import com.guhh.joyfin.data.remote.JellyfinConnection
import javax.inject.Inject
import javax.inject.Singleton
import org.jellyfin.sdk.api.client.HttpMethod

/** Server/user scope comes from the active connection, never a global item-only cache. */
@Singleton
class UserMediaRepository @Inject constructor(private val connection: JellyfinConnection) {
    suspend fun toggleFavorite(id: String) {
        val user = requireNotNull(connection.session.value).userId
        val item = connection.request("Users/$user/Items/$id")
        val favorite = item.optJSONObject("UserData")?.optBoolean("IsFavorite") ?: false
        connection.request(
            "Users/$user/FavoriteItems/$id",
            method = if (favorite) HttpMethod.DELETE else HttpMethod.POST,
        )
    }
}
