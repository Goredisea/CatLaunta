package com.catlaunta.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.model.AppInfo
import com.catlaunta.model.Category
import com.catlaunta.ui.components.AppIcon
import com.catlaunta.ui.components.categoryIconRes
import com.catlaunta.ui.components.categoryLabelRes
import com.catlaunta.ui.theme.CatCream
import com.catlaunta.ui.theme.CatPixelFontFamily
import kotlinx.coroutines.launch

private data class CategorySection(
    val category: Category,
    val apps: List<AppInfo>,
    val startIndex: Int,
)

/**
 * Full app list (Paso 3): vertical scroll, grouped by category with small
 * headers, and a fixed right-hand rail with the 6 category icons instead of
 * Niagara's A–Z scrollbar. Tapping a rail icon animated-scrolls to its
 * section; the active (visible) section's icon is fully opaque, the rest dim.
 *
 * Tap launches the app; long-press opens the category picker (Paso 2 override).
 * Stateless: the caller owns selection results through [onCategorySelected].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppListScreen(
    apps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onCategorySelected: (AppInfo, Category) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sections = remember(apps) {
        var index = 0
        Category.entries.mapNotNull { category ->
            val sectionApps = apps.filter { it.category == category }
            if (sectionApps.isEmpty()) {
                null
            } else {
                val section = CategorySection(category, sectionApps, index)
                index += 1 + sectionApps.size // header + items
                section
            }
        }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }

    if (apps.isEmpty()) {
        Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
            BasicText(
                text = stringResource(R.string.loading_apps),
                style = TextStyle(
                    color = CatCream,
                    fontFamily = CatPixelFontFamily,
                    fontSize = 22.sp,
                ),
            )
        }
        return
    }

    val activeCategory = sections
        .lastOrNull { listState.firstVisibleItemIndex >= it.startIndex }
        ?.category

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 24.dp,
                top = 32.dp,
                end = 72.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            sections.forEach { section ->
                item(key = "header-${section.category.name}") {
                    BasicText(
                        text = stringResource(categoryLabelRes(section.category)),
                        style = TextStyle(
                            color = CatCream,
                            fontFamily = CatPixelFontFamily,
                            fontSize = 18.sp,
                        ),
                        modifier = Modifier
                            .alpha(0.65f)
                            .padding(top = 14.dp, bottom = 4.dp),
                    )
                }
                items(
                    items = section.apps,
                    key = { app -> "${app.packageName}/${app.activityName}" },
                ) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onAppClick(app) },
                                onLongClick = { menuApp = app },
                            )
                            .padding(vertical = 6.dp),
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
                            style = TextStyle(
                                color = CatCream,
                                fontFamily = CatPixelFontFamily,
                                fontSize = 24.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Fixed category rail on the right edge (instead of an A-Z scrollbar).
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(64.dp)
                .padding(end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Category.entries.forEach { category ->
                val section = sections.firstOrNull { it.category == category }
                val isActive = category == activeCategory
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clickable(enabled = section != null) {
                            section?.let { target ->
                                scope.launch { listState.animateScrollToItem(target.startIndex) }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(categoryIconRes(category)),
                        contentDescription = stringResource(categoryLabelRes(category)),
                        modifier = Modifier
                            .size(30.dp)
                            .alpha(if (isActive) 1f else if (section != null) 0.45f else 0.2f),
                    )
                }
            }
        }

        // Category picker for the long-pressed app (transparent overlay).
        menuApp?.let { app ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { menuApp = null },
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(24.dp),
                ) {
                    BasicText(
                        text = app.label,
                        style = TextStyle(
                            color = CatCream,
                            fontFamily = CatPixelFontFamily,
                            fontSize = 26.sp,
                        ),
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Category.entries.forEach { category ->
                        BasicText(
                            text = stringResource(categoryLabelRes(category)),
                            style = TextStyle(
                                color = CatCream,
                                fontFamily = CatPixelFontFamily,
                                fontSize = 24.sp,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onCategorySelected(app, category)
                                    menuApp = null
                                }
                                .padding(vertical = 10.dp),
                        )
                    }
                    BasicText(
                        text = stringResource(R.string.cancel),
                        style = TextStyle(
                            color = CatCream,
                            fontFamily = CatPixelFontFamily,
                            fontSize = 22.sp,
                        ),
                        modifier = Modifier
                            .alpha(0.65f)
                            .clickable { menuApp = null }
                            .padding(top = 12.dp, bottom = 10.dp),
                    )
                }
            }
        }
    }
}
