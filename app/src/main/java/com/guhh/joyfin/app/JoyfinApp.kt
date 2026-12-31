package com.guhh.joyfin.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.tv.material3.Text
import com.guhh.joyfin.R
import com.guhh.joyfin.app.navigation.Destination
import com.guhh.joyfin.app.navigation.JoyfinNavigator
import com.guhh.joyfin.data.model.LibraryId
import com.guhh.joyfin.feature.detail.DetailRoute
import com.guhh.joyfin.feature.home.HomeRoute
import com.guhh.joyfin.feature.library.LibraryRoute
import com.guhh.joyfin.feature.player.PlayerRoute
import com.guhh.joyfin.feature.search.SearchRoute
import com.guhh.joyfin.feature.settings.SettingsPanel
import com.guhh.joyfin.ui.components.CinemaButton
import com.guhh.joyfin.ui.components.CinemaClock
import com.guhh.joyfin.ui.components.CinemaIcon
import com.guhh.joyfin.ui.components.libraryName
import com.guhh.joyfin.ui.theme.CinemaLayout
import com.guhh.joyfin.ui.theme.JoyfinTheme
import com.guhh.joyfin.ui.theme.LocalFocusMotion

@Composable
fun JoyfinApp() {
    JoyfinTheme {
        val sessionModel =
            androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel<SessionViewModel>()
        val session by sessionModel.session.collectAsStateWithLifecycle()
        val preferences by sessionModel.preferences.collectAsStateWithLifecycle()
        val libraries by sessionModel.libraries.collectAsStateWithLifecycle()
        val sessionError by sessionModel.error.collectAsStateWithLifecycle()
        val busy by sessionModel.busy.collectAsStateWithLifecycle()
        if (session == null) {
            com.guhh.joyfin.feature.login.LoginScreen(busy, sessionError, sessionModel::login)
            return@JoyfinTheme
        }
        androidx.compose.runtime.key(session!!.serverId, session!!.userId) {
            val roots =
                listOf<Destination>(Destination.Home) + libraries.map { Destination.Library(it) }
            var rootId by rememberSaveable { mutableStateOf("") }
            val root =
                roots.find { (it as? Destination.Library)?.libraryId?.id == rootId }
                    ?: Destination.Home
            val stacks = roots.associateWith { destination ->
                androidx.compose.runtime.key(destination) { rememberNavBackStack(destination) }
            }
            val backStack = requireNotNull(stacks[root])
            val navigator =
                remember(backStack, stacks.keys) {
                    JoyfinNavigator(backStack) { destination ->
                        rootId = (destination as? Destination.Library)?.libraryId?.id.orEmpty()
                        // Top-level selection returns to its root while retaining the root entry
                        // state.
                        stacks[destination]?.let { stack ->
                            while (stack.size > 1) stack.removeAt(stack.lastIndex)
                        }
                    }
                }
            val current = navigator.current
            val rootFocus = remember { FocusRequester() }
            val contentFocus = remember { FocusRequester() }
            val searchFocus = remember { FocusRequester() }
            val settingsFocus = remember { FocusRequester() }
            val accountFocus = remember { FocusRequester() }
            var navigationFocused by remember { mutableStateOf(false) }
            var settingsOrigin by rememberSaveable { mutableStateOf<String?>(null) }
            var restoreHeader by remember { mutableStateOf<String?>(null) }
            var skipEntryFocus by remember { mutableStateOf(false) }
            var topRequest by rememberSaveable { mutableIntStateOf(0) }
            val focusMotion =
                preferences.focusMotion && android.animation.ValueAnimator.areAnimatorsEnabled()
            val automaticNext = preferences.automaticNext
            val originalQuality = preferences.originalQuality
            val isRoot = current == Destination.Home || current is Destination.Library

            BackHandler(enabled = isRoot && (!navigationFocused || current != Destination.Home)) {
                if (!navigationFocused) {
                    topRequest++
                    rootFocus.requestFocus()
                } else {
                    skipEntryFocus = true
                    restoreHeader = "root"
                    navigator.selectRoot(Destination.Home)
                }
            }
            LaunchedEffect(current, restoreHeader) {
                if (current !is Destination.Player && settingsOrigin == null) {
                    val requester =
                        when (restoreHeader) {
                            "root" -> rootFocus
                            "search" -> searchFocus
                            "settings" -> settingsFocus
                            "account" -> accountFocus
                            else -> null
                        }
                    if (requester?.requestFocus() == true) restoreHeader = null
                }
            }

            val header: @Composable (@Composable (RowScope.() -> Unit)?) -> Unit = { search ->
                CinemaHeader(
                    current,
                    libraries,
                    rootFocus,
                    searchFocus,
                    settingsFocus,
                    accountFocus,
                    onNavFocus = { navigationFocused = it },
                    onRoot = {
                        skipEntryFocus = false
                        navigator.selectRoot(it)
                    },
                    onSearch = {
                        skipEntryFocus = false
                        navigator.open(Destination.Search)
                    },
                    onSettings = { settingsOrigin = it },
                    search = search,
                    onHeaderFocus = { focused ->
                        if (focused && current == Destination.Home) topRequest++
                    },
                    contentFocus = if (isRoot) contentFocus else FocusRequester.Default,
                )
            }
            CompositionLocalProvider(LocalFocusMotion provides focusMotion) {
                Box(Modifier.fillMaxSize()) {
                    val onBack: () -> Unit = {
                        if (navigator.current == Destination.Search) {
                            skipEntryFocus = true
                            restoreHeader = "search"
                        }
                        navigator.back()
                    }
                    val provider =
                        entryProvider<androidx.navigation3.runtime.NavKey> {
                            entry<Destination.Home> {
                                HomeRoute(
                                    {
                                        skipEntryFocus = false
                                        navigator.open(Destination.Detail(it))
                                    },
                                    {
                                        skipEntryFocus = false
                                        navigator.open(Destination.Player(it))
                                    },
                                    topRequest,
                                    !skipEntryFocus,
                                )
                            }
                            entry<Destination.Library> { destination ->
                                LibraryRoute(destination.libraryId, topRequest, !skipEntryFocus) {
                                    skipEntryFocus = false
                                    navigator.open(Destination.Detail(it))
                                }
                            }
                            entry<Destination.Search> {
                                SearchRoute(header) { navigator.open(Destination.Detail(it)) }
                            }
                            entry<Destination.Detail> { destination ->
                                DetailRoute(destination.mediaId, !skipEntryFocus) {
                                    skipEntryFocus = false
                                    navigator.open(Destination.Player(it))
                                }
                            }
                            entry<Destination.Player> { destination ->
                                PlayerRoute(destination.episodeId)
                            }
                        }
                    val entries = stacks.mapValues { (destination, stack) ->
                        androidx.compose.runtime.key(destination) {
                            rememberDecoratedNavEntries(
                                backStack = stack,
                                entryDecorators =
                                    listOf(
                                        rememberSaveableStateHolderNavEntryDecorator(),
                                        rememberViewModelStoreNavEntryDecorator(),
                                    ),
                                entryProvider = provider,
                            )
                        }
                    }
                    Box(Modifier.fillMaxSize().focusRequester(contentFocus).focusGroup()) {
                        NavDisplay(
                            entries = requireNotNull(entries[root]),
                            modifier = Modifier.fillMaxSize(),
                            onBack = onBack,
                        )
                    }
                    if (current != Destination.Search && current !is Destination.Player)
                        header(null)
                    if (sessionError != null && libraries.isEmpty())
                        Column(Modifier.align(Alignment.Center)) {
                            Text(sessionError!!)
                            CinemaButton(sessionModel::retry) { Text("重试") }
                            CinemaButton(sessionModel::logout) { Text("重新登录") }
                        }
                }
                if (settingsOrigin != null)
                    SettingsPanel(
                        automaticNext,
                        { sessionModel.toggle("next") },
                        originalQuality,
                        { sessionModel.toggle("original") },
                        focusMotion,
                        { sessionModel.toggle("motion") },
                        session!!.userName,
                        sessionModel::logout,
                    ) {
                        restoreHeader = settingsOrigin
                        settingsOrigin = null
                    }
            }
        }
    }
}

