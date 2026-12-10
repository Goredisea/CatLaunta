package com.catlaunta.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.catlaunta.R
import com.catlaunta.model.AppInfo
import com.catlaunta.ui.components.AppIcon
import com.catlaunta.ui.theme.CatCream

/**
 * Paso 1 provisional home: a flat list of every launchable app.
 *
 * Deliberately minimal (spec: "aunque la UI sea provisional"): no favourites,
 * clock, categories, search or launch-on-tap yet; those arrive in Pasos 2–4.
 * Tapping a row does nothing in this step.
 */
@Composable
fun LauncherScreen(viewModel: LauncherViewModel) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    AppList(apps = apps, modifier = Modifier.fillMaxSize())
}

@Composable
private fun AppList(
    apps: List<AppInfo>,
    modifier: Modifier = Modifier,
) {
    if (apps.isEmpty()) {
        Box(modifier = modifier.padding(16.dp)) {
            BasicText(
                text = stringResource(R.string.loading_apps),
                style = TextStyle(color = CatCream, fontSize = 18.sp),
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(
            items = apps,
            key = { app -> "${app.packageName}/${app.activityName}" },
        ) { app ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    icon = app.icon,
                    packageName = app.packageName,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(modifier = Modifier.width(16.dp))
                BasicText(
                    text = app.label,
                    style = TextStyle(color = CatCream, fontSize = 18.sp),
                    maxLines = 1,
                )
            }
        }
    }
}
