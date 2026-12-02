package dev.joyfin.ui.features.player

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.joyfin.subtitles.*
import dev.joyfin.ui.components.*
import dev.joyfin.ui.device.LocalDeviceLayout
import dev.joyfin.ui.features.entry.components.EntryTextField
import dev.joyfin.ui.features.player.mobile.MobilePlayerSubtitleSearchLayout
import dev.joyfin.ui.features.player.tv.TvPlayerSubtitleSearchLayout
import dev.joyfin.ui.features.player.subtitles.*
import dev.joyfin.ui.interaction.*
import dev.joyfin.ui.theme.Palette
import kotlinx.coroutines.flow.first

@Composable
fun PlayerSubtitleSearchRoute(controller: PlayerSubtitleSearchController) {
    val ui by controller.state.collectAsState()
    if (!ui.open) return
    Dialog(onDismissRequest = controller::back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ArtworkTextContent {
            RememberScreenFocus("quick:query") {
                FixedActionArea { PlayerSubtitleSearchContent(controller) }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun PlayerSubtitleSearchContent(controller: PlayerSubtitleSearchController) {
    val ui by controller.state.collectAsState()
    val assrt by controller.assrt.state.collectAsState()
    val os by controller.openSubtitles.state.collectAsState()
    val transfer by controller.download.state.collectAsState()
    val tv = LocalDeviceLayout.current.television
    val compactInput = !tv && WindowInsets.isImeVisible
    val keyboard = LocalSoftwareKeyboardController.current
    val window = LocalWindowInfo.current
    val focus = LocalScreenFocus.current
    val assrtScroll = rememberLazyListState()
    val osScroll = rememberLazyListState()
    val filesScroll = rememberLazyListState()
    val fieldState = remember { TextFieldState(ui.query) }
    if (ui.configuring) PlayerSubtitleSources(controller)
    LaunchedEffect(ui.query) {
        if (fieldState.text.toString() != ui.query) fieldState.setTextAndPlaceCursorAtEnd(ui.query)
    }
    val assrtFiles = ui.source == PlayerSubtitleSource.ASSRT && assrt.files.size > 1 && assrt.selected != null
    val osFiles = ui.source == PlayerSubtitleSource.OPEN_SUBTITLES && (os.selected?.attributes?.files?.size ?: 0) > 1
    val choosingPack = ui.pack != null && ui.selectingFile
    val stage = when {
        transfer.needsEncoding -> "encoding"
        choosingPack -> "pack:${ui.pack?.id}"
        assrtFiles -> "assrt-files:${assrt.selected?.id}"
        osFiles -> "os-files:${os.selected?.id}"
        else -> "results"
    }
    val names = when {
        choosingPack -> ui.pack!!.files.map { it.name }
        assrtFiles -> assrt.files.map { it.f }
        osFiles -> os.selected!!.attributes.files.map { it.name }
        else -> emptyList()
    }
    val candidates = controller.related(names)
    LaunchedEffect(stage, ui.focusRevision, ui.configuring) {
        if (stage != "results") {
            if (stage != "encoding") filesScroll.scrollToItem(0)
            keyboard?.hide()
        }
        if (!tv || ui.closing || ui.configuring) return@LaunchedEffect
        val target = when {
            stage == "encoding" -> "encoding:${transfer.encoding}"
            choosingPack -> candidates.firstOrNull()?.let { "quick:local:${ui.pack!!.files[it].fileId}" } ?: "quick:files-back"
            assrtFiles -> candidates.firstOrNull()?.let { "quick:assrt-file:$it" } ?: "quick:files-back"
            osFiles -> candidates.firstOrNull()?.let { "quick:os-file:$it" } ?: "quick:files-back"
            else -> ui.focusKey
        }
        focus?.rememberTarget?.invoke(target)
        snapshotFlow { window.isWindowFocused }.first { it }
        withFrameNanos {}
        focus?.requesters?.get(target)?.requestFocus()
    }
    LaunchedEffect(ui.closing) { if (ui.closing) keyboard?.hide() }
    val searching = if (ui.source == PlayerSubtitleSource.ASSRT) assrt.loading else os.loading
    val close = { controller.close() }
    val controls: @Composable (Boolean) -> Unit = { vertical ->
        if (stage == "results") {
            if (!compactInput) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextTab("ASSRT", { controller.query(fieldState.text.toString()); controller.source(PlayerSubtitleSource.ASSRT) },
                    ui.source == PlayerSubtitleSource.ASSRT, Modifier.focusTarget("quick:source:assrt"),
                    enabled = !controller.busy, compact = true)
                TextTab("OpenSubtitles", { controller.query(fieldState.text.toString()); controller.source(PlayerSubtitleSource.OPEN_SUBTITLES) },
                    ui.source == PlayerSubtitleSource.OPEN_SUBTITLES, Modifier.focusTarget("quick:source:os"),
                    enabled = !controller.busy, compact = true)
                IconButton("来源设置", Glyph.Settings, {
                    controller.query(fieldState.text.toString())
                    keyboard?.hide()
                    controller.configure()
                }, Modifier.focusTarget("quick:settings"), enabled = !controller.busy)
            }
            val search: () -> Unit = {
                controller.query(fieldState.text.toString())
                controller.search()
                keyboard?.hide()
            }
            val field: @Composable (Modifier) -> Unit = { modifier ->
                EntryTextField("搜索关键词", fieldState, "作品名或文件名", modifier.focusTarget("quick:query"),
                    enabled = !controller.busy, showLabel = false, onSubmit = search)
            }
            val action: @Composable () -> Unit = {
                ActionButton("搜索", search,
                    (if (vertical) Modifier.fillMaxWidth() else Modifier).focusTarget("quick:search"), Glyph.Search,
                    primary = true, loading = ui.initializing || searching,
                    enabled = !controller.busy && !searching)
            }
            if (vertical) {
                field(Modifier.fillMaxWidth())
                action()
            } else SubtitleSearchInput(field, action)
            ui.error?.let { Caption(it, color = Palette.Error) }
            if (!compactInput) {
                Caption(if (ui.source == PlayerSubtitleSource.ASSRT) "字幕服务由 assrt.net 提供"
                    else "字幕服务由 OpenSubtitles.com 提供", maxLines = 2)
                if (ui.source == PlayerSubtitleSource.OPEN_SUBTITLES)
                    os.remaining?.let { Caption("剩余下载额度：$it") }
            }
        } else {
            Caption(when {
                stage == "encoding" -> "字幕编码"
                choosingPack -> "选择字幕"
                else -> "选择下载文件"
            })
            ActionButton("返回搜索", controller::back, Modifier.focusTarget("quick:files-back"), Glyph.Back, quiet = true)
            if (stage != "encoding") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextTab("本集相关", { controller.showAll(false) }, !ui.showAll,
                        Modifier.focusTarget("quick:related"), enabled = !controller.busy, compact = true)
                    TextTab("包内全部", { controller.showAll(true) }, ui.showAll,
                        Modifier.focusTarget("quick:all"), enabled = !controller.busy, compact = true)
                }
                val error = ui.error ?: transfer.error ?: if (ui.source == PlayerSubtitleSource.ASSRT) assrt.error else os.error
                error?.let { Caption(it, color = Palette.Error, maxLines = 4) }
            }
        }
    }
    val results: @Composable () -> Unit = {
        when {
            stage == "results" -> {
                if (ui.source == PlayerSubtitleSource.ASSRT) QuickAssrtResults(controller, assrtScroll)
                else QuickOpenSubtitlesResults(controller, osScroll)
            }
            stage == "encoding" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                SubtitleEncodingContent(controller.download, "重新解码并继续")
            }
            else -> LazyColumn(Modifier.fillMaxSize(), state = filesScroll,
                contentPadding = PaddingValues(bottom = 8.dp)) {
                if (candidates.isEmpty()) item("empty") {
                    SubtitleEmpty("没有本集相关文件", "可切换到“包内全部”手动选择")
                }
                items(candidates, key = { names[it] + ":" + it }) { index ->
                    val pack = ui.pack.takeIf { choosingPack }
                    val fileKey = when {
                        pack != null -> "quick:local:${pack.files[index].fileId}"
                        assrtFiles -> "quick:assrt-file:$index"
                        else -> "quick:os-file:$index"
                    }
                    val loading = ui.applying && ui.downloadFocusKey == fileKey || when {
                        pack != null -> ui.applying && ui.selectedFileId == pack.files[index].fileId
                        assrtFiles -> transfer.busy && transfer.fileName == names[index]
                        else -> os.busyFile == os.selected!!.attributes.files[index].id ||
                            transfer.busy && os.transferringFile == os.selected!!.attributes.files[index].id
                    }
                    SubtitleResultRow(names[index], if (pack != null) "应用到当前播放" else "下载后选择字幕",
                        names[index], focusKey = fileKey, compact = true) {
                        ActionButton(if (pack != null) "使用" else "下载", {
                            when {
                                pack != null -> controller.use(pack.files[index].fileId)
                                assrtFiles -> controller.download(assrt.files[index])
                                else -> controller.download(os.selected!!.attributes.files[index])
                            }
                        }, Modifier.focusTarget(fileKey), loading = loading, enabled = !controller.busy)
                    }
                }
            }
        }
    }
    val title = ui.contextLabel.ifBlank { "搜索字幕" }
    if (tv) TvPlayerSubtitleSearchLayout(ui.closing, close, controller::finishClose, title, controls, results)
    else MobilePlayerSubtitleSearchLayout(ui.closing, close, controller::finishClose, title, controls, results)
}

