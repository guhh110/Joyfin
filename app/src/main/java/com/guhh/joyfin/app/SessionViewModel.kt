package com.guhh.joyfin.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.data.remote.JellyfinMediaRepository
import com.guhh.joyfin.data.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@HiltViewModel
class SessionViewModel
@Inject
constructor(
    private val server: ServerRepository,
    private val settings: SettingsRepository,
    private val media: JellyfinMediaRepository,
) : ViewModel() {
    val session = server.session
    val preferences =
        settings.preferences.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            PlaybackPreferences(),
        )
    private val _libraries = MutableStateFlow<List<LibraryId>>(emptyList())
    val libraries = _libraries.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    init {
        viewModelScope.launch {
            session.collectLatest {
                if (it != null) loadLibraries() else _libraries.value = emptyList()
            }
        }
    }

    fun login(url: String, user: String, password: String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            try {
                server.login(url, user, password)
            } catch (c: kotlinx.coroutines.CancellationException) {
                throw c
            } catch (_: Exception) {
                _error.value = "连接失败，请检查服务器地址、用户名和密码"
            } finally {
                _busy.value = false
            }
        }
    }

    suspend fun loadLibraries() {
        try {
            _libraries.value = media.libraries()
            _error.value = null
        } catch (c: kotlinx.coroutines.CancellationException) {
            throw c
        } catch (_: Exception) {
            _error.value = "无法加载媒体库，请重试或重新登录"
        }
    }

    fun retry() {
        viewModelScope.launch { loadLibraries() }
    }

    fun toggle(key: String) {
        viewModelScope.launch {
            try {
                settings.toggle(key)
            } catch (c: kotlinx.coroutines.CancellationException) {
                throw c
            } catch (_: Exception) {
                _error.value = "偏好保存失败"
            }
        }
    }

    fun logout() = server.logout()
}
