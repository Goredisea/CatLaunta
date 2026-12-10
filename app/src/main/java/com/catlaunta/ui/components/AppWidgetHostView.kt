package com.catlaunta.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.catlaunta.R
import com.catlaunta.ui.theme.CatCream
import com.catlaunta.ui.theme.CatPixelFontFamily

/**
 * One third-party widget on the home screen (Paso 7), hosted via AndroidView.
 * Third-party widgets keep their own colours (the one exception to the
 * single-colour rule, per the spec).
 */
@Composable
fun AppWidgetHostView(
    host: AppWidgetHost,
    widgetId: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val providerInfo = remember(widgetId) {
        AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId)
    }

    if (providerInfo == null) {
        BasicText(
            text = stringResource(R.string.widget_unavailable),
            style = TextStyle(
                color = CatCream,
                fontFamily = CatPixelFontFamily,
                fontSize = 20.sp,
            ),
            modifier = modifier,
        )
        return
    }

    val heightDp = providerInfo.minHeight.takeIf { it > 0 } ?: 120
    AndroidView(
        factory = { factoryContext -> host.createView(factoryContext, widgetId, providerInfo) },
        modifier = modifier.height(heightDp.dp),
    )
}