@Composable
private fun QuickAssrtResults(controller: PlayerSubtitleSearchController, scroll: LazyListState) {
    val ui by controller.assrt.state.collectAsState()
    val search by controller.state.collectAsState()
    val transfer by controller.download.state.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), state = scroll, contentPadding = PaddingValues(bottom = 8.dp)) {
        if (search.initializing || ui.loading && ui.results.isEmpty()) item("skeleton") { QuickSubtitleSkeleton() }
        if (!search.initializing && !ui.loading && !ui.available) item("configuration") {
            SubtitleEmpty("尚未配置 ASSRT", "请先在本页的来源设置中启用 ASSRT 并填写 Token")
        }
        items(ui.results, key = { it.id }) { entry ->
            SubtitleResultRow(entry.nativeName.ifBlank { entry.videoname },
                listOf(entry.lang.desc, entry.subtype).filter { it.isNotBlank() }.joinToString(" · "), entry.videoname,
                focusKey = "quick:assrt:${entry.id}",
                error = ui.error.takeIf { ui.failedId == entry.id }
                    ?: transfer.error.takeIf { ui.transferringId == entry.id }, compact = true) {
                ActionButton("下载", { controller.choose(entry) }, Modifier.focusTarget("quick:assrt:${entry.id}"),
                    loading = ui.busyId == entry.id || transfer.busy && ui.transferringId == entry.id ||
                        search.applying && search.downloadFocusKey == "quick:assrt:${entry.id}",
                    enabled = !controller.busy && !ui.loading)
            }
        }
        if (ui.error != null) item("error") {
            if (ui.results.isEmpty()) ErrorContent("暂时无法搜索字幕", ui.error!!, "重试搜索", controller::retry, loading = ui.loading)
            else RegionLoadFeedback(ui.loading, ui.error,
                if (ui.nextPosition != null && ui.failedId == null && ui.selected == null) controller::more else controller::retry,
                true, reserveSpace = false)
        }
        if (ui.available && !ui.loading && ui.results.isEmpty() && ui.error == null) item("empty") {
            SubtitleEmpty("没有找到字幕", "尝试修改关键词或切换来源")
        }
        if (ui.nextPosition != null || ui.loadingMore) item("more") {
            ActionButton("加载更多", controller::more, Modifier.focusTarget("quick:assrt-more"),
                loading = ui.loadingMore, enabled = !controller.busy && !ui.loading)
        }
    }
}

