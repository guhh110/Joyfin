package com.guhh.joyfin.data.remote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.HttpMethod
import org.jellyfin.sdk.createJellyfin
import org.jellyfin.sdk.model.ClientInfo
import org.json.JSONObject

data class ServerSession(
    val url: String,
    val userId: String,
    val userName: String,
    val serverId: String,
)

@Singleton
class JellyfinConnection @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("server-session", Context.MODE_PRIVATE)
    private val sdk = createJellyfin {
        this.context = context
        clientInfo = ClientInfo("Joyfin TV", "0.2.0")
    }
    private var client: ApiClient? = null
    private val current = MutableStateFlow<ServerSession?>(null)
    val session = current.asStateFlow()

    init {
        runCatching {
            preferences.getString("session", null)?.let { encrypted ->
                val parts = encrypted.split(":")
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    key(),
                    GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)),
                )
                val data =
                    JSONObject(
                        String(
                            cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)),
                            Charsets.UTF_8,
                        )
                    )
                client =
                    sdk.createApi(
                        baseUrl = data.getString("url"),
                        accessToken = data.getString("token"),
                    )
                current.value =
                    ServerSession(
                        data.getString("url"),
                        data.getString("user"),
                        data.getString("name"),
                        data.getString("server"),
                    )
            }
        }
            .onFailure { preferences.edit().clear().apply() }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (store.getKey("joyfin-session", null) as? SecretKey)
            ?: KeyGenerator.getInstance("AES", "AndroidKeyStore").run {
                init(
                    KeyGenParameterSpec.Builder(
                            "joyfin-session",
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                        )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .build()
                )
                generateKey()
            }
    }

    suspend fun login(address: String, user: String, password: String) =
        withContext(Dispatchers.IO) {
            val url = address.trim().trimEnd('/')
            require(url.startsWith("http://") || url.startsWith("https://")) { "请输入完整的服务器地址" }
            val candidate = sdk.createApi(baseUrl = url)
            val response =
                candidate.request(
                    HttpMethod.POST,
                    "Users/AuthenticateByName",
                    requestBody =
                        Json.parseToJsonElement(
                            JSONObject().put("Username", user).put("Pw", password).toString()
                        ),
                )
            val data = JSONObject(response.body.toString(Charsets.UTF_8))
            val token = data.getString("AccessToken")
            val identity = data.getJSONObject("User")
            val state =
                ServerSession(
                    url,
                    identity.getString("Id"),
                    identity.getString("Name"),
                    data.optString("ServerId"),
                )
            val plain =
                JSONObject()
                    .put("url", url)
                    .put("token", token)
                    .put("user", state.userId)
                    .put("name", state.userName)
                    .put("server", state.serverId)
            val cipher =
                Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
            val encrypted = cipher.doFinal(plain.toString().toByteArray(Charsets.UTF_8))
            val saved =
                preferences
                    .edit()
                    .putString(
                        "session",
                        Base64.encodeToString(cipher.iv, Base64.NO_WRAP) +
                            ":" +
                            Base64.encodeToString(encrypted, Base64.NO_WRAP),
                    )
                    .commit()
            check(saved) { "无法保存服务器会话" }
            candidate.update(accessToken = token)
            client = candidate
            current.value = state
        }

    fun logout() {
        client = null
        current.value = null
        preferences.edit().clear().apply()
    }

    suspend fun request(
        path: String,
        query: Map<String, Any?> = emptyMap(),
        body: JSONObject? = null,
        method: HttpMethod = if (body == null) HttpMethod.GET else HttpMethod.POST,
    ): JSONObject =
        withContext(Dispatchers.IO) {
            val api = client ?: error("请先连接服务器")
            val response =
                try {
                    api.request(
                        method,
                        path,
                        queryParameters = query,
                        requestBody = body?.let { Json.parseToJsonElement(it.toString()) },
                    )
                } catch (error: org.jellyfin.sdk.api.client.exception.InvalidStatusException) {
                    if (error.status == 401 && client === api) logout()
                    throw error
                }
            val text = response.body.toString(Charsets.UTF_8)
            if (text.isBlank()) JSONObject()
            else if (text.startsWith("[")) JSONObject().put("Items", org.json.JSONArray(text))
            else JSONObject(text)
        }

    fun url(path: String, query: Map<String, Any?> = emptyMap()): String =
        requireNotNull(client).createUrl(path, emptyMap(), query, true)
}
