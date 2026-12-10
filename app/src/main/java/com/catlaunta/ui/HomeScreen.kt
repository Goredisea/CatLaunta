package com.catlaunta.ui

import android.appwidget.AppWidgetHost
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.model.AppInfo
import com.catlaunta.model.MusicState
import com.catlaunta.ui.components.AppIcon
import com.catlaunta.ui.components.AppWidgetHostView
import com.catlaunta.ui.components.MusicWidget
import com.catlaunta.ui.theme.CatCream
import com.catlaunta.ui.theme.CatPixelFontFamily

/**
 * Home screen (Paso 3 + 4 + 6 + 7, Fase 3 Paso 8): pixel clock on top, music
 * widget below it (hidden without an active session), third-party widgets,
 * then the short left-aligned favourites list. Only the first [maxFavorites]
 * stored favourites are shown; lowering the cap never deletes stored ones.
 *
 * Long-press anywhere on the home background opens the home menu (callback).
 * Stateless: everything arrives as parameters and callbacks.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    favouriteApps: List<AppInfo>,
    maxFavorites: Int,
    musicState: MusicState,
    onPlayPause: () -> Unit,
    onSkipToPrevious: () -> Unit,
    onSkipToNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    widgetIds: List<Int>,
    widgetHost: AppWidgetHost,
    onFavouriteClick: (AppInfo) -> Unit,
    onLongPressHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPressHome,
            )
            .padding(horizontal = 24.dp, vertical = 40.dp),
    ) {
        CatClock()

        Spacer(modifier = Modifier.height(20.dp))

        MusicWidget(
            state = musicState,
            onPlayPause = onPlayPause,
            onSkipToPrevious = onSkipToPrevious,
            onSkipToNext = onSkipToNext,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
        )

        widgetIds.forEach { widgetId ->
            Spacer(modifier = Modifier.height(16.dp))
            AppWidgetHostView(
                host = widgetHost,
                widgetId = widgetId,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        if (favouriteApps.isEmpty()) {
            BasicText(
                text = stringResource(R.string.add_favourite_hint),
                style = TextStyle(
                    color = CatCream,
                    fontFamily = CatPixelFontFamily,
                    fontSize = 20.sp,
                ),
                modifier = Modifier.alpha(0.6f),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                favouriteApps.take(maxFavorites).forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onFavouriteClick(app) },
                                onLongClick = onLongPressHome,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(
                            icon = app.icon,
                            packageName = app.packageName,
                            modifier = Modifier.size(52.dp),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        BasicText(
                            text = app.label,
                            style = TextStyle(
                                color = CatCream,
                                fontFamily = CatPixelFontFamily,
                                fontSize = 26.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