@Composable
internal fun CinemaHeader(
    current: Destination,
    libraries: List<LibraryId>,
    rootFocus: FocusRequester,
    searchFocus: FocusRequester,
    settingsFocus: FocusRequester,
    accountFocus: FocusRequester,
    onNavFocus: (Boolean) -> Unit,
    onRoot: (Destination) -> Unit,
    onSearch: () -> Unit,
    onSettings: (String) -> Unit,
    search: (@Composable RowScope.() -> Unit)?,
    onHeaderFocus: (Boolean) -> Unit = {},
    contentFocus: FocusRequester = FocusRequester.Default,
) {
    val solid = current is Destination.Library || current == Destination.Search
    Row(
        Modifier.fillMaxWidth()
            .onFocusChanged { onHeaderFocus(it.hasFocus) }
            .focusGroup()
            .height(CinemaLayout.headerHeight)
            .background(
                if (solid) Brush.verticalGradient(listOf(Color(0xFF101012), Color(0xED101012)))
                else Brush.verticalGradient(listOf(Color(0xA00A0A0C), Color.Transparent))
            )
            .padding(horizontal = CinemaLayout.horizontalInset),
        horizontalArrangement = Arrangement.spacedBy(if (search == null) 39.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CinemaButton(
            { onRoot(Destination.Home) },
            Modifier.focusProperties { down = contentFocus },
            transparent = true,
            padding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            height = 22.dp,
        ) {
            CinemaIcon("brand", Modifier.size(22.dp))
            Text(
                "Joyfin",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-.75).sp,
            )
        }
        Row(
            Modifier.onFocusChanged { onNavFocus(it.hasFocus) }.focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(if (search == null) 8.dp else 2.dp),
        ) {
            val roots = listOf(Destination.Home) + libraries.map { Destination.Library(it) }
            roots.forEach { destination ->
                CinemaButton(
                    { onRoot(destination) },
                    (if (destination == current) Modifier.focusRequester(rootFocus) else Modifier)
                        .focusProperties { down = contentFocus },
                    transparent = true,
                    selected = destination == current,
                    padding =
                        androidx.compose.foundation.layout.PaddingValues(
                            horizontal = if (search == null) 10.5.dp else 8.dp,
                            vertical = 6.5.dp,
                        ),
                    height = 0.dp,
                ) {
                    Text(
                        if (destination is Destination.Library) libraryName(destination.libraryId)
                        else stringResource(R.string.home),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = if (destination == current) Color.White else Color(0xFFB1B1B7),
                    )
                }
            }
        }
        if (search == null) Spacer(Modifier.weight(1f)) else search()
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (search == null) 15.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (search == null)
                HeaderAction(
                    stringResource(R.string.search),
                    "search",
                    searchFocus,
                    contentFocus,
                    onSearch,
                )
            HeaderAction(
                stringResource(R.string.settings),
                "settings",
                settingsFocus,
                contentFocus,
            ) {
                onSettings("settings")
            }
            if (search == null) CinemaClock()
            HeaderAction("账号", "account", accountFocus, contentFocus) { onSettings("account") }
        }
    }
}

@Composable
private fun HeaderAction(
    label: String,
    icon: String,
    requester: FocusRequester,
    contentFocus: FocusRequester,
    onClick: () -> Unit,
) {
    CinemaButton(
        onClick,
        Modifier.size(28.dp)
            .focusRequester(requester)
            .focusProperties { down = contentFocus }
            .semantics { contentDescription = label },
        pill = true,
        padding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        height = 28.dp,
    ) {
        if (icon == "account") Text("J", fontSize = 12.sp)
        else CinemaIcon(icon, Modifier.size(15.dp))
    }
}
