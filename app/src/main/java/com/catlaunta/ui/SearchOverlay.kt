package com.catlaunta.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.data.Calculator
import com.catlaunta.data.ContactHit
import com.catlaunta.data.ContactSearcher
import com.catlaunta.data.SearchIndex
import com.catlaunta.data.SearchRanker
import com.catlaunta.model.AppInfo
import com.catlaunta.model.LauncherSettings
import com.catlaunta.model.WebSearchEngine
import com.catlaunta.ui.components.AllAppsHeader
import com.catlaunta.ui.components.KeyboardGlyphIcon
import com.catlaunta.ui.components.PersonGlyphIcon
import com.catlaunta.ui.components.SearchOptionsSheet
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette
import com.catlaunta.ui.theme.LocalLauncherShadow

/**
 * Full-screen search matching the reference captures: dimmed wallpaper
 * behind, black pill field on top, plain result rows with a reason subtitle,
 * and a pink keyboard FAB. The overflow button opens SearchOptionsSheet.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun SearchOverlay(
    apps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    iconSizeDp: Float = 36f,
    settings: LauncherSettings,
    recentPackages: List<String>,
    searchCounts: Map<String, Int>,
    notificationPreviews: Map<String, String> = emptyMap(),
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onClose: () -> Unit,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    var query by remember { mutableStateOf("") }
    var sheetOpen by remember { mutableStateOf(false) }
    var contactHits by remember { mutableStateOf<List<ContactHit>>(emptyList()) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val contentAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f),
        label = "searchContent",
    )
    // Fully opaque once entered: search is its own screen, the favorites /
    // home behind it must not show through.
    val veilAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 180),
        label = "searchVeil",
    )
    val density = LocalDensity.current
    val emergePx = with(density) { 24.dp.toPx() }

    BackHandler(enabled = sheetOpen) { sheetOpen = false }

    val contactsPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onUpdateSettings { it.copy(contactsEnabled = granted) }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    LaunchedEffect(query, settings.contactsEnabled) {
        contactHits = if (settings.contactsEnabled && query.isNotBlank()) {
            ContactSearcher.search(context, query)
        } else {
            emptyList()
        }
    }

    val calculation = if (settings.calculatorEnabled && query.isNotBlank()) {
        Calculator.evaluate(query)
    } else {
        null
    }
    // Normalized labels are indexed once per catalog version; each keystroke
    // then only does string compares (no Normalizer work on the main thread).
    val searchIndex = remember(apps) { SearchIndex.fromApps(apps) }
    val ranked = remember(searchIndex, query) {
        if (query.isBlank()) emptyList() else searchIndex.rank(query)
    }
    val sections = remember(apps, recentPackages, searchCounts, settings.smartSuggestionsEnabled) {
        SearchRanker.buildSuggestions(apps, recentPackages, searchCounts, settings.smartSuggestionsEnabled)
    }
    val showSmart = query.isBlank() && sections.isNotEmpty()
    val showAllFallback = query.isBlank() && !showSmart

    // Keyboard search action (Niagara): opens the first result — calculator
    // result first if present, else the top-ranked app, then first contact,
    // then the web search fallback.
    val openFirstResult: () -> Unit = {
        when {
            query.isBlank() -> Unit
            calculation != null -> {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                clipboard?.setPrimaryClip(
                    ClipData.newPlainText(query.trim(), calculation),
                )
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
            }
            ranked.isNotEmpty() -> onLaunch(ranked.first())
            contactHits.isNotEmpty() -> runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contactHits.first().number}")),
                )
            }
            settings.webSuggestionsEnabled -> {
                val encoded = Uri.encode(query.trim())
                val url = if (settings.webSearchEngine == WebSearchEngine.GOOGLE) {
                    "https://www.google.com/search?q=$encoded"
                } else {
                    "https://duckduckgo.com/?q=$encoded"
                }
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            }
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0E17).copy(alpha = veilAlpha)),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentAlpha
                    translationY = (1f - contentAlpha) * emergePx
                }
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = -(1f - contentAlpha) * emergePx
                    }
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF171C28))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { openFirstResult() }),
                    textStyle = TextStyle(
                        color = palette.text,
                        fontFamily = fonts.body,
                        fontSize = 16.sp,
                        shadow = LocalLauncherShadow.current,
                    ),
                    cursorBrush = SolidColor(palette.pinkAccent),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .focusRequester(focusRequester),
                    decorationBox = { innerTextField ->
                        // Centered on the pill's 52.dp height: without an
                        // explicit alignment the hint/text sit at the top
                        // of the field box, visibly above the pill center.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_hint),
                                    color = palette.tertiary,
                                    fontFamily = fonts.body,
                                    fontSize = 16.sp,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { query = "" },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = palette.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    IconButton(
                        onClick = { sheetOpen = true },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.search_options_title),
                            tint = palette.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = navBottom + 96.dp),
            ) {
                if (showSmart) {
                    sections.forEach { section ->
                        items(section.apps, key = { "sug:${section.reasonKey}:${it.key}" }, contentType = { "search-suggestion" }) { app ->
                            SearchResultRow(
                                modifier = Modifier.animateItem(),
                                title = app.label,
                                iconSizeDp = iconSizeDp,
                                subtitle = reasonLabel(section.reasonKey),
                                icon = { boxModifier ->
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = boxModifier,
                                    )
                                },
                                onClick = { onLaunch(app) },
                                onLongClick = { onLongPress(app) },
                            )
                        }
                    }
                } else if (query.isBlank()) {
                    if (favoriteApps.isNotEmpty()) {
                        item(key = "favorites-header") {
                            AllAppsHeader(text = stringResource(R.string.favorites))
                        }
                        items(favoriteApps, key = { "fav:${it.key}" }, contentType = { "search-favorite" }) { app ->
                            SearchResultRow(
                                modifier = Modifier.animateItem(),
                                title = app.label,
                                iconSizeDp = iconSizeDp,
                                subtitle = notificationPreviews[app.packageName],
                                icon = { boxModifier ->
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = boxModifier,
                                    )
                                },
                                onClick = { onLaunch(app) },
                                onLongClick = { onLongPress(app) },
                            )
                        }
                        item(key = "all-header") {
                            AllAppsHeader(text = stringResource(R.string.all_apps))
                        }
                    }
                    items(apps, key = { "result:${it.key}" }, contentType = { "search-result" }) { app ->
                        SearchResultRow(
                                modifier = Modifier.animateItem(),
                            title = app.label,
                            iconSizeDp = iconSizeDp,
                            subtitle = notificationPreviews[app.packageName],
                            icon = { boxModifier ->
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = boxModifier,
                                )
                            },
                            onClick = { onLaunch(app) },
                            onLongClick = { onLongPress(app) },
                        )
                    }
                } else {
                    if (calculation != null) {
                        item(key = "calculator-result") {
                            SearchResultRow(
                                modifier = Modifier.animateItem(),
                                title = calculation,
                                iconSizeDp = iconSizeDp,
                                subtitle = query.trim(),
                                icon = { boxModifier ->
                                    Box(boxModifier, contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "=",
                                            color = palette.text,
                                            fontSize = 22.sp,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        )
                                    }
                                },
                                onClick = {
                                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText(query.trim(), calculation),
                                    )
                                    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                },
                                onLongClick = null,
                            )
                        }
                    }
                    items(ranked, key = { "result:${it.key}" }, contentType = { "search-result" }) { app ->
                        SearchResultRow(
                                modifier = Modifier.animateItem(),
                            title = app.label,
                            iconSizeDp = iconSizeDp,
                            subtitle = notificationPreviews[app.packageName],
                            icon = { boxModifier ->
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = boxModifier,
                                )
                            },
                            onClick = { onLaunch(app) },
                            onLongClick = { onLongPress(app) },
                        )
                    }
                    items(contactHits, key = { "contact:${it.number}" }, contentType = { "search-contact" }) { contact ->
                        SearchResultRow(
                                modifier = Modifier.animateItem(),
                            title = contact.name,
                            iconSizeDp = iconSizeDp,
                            subtitle = contact.number.ifBlank { stringResource(R.string.search_contact_subtitle) },
                            icon = { boxModifier ->
                                Box(boxModifier, contentAlignment = Alignment.Center) {
                                    PersonGlyphIcon(palette.text, Modifier.size(24.dp))
                                }
                            },
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.parse("tel:${contact.number}"),
                                        ),
                                    )
                                }
                            },
                            onLongClick = null,
                        )
                    }
                    if (settings.webSuggestionsEnabled && ranked.isEmpty() && calculation == null && contactHits.isEmpty()) {
                        item(key = "no-apps") {
                            Text(
                                text = stringResource(R.string.no_apps),
                                color = palette.tertiary,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(start = 12.dp, top = 24.dp),
                            )
                        }
                    }
                    if (settings.webSuggestionsEnabled) {
                        item(key = "web-search") {
                            SearchResultRow(
                                modifier = Modifier.animateItem(),
                                title = stringResource(R.string.search_web_for, query.trim()),
                                iconSizeDp = iconSizeDp,
                                subtitle = null,
                                icon = { boxModifier ->
                                    Box(boxModifier, contentAlignment = Alignment.Center) {
                                        com.catlaunta.ui.components.GlobeGlyphIcon(
                                            palette.text,
                                            Modifier.size(24.dp),
                                        )
                                    }
                                },
                                onClick = {
                                    val encoded = Uri.encode(query.trim())
                                    val url = if (settings.webSearchEngine == WebSearchEngine.GOOGLE) {
                                        "https://www.google.com/search?q=$encoded"
                                    } else {
                                        "https://duckduckgo.com/?q=$encoded"
                                    }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                                onLongClick = null,
                            )
                        }
                    }
                }
            }
        }

        val fabInteraction = remember { MutableInteractionSource() }
        val fabPressed by fabInteraction.collectIsPressedAsState()
        val fabScale by animateFloatAsState(
            targetValue = if (fabPressed) 0.92f else 1f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f),
            label = "keyboardFab",
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = navBottom + 18.dp)
                .graphicsLayer {
                    scaleX = fabScale
                    scaleY = fabScale
                }
                .size(54.dp)
                .clip(CircleShape)
                .background(Color(0xFFA8B5E0))
                .clickable(
                    interactionSource = fabInteraction,
                    indication = null,
                ) {
                    focusRequester.requestFocus()
                    keyboard?.show()
                },
            contentAlignment = Alignment.Center,
        ) {
            KeyboardGlyphIcon(Color(0xFF23233A), Modifier.size(26.dp))
        }
    }

    if (sheetOpen) {
        SearchOptionsSheet(
            settings = settings,
            onDismiss = { sheetOpen = false },
            onUpdateSettings = onUpdateSettings,
            onRequestContacts = {
                if (ContactSearcher.hasPermission(context)) {
                    onUpdateSettings { it.copy(contactsEnabled = true) }
                } else {
                    contactsPermission.launch(android.Manifest.permission.READ_CONTACTS)
                }
            },
        )
    }
}

@Composable
private fun reasonLabel(reasonKey: String): String = stringResource(
    when (reasonKey) {
        SearchRanker.REASON_LAST -> R.string.search_reason_last
        SearchRanker.REASON_FREQUENT -> R.string.search_reason_frequent
        else -> R.string.search_reason_recent
    },
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchResultRow(
    modifier: Modifier = Modifier,
    title: String,
    iconSizeDp: Float = 36f,
    subtitle: String?,
    icon: @Composable (Modifier) -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon(Modifier.size(iconSizeDp.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = LocalLauncherShadow.current),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = palette.tertiary,
                    fontFamily = fonts.body,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}
