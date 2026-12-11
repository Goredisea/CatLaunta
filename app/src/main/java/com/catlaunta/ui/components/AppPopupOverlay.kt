package com.catlaunta.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.data.NotificationDetail
import com.catlaunta.data.ShortcutUi
import com.catlaunta.model.AppCategory
import com.catlaunta.model.AppFolder
import com.catlaunta.model.AppInfo
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette
import com.catlaunta.ui.theme.LocalLauncherShadow

/** What the floating pop-up is showing, identified by stable keys. */
sealed interface PopupTarget {
    data class App(val packageName: String) : PopupTarget
    data class Folder(val folderId: String) : PopupTarget
}

private val PopupDanger = Color(0xFFFF8080)
private val PopupShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

/**
 * Retro floating pop-up for one app (or one folder): centered dark card with
 * a thin cream border. Tap outside or Back closes it.
 */
@Composable
fun AppPopupOverlay(
    target: PopupTarget,
    app: AppInfo?,
    alias: String?,
    folder: AppFolder?,
    folderApps: List<AppInfo>,
    folders: List<AppFolder>,
    isFavorite: Boolean,
    notificationDetail: NotificationDetail?,
    shortcuts: List<ShortcutUi>,
    onDismiss: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: () -> Unit,
    onAppInfo: () -> Unit,
    onHide: () -> Unit,
    onUninstall: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onReplyNotification: (String, String) -> Boolean,
    onStartShortcut: (ShortcutUi) -> Unit,
    onRenameApp: (String?) -> Unit,
    onToggleFolderMembership: (String) -> Unit,
    onCreateFolderWithApp: (String) -> Unit,
    categoryOverride: AppCategory?,
    effectiveCategory: AppCategory,
    onSetAppCategory: (AppCategory?) -> Unit,
    onRenameFolder: (String) -> Unit,
    onRemoveAppFromFolder: (String) -> Unit,
    onDeleteFolder: () -> Unit,
    onOpenSettings: () -> Unit = {},
    isMusicApp: Boolean = false,
    onSetMusicApp: (Boolean) -> Unit = {},
    hiddenRows: Set<String> = emptySet(),
    onSetPopupRowVisible: (String, Boolean) -> Unit = { _, _ -> },
    iconOverride: String? = null,
    onSetIconOverride: (String?) -> Unit = {},
) {
    val palette = LocalLauncherPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .background(Color.Black.copy(alpha = 0.60f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(PopupShape)
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                when (target) {
                    is PopupTarget.App -> {
                        if (app != null) {
                            AppPopupContent(
                                app = app,
                                alias = alias,
                                displayName = alias ?: app.label,
                                folders = folders,
                                isFavorite = isFavorite,
                                notificationDetail = notificationDetail,
                                shortcuts = shortcuts,
                                onLaunchApp = onLaunchApp,
                                onToggleFavorite = onToggleFavorite,
                                onAppInfo = onAppInfo,
                                onHide = onHide,
                                onUninstall = onUninstall,
                                onDismissNotification = onDismissNotification,
                                onReplyNotification = onReplyNotification,
                                onStartShortcut = onStartShortcut,
                                onRenameApp = onRenameApp,
                                onToggleFolderMembership = onToggleFolderMembership,
                                onCreateFolderWithApp = onCreateFolderWithApp,
                                categoryOverride = categoryOverride,
                                effectiveCategory = effectiveCategory,
                                onSetAppCategory = onSetAppCategory,
                                onDismiss = onDismiss,
                                onOpenSettings = onOpenSettings,
                                isMusicApp = isMusicApp,
                                onSetMusicApp = onSetMusicApp,
                                hiddenRows = hiddenRows,
                                onSetPopupRowVisible = onSetPopupRowVisible,
                                iconOverride = iconOverride,
                                onSetIconOverride = onSetIconOverride,
                            )
                        }
                    }
                    is PopupTarget.Folder -> {
                        if (folder != null) {
                            FolderPopupContent(
                                folder = folder,
                                folderApps = folderApps,
                                onLaunchApp = onLaunchApp,
                                onRenameFolder = onRenameFolder,
                                onRemoveAppFromFolder = onRemoveAppFromFolder,
                                onDeleteFolder = onDeleteFolder,
                                onDismiss = onDismiss,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppPopupContent(
    app: AppInfo,
    alias: String?,
    displayName: String,
    folders: List<AppFolder>,
    isFavorite: Boolean,
    notificationDetail: NotificationDetail?,
    shortcuts: List<ShortcutUi>,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: () -> Unit,
    onAppInfo: () -> Unit,
    onHide: () -> Unit,
    onUninstall: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onReplyNotification: (String, String) -> Boolean,
    onStartShortcut: (ShortcutUi) -> Unit,
    onRenameApp: (String?) -> Unit,
    onToggleFolderMembership: (String) -> Unit,
    onCreateFolderWithApp: (String) -> Unit,
    categoryOverride: AppCategory?,
    effectiveCategory: AppCategory,
    onSetAppCategory: (AppCategory?) -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    isMusicApp: Boolean,
    onSetMusicApp: (Boolean) -> Unit,
    hiddenRows: Set<String>,
    onSetPopupRowVisible: (String, Boolean) -> Unit,
    iconOverride: String?,
    onSetIconOverride: (String?) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val shadow = LocalLauncherShadow.current
    val context = androidx.compose.ui.platform.LocalContext.current

    var replyOpen by remember(app.packageName) { mutableStateOf(false) }
    var replyText by remember(app.packageName) { mutableStateOf("") }
    var renameOpen by remember(app.packageName) { mutableStateOf(false) }
    var renameText by remember(app.packageName, displayName) { mutableStateOf(displayName) }
    var foldersOpen by remember(app.packageName) { mutableStateOf(false) }
    var newFolderName by remember(app.packageName) { mutableStateOf("") }
    var categoryOpen by remember(app.packageName) { mutableStateOf(false) }
    var editPopupOpen by remember(app.packageName) { mutableStateOf(false) }
    var screenTimeMs by remember(app.packageName) { mutableStateOf<Long?>(null) }
    androidx.compose.runtime.LaunchedEffect(app.packageName) {
        screenTimeMs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.catlaunta.data.ScreenTimeProvider.todayForegroundMs(context, app.packageName)
        }
    }
    val onOpenScreenTime: () -> Unit = {
        runCatching {
            val wellbeing = context.packageManager
                .getLaunchIntentForPackage("com.google.android.apps.wellbeing")
            if (com.catlaunta.data.ScreenTimeProvider.hasUsageAccess(context) && wellbeing != null) {
                wellbeing.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(wellbeing)
            } else {
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onLaunchApp(app) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = shadow),
            )
            Text(
                text = if (alias != null) app.label else app.packageName,
                color = palette.tertiary,
                fontFamily = fonts.body,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = shadow),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }

    PopupDivider()
    if (notificationDetail != null) {
        Spacer(Modifier.height(14.dp))
        PopupSectionTitle(stringResource(R.string.popup_notifications))
        if (notificationDetail.title.isNotBlank()) {
            Text(
                text = notificationDetail.title,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(shadow = shadow),
            )
        }
        if (notificationDetail.text.isNotBlank()) {
            Text(
                text = notificationDetail.text,
                color = palette.secondary,
                fontFamily = fonts.body,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = shadow),
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                onDismissNotification(notificationDetail.key)
                onDismiss()
            }) {
                Text(
                    text = stringResource(R.string.popup_dismiss),
                    color = palette.accent,
                    fontFamily = fonts.body,
                    fontSize = 14.sp,
                )
            }
            if (notificationDetail.reply != null) {
                TextButton(onClick = { replyOpen = !replyOpen }) {
                    Text(
                        text = stringResource(R.string.popup_reply),
                        color = palette.accent,
                        fontFamily = fonts.body,
                        fontSize = 14.sp,
                    )
                }
            }
        }
        AnimatedVisibility(visible = replyOpen && notificationDetail.reply != null) {
            Column {
                PixelTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    hint = stringResource(R.string.popup_reply_hint),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                    TextButton(
                        enabled = replyText.isNotBlank(),
                        onClick = {
                            if (onReplyNotification(notificationDetail.key, replyText.trim())) {
                                onDismiss()
                            }
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.popup_send),
                            color = palette.accent,
                            fontFamily = fonts.body,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }

    if (shortcuts.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        PopupSectionTitle(stringResource(R.string.popup_shortcuts))
        shortcuts.forEach { shortcut ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onStartShortcut(shortcut) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (shortcut.icon != null) {
                    Image(
                        bitmap = shortcut.icon,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(30.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, palette.text, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = shortcut.label.firstOrNull()?.uppercase() ?: "?",
                            color = palette.text,
                            fontFamily = fonts.body,
                            fontSize = 13.sp,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = shortcut.label,
                    color = palette.text,
                    fontFamily = fonts.body,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = shadow),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    PopupSectionTitle(stringResource(R.string.popup_actions))

    if ("favorite" !in hiddenRows) {
        PopupActionRow(
            label = stringResource(
                if (isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite,
            ),
            icon = Icons.Filled.Star,
            tint = if (isFavorite) palette.accent else palette.secondary,
            onClick = {
                onToggleFavorite()
                onDismiss()
            },
        )
    }

    if ("appinfo" !in hiddenRows) {
        PopupActionRow(
            label = stringResource(R.string.action_app_info),
            icon = Icons.Filled.Info,
            onClick = onAppInfo,
        )
    }

    if ("screentime" !in hiddenRows) {
        PopupActionRow(
            label = stringResource(R.string.popup_screen_time),
            subtitle = screenTimeMs?.let { formatScreenTime(it) }
                ?: stringResource(R.string.popup_screen_time_no_access),
            onClick = onOpenScreenTime,
        ) { tint -> HourglassGlyphIcon(tint, Modifier.size(20.dp)) }
    }

    if ("folder" !in hiddenRows) {
        PopupActionRow(
            label = stringResource(R.string.popup_add_to_folder),
            onClick = { foldersOpen = !foldersOpen },
        ) { tint -> FolderGlyphIcon(tint, Modifier.size(22.dp)) }
        AnimatedVisibility(visible = foldersOpen) {
            Column(modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 6.dp)) {
                folders.forEach { folder ->
                    val contains = app.packageName in folder.packageNames
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleFolderMembership(folder.id) }
                            .padding(horizontal = 6.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FolderGlyphIcon(palette.secondary, Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = folder.name,
                            color = palette.text,
                            fontFamily = fonts.body,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = shadow),
                            modifier = Modifier.weight(1f),
                        )
                        if (contains) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        PixelTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            hint = stringResource(R.string.popup_new_folder_hint),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        enabled = newFolderName.isNotBlank(),
                        onClick = {
                            onCreateFolderWithApp(newFolderName.trim())
                            newFolderName = ""
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.popup_create),
                            color = palette.accent,
                            fontFamily = fonts.body,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }

    if ("category" !in hiddenRows) {
        PopupActionRow(
            label = stringResource(R.string.popup_category),
            onClick = { categoryOpen = !categoryOpen },
        ) { tint -> CategoryGlyphIcon(effectiveCategory, tint, Modifier.size(22.dp)) }
        AnimatedVisibility(visible = categoryOpen) {
            Column(modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 6.dp)) {
                CategoryChoiceRow(
                    label = stringResource(R.string.category_auto),
                    selected = categoryOverride == null,
                    onClick = { onSetAppCategory(null) },
                )
                AppCategory.entries.forEach { category ->
                    CategoryChoiceRow(
                        label = categoryLabel(category),
                        selected = categoryOverride == category,
                        onClick = { onSetAppCategory(category) },
                    )
                }
            }
        }
    }

    if ("uninstall" !in hiddenRows) {
        PopupActionRow(
            label = stringResource(R.string.action_uninstall),
            icon = Icons.Filled.Delete,
            danger = true,
            onClick = onUninstall,
        )
    }

    if ("musicapp" !in hiddenRows) {
        PopupSwitchRow(
            title = stringResource(R.string.popup_music_app),
            subtitle = stringResource(R.string.popup_music_app_sub),
            checked = isMusicApp,
            onCheckedChange = onSetMusicApp,
        ) { tint -> CategoryGlyphIcon(AppCategory.AUDIO, tint, Modifier.size(20.dp)) }
    }

    PopupDivider()

    PopupActionRow(
        label = stringResource(R.string.popup_edit_popup),
        icon = Icons.Filled.Edit,
        onClick = { editPopupOpen = !editPopupOpen },
    )
    AnimatedVisibility(visible = editPopupOpen) {
        Column(modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 6.dp)) {
            val toggleable = listOf(
                "favorite" to stringResource(R.string.popup_row_favorite),
                "appinfo" to stringResource(R.string.popup_row_appinfo),
                "screentime" to stringResource(R.string.popup_screen_time),
                "folder" to stringResource(R.string.popup_add_to_folder),
                "category" to stringResource(R.string.popup_category),
                "uninstall" to stringResource(R.string.action_uninstall),
                "musicapp" to stringResource(R.string.popup_music_app),
                "hide" to stringResource(R.string.action_hide),
            )
            toggleable.forEach { (key, label) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        color = palette.text,
                        fontFamily = fonts.body,
                        fontSize = 14.sp,
                        style = TextStyle(shadow = shadow),
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = key !in hiddenRows,
                        onCheckedChange = { visible -> onSetPopupRowVisible(key, visible) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.sheet,
                            checkedTrackColor = palette.pinkAccent,
                            uncheckedThumbColor = palette.tertiary,
                            uncheckedTrackColor = palette.glass,
                            uncheckedBorderColor = palette.sheetBorder,
                        ),
                    )
                }
            }
        }
    }

    PopupActionRow(
        label = stringResource(R.string.popup_edit_icon_name),
        icon = Icons.Filled.Edit,
        onClick = { renameOpen = !renameOpen },
    )
    AnimatedVisibility(visible = renameOpen) {
        Column(modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)) {
            PixelTextField(
                value = renameText,
                onValueChange = { renameText = it },
                hint = stringResource(R.string.popup_rename_hint),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (alias != null) {
                    TextButton(onClick = { onRenameApp(null); onDismiss() }) {
                        Text(
                            text = stringResource(R.string.popup_clear_name),
                            color = palette.tertiary,
                            fontFamily = fonts.body,
                            fontSize = 13.sp,
                        )
                    }
                }
                TextButton(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        val cleaned = renameText.trim()
                        onRenameApp(cleaned.takeIf { it != app.label })
                        onDismiss()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.popup_save),
                        color = palette.accent,
                        fontFamily = fonts.body,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            CategoryChoiceRow(
                label = stringResource(R.string.icon_override_auto),
                selected = iconOverride == null,
                onClick = { onSetIconOverride(null) },
            )
            CategoryChoiceRow(
                label = stringResource(R.string.icon_override_arcticons),
                selected = iconOverride == "arcticons",
                onClick = { onSetIconOverride("arcticons") },
            )
            CategoryChoiceRow(
                label = stringResource(R.string.icon_override_letter),
                selected = iconOverride == "letter",
                onClick = { onSetIconOverride("letter") },
            )
            CategoryChoiceRow(
                label = stringResource(R.string.icon_override_original),
                selected = iconOverride == "original",
                onClick = { onSetIconOverride("original") },
            )
        }
    }

    if ("hide" !in hiddenRows) {
        PopupActionRow(
            label = stringResource(R.string.action_hide),
            icon = Icons.Filled.Clear,
            onClick = onHide,
        )
    }
    PopupDivider()
    PopupActionRow(
        label = stringResource(R.string.settings_title),
        icon = Icons.Filled.Settings,
        onClick = onOpenSettings,
    )
}

@Composable
private fun FolderPopupContent(
    folder: AppFolder,
    folderApps: List<AppInfo>,
    onLaunchApp: (AppInfo) -> Unit,
    onRenameFolder: (String) -> Unit,
    onRemoveAppFromFolder: (String) -> Unit,
    onDeleteFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val shadow = LocalLauncherShadow.current

    var editMode by remember(folder.id) { mutableStateOf(false) }
    var renameOpen by remember(folder.id) { mutableStateOf(false) }
    var renameText by remember(folder.id, folder.name) { mutableStateOf(folder.name) }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        FolderGlyphIcon(palette.text, Modifier.size(38.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = shadow),
            )
            Text(
                text = stringResource(R.string.folder_apps_count, folderApps.size),
                color = palette.tertiary,
                fontFamily = fonts.body,
                fontSize = 12.sp,
                style = TextStyle(shadow = shadow),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    if (folderApps.isEmpty()) {
        Text(
            text = stringResource(R.string.folder_empty),
            color = palette.tertiary,
            fontFamily = fonts.body,
            fontSize = 14.sp,
            style = TextStyle(shadow = shadow),
            modifier = Modifier.padding(vertical = 8.dp),
        )
    } else {
        folderApps.forEach { app ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onLaunchApp(app) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    bitmap = app.icon,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(38.dp),
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    text = app.label,
                    color = palette.text,
                    fontFamily = fonts.body,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = shadow),
                    modifier = Modifier.weight(1f),
                )
                if (editMode) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.popup_remove_from_folder),
                        tint = PopupDanger,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { onRemoveAppFromFolder(app.packageName) }
                            .padding(6.dp),
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    PopupSectionTitle(stringResource(R.string.popup_actions))
    PopupActionRow(
        label = stringResource(R.string.action_rename),
        icon = Icons.Filled.Edit,
        onClick = { renameOpen = !renameOpen },
    )
    AnimatedVisibility(visible = renameOpen) {
        Column(modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)) {
            PixelTextField(
                value = renameText,
                onValueChange = { renameText = it },
                hint = stringResource(R.string.popup_rename_hint),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
            ) {
                TextButton(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        onRenameFolder(renameText.trim())
                        renameOpen = false
                    },
                ) {
                    Text(
                        text = stringResource(R.string.popup_save),
                        color = palette.accent,
                        fontFamily = fonts.body,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
    PopupActionRow(
        label = stringResource(if (editMode) R.string.popup_done_editing else R.string.popup_edit_folder),
        icon = Icons.Filled.Edit,
        onClick = { editMode = !editMode },
    )
    if (editMode) {
        PopupActionRow(
            label = stringResource(R.string.popup_delete_folder),
            icon = Icons.Filled.Delete,
            danger = true,
            onClick = {
                onDeleteFolder()
                onDismiss()
            },
        )
    }
}

@Composable
private fun PopupSectionTitle(text: String) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Text(
        text = text.uppercase(),
        color = palette.accent,
        fontFamily = fonts.body,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.3.sp,
        style = TextStyle(shadow = LocalLauncherShadow.current),
        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
    )
}

@Composable
private fun PopupActionRow(
    label: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    danger: Boolean = false,
    icon: ImageVector? = null,
    tint: Color? = null,
    leading: (@Composable (Color) -> Unit)? = null,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val color = if (danger) PopupDanger else palette.text
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading(if (danger) PopupDanger else palette.secondary)
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint ?: if (danger) PopupDanger else palette.secondary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = color,
                fontFamily = fonts.body,
                fontSize = 15.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = LocalLauncherShadow.current),
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = palette.tertiary,
                    fontFamily = fonts.body,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun PixelTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            color = palette.text,
            fontFamily = fonts.body,
            fontSize = 15.sp,
            shadow = LocalLauncherShadow.current,
        ),
        cursorBrush = SolidColor(palette.accent),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.glass)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(
                        text = hint,
                        color = palette.tertiary,
                        fontFamily = fonts.body,
                        fontSize = 14.sp,
                    )
                }
                inner()
            }
        },
    )
}


@Composable
private fun CategoryChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = palette.text,
            fontFamily = fonts.body,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(shadow = LocalLauncherShadow.current),
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
        }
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
private fun PopupDivider() {
    androidx.compose.material3.HorizontalDivider(
        color = Color.White.copy(alpha = 0.08f),
        modifier = Modifier.padding(vertical = 10.dp),
    )
}


@Composable
private fun PopupSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    leading: @Composable (Color) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading(palette.secondary)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 15.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = LocalLauncherShadow.current),
            )
            Text(
                text = subtitle,
                color = palette.tertiary,
                fontFamily = fonts.body,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = LocalLauncherShadow.current),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.sheet,
                checkedTrackColor = palette.pinkAccent,
                uncheckedThumbColor = palette.tertiary,
                uncheckedTrackColor = palette.glass,
                uncheckedBorderColor = palette.sheetBorder,
            ),
        )
    }
}

private fun formatScreenTime(ms: Long): String {
    val totalMinutes = ms / 60000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
