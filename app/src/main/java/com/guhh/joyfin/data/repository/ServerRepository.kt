package com.guhh.joyfin.data.repository

import com.guhh.joyfin.data.remote.JellyfinConnection
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServerRepository @Inject constructor(private val connection: JellyfinConnection) {
    val session = connection.session

    suspend fun login(url: String, name: String, password: String) =
        connection.login(url, name, password)

    fun logout() = connection.logout()
}
