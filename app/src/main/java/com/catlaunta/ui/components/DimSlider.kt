package com.catlaunta.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.ui.theme.LocalLauncherPalette
import kotlin.math.roundToInt

/**
 * Wallpaper dim slider shared by the Visual Editor (Color tab) and the
 * long-press WidgetMenuSheet, so the dim can be tweaked without leaving Home.
 * Persists only when the drag finishes, like the original settings slider.
 */
@Composable
fun DimSlider(
    value: Float,
    onChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    var local by remember(value) { mutableFloatStateOf(value) }
    Column(modifier = modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.settings_dim),
                color = palette.text,
                fontSize = 15.5.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(local * 100).roundToInt()}%",
                color = palette.tertiary,
                fontSize = 13.sp,
            )
        }
        Slider(
            value = local,
            onValueChange = { local = it },
            valueRange = 0f..2f,
            onValueChangeFinished = { onChangeFinished(local) },
            colors = SliderDefaults.colors(
                thumbColor = palette.text,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.glass,
            ),
        )
    }
}
