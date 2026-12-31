package com.guhh.joyfin.ui.components

import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.tv.material3.Text
import com.guhh.joyfin.ui.theme.CinemaLayout

@Composable
fun CinemaPanel(
    title: String,
    onDismiss: () -> Unit,
    contentKey: Any = title,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismiss,
        DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        (androidx.compose.ui.platform.LocalView.current.parent
                as? androidx.compose.ui.window.DialogWindowProvider)
            ?.window
            ?.setDimAmount(0f)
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
                    .background(Color(0xE8141417), shape)
                    .border(.5.dp, Color(0x12FFFFFF), shape)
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
                        verticalArrangement = Arrangement.spacedBy(4.dp),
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
        padding =
            androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 11.5.dp),
        height = 41.5.dp,
    ) {
        Row(
            Modifier.fillMaxWidth(),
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
                if (status != null) {
                    val offset by
                        animateDpAsState(if (selected) 9.dp else 0.dp, label = "setting switch")
                    Box(
                        Modifier.size(22.dp, 13.dp)
                            .background(
                                if (selected) Color(0xFFE9E9ED) else Color(0xFF4A4A55),
                                CircleShape,
                            )
                            .padding(2.dp)
                    ) {
                        Box(
                            Modifier.offset(x = offset)
                                .size(9.dp)
                                .background(
                                    if (selected) Color(0xFF17171C) else Color(0xFFEEEEEE),
                                    CircleShape,
                                )
                        )
                    }
                } else CinemaIcon("check", Modifier.size(11.5.dp))
            }
        }
    }
}
