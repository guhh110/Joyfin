package com.joyfin.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import com.joyfin.tv.ui.theme.CinemaLayout

@Composable
fun CinemaPanel(
    title: String,
    onDismiss: () -> Unit,
    contentKey: Any = title,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(9.dp)
        Box(
            Modifier.fillMaxSize()
                .background(
                    Brush.horizontalGradient(.45f to Color.Transparent, 1f to Color(0x70000000))
                )
                .padding(
                    horizontal = CinemaLayout.horizontalInset,
                    vertical = CinemaLayout.verticalInset,
                )
        ) {
            Column(
                Modifier.align(Alignment.CenterEnd)
                    .width(290.dp)
                    .fillMaxHeight()
                    .background(Color(0xF1141417), shape)
                    .border(1.dp, Color(0x20FFFFFF), shape)
                    .semantics { paneTitle = title }
            ) {
                Text(
                    title,
                    Modifier.padding(start = 17.dp, top = 17.dp, bottom = 13.dp),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                key(contentKey) {
                    Column(
                        Modifier.fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 13.dp, end = 13.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

@Composable
fun PanelOption(
    title: String,
    onClick: () -> Unit,
    note: String = "",
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    status: String? = null,
) {
    CinemaButton(
        onClick,
        modifier.fillMaxWidth().semantics {
            if (status != null) stateDescription = if (selected) "开启" else "关闭"
        },
        selected = selected,
        transparent = true,
        fillOnFocus = true,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                if (note.isNotBlank())
                    Text(
                        note,
                        color = LocalContentColor.current.copy(alpha = .73f),
                        fontSize = 11.sp,
                    )
            }
            if (status != null || selected) {
                Spacer(Modifier.width(6.dp))
                if (status != null) Switch(checked = selected, onCheckedChange = null)
                else Text("✓", fontSize = 11.sp)
            }
        }
    }
}
