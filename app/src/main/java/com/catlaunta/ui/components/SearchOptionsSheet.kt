package com.catlaunta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.model.LauncherSettings
import com.catlaunta.model.WebSearchEngine
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette
import com.catlaunta.ui.theme.LocalLauncherShadow

/**
 * Bottom sheet opened from the search pill's overflow button, matching the
 * reference capture: black sheet, pixel title, five dark cards with a pink
 * icon badge and pink switch on the right.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchOptionsSheet(
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onRequestContacts: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = Color.Black,
        contentColor = palette.text,
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.tertiary) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 26.dp),
        ) {
            Text(
                text = stringResource(R.string.search_options_title),
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(shadow = LocalLauncherShadow.current),
                modifier = Modifier.padding(bottom = 14.dp),
            )

            SearchOptionRow(
                title = stringResource(R.string.search_opt_web),
                subtitle = stringResource(
                    if (settings.webSearchEngine == WebSearchEngine.GOOGLE) {
                        R.string.search_engine_google
                    } else {
                        R.string.search_engine_duckduckgo
                    },
                ),
                glyph = { tint -> GlobeGlyphIcon(tint, Modifier.size(20.dp)) },
                checked = settings.webSuggestionsEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(webSuggestionsEnabled = enabled) }
                },
                onRowClick = {
                    onUpdateSettings {
                        it.copy(
                            webSearchEngine = if (it.webSearchEngine == WebSearchEngine.GOOGLE) {
                                WebSearchEngine.DUCKDUCKGO
                            } else {
                                WebSearchEngine.GOOGLE
                            },
                        )
                    }
                },
            )
            Spacer(Modifier.size(8.dp))
            SearchOptionRow(
                title = stringResource(R.string.search_opt_contacts),
                subtitle = stringResource(R.string.search_opt_contacts_sub),
                glyph = { tint -> PersonGlyphIcon(tint, Modifier.size(20.dp)) },
                checked = settings.contactsEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        onRequestContacts()
                    } else {
                        onUpdateSettings { it.copy(contactsEnabled = false) }
                    }
                },
            )
            Spacer(Modifier.size(8.dp))
            SearchOptionRow(
                title = stringResource(R.string.search_opt_smart),
                subtitle = stringResource(R.string.search_opt_smart_sub),
                glyph = { tint -> SparkleGlyphIcon(tint, Modifier.size(20.dp)) },
                checked = settings.smartSuggestionsEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(smartSuggestionsEnabled = enabled) }
                },
            )
            Spacer(Modifier.size(8.dp))
            SearchOptionRow(
                title = stringResource(R.string.search_opt_calculator),
                subtitle = stringResource(R.string.search_opt_calculator_sub),
                glyph = { tint -> CalculatorGlyphIcon(tint, Modifier.size(20.dp)) },
                checked = settings.calculatorEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(calculatorEnabled = enabled) }
                },
            )
            Spacer(Modifier.size(8.dp))
            SearchOptionRow(
                title = stringResource(R.string.search_opt_swipe_up),
                subtitle = stringResource(R.string.search_opt_swipe_up_sub),
                glyph = { tint -> SwipeUpGlyphIcon(tint, Modifier.size(20.dp)) },
                checked = settings.swipeUpAction == com.catlaunta.model.GestureAction.OPEN_SEARCH,
                onCheckedChange = { enabled ->
                    onUpdateSettings {
                        it.copy(
                            swipeUpAction = if (enabled) {
                                com.catlaunta.model.GestureAction.OPEN_SEARCH
                            } else {
                                com.catlaunta.model.GestureAction.NONE
                            },
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun SearchOptionRow(
    title: String,
    subtitle: String,
    glyph: @Composable (Color) -> Unit,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRowClick: (() -> Unit)? = null,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF232A3F))
            .then(if (onRowClick != null) Modifier.clickable(onClick = onRowClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.pinkAccent),
            contentAlignment = Alignment.Center,
        ) {
            glyph(Color(0xFF101522))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Medium,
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
