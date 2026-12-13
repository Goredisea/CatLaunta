package com.catlaunta.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.model.AppCategory
import com.catlaunta.model.AppCategoryMapper
import com.catlaunta.model.AppFolder
import com.catlaunta.model.AppInfo
import com.catlaunta.model.GestureAction
import com.catlaunta.model.LauncherSettings
import com.catlaunta.data.NotificationDetail
import com.catlaunta.model.MediaState
import com.catlaunta.model.SideRailMode
import com.catlaunta.model.WidgetPosition
import com.catlaunta.ui.components.AppRow
import com.catlaunta.ui.components.FolderRow
import com.catlaunta.ui.components.MediaPlayerBlock
import com.catlaunta.ui.components.FavoritesHint
import com.catlaunta.ui.components.LetterHeader
import androidx.compose.ui.platform.LocalConfiguration
import com.catlaunta.ui.components.RAIL_END
import com.catlaunta.ui.components.RAIL_HOME
import com.catlaunta.ui.components.SideRail
import com.catlaunta.ui.theme.LocalLauncherPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Drawer veil alpha (measured from the Niagara reference, brief §3). */
private const val DRAWER_SCRIM_ALPHA = 0.40f

private sealed interface HomeRow {
    data class Favorite(val app: AppInfo) : HomeRow
    data class Folder(val folderId: String) : HomeRow
    data class Section(val sectionKey: String, val category: AppCategory? = null) : HomeRow
    data class App(val app: AppInfo) : HomeRow
    data object FavoritesHint : HomeRow
}

/** Rows of the alphabetical/category drawer (separate from the home list). */
internal sealed interface DrawerRow {
    data class Section(val sectionKey: String, val category: AppCategory?) : DrawerRow
    data class App(val app: AppInfo) : DrawerRow
}

/**
 * Generic section slicer (unit-testable without Android stubs):
 * [sectionKeyOf] returns the section key for headers and null for regular
 * rows. Collects the matching header and following rows until the next
 * header.
 */
internal fun <T> rowsForSection(rows: List<T>, sectionKey: String, sectionKeyOf: (T) -> String?): List<T> {
    val result = mutableListOf<T>()
    var inSection = false
    for (row in rows) {
        val headerKey = sectionKeyOf(row)
        if (headerKey != null) {
            if (inSection) break
            if (headerKey == sectionKey) {
                inSection = true
                result += row
            }
        } else if (inSection) {
            result += row
        }
    }
    return result
}

/**
 * The home screen in two pages, like Niagara/Grace: the home page shows only
 * clock, media player and pinned favorites/folders; the drawer page shows
 * the complete catalog grouped by letter (or category). One persistent side
 * rail serves both, fading out on the home page when idle.
 */
