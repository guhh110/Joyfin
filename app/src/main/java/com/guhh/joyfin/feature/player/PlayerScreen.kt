package com.guhh.joyfin.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import androidx.tv.material3.Text
import com.guhh.joyfin.data.repository.SettingsRepository
import com.guhh.joyfin.playback.*
import com.guhh.joyfin.ui.components.*
import com.guhh.joyfin.ui.focus.restoreFocus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay

@HiltViewModel
class PlayerViewModel
@Inject
constructor(val factory: PlaybackSessionFactory, val settings: SettingsRepository) : ViewModel()

private enum class Panel(val title: String) {
    Episodes("选集"),
    Audio("音轨"),
    Subtitles("字幕"),
    Speed("播放速度"),
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlayerRoute(episodeId: String) {
    val dependencies = hiltViewModel<PlayerViewModel>()
    val scope = rememberCoroutineScope()
    val session = remember { dependencies.factory.create(scope) }
    val preferences by
        dependencies.settings.preferences.collectAsStateWithLifecycle(
            com.guhh.joyfin.data.repository.PlaybackPreferences()
        )
    val state by session.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(preferences) { session.preferences(preferences) }
    var playingId by rememberSaveable(episodeId) { mutableStateOf(episodeId) }
    LaunchedEffect(session) { session.open(playingId) }
    LaunchedEffect(state.plan?.itemId) { state.plan?.itemId?.let { playingId = it } }
    DisposableEffect(session) { onDispose { session.close() } }
    LifecycleStartEffect(session) {
        session.foreground(true)
        onStopOrDispose { session.foreground(false) }
    }
    PlayerScreen(session, state)
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlayerScreen(session: PlaybackSession, state: SessionState) {
    var controls by rememberSaveable { mutableStateOf(true) }
    var diagnostics by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    var trigger by rememberSaveable { mutableStateOf("暂停") }
    var restore by remember { mutableStateOf<String?>(null) }
    val focus = remember { mutableMapOf<String, FocusRequester>() }
    val hidden = remember { FocusRequester() }
    val plan = state.plan
    val seekController =
        remember(session, plan?.itemId) {
            val itemId = plan?.itemId
            DpadSeekController(
                {
                    if (session.uiState.value.plan?.itemId == itemId)
                        session.seek(it, report = false)
                    else null
                },
                { if (session.uiState.value.plan?.itemId == itemId) session.finishSeek() },
            )
        }
    val seekFeedback by seekController.feedback.collectAsState()
    DisposableEffect(seekController) { onDispose { seekController.cancel() } }
    LifecycleStartEffect(seekController) {
        onStopOrDispose { seekController.cancel() }
    }
    LaunchedEffect(controls, panel, state.error) { seekController.cancel() }
    LaunchedEffect(seekFeedback) {
        if (seekFeedback?.holding == false) {
            delay(900)
            seekController.clearFeedback()
        }
    }
    fun handleSeek(event: KeyEvent): Boolean {
        val direction =
            when (event.key) {
                Key.DirectionLeft -> -1
                Key.DirectionRight -> 1
                else -> return false
            }
        if (state.error != null || plan == null) return false
        if (event.nativeKeyEvent.isCanceled) {
            seekController.cancel()
            return true
        }
        if (event.type == KeyEventType.KeyDown) {
            seekController.down(
                direction,
                event.nativeKeyEvent.repeatCount,
                event.nativeKeyEvent.eventTime,
            )
        } else if (event.type == KeyEventType.KeyUp) seekController.up(direction)
        return true
    }
    BackHandler(controls && panel == null) { controls = false }
    LaunchedEffect(controls, panel, restore, state.error) {
        if (!controls) hidden.requestFocus()
        else if (panel == null) focus[restore ?: "暂停"]?.requestFocus()
    }
    fun open(value: Panel, label: String) {
        trigger = label
        panel = value
    }
    fun close() {
        panel = null
        restore = trigger
    }
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .testTag("player-runtime")
            .semantics {
                stateDescription =
                    "frame=${state.rendered};position=${state.position};paused=${state.paused};audio=${state.audio};subtitle=${state.subtitle};speed=${state.speed}"
            }
            .onPreviewKeyEvent { event ->
                if (panel != null) return@onPreviewKeyEvent false
                if (!controls && handleSeek(event)) return@onPreviewKeyEvent true
                val toggle =
                    event.key == Key.MediaPlayPause ||
                        event.key == Key.Spacebar ||
                        !controls &&
                            event.key in listOf(Key.Enter, Key.DirectionCenter, Key.NumPadEnter)
                if (toggle) {
                    if (event.type == KeyEventType.KeyUp) session.toggle()
                    true
                } else if (!controls && event.type == KeyEventType.KeyDown)
                    when (event.key) {
                        Key.DirectionUp,
                        Key.DirectionDown -> {
                            controls = true
                            true
                        }
                        else -> false
                    }
                else false
            }
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val videoModifier =
                if (maxWidth / maxHeight > state.aspectRatio)
                    Modifier.fillMaxHeight().aspectRatio(state.aspectRatio)
                else Modifier.fillMaxWidth().aspectRatio(state.aspectRatio)
            Box(videoModifier) {
                key(session.runtime) {
                    PlayerSurface(session.player, Modifier.fillMaxSize().testTag("player-surface"))
                    SubtitleLayer(session.runtime, state.cues, Modifier.fillMaxSize())
                }
            }
        }
        if (!controls)
            Box(
                Modifier.fillMaxSize()
                    .focusRequester(hidden)
                    .onFocusChanged { if (!it.isFocused) seekController.cancel() }
                    .focusable()
            )
        seekFeedback?.let { feedback ->
            Row(
                Modifier.align(Alignment.Center)
                    .testTag("seek-feedback")
                    .background(
                        Color(0xDD141417),
                        androidx.compose.foundation.shape.RoundedCornerShape(9.dp),
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CinemaIcon(
                    if (feedback.direction < 0) "rewind" else "forward",
                    Modifier.size(22.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        (if (feedback.direction < 0) "快退" else "快进") + " ${feedback.stepSeconds} 秒",
                        fontSize = 14.sp,
                    )
                    Text(
                        timecode(feedback.targetMs) + " / " + timecode(state.duration),
                        fontSize = 11.sp,
                        color = CinemaMuted,
                    )
                }
            }
        }
        if (state.buffering && state.error == null && seekFeedback == null)
            CinemaLoadingIndicator(
                if (plan == null) "正在准备播放" else "正在缓冲",
                Modifier.align(Alignment.Center),
            )
        state.error?.let { error ->
            Column(
                Modifier.align(Alignment.Center).background(Color(0xDA101014)).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(error, fontSize = 14.sp)
                CinemaButton(session::retry, Modifier.restoreFocus(true), primary = true) {
                    Text("重试")
                }
            }
        }
        if (controls && plan != null) {
            Box(
                Modifier.matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x99000000),
                            .25f to Color.Transparent,
                            .44f to Color.Transparent,
                            1f to Color.Black,
                        )
                    )
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 48.dp, vertical = 27.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(plan.media.title, fontSize = 11.sp)
                Badge(plan.method)
                Spacer(Modifier.weight(1f))
                CinemaClock()
            }
            if (state.paused)
                Text(
                    "Ⅱ  已暂停",
                    Modifier.align(Alignment.Center).background(Color(0x99000000)).padding(12.dp),
                    fontSize = 12.sp,
                )
            if (diagnostics)
                Column(
                    Modifier.padding(start = 48.dp, top = 80.dp)
                        .width(240.dp)
                        .background(Color(0xDC09090C))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("播放诊断", fontSize = 12.sp)
                    Text(
                        "${plan.method}\n视频  ${plan.video}\n音频  ${plan.audio}\n码率  ${if(plan.bitrate>0)"%.2f Mbps".format(plan.bitrate/1000000.0)else"未知"}\n缓冲  ${state.buffered/1000} 秒",
                        fontSize = 10.sp,
                        color = CinemaMuted,
                    )
                }
            Column(
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 48.dp, end = 48.dp, bottom = 27.5.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                val season = plan.media.seasons.find { it.id == plan.episode.seasonId }
                Text(
                    plan.media.title + (season?.let { " · 第 ${it.number} 季" } ?: ""),
                    color = CinemaMuted,
                    fontSize = 11.5.sp,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (plan.media.kind == "Movie") plan.media.title
                        else "第 ${plan.episode.number} 集 · ${plan.episode.title}",
                        Modifier.weight(1f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        fontSize = 21.sp,
                    )
                    if (plan.media.is4k) Badge("4K UHD", true)
                    plan.media.quality?.let { Badge(it) }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(timecode(state.position), fontSize = 10.sp)
                    Box(
                        Modifier.weight(1f)
                            .height(17.dp)
                            .semantics { contentDescription = "播放进度" }
                            .onPreviewKeyEvent(::handleSeek)
                            .onFocusChanged { if (!it.isFocused) seekController.cancel() }
                            .focusable(),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(Modifier.fillMaxWidth().height(2.5.dp).background(Color(0x55FFFFFF)))
                        Box(
                            Modifier.fillMaxWidth(
                                    if (state.duration > 0)
                                        (state.position.toFloat() / state.duration).coerceIn(0f, 1f)
                                    else 0f
                                )
                                .height(2.5.dp)
                                .background(Color.White)
                        )
                    }
                    Text(timecode(state.duration), fontSize = 10.sp)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerControl(
                        "暂停",
                        if (state.paused) "play" else "pause",
                        focus,
                        primary = true,
                    ) {
                        session.toggle()
                    }
                    PlayerControl("快退10秒", "rewind", focus) { session.seek(-10) }
                    PlayerControl("快进10秒", "forward", focus) { session.seek(10) }
                    val index = plan.queue.indexOfFirst { it.id == plan.itemId }
                    if (index > 0) PlayerControl("上一集", "previous", focus) { session.step(-1) }
                    if (index < plan.queue.lastIndex)
                        PlayerControl("下一集", "next", focus) { session.step(1) }
                    Spacer(Modifier.weight(1f))
                    if (plan.media.kind != "Movie")
                        PlayerControl("选集", "选集", focus) { open(Panel.Episodes, "选集") }
                    PlayerControl("音轨", "音轨", focus) { open(Panel.Audio, "音轨") }
                    PlayerControl("字幕", "字幕", focus) { open(Panel.Subtitles, "字幕") }
                    PlayerControl("倍速", "${state.speed}×", focus) { open(Panel.Speed, "倍速") }
                    PlayerControl("播放诊断", "播放诊断", focus) { diagnostics = !diagnostics }
                    PlayerControl("隐藏控制栏", "down", focus) { controls = false }
                }
            }
        }
    }
    if (panel != null && plan != null)
        CinemaPanel(panel!!.title, ::close, contentKey = panel!!) {
            when (panel!!) {
                Panel.Audio -> {
                    val labels = session.trackLabels(C.TRACK_TYPE_AUDIO)
                    if (labels.isEmpty()) Text("此媒体没有音轨", fontSize = 12.sp)
                    labels.forEachIndexed { i, label ->
                        PanelOption(
                            label,
                            {
                                session.select(C.TRACK_TYPE_AUDIO, i)
                                close()
                            },
                            selected = i == state.audio,
                            modifier =
                                Modifier.testTag("audio-track-$i")
                                    .restoreFocus(i == state.audio || state.audio < 0 && i == 0),
                        )
                    }
                }
                Panel.Subtitles -> {
                    PanelOption(
                        "关闭字幕",
                        {
                            session.select(C.TRACK_TYPE_TEXT, -1)
                            close()
                        },
                        selected = state.subtitle < 0,
                        modifier = Modifier.restoreFocus(state.subtitle < 0),
                    )
                    session.trackLabels(C.TRACK_TYPE_TEXT).forEachIndexed { i, label ->
                        PanelOption(
                            label,
                            {
                                session.select(C.TRACK_TYPE_TEXT, i)
                                close()
                            },
                            selected = i == state.subtitle,
                            modifier =
                                Modifier.testTag("subtitle-track-$i")
                                    .restoreFocus(i == state.subtitle),
                        )
                    }
                }
                Panel.Speed ->
                    listOf(.5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { speed ->
                        PanelOption(
                            if (speed == 1f) "正常" else "$speed×",
                            {
                                session.speed(speed)
                                close()
                            },
                            selected = speed == state.speed,
                            modifier = Modifier.restoreFocus(speed == state.speed),
                        )
                    }
                Panel.Episodes -> {
                    var browsing by
                        rememberSaveable(plan.media.id) { mutableStateOf(plan.episode.seasonId) }
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        plan.media.seasons.forEach { s ->
                            CinemaButton(
                                { browsing = s.id },
                                selected = s.id == browsing,
                                padding = PaddingValues(5.dp),
                            ) {
                                Text("第 ${s.number} 季", fontSize = 10.sp)
                            }
                        }
                    }
                    plan.media.seasons
                        .find { it.id == browsing }
                        ?.episodes
                        ?.forEachIndexed { i, e ->
                            PanelOption(
                                "第 ${e.number} 集 · ${e.title}",
                                {
                                    session.open(e.id)
                                    close()
                                },
                                selected = e.id == plan.itemId,
                                modifier =
                                    Modifier.testTag("episode-${browsing}-${e.number}")
                                        .restoreFocus(
                                            e.id == plan.itemId ||
                                                browsing != plan.episode.seasonId && i == 0
                                        ),
                            )
                        }
                }
            }
        }
}

