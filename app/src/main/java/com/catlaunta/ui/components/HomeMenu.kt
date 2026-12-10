package com.catlaunta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.ui.theme.CatCream
import com.catlaunta.ui.theme.CatPixelFontFamily

/**
 * Small home menu (Fase 3 Paso 8): pixel font, cream on transparent, no card,
 * no background. Rows are separated by a hairline. Tap outside dismisses.
 * It only exists while invoked from the home long-press; nothing of it is
 * visible on the home itself.
 */
@Composable
fun HomeMenu(
    onEditFavourites: () -> Unit,
    onWidgets: () -> Unit,
    onWallpaper: () -> Unit,
    onSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .widthIn(max = 280.dp)
                .padding(start = 24.dp, bottom = 64.dp),
        ) {
            HomeMenuRow(R.string.edit_favourites, onEditFavourites)
            HomeMenuDivider()
            HomeMenuRow(R.string.widgets, onWidgets)
            HomeMenuDivider()
            HomeMenuRow(R.string.wallpaper, onWallpaper)
            HomeMenuDivider()
            HomeMenuRow(R.string.settings, onSettings)
        }
    }
}

@Composable
private fun HomeMenuRow(textRes: Int, onClick: () -> Unit) {
    BasicText(
        text = stringResource(textRes),
        style = TextStyle(
            color = CatCream,
            fontFamily = CatPixelFontFamily,
            fontSize = 26.sp,
        ),
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
    )
}

@Composable
private fun HomeMenuDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(CatCream.copy(alpha = 0.35f)),
    )
}
