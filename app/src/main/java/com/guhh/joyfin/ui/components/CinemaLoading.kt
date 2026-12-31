package com.guhh.joyfin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.guhh.joyfin.ui.theme.CinemaLayout

enum class LoadingLayout {
    Home,
    Library,
    Detail,
    Search,
}

/** Layout-matched placeholders have no focus targets or fake media metadata. */
@Composable
fun CinemaLoadingScreen(layout: LoadingLayout, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("loading-${layout.name.lowercase()}")
            .clearAndSetSemantics {
                contentDescription = "正在加载内容"
                liveRegion = LiveRegionMode.Polite
            }
            .background(CinemaBackground)
    ) {
        when (layout) {
            LoadingLayout.Home ->
                Column(
                    Modifier.wrapContentHeight(Alignment.Top, unbounded = true)
                        .requiredHeight(720.dp)
                ) {
                    Box(
                        Modifier.fillMaxWidth()
                            .height(CinemaLayout.homeHeroHeight)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0A0A0C), Color(0xFF1B1D24))
                                )
                            )
                    ) {
                        HeroPlaceholder(Modifier.padding(start = 48.dp, top = 87.5.dp))
                        Box(
                            Modifier.fillMaxWidth()
                                .height(100.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, CinemaBackground)
                                    )
                                )
                        )
                    }
                    ShelfPlaceholder()
                    Spacer(Modifier.height(16.dp))
                    ShelfPlaceholder()
                }
            LoadingLayout.Detail -> {
                Box(
                    Modifier.fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(CinemaBackground, Color(0xFF181B22), CinemaBackground)
                            )
                        )
                )
                HeroPlaceholder(
                    Modifier.align(Alignment.BottomStart).padding(start = 48.dp, bottom = 209.dp),
                    detail = true,
                )
                Column(Modifier.align(Alignment.BottomStart).padding(bottom = 27.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Skeleton(Modifier.width(100.dp).height(15.dp))
                        Skeleton(Modifier.width(88.dp).height(32.dp))
                    }
                    Spacer(Modifier.height(15.5.dp))
                    CardRow()
                }
            }
            LoadingLayout.Library ->
                Column(Modifier.padding(top = 9.dp)) {
                    GridPlaceholder()
                }
            LoadingLayout.Search ->
                Column(Modifier.padding(top = 94.dp)) {
                    GridPlaceholder()
                }
        }
    }
}

@Composable
private fun HeroPlaceholder(modifier: Modifier, detail: Boolean = false) {
    Column(modifier.width(395.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!detail) Skeleton(Modifier.width(55.dp).height(9.dp))
        Skeleton(
            Modifier.width(if (detail) 260.dp else 225.dp).height(if (detail) 38.dp else 44.dp)
        )
        if (!detail) Skeleton(Modifier.width(135.dp).height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            repeat(4) { Skeleton(Modifier.width(if (it == 2) 30.dp else 24.dp).height(12.dp)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Skeleton(Modifier.width(330.dp).height(10.dp))
            if (detail) Skeleton(Modifier.width(250.dp).height(10.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Skeleton(Modifier.width(if (detail) 152.dp else 88.dp).height(34.dp))
            Skeleton(Modifier.width(if (detail) 34.dp else 78.dp).height(34.dp))
        }
    }
}

@Composable
private fun ShelfPlaceholder() {
    Column(Modifier.requiredHeight(170.dp)) {
        Skeleton(
            Modifier.padding(start = 48.dp, top = 2.dp, bottom = 5.dp).width(70.dp).height(15.dp)
        )
        Spacer(Modifier.height(16.5.dp))
        CardRow()
    }
}

@Composable
private fun CardRow() {
    Row(
        Modifier.padding(start = 58.dp, end = 14.dp).height(114.75.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        repeat(4) { SkeletonCard(Modifier.width(204.dp)) }
    }
}

@Composable
private fun GridPlaceholder() {
    Column(
        Modifier.padding(horizontal = 57.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                repeat(4) { SkeletonCard(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SkeletonCard(modifier: Modifier) {
    Box(
        modifier
            .aspectRatio(16f / 9f)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1C1D23), Color(0xFF121317))),
                RoundedCornerShape(5.dp),
            )
            .border(.5.dp, Color(0x0DFFFFFF), RoundedCornerShape(5.dp))
    ) {
        Skeleton(
            Modifier.align(Alignment.BottomStart).padding(12.dp).fillMaxWidth(.52f).height(10.dp)
        )
    }
}

@Composable
private fun Skeleton(modifier: Modifier, pill: Boolean = false) {
    Box(modifier.background(Color(0xFF25262D), if (pill) CircleShape else RoundedCornerShape(3.dp)))
}

/** Quiet, high-contrast progress treatment shared by playback, paging and connection. */
@Composable
fun CinemaLoadingIndicator(label: String, modifier: Modifier = Modifier, compact: Boolean = false) {
    val shape = RoundedCornerShape(if (compact) 6.dp else 10.dp)
    Row(
        modifier
            .testTag("loading-indicator")
            .clearAndSetSemantics {
                contentDescription = label
                liveRegion = LiveRegionMode.Polite
            }
            .background(Color(0xE6141419), shape)
            .border(.5.dp, Color(0x24FFFFFF), shape)
            .padding(
                horizontal = if (compact) 12.dp else 20.dp,
                vertical = if (compact) 9.dp else 15.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(6.dp, 12.dp, 18.dp, 12.dp, 6.dp).forEachIndexed { index, height ->
                Box(
                    Modifier.width(2.dp)
                        .height(height)
                        .background(
                            Color.White.copy(alpha = if (index == 2) .9f else .4f),
                            CircleShape,
                        )
                )
            }
        }
        Text(label, fontSize = if (compact) 11.sp else 12.sp, color = Color(0xFFE6E6EB))
    }
}
