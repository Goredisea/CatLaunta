@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.catlaunta.ui.settings

import com.catlaunta.ui.theme.LocalFontShadowEnabled
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.catlaunta.R
import com.catlaunta.data.CategoryIcon
import com.catlaunta.data.CategoryPlacement
import com.catlaunta.data.ListAppearance
import com.catlaunta.ui.LauncherUiState
import com.catlaunta.ui.components.AppListSectionHeader
import com.catlaunta.ui.components.FolderRow
import com.catlaunta.ui.components.LauncherAppRow
import com.catlaunta.ui.components.LocalLauncherInputEnabled
import com.catlaunta.ui.components.LocalListAppearance
import com.catlaunta.ui.components.LocalPopupGestureSettings
import com.catlaunta.ui.components.appListEndPadding
import com.catlaunta.ui.components.horizontalPadding
import com.catlaunta.ui.theme.LocalLauncherAppearance
import com.catlaunta.ui.theme.rememberLauncherAppearance

@Composable
internal fun ListAppearancePreview(uiState: LauncherUiState, list: ListAppearance, iconSize: Int, modifier: Modifier,
    popupState: ListAppearancePreviewState) {
    val appearance = rememberLauncherAppearance(uiState.textMode, uiState.themedIcons, iconSize, uiState.settings.iconDisplay)
    val content = rememberListAppearancePreviewContent(uiState, popupState)
    val sampleState = rememberListPreviewUiState(uiState, list, content)
    val gestures = rememberListPreviewGestures(sampleState, popupState)
    val popupSettings = sampleState.settings.shortcutsFolders
    val notifications = popupSettings.previewNotifications(content.notifications)
    CompositionLocalProvider(
        LocalFontShadowEnabled provides true, LocalLauncherAppearance provides appearance,
        LocalListAppearance provides list,
        LocalLauncherInputEnabled provides false,
        LocalPopupGestureSettings provides popupSettings,
    ) {
        // Keep desktop widths and text wrapping; scroll tall samples without scaling their geometry.
        Column(
            modifier = modifier.fillMaxWidth().testTag("list_appearance_preview")
                .clipToBounds().verticalScroll(rememberScrollState())
                .padding(start = list.horizontalPadding, end = list.appListEndPadding),
        ) {
            AppListSectionHeader("A", Modifier.testTag("list_preview_section"))
            LauncherAppRow(content.ordinaryApp, {}, {}, Modifier.testTag("list_preview_first_app"),
                showLabel = list.showNames(favorites = false))
            CompositionLocalProvider(LocalLauncherInputEnabled provides true) {
                LauncherAppRow(content.notificationApp, {}, {}, Modifier.testTag("list_preview_notification_app"),
                    onSwipeRight = { bounds -> popupState.openNotificationApp(content.notificationApp, bounds) },
                    gestures = gestures,
                    showLabel = list.showNames(favorites = false),
                    notifications = content.appNotifications)
                if (!popupState.showNotifications) {
                    val category = uiState.appCategories.firstOrNull { it.placement == CategoryPlacement.AppList }
                    AppListSectionHeader(category?.let { categoryLabel(it) } ?: stringResource(R.string.app_category_pinned),
                        Modifier.testTag("list_preview_category"), icon = when (category?.icon) {
                            null -> CategoryIcon.Keep
                            CategoryIcon.None -> CategoryIcon.Circle
                            else -> category.icon
                        })
                }
                FolderRow(content.folder, popupState::openFolder, null, Modifier.testTag("list_preview_folder"),
                    onDrag = popupState::dragFolder, onDragEnd = popupState::finishFolderDrag,
                    gestures = gestures,
                    showLabel = list.showNames(favorites = false), notifications = notifications)
            }
        }
    }
}
