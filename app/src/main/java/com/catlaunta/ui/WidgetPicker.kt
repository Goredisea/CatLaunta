package com.catlaunta.ui

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.ui.theme.CatCream
import com.catlaunta.ui.theme.CatPixelFontFamily

/**
 * Simple widget picker (Paso 7): every installed provider, tap to add.
 * The bind/configure flow itself lives in LauncherScreen.
 */
@Composable
fun WidgetPicker(
    providers: List<AppWidgetProviderInfo>,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(24.dp),
        ) {
            BasicText(
                text = stringResource(R.string.pick_widget),
                style = TextStyle(
                    color = CatCream,
                    fontFamily = CatPixelFontFamily,
                    fontSize = 28.sp,
                ),
                modifier = Modifier.padding(bottom = 10.dp),
            )
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                itemsIndexed(
                    items = providers,
                    key = { index, provider -> "${provider.provider.flattenToString()}-$index" },
                ) { _, provider ->
                    val label = provider.loadLabel(context.packageManager)
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = CatCream,
                            fontFamily = CatPixelFontFamily,
                            fontSize = 24.sp,
                        ),
                        maxLines = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(provider) }
                            .padding(vertical = 10.dp),
                    )
                }
            }
            BasicText(
                text = stringResource(R.string.cancel),
                style = TextStyle(
                    color = CatCream,
                    fontFamily = CatPixelFontFamily,
                    fontSize = 22.sp,
                ),
                modifier = Modifier
                    .clickable(onClick = onDismiss)
                    .padding(top = 12.dp, bottom = 8.dp),
            )
        }
    }
}