@Composable
fun HomeScreen(
    apps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    folders: List<AppFolder>,
    categoryOverrides: Map<String, AppCategory>,
    settings: LauncherSettings,
    mediaState: MediaState?,
    notificationPreviews: Map<String, String>,
    notificationDetails: Map<String, NotificationDetail> = emptyMap(),
    onOpenNotification: (String) -> Unit = {},
    onDismissNotification: (String) -> Unit = {},
    onOpenClockApp: () -> Unit = {},
    onOpenCalendarApp: () -> Unit = {},
    drawerOpen: Boolean,
    onDrawerOpenChange: (Boolean) -> Unit,
    savedDrawerScroll: Pair<Int, Int>? = null,
    onSaveDrawerScroll: (Int, Int) -> Unit = { _, _ -> },
    isLoading: Boolean,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit,
    onSwipeApp: (AppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onOpenSearch: () -> Unit,
    onLongPressClock: () -> Unit,
    onDoubleTapClock: () -> Unit = {},
    onMediaPlayPause: () -> Unit,
    onMediaSkipPrevious: () -> Unit,
    onMediaSkipNext: () -> Unit,
    onMediaCycleMode: () -> Unit,
    onMediaOpenPlayer: () -> Unit,
    onExpandNotifications: () -> Unit,
    onLockScreen: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val homeListState = rememberLazyListState()
    val drawerListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Coalesced scroll requests: the latest target wins and DrawerPage
    // applies it on the next layout — no coroutine-per-letter churn while
    // scrubbing fast (that queue was the refresh lag).
    val pendingScrollTarget = remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubSectionKey by remember { mutableStateOf<String?>(null) }
    var scrubAnchored by remember { mutableStateOf(false) }
    val scrubFraction = remember { mutableFloatStateOf(0f) }
    var railWarm by remember { mutableStateOf(true) }

    val executeGestureState = rememberUpdatedState { action: GestureAction ->
        when (action) {
            GestureAction.OPEN_SEARCH -> onOpenSearch()
            GestureAction.OPEN_DRAWER -> onDrawerOpenChange(true)
            GestureAction.EXPAND_NOTIFICATIONS -> onExpandNotifications()
            GestureAction.LOCK_SCREEN -> onLockScreen()
            GestureAction.NONE -> Unit
        }
    }
    val swipeDownConfig = rememberUpdatedState(settings.swipeDownAction)
    val swipeUpConfig = rememberUpdatedState(settings.swipeUpAction)
    val drawerOpenState = rememberUpdatedState(drawerOpen)

    // The rail is gone ~300 ms after release on Home (120 ms hold + 180 ms
    // fade; or always when Hide Alphabet is on), but reappears instantly
    // while scrubbing or in the drawer. Its touch strip stays alive while
    // faded, so touching the edge revives it.
    LaunchedEffect(scrubbing, drawerOpen) {
        if (scrubbing || drawerOpen) {
            railWarm = true
        } else {
            delay(120)
            railWarm = false
        }
    }
    val railTarget = if (scrubbing || drawerOpen || (!settings.hideAlphabet && railWarm)) 1f else 0f
    val railAlpha by animateFloatAsState(
        targetValue = railTarget,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = if (railTarget == 1f) 120 else 180,
            easing = androidx.compose.animation.core.FastOutSlowInEasing,
        ),
        label = "railVisibility",
    )
    val railShiftPx = with(LocalDensity.current) { 6.dp.toPx() }

    val folderById = remember(folders) { folders.associateBy { it.id } }
    val installedPackages = remember(apps) { apps.map { it.packageName }.toSet() }

    val homeRows = remember(favoriteApps, folders) {
        buildList {
            if (favoriteApps.isEmpty() && folders.isEmpty()) {
                add(HomeRow.FavoritesHint)
            } else {
                favoriteApps.forEach { add(HomeRow.Favorite(it)) }
                folders.forEach { add(HomeRow.Folder(it.id)) }
            }
        }
    }

    val byCategory = settings.sideRailMode == SideRailMode.CATEGORIES
    val drawerRows = remember(apps, byCategory, categoryOverrides) {
        buildList {
            if (byCategory) {
                AppCategory.entries.forEach { category ->
                    val inCategory = apps.filter { app ->
                        AppCategoryMapper.resolve(app.category, categoryOverrides[app.packageName]) == category
                    }
                    if (inCategory.isNotEmpty()) {
                        add(DrawerRow.Section("cat:${category.name}", category))
                        inCategory.forEach { add(DrawerRow.App(it)) }
                    }
                }
            } else {
                var lastSection: String? = null
                apps.forEach { app ->
                    if (app.section != lastSection) {
                        add(DrawerRow.Section(app.section, null))
                        lastSection = app.section
                    }
                    add(DrawerRow.App(app))
                }
            }
        }
    }

    val letters = remember(drawerRows) {
        drawerRows.filterIsInstance<DrawerRow.Section>()
            .filter { it.category == null }
            .map { it.sectionKey }
    }
    val drawerSectionStarts = remember(drawerRows) {
        buildMap {
            drawerRows.forEachIndexed { index, row ->
                if (row is DrawerRow.Section) put(row.sectionKey, index)
            }
        }
    }

    // Drawer position memory: restore the saved scroll height once when the
    // drawer first opens (unless an explicit jump/scrub wins first), and
    // persist whenever the drawer scroll settles — including where a scrub
    // was released. It stays there until the user moves it again.
    var drawerScrollRestored by remember { mutableStateOf(false) }
    val savedDrawerScrollState = rememberUpdatedState(savedDrawerScroll)
    val onSaveDrawerScrollState = rememberUpdatedState(onSaveDrawerScroll)
    LaunchedEffect(drawerOpen, drawerRows.size, savedDrawerScroll) {
        if (drawerOpen && !drawerScrollRestored && drawerRows.isNotEmpty()) {
            drawerScrollRestored = true
            val saved = savedDrawerScrollState.value ?: return@LaunchedEffect
            val index = saved.first.coerceIn(0, drawerRows.lastIndex)
            if (index > 0) {
                drawerListState.scrollToItem(index, saved.second)
            }
        }
    }
    LaunchedEffect(drawerListState) {
        snapshotFlow {
            Triple(
                drawerListState.isScrollInProgress,
                drawerListState.firstVisibleItemIndex,
                drawerListState.firstVisibleItemScrollOffset,
            )
        }.collect { (inProgress, index, offset) ->
            if (!inProgress && index > 0) {
                onSaveDrawerScrollState.value(index, offset)
            }
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    val sectionHighlightThreshold = with(density) { 132.dp.roundToPx() }
    // Niagara puts the active group header at 28.6% of the height while
    // scrubbing; a negative scroll offset leaves that air above the header
    // (hidden rows stay hidden; on release they fade in right there).
    val scrubHeaderOffsetPx = with(density) {
        (LocalConfiguration.current.screenHeightDp * 0.205f).dp.roundToPx()
    }

    val selectedSectionKey by remember(drawerRows, drawerListState, sectionHighlightThreshold) {
        derivedStateOf {
            val visible = drawerListState.layoutInfo.visibleItemsInfo
            var found: String? = null
            for (item in visible) {
                val row = drawerRows.getOrNull(item.index)
                if (row is DrawerRow.Section && item.offset <= sectionHighlightThreshold) {
                    found = row.sectionKey
                    break
                }
            }
            if (found == null) {
                val first = visible.firstOrNull()
                if (first != null) {
                    var index = first.index.coerceAtMost(drawerRows.lastIndex)
                    while (index >= 0) {
                        val row = drawerRows.getOrNull(index)
                        if (row is DrawerRow.Section) {
                            found = row.sectionKey
                            break
                        }
                        index--
                    }
                }
            }
            found
        }
    }

    fun jumpToDrawer(sectionKey: String, scrollOffsetPx: Int = 0) {
        if (sectionKey == RAIL_HOME) {
            onDrawerOpenChange(false)
            return
        }
        if (!drawerOpenState.value) onDrawerOpenChange(true)
        // The final gear point lands on the Catlaunta footer section,
        // which starts right after the last catalog row.
        val target = if (sectionKey == RAIL_END) {
            drawerRows.size
        } else {
            drawerSectionStarts[sectionKey] ?: return
        }
        // An explicit jump (scrub letter / category tap) wins over the
        // remembered restore for this session.
        drawerScrollRestored = true
        // Grace model: instant positioning in the one full catalog list.
        // LazyList clamps at the content end, so early letters land at the
        // top and late ones (W, X, #) keep their natural position with no
        // artificial space below. Coalesced through pendingScrollTarget.
        pendingScrollTarget.value = target to scrollOffsetPx
    }

    /**
     * Rail letter selection while scrubbing (wave mode). The star goes clean
     * back to Home; any other key keeps the single full catalog mounted,
     * scrolls it instantly to that letter's natural position and lets
     * DrawerPage hide every other row. On release the rows fade back in
     * place — the active letter never moves a pixel.
     */
    fun onRailLetter(key: String) {
        if (key == RAIL_HOME) {
            scrubSectionKey = null
            onDrawerOpenChange(false)
            return
        }
        scrubSectionKey = key
        // First letter of a scrub anchors the list at that section; after
        // that DrawerPage glides it by finger deltas (no far jumps).
        if (!scrubAnchored) {
            scrubAnchored = true
            drawerScrollRestored = true
            jumpToDrawer(key, scrollOffsetPx = -scrubHeaderOffsetPx)
        }
        if (!drawerOpenState.value) onDrawerOpenChange(true)
    }

    val pullThreshold = with(density) { 96.dp.toPx() }
    var pulled by remember { mutableFloatStateOf(0f) }
    var downTriggered by remember { mutableStateOf(false) }
    var upPulled by remember { mutableFloatStateOf(0f) }
    var upTriggered by remember { mutableStateOf(false) }

    val pullGestures = remember(homeListState, pullThreshold) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // Swipe down at the very top (overscroll) -> configured action.
                if (source == NestedScrollSource.Drag && available.y > 0f &&
                    homeListState.firstVisibleItemIndex == 0 &&
                    homeListState.firstVisibleItemScrollOffset == 0
                ) {
                    pulled += available.y
                    if (pulled > pullThreshold && !downTriggered) {
                        downTriggered = true
                        pulled = 0f
                        executeGestureState.value(swipeDownConfig.value)
                        scope.launch {
                            delay(600)
                            downTriggered = false
                        }
                    }
                }
                // Swipe up overscroll at the very bottom -> configured action.
                if (source == NestedScrollSource.Drag && available.y < 0f &&
                    !homeListState.canScrollForward
                ) {
                    upPulled += -available.y
                    if (upPulled > pullThreshold && !upTriggered) {
                        upTriggered = true
                        upPulled = 0f
                        executeGestureState.value(swipeUpConfig.value)
                        scope.launch {
                            delay(600)
                            upTriggered = false
                        }
                    }
                } else if (available.y > 0f) {
                    upPulled = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {
                pulled = 0f
                upPulled = 0f
                return Velocity.Zero
            }
        }
    }

    var drawerPulled by remember { mutableFloatStateOf(0f) }
    var drawerDownTriggered by remember { mutableStateOf(false) }
    val drawerPullGestures = remember(drawerListState, pullThreshold) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.Drag && available.y > 0f &&
                    drawerListState.firstVisibleItemIndex == 0 &&
                    drawerListState.firstVisibleItemScrollOffset == 0
                ) {
                    drawerPulled += available.y
                    if (drawerPulled > pullThreshold && !drawerDownTriggered) {
                        drawerDownTriggered = true
                        drawerPulled = 0f
                        executeGestureState.value(swipeDownConfig.value)
                        scope.launch {
                            delay(600)
                            drawerDownTriggered = false
                        }
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {
                drawerPulled = 0f
                return Velocity.Zero
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = drawerOpen,
            transitionSpec = {
                // Critically damped springs: smooth glide with parallax and
                // no overshoot/bounce, like the reference transitions.
                (slideInHorizontally(animationSpec = spring(dampingRatio = 1f, stiffness = 520f)) { it } +
                    fadeIn(animationSpec = tween(180))) togetherWith
                    (slideOutHorizontally(animationSpec = spring(dampingRatio = 1f, stiffness = 520f)) { -it / 3 } +
                    fadeOut(animationSpec = tween(140)))
            },
            label = "homeDrawer",
            modifier = Modifier.fillMaxSize(),
        ) { open ->
            if (open) {
                DrawerPage(
                    rows = drawerRows,
                    listState = drawerListState,
                    userScrollEnabled = !scrubbing,
                    statusTop = statusTop,
                    navBottom = navBottom,
                    settings = settings,
                    notificationPreviews = notificationPreviews,
                    onLaunch = onLaunch,
                    onLongPress = onLongPress,
                    onCloseDrawer = { onDrawerOpenChange(false) },
                    scrubbing = scrubbing,
                    scrubSectionKey = scrubSectionKey,
                    scrubFraction = scrubFraction,
                    pendingScrollTarget = pendingScrollTarget,
                    pullGestures = drawerPullGestures,
                    onOpenSearch = onOpenSearch,
                    onOpenSettings = onOpenSettings,
                )
            } else {
                HomePage(
                    listState = homeListState,
                    rows = homeRows,
                    folderById = folderById,
                    installedPackages = installedPackages,
                    settings = settings,
                    mediaState = mediaState,
                    notificationPreviews = notificationPreviews,
                    notificationDetails = notificationDetails,
                    onOpenNotification = onOpenNotification,
                    onDismissNotification = onDismissNotification,
                    onOpenClockApp = onOpenClockApp,
                    onOpenCalendarApp = onOpenCalendarApp,
                    onDoubleTapEmpty = { executeGestureState.value(settings.doubleTapAction) },
                    statusTop = statusTop,
                    navBottom = navBottom,
                    isLoading = isLoading,
                    appsEmpty = apps.isEmpty(),
                    onLaunch = onLaunch,
                    onLongPress = onLongPress,
                    onSwipeApp = onSwipeApp,
                    onOpenFolder = onOpenFolder,
                    onOpenSearch = onOpenSearch,
                    onLongPressClock = onLongPressClock,
                    onDoubleTapClock = { executeGestureState.value(settings.doubleTapAction) },
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaSkipPrevious = onMediaSkipPrevious,
                    onMediaSkipNext = onMediaSkipNext,
                    onMediaCycleMode = onMediaCycleMode,
                    onMediaOpenPlayer = onMediaOpenPlayer,
                    pullGestures = pullGestures,
                    onSwipeUpHeader = { executeGestureState.value(swipeUpConfig.value) },
                    onSwipeDownHeader = { executeGestureState.value(swipeDownConfig.value) },
                    onOpenDrawer = { onDrawerOpenChange(true) },
                )
            }
        }

        // Hidden while scrubbing the alphabet (Niagara clears the FAB too).
        if (settings.showSearchFab && !scrubbing) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 58.dp, bottom = navBottom + 36.dp)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A508F))
                    .clickable { onOpenSearch() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.search_apps),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        val selectedCategory = selectedSectionKey
            ?.removePrefix("cat:")
            ?.let { runCatching { AppCategory.valueOf(it) }.getOrNull() }
        SideRail(
            mode = settings.sideRailMode,
            letters = letters,
            selectedLetter = if (settings.sideRailMode == SideRailMode.WAVE) {
                selectedSectionKey
            } else {
                null
            },
            selectedCategory = selectedCategory,
            onSelectLetter = { key ->
                railWarm = true
                onRailLetter(key)
            },
            onSelectCategory = { category ->
                railWarm = true
                jumpToDrawer("cat:${category.name}")
            },
            includeEnd = true,
            onScrubbingChanged = { isScrubbing ->
                scrubbing = isScrubbing
                if (isScrubbing) {
                    scrubAnchored = false
                } else {
                    scrubSectionKey = null
                }
            },
            onScrubProgress = { scrubFraction.floatValue = it },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .graphicsLayer { alpha = railAlpha; translationX = (1f - railAlpha) * railShiftPx }
                .padding(
                    top = statusTop + 28.dp,
                    end = 6.dp,
                    // In the drawer the rail ends above the search FAB
                    // (54.dp tall + 18.dp bottom margin + 12.dp gap) so the
                    // last letters and the scrub bubble never merge with it.
                    bottom = if (drawerOpen && settings.showSearchFab) {
                        navBottom + 102.dp
                    } else {
                        navBottom + 28.dp
                    },
                ),
        )
    }
}

