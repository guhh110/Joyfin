package com.guhh.joyfin.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.guhh.joyfin.data.remote.JellyfinConnection
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore("joyfin-settings")

data class PlaybackPreferences(
    val automaticNext: Boolean = true,
    val originalQuality: Boolean = true,
    val focusMotion: Boolean = true,
)

@Singleton
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SettingsRepository
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val connection: JellyfinConnection,
) {
    private fun scopeKey(): String? =
        connection.session.value?.let { it.url + ":" + it.serverId + ":" + it.userId }

    val preferences =
        connection.session.flatMapLatest { session ->
            if (session == null) flowOf(PlaybackPreferences())
            else
                context.settingsStore.data.map {
                    val prefix = session.url + ":" + session.serverId + ":" + session.userId
                    PlaybackPreferences(
                        it[booleanPreferencesKey(prefix + ":next")] ?: true,
                        it[booleanPreferencesKey(prefix + ":original")] ?: true,
                        it[booleanPreferencesKey(prefix + ":motion")] ?: true,
                    )
                }
        }

    suspend fun toggle(key: String) {
        require(key in setOf("next", "original", "motion"))
        val prefix = scopeKey() ?: return
        context.settingsStore.edit {
            val field = booleanPreferencesKey(prefix + ":" + key)
            it[field] = !(it[field] ?: true)
        }
    }
}
