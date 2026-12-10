package com.catlaunta.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LocalContentColor
import com.catlaunta.model.LauncherSettings
import com.catlaunta.ui.theme.LocalLauncherPalette
import java.util.Date
import kotlinx.coroutines.delay

/**
 * The top of the home list: a large clock, date and battery, plus two small
 * actions that stay out of the way. It scrolls away with the rest of the list.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockHeader(
    settings: LauncherSettings,
    onSearch: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalLauncherPalette.current
    val use24Hour = settings.clock24h ?: DateFormat.is24HourFormat(context)

    var now by remember { mutableStateOf(Date()) }
    var batteryPercent by remember { mutableIntStateOf(-1) }

    // ACTION_TIME_TICK only arrives while the receiver is registered. This loop
    // also refreshes the clock immediately after returning from another app.
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(10_000)
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receivedContext: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> {
                        batteryPercent = ClockFormatter.batteryPercent(
                            level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
                            scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1),
                        )
                        now = Date()
                    }
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_DATE_CHANGED -> now = Date()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        val sticky = runCatching { context.registerReceiver(receiver, filter) }.getOrNull()
        if (sticky?.action == Intent.ACTION_BATTERY_CHANGED) {
            batteryPercent = ClockFormatter.batteryPercent(
                level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
                scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, -1),
            )
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    val shadow = Shadow(
        color = palette.shadow,
        offset = Offset(0f, 2f),
        blurRadius = 14f,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 26.dp, start = 2.dp, end = 0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSearch,
                        onLongClick = onMenu,
                    ),
            ) {
                if (settings.showClock) {
                    Text(
                        text = ClockFormatter.formatTime(now, use24Hour),
                        color = palette.text,
                        fontSize = 76.sp,
                        lineHeight = 78.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        style = TextStyle(shadow = shadow),
                    )
                }
                if (settings.showDate || (settings.showBattery && batteryPercent >= 0)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (settings.showDate) {
                            Text(
                                text = ClockFormatter.formatDate(now),
                                color = palette.secondary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.1.sp,
                                style = TextStyle(shadow = shadow),
                            )
                        }
                        if (settings.showBattery && batteryPercent >= 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BatteryGlyph(
                                    percent = batteryPercent,
                                    tint = palette.secondary,
                                    modifier = Modifier.size(width = 20.dp, height = 11.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "$batteryPercent%",
                                    color = palette.secondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    style = TextStyle(shadow = shadow),
                                )
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.Top) {
                HeaderGlyphButton(
                    onClick = onSearch,
                    contentDescription = "Search apps",
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(21.dp),
                        tint = palette.secondary,
                    )
                }
                HeaderGlyphButton(
                    onClick = onMenu,
                    contentDescription = "Launcher menu",
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = palette.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderGlyphButton(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .background(LocalLauncherPalette.current.glass, CircleShape),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun BatteryGlyph(
    percent: Int,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val fill = when {
        percent <= 15 -> Color(0xFFFF7A7A)
        percent <= 30 -> Color(0xFFFFD17A)
        else -> tint
    }
    Canvas(modifier) {
        val tipWidth = size.width * 0.07f
        val bodyWidth = size.width - tipWidth - 1f
        val stroke = size.height * 0.13f
        val radius = CornerRadius(size.height * 0.3f)
        drawRoundRect(
            color = tint.copy(alpha = 0.65f),
            topLeft = Offset(0f, 0f),
            size = Size(bodyWidth, size.height),
            cornerRadius = radius,
            style = Stroke(width = stroke),
        )
        val innerLeft = stroke
        val innerTop = stroke
        val innerWidth = (bodyWidth - stroke * 2f) * (percent / 100f)
        val innerHeight = size.height - stroke * 2f
        if (innerWidth > 0f) {
            drawRoundRect(
                color = fill,
                topLeft = Offset(innerLeft, innerTop),
                size = Size(innerWidth, innerHeight),
                cornerRadius = CornerRadius(size.height * 0.18f),
            )
        }
        drawRoundRect(
            color = tint.copy(alpha = 0.65f),
            topLeft = Offset(bodyWidth + 1f, size.height * 0.32f),
            size = Size(tipWidth, size.height * 0.36f),
            cornerRadius = CornerRadius(tipWidth * 0.5f),
        )
    }
}