@Composable
private fun HomePage(
    listState: LazyListState,
    rows: List<HomeRow>,
    folderById: Map<String, AppFolder>,
    installedPackages: Set<String>,
    settings: LauncherSettings,
    mediaState: MediaState?,
    notificationPreviews: Map<String, String>,
    notificationDetails: Map<String, NotificationDetail> = emptyMap(),
    onOpenNotification: (String) -> Unit = {},
    onDismissNotification: (String) -> Unit = {},
    onOpenClockApp: () -> Unit = {},
    onOpenCalendarApp: () -> Unit = {},
    onDoubleTapEmpty: () -> Unit = {},
    statusTop: androidx.compose.ui.unit.Dp,
    navBottom: androidx.compose.ui.unit.Dp,
    isLoading: Boolean,
    appsEmpty: Boolean,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit,
    onSwipeApp: (AppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onOpenSearch: () -> Unit,
    onLongPressClock: () -> Unit,
    onDoubleTapClock: () -> Unit = {},
    onMediaPlayPause: () -> Unit,
    onMediaSkipPrevious: () -> Unit,
    onMediaSkipNext: () -> Unit,
    onMediaCycleMode: () -> Unit,
    onMediaOpenPlayer: () -> Unit,
    pullGestures: NestedScrollConnection,
    onSwipeUpHeader: () -> Unit,
    onSwipeDownHeader: () -> Unit = {},
    onOpenDrawer: () -> Unit,
) {
    val density = LocalDensity.current
    val swipeLeftThreshold = with(density) { 56.dp.toPx() }
    val swipeUpHeaderThreshold = with(density) { 80.dp.toPx() }
    val swipeUpState = rememberUpdatedState(onSwipeUpHeader)
    val swipeDownState = rememberUpdatedState(onSwipeDownHeader)
    val openDrawerState = rememberUpdatedState(onOpenDrawer)
    val doubleTapEmptyState = rememberUpdatedState(onDoubleTapEmpty)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { doubleTapEmptyState.value() })
            },
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var totalX = 0f
                var fired = false
                detectHorizontalDragGestures(
                    onDragStart = { totalX = 0f; fired = false },
                    onHorizontalDrag = { change, amount ->
                        totalX += amount
                        // Niagara-style: horizontal flick either way opens the
                        // drawer (rows intercept their own rightward drags
                        // for the pop-up before this list detector fires).
                        if ((totalX < -swipeLeftThreshold || totalX > swipeLeftThreshold) && !fired) {
                            fired = true
                            change.consume()
                            openDrawerState.value()
                        }
                    },
                    onDragEnd = { totalX = 0f },
                    onDragCancel = { totalX = 0f },
                )
            }
            .nestedScroll(pullGestures),
        contentPadding = PaddingValues(
            start = 48.dp,
            end = 52.dp,
            top = statusTop + 8.dp,
            bottom = navBottom + 28.dp,
        ),
        verticalArrangement = Arrangement.Top,
    ) {
        item(key = "clock") {
            val mediaVisible = mediaState != null && settings.showMediaWidget
            val mediaBlock: @Composable () -> Unit = {
                AnimatedVisibility(
                    visible = mediaVisible,
                    enter = androidx.compose.animation.fadeIn() +
                        androidx.compose.animation.expandVertically(
                            animationSpec = androidx.compose.animation.core.spring(),
                        ),
                    exit = androidx.compose.animation.fadeOut() +
                        androidx.compose.animation.shrinkVertically(
                            animationSpec = androidx.compose.animation.core.spring(),
                        ),
                ) {
                    if (mediaState != null) {
                        MediaPlayerBlock(
                            state = mediaState,
                            onPlayPause = onMediaPlayPause,
                            onSkipPrevious = onMediaSkipPrevious,
                            onSkipNext = onMediaSkipNext,
                            onCycleMode = onMediaCycleMode,
                            onOpenPlayer = onMediaOpenPlayer,
                            modifier = Modifier.padding(
                                start = 0.dp,
                                bottom = settings.favoritesTopSpacingDp.dp,
                            ),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier.pointerInput(Unit) {
                    var totalY = 0f
                    var fired = false
                    detectVerticalDragGestures(
                        onDragStart = { totalY = 0f; fired = false },
                        onVerticalDrag = { change, amount ->
                            totalY += amount
                            if (!fired && totalY < -swipeUpHeaderThreshold) {
                                fired = true
                                change.consume()
                                swipeUpState.value()
                            } else if (!fired && totalY > swipeUpHeaderThreshold) {
                                fired = true
                                change.consume()
                                swipeDownState.value()
                            }
                        },
                        onDragEnd = { totalY = 0f },
                        onDragCancel = { totalY = 0f },
                    )
                },
            ) {
                Column(modifier = Modifier.padding(top = settings.clockTopOffsetDp.dp)) {
                    if (mediaVisible && settings.mediaWidgetPosition == WidgetPosition.ABOVE_CLOCK) {
                        mediaBlock()
                    }
                    ClockHeader(
                        settings = settings,
                        onClockTap = onOpenClockApp,
                        onDateTap = onOpenCalendarApp,
                        onLongPress = onLongPressClock,
                        onDoubleTap = onDoubleTapClock,
                        modifier = Modifier.padding(
                            start = settings.clockHorizontalOffsetDp.dp,
                            bottom = settings.favoritesTopSpacingDp.dp,
                        ),
                    )
                    if (mediaVisible && settings.mediaWidgetPosition == WidgetPosition.BELOW_CLOCK) {
                        mediaBlock()
                    }
                }
            }
        }

        items(
            count = rows.size,
            key = { index ->
                when (val row = rows[index]) {
                    is HomeRow.Favorite -> "favorite:${row.app.key}"
                    is HomeRow.Folder -> "folder:${row.folderId}"
                    is HomeRow.Section -> "section:${row.sectionKey}"
                    is HomeRow.App -> "app:${row.app.key}"
                    HomeRow.FavoritesHint -> "favorites-hint"
                }
            },
            contentType = { index ->
                when (rows[index]) {
                    is HomeRow.Favorite -> "home-favorite"
                    is HomeRow.Folder -> "home-folder"
                    is HomeRow.Section -> "home-section"
                    is HomeRow.App -> "home-app"
                    HomeRow.FavoritesHint -> "home-hint"
                }
            },
        ) { index ->
            when (val row = rows[index]) {
                is HomeRow.Favorite -> {
                    val detail = notificationDetails[row.app.packageName]
                    val subtitle = detail?.let { d ->
                        listOf(d.title, d.text).filter { it.isNotBlank() }.joinToString(" · ")
                            .ifBlank { null }
                    } ?: notificationPreviews[row.app.packageName]
                    AppRow(
                    app = row.app,
                    onClick = { onLaunch(row.app) },
                    onLongClick = { onLongPress(row.app) },
                    iconSize = settings.iconSizeDp.dp,
                    labelSize = 16.sp,
                    verticalPadding = settings.appItemSpacingDp.dp,
                    notificationPreview = subtitle,
                    onNotificationTap = detail?.let { d -> { onOpenNotification(d.key) } },
                    onNotificationDismiss = detail?.let { d -> { onDismissNotification(d.key) } },
                    hideLabel = settings.hideFavoriteNames,
                    swipeEnabled = true,
                    onSwipeOpen = { onSwipeApp(row.app) },
                    modifier = Modifier.padding(vertical = settings.favoriteItemSpacingDp.dp),
                    )
                }

                is HomeRow.Folder -> {
                    val folder = folderById[row.folderId]
                    if (folder != null) {
                        val count = folder.packageNames.count { it in installedPackages }
                        FolderRow(
                            folder = folder,
                            appCount = count,
                            onClick = { onOpenFolder(folder) },
                            onLongClick = { onOpenFolder(folder) },
                            iconSize = settings.iconSizeDp.dp,
                            labelSize = 16.sp,
                            hideLabel = settings.hideFavoriteNames,
                            swipeEnabled = true,
                            onSwipeOpen = { onOpenFolder(folder) },
                            modifier = Modifier.padding(vertical = settings.favoriteItemSpacingDp.dp),
                        )
                    }
                }

                is HomeRow.Section -> LetterHeader(
                    letter = row.category?.let { categoryLabel(it) } ?: row.sectionKey,
                )

                is HomeRow.App -> AppRow(
                    app = row.app,
                    onClick = { onLaunch(row.app) },
                    onLongClick = { onLongPress(row.app) },
                    iconSize = settings.iconSizeDp.dp,
                    labelSize = 16.sp,
                    verticalPadding = settings.appItemSpacingDp.dp,
                )

                HomeRow.FavoritesHint -> FavoritesHint(
                    text = stringResource(R.string.favorites_empty),
                )
            }
        }

        if (mediaState != null && settings.showMediaWidget &&
            settings.mediaWidgetPosition == WidgetPosition.BELOW_FAVORITES
        ) {
            item(key = "media-bottom") {
                MediaPlayerBlock(
                    state = mediaState,
                    onPlayPause = onMediaPlayPause,
                    onSkipPrevious = onMediaSkipPrevious,
                    onSkipNext = onMediaSkipNext,
                    onCycleMode = onMediaCycleMode,
                    onOpenPlayer = onMediaOpenPlayer,
                    modifier = Modifier.padding(
                        top = settings.favoritesTopSpacingDp.dp,
                    ),
                )
            }
        }

        if (isLoading && appsEmpty) {
            item(key = "loading") {
                Text(
                    text = stringResource(R.string.loading_apps),
                    color = LocalLauncherPalette.current.tertiary,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 18.dp),
                )
            }
        }
    }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DrawerPage(
    rows: List<DrawerRow>,
    listState: LazyListState,
    userScrollEnabled: Boolean,
    statusTop: androidx.compose.ui.unit.Dp,
    navBottom: androidx.compose.ui.unit.Dp,
    settings: LauncherSettings,
    notificationPreviews: Map<String, String>,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    // While the alphabet rail is being scrubbed the full catalog stays
    // mounted and positioned; rows outside [scrubSectionKey] are not placed
    // (retainItemSpace, Grace model). On release they fade back in place
    // with one shared clock (tween 140) while the last letter stays opaque.
    scrubbing: Boolean = false,
    scrubSectionKey: String? = null,
    scrubFraction: MutableFloatState = mutableFloatStateOf(0f),
    pendingScrollTarget: MutableState<Pair<Int, Int>?> = mutableStateOf(null),
    pullGestures: NestedScrollConnection,
) {
    val density = LocalDensity.current
    val swipeRightThreshold = with(density) { 56.dp.toPx() }
    val closeState = rememberUpdatedState(onCloseDrawer)
    var lastScrubSectionKey by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.SideEffect {
        if (scrubSectionKey != null) lastScrubSectionKey = scrubSectionKey
    }
    val releasedAlpha by animateFloatAsState(
        targetValue = if (!scrubbing) 1f else 0f,
        animationSpec = if (!scrubbing) tween(140) else androidx.compose.animation.core.snap(),
        label = "drawerReleaseFade",
    )

    // Content heights for proportional delta scrolling (deterministic from
    // settings): header 16.sp+24.dp; rows icon+2*spacing vs label content.
    val itemHeightsPx = remember(rows, settings.iconSizeDp, settings.appItemSpacingDp, notificationPreviews) {
        val headerPx = with(density) { 16.sp.toPx() + 24.dp.toPx() }
        val rowMinPx = with(density) { (settings.iconSizeDp + settings.appItemSpacingDp * 2f).dp.toPx() }
        val labelPx = with(density) { (16f * 1.25f).sp.toPx() }
        val subtitlePx = with(density) { 16.sp.toPx() + 2.dp.toPx() }
        buildList {
            rows.forEach { row ->
                add(
                    when (row) {
                        is DrawerRow.Section -> headerPx
                        is DrawerRow.App -> maxOf(
                            rowMinPx,
                            labelPx + if (notificationPreviews[row.app.packageName] != null) subtitlePx else 0f,
                        )
                    },
                )
            }
            add(with(density) { 16.sp.toPx() + 28.dp.toPx() })
            add(with(density) { 48.dp.toPx() })
            add(with(density) { 48.dp.toPx() })
        }
    }

    // Continuous delta scrolling while scrubbing: relative scrollBy from the
    // anchored position (no far scrollToItem jumps, no absolute-preset
    // mismatch when sections have different sizes).
    LaunchedEffect(scrubbing, itemHeightsPx) {
        if (!scrubbing) return@LaunchedEffect
        var lastFraction: Float? = null
        snapshotFlow { scrubFraction.floatValue }
            .collectLatest { fraction ->
                val previous = lastFraction
                lastFraction = fraction
                if (previous == null) return@collectLatest
                val info = listState.layoutInfo
                if (info.totalItemsCount <= 0 || itemHeightsPx.isEmpty()) return@collectLatest
                val viewportPx = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                val topPadPx = with(density) { (statusTop + 8.dp).toPx() }
                val bottomPadPx = with(density) { (navBottom + 28.dp).toPx() }
                val maxScrollPx = (itemHeightsPx.sum() + topPadPx + bottomPadPx - viewportPx).coerceAtLeast(0f)
                val deltaPx = (fraction - previous).coerceIn(-1f, 1f) * maxScrollPx
                if (deltaPx != 0f) {
                    listState.scrollBy(deltaPx)
                }
            }
    }

    // Applies coalesced scroll requests (latest target wins, applied on the
    // next layout) instead of a coroutine per letter change.
    LaunchedEffect(pendingScrollTarget.value) {
        val target = pendingScrollTarget.value ?: return@LaunchedEffect
        listState.scrollToItem(target.first, target.second)
        if (pendingScrollTarget.value == target) {
            pendingScrollTarget.value = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF0D1322).copy(alpha = DRAWER_SCRIM_ALPHA)),
        )
        LazyColumn(
            state = listState,
            userScrollEnabled = userScrollEnabled,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(pullGestures)
                .pointerInput(Unit) {
                    var totalX = 0f
                    var fired = false
                    detectHorizontalDragGestures(
                        onDragStart = { totalX = 0f; fired = false },
                        onHorizontalDrag = { change, amount ->
                            totalX += amount
                            if (totalX > swipeRightThreshold && !fired) {
                                fired = true
                                change.consume()
                                closeState.value()
                            }
                        },
                        onDragEnd = { totalX = 0f },
                        onDragCancel = { totalX = 0f },
                    )
                },
            contentPadding = PaddingValues(
                start = 48.dp,
                end = 52.dp,
                top = statusTop + 8.dp,
                bottom = navBottom + 28.dp,
            ),
            verticalArrangement = Arrangement.Top,
        ) {
            items(
                count = rows.size,
                key = { index ->
                    when (val row = rows[index]) {
                        is DrawerRow.Section -> "section:${row.sectionKey}"
                        is DrawerRow.App -> "app:${row.app.key}"
                    }
                },
                contentType = { index ->
                    when (rows[index]) {
                        is DrawerRow.Section -> "drawer-section"
                        is DrawerRow.App -> "drawer-app"
                    }
                },
            ) { index ->
                when (val row = rows[index]) {
                    is DrawerRow.Section -> {
                        val visible = !scrubbing || row.sectionKey == scrubSectionKey
                        Box(
                            modifier = Modifier
                                .then(if (scrubbing) Modifier.retainItemSpace(visible) else Modifier)
                                .graphicsLayer {
                                    alpha = if (!scrubbing && row.sectionKey != lastScrubSectionKey) {
                                        releasedAlpha
                                    } else {
                                        1f
                                    }
                                },
                        ) {
                            LetterHeader(
                                letter = row.category?.let { categoryLabel(it) } ?: row.sectionKey,
                            )
                        }
                    }

                    is DrawerRow.App -> {
                        val visible = !scrubbing || row.app.section == scrubSectionKey
                        AppRow(
                            app = row.app,
                            onClick = { onLaunch(row.app) },
                            onLongClick = { onLongPress(row.app) },
                            iconSize = settings.iconSizeDp.dp,
                            labelSize = 16.sp,
                            verticalPadding = settings.appItemSpacingDp.dp,
                            notificationPreview = notificationPreviews[row.app.packageName],
                            // Swipe right on a drawer row opens its pop-up,
                            // same as on Home favorites (Niagara/Grace).
                            swipeEnabled = true,
                            onSwipeOpen = { onLongPress(row.app) },
                            modifier = Modifier
                                .then(if (scrubbing) Modifier.retainItemSpace(visible) else Modifier)
                                .graphicsLayer {
                                    alpha = if (!scrubbing && row.app.section != lastScrubSectionKey) {
                                        releasedAlpha
                                    } else {
                                        1f
                                    }
                                },
                        )
                    }
                }
            }
        item(key = "drawer-footer-label") {
            Box(
                modifier = Modifier
                    .then(
                        if (scrubbing) Modifier.retainItemSpace(scrubSectionKey == RAIL_END) else Modifier,
                    )
                    .graphicsLayer {
                        alpha = if (!scrubbing && lastScrubSectionKey != RAIL_END) releasedAlpha else 1f
                    },
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = LocalLauncherPalette.current.tertiary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
                )
            }
        }
        item(key = "drawer-recent") {
            Box(
                modifier = Modifier
                    .then(
                        if (scrubbing) Modifier.retainItemSpace(scrubSectionKey == RAIL_END) else Modifier,
                    )
                    .graphicsLayer {
                        alpha = if (!scrubbing && lastScrubSectionKey != RAIL_END) releasedAlpha else 1f
                    },
            ) {
                DrawerFooterRow(
                    label = stringResource(R.string.search_reason_recent),
                    onClick = onOpenSearch,
                ) { tint -> com.catlaunta.ui.components.ClockGlyphIcon(tint) }
            }
        }
        item(key = "drawer-settings") {
            Box(
                modifier = Modifier
                    .then(
                        if (scrubbing) Modifier.retainItemSpace(scrubSectionKey == RAIL_END) else Modifier,
                    )
                    .graphicsLayer {
                        alpha = if (!scrubbing && lastScrubSectionKey != RAIL_END) releasedAlpha else 1f
                    },
            ) {
                DrawerFooterRow(
                    label = stringResource(R.string.settings_title),
                    onClick = onOpenSettings,
                ) { tint ->
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
        }

        // Top fade: rows scrolling under the status bar dissolve into the
        // drawer veil instead of clipping hard against it (Niagara capture).
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(80.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            Color(0xFF0D1322).copy(alpha = 0.9f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
    }
}

/**
 * Grace model: an invisible row keeps its measured height (scroll geometry
 * never changes, so the selected letter cannot move on release) but is not
 * placed — no draw, no hit targets — and leaves the accessibility tree.
 */
private fun Modifier.retainItemSpace(visible: Boolean): Modifier =
    then(if (visible) Modifier else Modifier.clearAndSetSemantics {}).layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            if (visible) placeable.placeRelative(0, 0)
        }
    }

@Composable
private fun categoryLabel(category: AppCategory): String = stringResource(
    when (category) {
        AppCategory.AUDIO -> R.string.category_audio
        AppCategory.MEDIA -> R.string.category_media
        AppCategory.TOOLS -> R.string.category_tools
        AppCategory.INTERNET -> R.string.category_internet
        AppCategory.SYSTEM -> R.string.category_system
        AppCategory.GAMES -> R.string.category_games
    },
)


@Composable
private fun DrawerFooterRow(
    label: String,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            icon(palette.text)
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            color = palette.text,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
