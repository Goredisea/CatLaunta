package com.catlaunta.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.catlaunta.data.CatLauntaPreferences
import com.catlaunta.model.AppInfo
import com.catlaunta.ui.components.AppIcon
import com.catlaunta.ui.theme.CatCream
import com.catlaunta.ui.theme.CatPixelFontFamily

private val HeaderStyle = TextStyle(
    color = CatCream,
    fontFamily = CatPixelFontFamily,
    fontSize = 20.sp,
)
private val RowStyle = TextStyle(
    color = CatCream,
    fontFamily = CatPixelFontFamily,
    fontSize = 24.sp,
)
private val SmallStyle = TextStyle(
    color = CatCream,
    fontFamily = CatPixelFontFamily,
    fontSize = 20.sp,
)

/**
 * Home edit mode (Paso 3 long-press on home + Paso 6/7 entry points):
 * reorder/remove favourites, add up to 8, manage widgets and re-ask for
 * notification access. Transparent, no cards: cream pixel text only.
 */
@Composable
fun EditHomeScreen(
    favouriteApps: List<AppInfo>,
    allApps: List<AppInfo>,
    widgetIds: List<Int>,
    onToggleFavourite: (AppInfo) -> Unit,
    onMoveFavourite: (app: AppInfo, direction: Int) -> Unit,
    onRemoveWidget: (widgetId: Int) -> Unit,
    onAddWidget: () -> Unit,
    onNotificationAccess: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val favouritePackages = favouriteApps.map { it.packageName }.toSet()
    val favouritesFull = favouriteApps.size >= CatLauntaPreferences.MAX_FAVOURITES

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = stringResource(R.string.edit_favourites),
                    style = TextStyle(
                        color = CatCream,
                        fontFamily = CatPixelFontFamily,
                        fontSize = 32.sp,
                    ),
                    modifier = Modifier.weight(1f),
                )
                BasicText(
                    text = stringResource(R.string.done),
                    style = RowStyle,
                    modifier = Modifier
                        .clickable(onClick = onDone)
                        .padding(12.dp),
                )
            }
        }

        item(key = "favourites-header") {
            BasicText(
                text = stringResource(R.string.edit_favourites),
                style = HeaderStyle,
                modifier = Modifier.alpha(0.65f).padding(top = 8.dp),
            )
        }
        if (favouritesFull) {
            item(key = "favourites-max") {
                BasicText(
                    text = stringResource(R.string.favourites_max),
                    style = SmallStyle,
                    modifier = Modifier.alpha(0.65f),
                )
            }
        }
        items(
            items = favouriteApps,
            key = { app -> "fav-${app.packageName}/${app.activityName}" },
        ) { app ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    icon = app.icon,
                    packageName = app.packageName,
                    modifier = Modifier.size(40.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                BasicText(
                    text = app.label,
                    style = RowStyle,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                EditAction(text = "▲", onClick = { onMoveFavourite(app, -1) })
                EditAction(text = "▼", onClick = { onMoveFavourite(app, 1) })
                EditAction(text = "✕", onClick = { onToggleFavourite(app) })
            }
        }

        item(key = "all-apps-header") {
            BasicText(
                text = stringResource(R.string.all_apps),
                style = HeaderStyle,
                modifier = Modifier.alpha(0.65f),
            )
        }
        items(
            items = allApps,
            key = { app -> "all-${app.packageName}/${app.activityName}" },
        ) { app ->
            val isFavourite = app.packageName in favouritePackages
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = isFavourite || !favouritesFull) {
                        onToggleFavourite(app)
                    }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    icon = app.icon,
                    packageName = app.packageName,
                    modifier = Modifier.size(40.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                BasicText(
                    text = app.label,
                    style = RowStyle,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).alpha(if (!isFavourite && favouritesFull) 0.4f else 1f),
                )
                BasicText(
                    text = if (isFavourite) "✓" else "+",
                    style = RowStyle,
                    modifier = Modifier.alpha(if (!isFavourite && favouritesFull) 0.4f else 1f),
                )
            }
        }

        item(key = "widgets-header") {
            BasicText(
                text = stringResource(R.string.widgets),
                style = HeaderStyle,
                modifier = Modifier.alpha(0.65f).padding(top = 20.dp),
            )
        }
        items(widgetIds, key = { widgetId -> "widget-$widgetId" }) { widgetId ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = stringResource(R.string.widgets) + " #" + widgetId,
                    style = RowStyle,
                    modifier = Modifier.weight(1f),
                )
                EditAction(text = "✕", onClick = { onRemoveWidget(widgetId) })
            }
        }
        item(key = "add-widget") {
            BasicText(
                text = stringResource(R.string.add_widget),
                style = RowStyle,
                modifier = Modifier
                    .clickable(onClick = onAddWidget)
                    .padding(vertical = 12.dp),
            )
        }

        item(key = "notification-access") {
            BasicText(
                text = stringResource(R.string.notification_access),
                style = RowStyle,
                modifier = Modifier
                    .clickable(onClick = onNotificationAccess)
                    .padding(top = 20.dp, bottom = 12.dp),
            )
        }
    }
}

@Composable
private fun EditAction(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text = text, style = RowStyle)
    }
}
