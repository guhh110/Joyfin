package com.guhh.joyfin.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.guhh.joyfin.R
import com.guhh.joyfin.ui.components.CinemaIcon
import com.guhh.joyfin.ui.components.CinemaMuted
import com.guhh.joyfin.ui.components.CinemaPanel
import com.guhh.joyfin.ui.components.PanelOption
import com.guhh.joyfin.ui.focus.initialFocus

@Composable
fun SettingsPanel(
    automaticNext: Boolean,
    toggleAutomaticNext: () -> Unit,
    originalQuality: Boolean,
    toggleOriginal: () -> Unit,
    focusMotion: Boolean,
    toggleMotion: () -> Unit,
    userName: String,
    logout: () -> Unit,
    onClose: () -> Unit,
) {
    var showAccount by rememberSaveable { mutableStateOf(false) }
    CinemaPanel(stringResource(R.string.settings), onClose) {
        Row(
            Modifier.padding(start = 7.dp, top = 5.dp, bottom = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CinemaIcon("brand", Modifier.size(20.dp))
            Text("Joyfin", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        SectionLabel("账号")
        PanelOption(userName, { showAccount = !showAccount }, "Jellyfin · 已连接")
        if (showAccount) PanelOption("退出登录", logout)
        SectionLabel("播放")
        PanelOption(
            "自动播放下一集",
            toggleAutomaticNext,
            selected = automaticNext,
            modifier = Modifier.initialFocus(),
            status = "switch",
        )
        PanelOption(
            "优先原画",
            toggleOriginal,
            "不限码率",
            selected = originalQuality,
            status = "switch",
        )
        SectionLabel("外观")
        PanelOption(
            "焦点动效",
            toggleMotion,
            "跟随系统动画设置",
            selected = focusMotion,
            status = "switch",
        )
        Text(
            "Joyfin · 家庭影院",
            Modifier.padding(start = 7.dp, top = 10.dp),
            color = CinemaMuted,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun SectionLabel(label: String) {
    Text(
        label,
        Modifier.padding(start = 7.dp, top = 12.5.dp, bottom = 6.5.dp),
        color = CinemaMuted,
        fontSize = 11.sp,
    )
}
