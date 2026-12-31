@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.guhh.joyfin.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import com.guhh.joyfin.R
import com.guhh.joyfin.ui.components.ArtworkCard
import com.guhh.joyfin.ui.components.CinemaButton
import com.guhh.joyfin.ui.components.CinemaMuted
import com.guhh.joyfin.ui.components.CinemaPanel
import com.guhh.joyfin.ui.components.ContentColumn
import com.guhh.joyfin.ui.components.ErrorContent
import com.guhh.joyfin.ui.components.HeroArt
import com.guhh.joyfin.ui.components.MediaMetadata
import com.guhh.joyfin.ui.components.PrototypeArt
import com.guhh.joyfin.ui.focus.restoreFocus
import com.guhh.joyfin.ui.theme.CinemaLayout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun DetailRoute(mediaId: String, restoreContentFocus: Boolean, onPlay: (String) -> Unit) {
    val viewModel =
        hiltViewModel<DetailViewModel, DetailViewModel.Factory>(
            creationCallback = { it.create(mediaId) }
        )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val operationError by viewModel.operationError.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        when (val current = state) {
            DetailUiState.Loading ->
                com.guhh.joyfin.ui.components.CinemaLoadingScreen(
                    com.guhh.joyfin.ui.components.LoadingLayout.Detail
                )
            is DetailUiState.Ready ->
                DetailScreen(
                    current,
                    viewModel::selectSeason,
                    onPlay,
                    viewModel::toggleFavorite,
                    restoreContentFocus,
                )
            else ->
                ContentColumn(Modifier.padding(top = CinemaLayout.headerHeight)) {
                    when (current) {
                        DetailUiState.Loading -> Unit
                        DetailUiState.Missing -> Text(stringResource(R.string.not_found))
                        DetailUiState.Failed -> ErrorContent(viewModel::retry)
                    }
                }
        }
        operationError?.let {
            Text(
                it,
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = 30.dp)
                    .background(androidx.compose.ui.graphics.Color(0xEE29292E))
                    .padding(12.dp),
                color = androidx.compose.ui.graphics.Color(0xFFFFB4AB),
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
internal fun DetailScreen(
    state: DetailUiState.Ready,
    onSeason: (String) -> Unit,
    onPlay: (String) -> Unit,
    onFavorite: () -> Unit,
    restoreContentFocus: Boolean,
) {
    val media = state.media
    val season = state.selectedSeason
    var choosingSeason by rememberSaveable { mutableStateOf(false) }
    var focusId by rememberSaveable { mutableStateOf("play") }
    val seasonFocus = remember { FocusRequester() }
    val favoriteFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    val firstEpisodeFocus = remember(season?.id) { FocusRequester() }
    val episodeScroll = rememberLazyListState()
    val focusScope = rememberCoroutineScope()
    var focusFirstEpisode by remember(season?.id) { mutableStateOf(false) }
    val downToEpisodes = Modifier.onPreviewKeyEvent { event ->
        if (event.key == Key.DirectionDown && season?.episodes?.isNotEmpty() == true) {
            if (event.type == KeyEventType.KeyDown)
                focusScope.launch {
                    episodeScroll.scrollToItem(0)
                    focusFirstEpisode = true
                }
            true
        } else false
    }
    LaunchedEffect(focusFirstEpisode, episodeScroll.firstVisibleItemIndex) {
        if (focusFirstEpisode) {
            snapshotFlow { episodeScroll.layoutInfo.visibleItemsInfo.any { it.index == 0 } }
                .first { it }
            firstEpisodeFocus.requestFocus()
            focusFirstEpisode = false
        }
    }
    var restoreSeason by remember { mutableStateOf(false) }
    LaunchedEffect(choosingSeason, restoreSeason) {
        if (!choosingSeason && restoreSeason) {
            seasonFocus.requestFocus()
            restoreSeason = false
        }
    }
    val close = {
        restoreSeason = true
        choosingSeason = false
    }
    val restoreId =
        focusId.takeIf {
            it == "play" && media.startEpisode != null ||
                it == "favorite" ||
                it == "season" && season != null ||
                season?.episodes?.any { episode -> episode.id == it } == true
        } ?: if (media.startEpisode != null) "play" else "favorite"
    val chooseLabel = stringResource(R.string.choose_season)
    val bringIntoView = remember {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float,
            ): Float =
                when {
                    offset >= 0 && offset + size <= containerSize -> 0f
                    size > containerSize -> offset.coerceAtMost(0f)
                    offset < 81f -> offset - 81f
                    else -> offset + size - containerSize + 27f
                }
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoView) {
        LazyColumn(Modifier.fillMaxSize()) {
            item("hero") {
                Box(Modifier.fillMaxWidth().height(540.dp)) {
                    HeroArt(media.image, Modifier.matchParentSize(), detail = true)
                    Column(
                        Modifier.fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(bottom = 209.dp)
                    ) {
                        Column(
                            Modifier.padding(horizontal = 48.dp).widthIn(max = 415.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            Text(
                                media.originalTitle.uppercase(),
                                Modifier.height(42.56.dp)
                                    .wrapContentHeight(
                                        Alignment.CenterVertically,
                                        unbounded = true,
                                    ),
                                fontSize = 38.sp,
                                lineHeight = 42.56.sp,
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(12.5.dp))
                            MediaMetadata(media, detail = true)
                            Spacer(Modifier.height(10.5.dp))
                            Text(
                                media.synopsis,
                                fontSize = 11.5.sp,
                                lineHeight = 19.55.sp,
                                color = CinemaMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                media.startEpisode?.let { episode ->
                                    val playingSeason =
                                        media.seasons.find { it.id == episode.seasonId }
                                    CinemaButton(
                                        { onPlay(episode.id) },
                                        Modifier.focusRequester(playFocus)
                                            .restoreFocus(
                                                restoreContentFocus && restoreId == "play"
                                            )
                                            .onFocusChanged { if (it.isFocused) focusId = "play" }
                                            .then(downToEpisodes),
                                        primary = true,
                                    ) {
                                        com.guhh.joyfin.ui.components.CinemaIcon(
                                            "play",
                                            Modifier.size(13.dp),
                                        )
                                        Text(
                                            if (
                                                media.resumeEpisode != null && playingSeason != null
                                            )
                                                stringResource(
                                                    R.string.continue_episode,
                                                    playingSeason.number,
                                                    episode.number,
                                                )
                                            else stringResource(R.string.play),
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                                val favoriteLabel = if (media.favorite) "取消收藏" else "收藏"
                                CinemaButton(
                                    onFavorite,
                                    Modifier.focusRequester(favoriteFocus)
                                        .size(34.dp)
                                        .restoreFocus(
                                            restoreContentFocus && restoreId == "favorite"
                                        )
                                        .then(downToEpisodes)
                                        .onFocusChanged { if (it.isFocused) focusId = "favorite" }
                                        .semantics { contentDescription = favoriteLabel }
                                        .focusProperties {
                                            if (season != null) right = seasonFocus
                                        },
                                    selected = media.favorite,
                                    padding = PaddingValues(0.dp),
                                ) {
                                    com.guhh.joyfin.ui.components.CinemaIcon(
                                        if (media.favorite) "check" else "plus",
                                        Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (season != null) {
                        Column(
                            Modifier.fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(bottom = 27.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth()
                                    .padding(start = 48.dp, end = 48.dp)
                                    .height(32.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "第 ${season.number} 季 · 剧集",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                CinemaButton(
                                    { choosingSeason = true },
                                    Modifier.focusRequester(seasonFocus)
                                        .restoreFocus(restoreContentFocus && restoreId == "season")
                                        .then(downToEpisodes)
                                        .onFocusChanged { if (it.isFocused) focusId = "season" }
                                        .semantics { contentDescription = chooseLabel }
                                        .focusProperties { left = favoriteFocus },
                                    padding = PaddingValues(horizontal = 6.dp),
                                    height = 32.dp,
                                ) {
                                    PrototypeArt(season.poster, Modifier.size(16.dp, 24.dp))
                                    Text("第 ${season.number} 季", fontSize = 12.sp)
                                    com.guhh.joyfin.ui.components.CinemaIcon(
                                        "down",
                                        Modifier.size(11.dp),
                                    )
                                }
                            }
                            key(season.id) {
                                LazyRow(
                                    Modifier.focusRestorer(),
                                    state = episodeScroll,
                                    contentPadding =
                                        PaddingValues(
                                            start = 58.dp,
                                            end = 58.dp,
                                            top = 15.5.dp,
                                            bottom = 12.dp,
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                                ) {
                                    items(season.episodes, key = { it.id }) { episode ->
                                        ArtworkCard(
                                            episode.image,
                                            episode.title,
                                            { onPlay(episode.id) },
                                            Modifier.width(204.dp)
                                                .then(
                                                    if (episode == season.episodes.first())
                                                        Modifier.focusRequester(firstEpisodeFocus)
                                                    else Modifier
                                                )
                                                .restoreFocus(
                                                    restoreContentFocus && restoreId == episode.id
                                                )
                                                .onFocusChanged {
                                                    if (it.isFocused) focusId = episode.id
                                                }
                                                .focusProperties {
                                                    up =
                                                        if (media.startEpisode != null) playFocus
                                                        else favoriteFocus
                                                },
                                            badge = if (episode.watched) "✓" else null,
                                            caption = "第 ${episode.number} 集",
                                            endCaption = "${episode.minutes} 分钟",
                                            progress =
                                                if (episode.id == media.resumeEpisodeId)
                                                    media.progress / 100f
                                                else 0f,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (media.cast.isNotEmpty())
                item("cast") {
                    Column(
                        Modifier.padding(start = 48.dp, end = 48.dp, top = 8.dp, bottom = 35.dp)
                    ) {
                        Text("演职人员", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            Modifier.padding(top = 15.dp),
                            horizontalArrangement = Arrangement.spacedBy(21.dp),
                        ) {
                            media.cast.forEach { person ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PrototypeArt(
                                        person.image,
                                        Modifier.size(44.dp).clip(CircleShape),
                                    )
                                    Column {
                                        Text(person.name, fontSize = 11.sp)
                                        Text(person.role, color = CinemaMuted, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
        }
    }
    if (choosingSeason)
        CinemaPanel(chooseLabel, close) {
            media.seasons.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { option ->
                        ArtworkCard(
                            option.poster,
                            stringResource(R.string.season_number, option.number),
                            {
                                onSeason(option.id)
                                close()
                            },
                            Modifier.weight(1f, fill = true).restoreFocus(option.id == season?.id),
                            ratio = 2f / 3f,
                            selected = option.id == season?.id,
                            playIndicator = false,
                        )
                    }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
}
