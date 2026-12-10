package com.catlaunta.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.model.AppFolder
import com.catlaunta.model.AppInfo
import com.catlaunta.model.LauncherSettings
import com.catlaunta.model.MediaState
import com.catlaunta.ui.components.AllAppsHeader
import com.catlaunta.ui.components.AppRow
import com.catlaunta.ui.components.FolderRow
import com.catlaunta.ui.components.MediaPlayerBlock
import com.catlaunta.ui.components.FavoritesHint
import com.catlaunta.ui.components.LetterHeader
import com.catlaunta.ui.components.RAIL_HOME
import com.catlaunta.ui.components.WaveAlphabetRail
import com.catlaunta.ui.theme.LocalLauncherPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private sealed interface HomeRow {
    data class Favorite(val app: AppInfo) : HomeRow
    data class Folder(val folderId: String) : HomeRow
    data class Section(val letter: String) : HomeRow
    data class App(val app: AppInfo) : HomeRow
    data object FavoritesHint : HomeRow
    data object AllAppsHeader : HomeRow
}

/**
 * The single Niagara-style home list: clock, favorites, then every app grouped
 * by first letter. The wave alphabet on the right jumps between sections.
 */
@Composable
fun HomeScreen(
    apps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    folders: List<AppFolder>,
    settings: LauncherSettings,
    mediaState: MediaState?,
    notificationPreviews: Map<String, String>,
    isLoading: Boolean,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit,
    onSwipeApp: (AppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onOpenSearch: () -> Unit,
    onLongPressClock: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaSkipPrevious: () -> Unit,
    onMediaSkipNext: () -> Unit,
    onMediaCycleMode: () -> Unit,
    onMediaOpenPlayer: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var scrollJob by remember { mutableStateOf<Job?>(null) }

    val folderById = remember(folders) { folders.associateBy { it.id } }
    val installedPackages = remember(apps) { apps.map { it.packageName }.toSet() }

    val rows = remember(apps, favoriteApps, folders) {
        buildList {
            if (favoriteApps.isEmpty() && folders.isEmpty()) {
                add(HomeRow.FavoritesHint)
            } else {
                favoriteApps.forEach { add(HomeRow.Favorite(it)) }
                folders.forEach { add(HomeRow.Folder(it.id)) }
            }
            add(HomeRow.AllAppsHeader)
            var lastSection: String? = null
            apps.forEach { app ->
                if (app.section != lastSection) {
                    add(HomeRow.Section(app.section))
                    lastSection = app.section
                }
                add(HomeRow.App(app))
            }
        }
    }

    val letters = remember(rows) {
        rows.filterIsInstance<HomeRow.Section>().map { it.letter }
    }

    val sectionStarts = remember(rows) {
        buildMap {
            rows.forEachIndexed { index, row ->
                if (row is HomeRow.Section) put(row.letter, index)
            }
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    val sectionTopOffset = with(density) { (statusTop + 8.dp).roundToPx() }
    val sectionHighlightThreshold = with(density) { 132.dp.roundToPx() }

    val selectedLetter by remember(rows, listState, sectionHighlightThreshold) {
        derivedStateOf {
            val visible = listState.layoutInfo.visibleItemsInfo
            var found: String? = null

            // A section becomes current as soon as it reaches the upper part of
            // the list, which keeps the rail in sync right after a jump.
            for (item in visible) {
                val row = rows.getOrNull(item.index - 1)
                if (row is HomeRow.Section && item.offset <= sectionHighlightThreshold) {
                    found = row.letter
                    break
                }
            }

            if (found == null) {
                val first = visible.firstOrNull()
                if (first != null) {
                    var index = (first.index - 1).coerceAtMost(rows.lastIndex)
                    while (index >= 0) {
                        val row = rows.getOrNull(index)
                        if (row is HomeRow.Section) {
                            found = row.letter
                            break
                        }
                        index--
                    }
                }
            }
            found
        }
    }

    fun jumpTo(letter: String) {
        val target: Int
        val offset: Int
        if (letter == RAIL_HOME) {
            target = 0
            offset = 0
        } else {
            target = sectionStarts[letter]?.plus(1) ?: 0
            // Leave the section heading below the status bar instead of under it.
            offset = -sectionTopOffset
        }
        scrollJob?.cancel()
        scrollJob = scope.launch {
            listState.scrollToItem(target, scrollOffset = offset)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val pullThreshold = with(density) { 96.dp.toPx() }
        val openSearchState = rememberUpdatedState(onOpenSearch)
        var pulled by remember { mutableFloatStateOf(0f) }
        var searchTriggered by remember { mutableStateOf(false) }

        val pullToSearch = remember(listState) {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source == NestedScrollSource.Drag && available.y > 0f &&
                        listState.firstVisibleItemIndex == 0 &&
                        listState.firstVisibleItemScrollOffset == 0
                    ) {
                        pulled += available.y
                        if (pulled > pullThreshold && !searchTriggered) {
                            searchTriggered = true
                            pulled = 0f
                            openSearchState.value()
                            scope.launch {
                                kotlinx.coroutines.delay(600)
                                searchTriggered = false
                            }
                        }
                    }
                    return Offset.Zero
                }

                override suspend fun onPostFling(
                    consumed: Velocity,
                    available: Velocity,
                ): Velocity {
                    pulled = 0f
                    searchTriggered = false
                    return Velocity.Zero
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(pullToSearch),
            contentPadding = PaddingValues(
                start = 28.dp,
                end = 52.dp,
                top = statusTop + 8.dp,
                bottom = navBottom + 28.dp,
            ),
            verticalArrangement = Arrangement.Top,
        ) {
            item(key = "clock") {
                // The player rides inside the clock item so the section-index
                // math for the alphabet rail (item.index - 1) stays valid.
                val mediaVisible = mediaState != null && settings.showMediaWidget
                Column {
                    ClockHeader(
                        settings = settings,
                        onSearch = onOpenSearch,
                        onLongPress = onLongPressClock,
                        modifier = Modifier.padding(
                            bottom = if (mediaVisible) 24.dp else 36.dp,
                        ),
                    )
                    if (mediaVisible) {
                        MediaPlayerBlock(
                            state = mediaState,
                            onPlayPause = onMediaPlayPause,
                            onSkipPrevious = onMediaSkipPrevious,
                            onSkipNext = onMediaSkipNext,
                            onCycleMode = onMediaCycleMode,
                            onOpenPlayer = onMediaOpenPlayer,
                            // 28 (list margin) + 58 = 86dp: aligned with app labels.
                            modifier = Modifier.padding(start = 58.dp, bottom = 28.dp),
                        )
                    }
                }
            }

            items(
                count = rows.size,
                key = { index ->
                    when (val row = rows[index]) {
                        is HomeRow.Favorite -> "favorite:${row.app.key}"
                        is HomeRow.Folder -> "folder:${row.folderId}"
                        is HomeRow.Section -> "section:${row.letter}"
                        is HomeRow.App -> "app:${row.app.key}"
                        HomeRow.FavoritesHint -> "favorites-hint"
                        HomeRow.AllAppsHeader -> "all-apps"
                    }
                },
            ) { index ->
                when (val row = rows[index]) {
                    is HomeRow.Favorite -> AppRow(
                        app = row.app,
                        onClick = { onLaunch(row.app) },
                        onLongClick = { onLongPress(row.app) },
                        iconSize = (38f * settings.uiScale).dp,
                        labelSize = 18.sp,
                        notificationPreview = notificationPreviews[row.app.packageName],
                        swipeEnabled = true,
                        onSwipeOpen = { onSwipeApp(row.app) },
                        modifier = Modifier.padding(vertical = 1.dp),
                    )

                    is HomeRow.Folder -> {
                        val folder = folderById[row.folderId]
                        if (folder != null) {
                            val count = folder.packageNames.count { it in installedPackages }
                            FolderRow(
                                folder = folder,
                                appCount = count,
                                onClick = { onOpenFolder(folder) },
                                onLongClick = { onOpenFolder(folder) },
                                iconSize = (38f * settings.uiScale).dp,
                                labelSize = 18.sp,
                                swipeEnabled = true,
                                onSwipeOpen = { onOpenFolder(folder) },
                                modifier = Modifier.padding(vertical = 1.dp),
                            )
                        }
                    }

                    is HomeRow.App -> AppRow(
                        app = row.app,
                        onClick = { onLaunch(row.app) },
                        onLongClick = { onLongPress(row.app) },
                        iconSize = (38f * settings.uiScale).dp,
                        labelSize = 18.sp,
                    )

                    is HomeRow.Section -> LetterHeader(letter = row.letter)

                    HomeRow.AllAppsHeader -> AllAppsHeader(
                        text = stringResource(R.string.all_apps),
                    )

                    HomeRow.FavoritesHint -> FavoritesHint(
                        text = stringResource(R.string.favorites_empty),
                    )
                }
            }

            if (isLoading && apps.isEmpty()) {
                item(key = "loading") {
                    Text(
                        text = stringResource(R.string.loading_apps),
                        color = palette.tertiary,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 18.dp),
                    )
                }
            } else if (apps.isEmpty()) {
                item(key = "no-apps") {
                    Text(
                        text = stringResource(R.string.no_apps),
                        color = palette.tertiary,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 18.dp),
                    )
                }
            }
        }

        WaveAlphabetRail(
            letters = letters,
            selectedLetter = selectedLetter,
            onSelect = ::jumpTo,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(
                    top = statusTop + 28.dp,
                    end = 4.dp,
                    bottom = navBottom + 28.dp,
                ),
        )
    }
}
