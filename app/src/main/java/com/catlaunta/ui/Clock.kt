package com.catlaunta.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.model.ClockStyle
import com.catlaunta.model.LauncherSettings
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette
import com.catlaunta.ui.theme.LocalLauncherShadow
import java.util.Date
import kotlinx.coroutines.delay

/**
 * The top of the home list: a large clock plus one compact date/battery line.
 * The header is deliberately clean — a short tap opens search, a double-tap
 * runs the configured gesture, and a long-press anywhere on it opens the
 * widget menu. It scrolls away with the rest of the list.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockHeader(
    settings: LauncherSettings,
    onClockTap: () -> Unit,
    onDateTap: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val textShadow = LocalLauncherShadow.current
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

    val subtitle = ClockFormatter.formatSubtitle(
        date = now,
        batteryPercent = batteryPercent.takeIf { it >= 0 },
        showDate = settings.showDate,
        showBattery = settings.showBattery,
    )

    val (clockSize, clockLine) = when (settings.clockStyle) {
        ClockStyle.PIXEL_8BIT -> 44.sp to 52.sp
        ClockStyle.PIXEL_LEGIBLE -> 44.sp to 50.sp
        ClockStyle.MINIMAL -> 54.sp to 60.sp
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(onLongPress, onDoubleTap) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onLongPress() },
                )
            },
    ) {
        if (settings.showClock) {
            Text(
                text = ClockFormatter.formatTime(now, use24Hour),
                color = palette.text,
                fontFamily = fonts.clock,
                fontSize = clockSize,
                lineHeight = clockLine,
                fontWeight = if (settings.clockStyle == ClockStyle.MINIMAL) {
                    FontWeight.Light
                } else {
                    FontWeight.Normal
                },
                maxLines = 1,
                overflow = TextOverflow.Clip,
                style = TextStyle(shadow = textShadow),
                modifier = Modifier.pointerInput(onClockTap) {
                    detectTapGestures(onTap = { onClockTap() })
                },
            )
        }
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                color = palette.secondary,
                fontFamily = fonts.body,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                maxLines = 1,
                style = TextStyle(shadow = textShadow),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
