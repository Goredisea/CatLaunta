package com.catlaunta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.ui.theme.CatCream
import com.catlaunta.ui.theme.CatPixelFontFamily

/** Solid dark background for SettingsActivity (Fase 3 exception: no wallpaper). */
val SettingsBackgroundColor = Color(0xFF0D0D0D)

/**
 * Provisional settings screen (Fase 3 Paso 8): launcher-default status plus a
 * "Set as default" action. The full settings list arrives in Paso 12, reading
 * the shared SettingsRepository.
 */
@Composable
fun SettingsScreen(
    isDefaultHome: Boolean,
    onSetAsDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SettingsBackgroundColor)
            .padding(24.dp),
    ) {
        BasicText(
            text = stringResource(
                if (isDefaultHome) R.string.default_launcher else R.string.not_default_launcher,
            ),
            style = TextStyle(
                color = CatCream,
                fontFamily = CatPixelFontFamily,
                fontSize = 28.sp,
            ),
        )
        BasicText(
            text = stringResource(R.string.set_as_default),
            style = TextStyle(
                color = CatCream,
                fontFamily = CatPixelFontFamily,
                fontSize = 26.sp,
            ),
            modifier = Modifier
                .clickable(onClick = onSetAsDefault)
                .padding(vertical = 20.dp),
        )
    }
}
