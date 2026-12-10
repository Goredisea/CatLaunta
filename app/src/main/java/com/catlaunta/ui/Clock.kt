package com.catlaunta.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.catlaunta.ui.theme.CatCream
import com.catlaunta.ui.theme.CatPixelFontFamily
import java.util.Date

/**
 * Home clock (Paso 4): big `HH:mm` on top, `EEE, MMM d  NN%` below it, cream
 * pixel font on the transparent wallpaper background.
 *
 * Updates every minute via a dynamically registered receiver for
 * ACTION_TIME_TICK (plus ACTION_TIME_CHANGED / DATE_CHANGED), and the battery
 * percentage via ACTION_BATTERY_CHANGED from the same receiver. The receiver
 * is unregistered when the clock leaves composition, so updates stop.
 */
@Composable
fun CatClock(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    var batteryPercent by remember { mutableIntStateOf(0) }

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
                    Intent.ACTION_DATE_CHANGED -> {
                        now = Date()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        // ACTION_BATTERY_CHANGED is sticky: registerReceiver returns its last
        // intent immediately, which seeds the initial percentage.
        val stickyBattery = context.registerReceiver(receiver, filter)
        if (stickyBattery?.action == Intent.ACTION_BATTERY_CHANGED) {
            batteryPercent = ClockFormatter.batteryPercent(
                level = stickyBattery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1),
                scale = stickyBattery.getIntExtra(BatteryManager.EXTRA_SCALE, -1),
            )
        }

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    Column(modifier = modifier) {
        BasicText(
            text = ClockFormatter.formatTime(now),
            style = TextStyle(
                color = CatCream,
                fontFamily = CatPixelFontFamily,
                fontSize = 60.sp,
                lineHeight = 60.sp,
            ),
        )
        BasicText(
            text = ClockFormatter.formatDateLine(now, batteryPercent),
            style = TextStyle(
                color = CatCream,
                fontFamily = CatPixelFontFamily,
                fontSize = 26.sp,
                lineHeight = 26.sp,
            ),
        )
    }
}
