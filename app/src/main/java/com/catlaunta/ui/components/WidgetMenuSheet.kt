package com.catlaunta.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.model.LauncherSettings
import com.catlaunta.ui.theme.LocalLauncherPalette

private val SheetCardColor = Color(0xFF1B1E33)

/**
 * Long-press menu for the clock/top area, modelled on the reference widget
 * sheet: dark rounded sheet, card rows, two groups. The media/battery
 * switches and the dim slider apply immediately without leaving Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetMenuSheet(
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onClockStyle: () -> Unit,
    onMediaWidgetChange: (Boolean) -> Unit,
    onBatteryChange: (Boolean) -> Unit,
    onDimChangeFinished: (Float) -> Unit,
    onFavorites: () -> Unit,
    onSettings: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dimExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = palette.sheet,
        contentColor = palette.text,
        scrimColor = Color.Black.copy(alpha = 0.4f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.tertiary) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 26.dp),
        ) {
            Text(
                text = stringResource(R.string.widget_menu_title),
                color = palette.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 14.dp),
            )

            SheetRow(
                title = stringResource(R.string.widget_clock_style),
                leading = { tint -> ClockGlyphIcon(tint) },
                onClick = onClockStyle,
            ) { SheetChevron() }
            Spacer(Modifier.height(8.dp))
            SheetRow(
                title = stringResource(R.string.widget_show_media),
                leading = { tint ->
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                },
            ) {
                SheetSwitch(
                    checked = settings.showMediaWidget,
                    onCheckedChange = onMediaWidgetChange,
                )
            }
            Spacer(Modifier.height(8.dp))
            SheetRow(
                title = stringResource(R.string.widget_show_battery),
                leading = { tint -> BatteryGlyphIcon(tint) },
            ) {
                SheetSwitch(
                    checked = settings.showBattery,
                    onCheckedChange = onBatteryChange,
                )
            }
            Spacer(Modifier.height(8.dp))
            SheetRow(
                title = stringResource(R.string.widget_wallpaper_dim),
                leading = { tint -> DimGlyphIcon(tint) },
                onClick = { dimExpanded = !dimExpanded },
            ) { SheetChevron() }
            AnimatedVisibility(visible = dimExpanded) {
                DimSlider(
                    value = settings.dim,
                    onChangeFinished = onDimChangeFinished,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            SheetRow(
                title = stringResource(R.string.menu_favorites),
                leading = { tint ->
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                },
                onClick = onFavorites,
            ) { SheetChevron() }
            Spacer(Modifier.height(8.dp))
            SheetRow(
                title = stringResource(R.string.menu_settings),
                leading = { tint ->
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                },
                onClick = onSettings,
            ) { SheetChevron() }
        }
    }
}

@Composable
private fun SheetRow(
    title: String,
    leading: @Composable (Color) -> Unit,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SheetCardColor)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SheetIcon(leading)
        Text(
            text = title,
            color = palette.text,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
private fun SheetIcon(content: @Composable (Color) -> Unit) {
    val palette = LocalLauncherPalette.current
    Box(
        modifier = Modifier.padding(end = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        content(palette.secondary)
    }
}

@Composable
private fun SheetChevron() {
    val palette = LocalLauncherPalette.current
    Text(
        text = "›",
        color = palette.tertiary,
        fontSize = 22.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun SheetSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalLauncherPalette.current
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

@Composable
private fun BatteryGlyphIcon(tint: Color) {
    Canvas(Modifier.size(width = 24.dp, height = 16.dp)) {
        val tipWidth = size.width * 0.07f
        val bodyWidth = size.width - tipWidth - 1f
        val stroke = size.height * 0.13f
        val radius = CornerRadius(size.height * 0.3f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(0f, 0f),
            size = Size(bodyWidth, size.height),
            cornerRadius = radius,
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.65f),
            topLeft = Offset(stroke * 1.5f, stroke * 1.5f),
            size = Size((bodyWidth - stroke * 3f) * 0.65f, size.height - stroke * 3f),
            cornerRadius = CornerRadius(size.height * 0.18f),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(bodyWidth + 1f, size.height * 0.32f),
            size = Size(tipWidth, size.height * 0.36f),
            cornerRadius = CornerRadius(tipWidth * 0.5f),
        )
    }
}

@Composable
private fun DimGlyphIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = size.minDimension * 0.09f
        val radius = size.minDimension / 2f - stroke
        val center = this.center
        drawCircle(
            color = tint,
            radius = radius,
            center = center,
            style = Stroke(width = stroke),
        )
        drawArc(
            color = tint,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
        )
    }
}
