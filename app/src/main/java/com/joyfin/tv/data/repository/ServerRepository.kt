package com.joyfin.tv.data.repository

import com.joyfin.tv.data.remote.JellyfinConnection
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServerRepository @Inject constructor(private val connection: JellyfinConnection) {
    val session = connection.session

    suspend fun login(url: String, name: String, password: String) =
        connection.login(url, name, password)

    fun logout() = connection.logout()
}
