package com.guhh.joyfin.feature.login

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.guhh.joyfin.ui.components.*
import com.guhh.joyfin.ui.focus.initialFocus

@Composable
fun LoginScreen(busy: Boolean, error: String?, login: (String, String, String) -> Unit) {
    var url by rememberSaveable { mutableStateOf("http://10.0.2.2:8096") }
    var user by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.width(360.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Joyfin", fontSize = 36.sp)
            Text("连接你的 Jellyfin 媒体库", color = CinemaMuted, fontSize = 14.sp)
            CinemaSearchField(
                url,
                { url = it },
                "服务器地址",
                {},
                Modifier.fillMaxWidth().initialFocus(),
            )
            CinemaSearchField(user, { user = it }, "用户名", {}, Modifier.fillMaxWidth())
            CinemaSearchField(
                password,
                { password = it },
                "密码",
                { if (!busy) login(url, user, password) },
                Modifier.fillMaxWidth(),
                password = true,
            )
            error?.let {
                Text(it, color = androidx.compose.ui.graphics.Color(0xFFFFB4AB), fontSize = 12.sp)
            }
            CinemaButton(
                { if (!busy) login(url, user, password) },
                Modifier.fillMaxWidth(),
                primary = true,
            ) {
                Text(if (busy) "正在连接…" else "连接服务器")
            }
            if (busy)
                CinemaLoadingIndicator(
                    "正在连接媒体库",
                    Modifier.align(Alignment.CenterHorizontally),
                    compact = true,
                )
        }
    }
}