@Composable
private fun QuickOpenSubtitlesResults(controller: PlayerSubtitleSearchController, scroll: LazyListState) {
    val ui by controller.openSubtitles.state.collectAsState()
    val search by controller.state.collectAsState()
    val transfer by controller.download.state.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), state = scroll, contentPadding = PaddingValues(bottom = 8.dp)) {
        if (search.initializing || ui.loading && ui.results.isEmpty()) item("skeleton") { QuickSubtitleSkeleton() }
        if (!search.initializing && !ui.loading && !ui.available) item("configuration") {
            SubtitleEmpty("尚未配置 OpenSubtitles", "请先在本页的来源设置中配置并启用 OpenSubtitles")
        }
        items(ui.results, key = { it.id }) { entry ->
            val data = entry.attributes
            SubtitleResultRow(data.feature.title.ifBlank { data.release }, "${data.language} · ${data.files.size} 个文件", data.release,
                focusKey = "quick:os:${entry.id}",
                error = (ui.error ?: transfer.error).takeIf { ui.selected?.id == entry.id }, compact = true) {
                ActionButton("下载", { controller.choose(entry) }, Modifier.focusTarget("quick:os:${entry.id}"),
                    loading = ui.selected?.id == entry.id && (ui.busyFile != null || transfer.busy) ||
                        search.applying && search.downloadFocusKey == "quick:os:${entry.id}",
                    enabled = !controller.busy && !ui.loading)
            }
        }
        if (ui.error != null) item("error") {
            if (ui.results.isEmpty()) ErrorContent("暂时无法搜索字幕", ui.error!!, "重试搜索", controller::retry, loading = ui.loading)
            else RegionLoadFeedback(ui.loading, ui.error,
                if (ui.nextPage != null && ui.selected == null) controller::more else controller::retry,
                true, reserveSpace = false)
        }
        if (ui.available && !ui.loading && ui.results.isEmpty() && ui.error == null) item("empty") {
            SubtitleEmpty("没有找到字幕", "尝试修改关键词或切换来源")
        }
        if (ui.nextPage != null || ui.loadingMore) item("more") {
            ActionButton("加载更多", controller::more, Modifier.focusTarget("quick:os-more"),
                loading = ui.loadingMore, enabled = !controller.busy && !ui.loading)
        }
    }
}

@Composable
private fun QuickSubtitleSkeleton() {
    repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(96.dp).padding(vertical = 8.dp)) }
}