@Composable
private fun PlayerControl(
    id: String,
    label: String,
    focus: MutableMap<String, FocusRequester>,
    primary: Boolean = false,
    click: () -> Unit,
) {
    val requester = remember { focus.getOrPut(id) { FocusRequester() } }
    CinemaButton(
        click,
        Modifier.focusRequester(requester)
            .semantics { contentDescription = id }
            .restoreFocus(id == "暂停"),
        primary = primary,
        transparent = !primary,
        pill = primary,
        padding = PaddingValues(horizontal = if (primary) 0.dp else 7.dp),
        height = if (primary) 35.dp else 32.dp,
    ) {
        val icon =
            when (id) {
                "选集" -> "episodes"
                "音轨" -> "audio"
                "字幕" -> "subtitles"
                "播放诊断" -> "diagnostics"
                else -> null
            }
        if (label in setOf("play", "pause", "previous", "next", "down", "rewind", "forward")) {
            Box(Modifier.size(if (primary) 35.dp else 18.dp), contentAlignment = Alignment.Center) {
                CinemaIcon(label, Modifier.size(if (primary) 14.dp else 17.5.dp))
                if (label == "rewind" || label == "forward")
                    Text("10", fontSize = 5.sp, modifier = Modifier.padding(top = 2.dp))
            }
        } else {
            icon?.let { CinemaIcon(it, Modifier.size(14.dp)) }
            Text(label, fontSize = if (id == "播放诊断") 11.sp else 12.sp)
        }
    }
}

private fun timecode(ms: Long): String {
    val s = ms.coerceAtLeast(0) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
    else "%d:%02d".format(s / 60, s % 60)
}
