package com.catlaunta.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.model.AppInfo
import com.catlaunta.ui.theme.LocalLauncherPalette

/**
 * One Niagara-style row: icon, single-line name, generous touch target. The
 * pressed state is a soft translucent surface instead of a ripple.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    app: AppInfo,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 40.dp,
    labelSize: TextUnit = 17.sp,
    iconTint: Color? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = LocalLauncherPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val background by animateColorAsState(
        targetValue = if (pressed) palette.rowPressed else Color.Transparent,
        label = "rowPress",
    )
    val shadow = Shadow(
        color = palette.shadow,
        offset = androidx.compose.ui.geometry.Offset(0f, 1.5f),
        blurRadius = if (palette.isLight) 10f else 12f,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            colorFilter = iconTint?.let { ColorFilter.tint(it) },
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = app.label,
            color = palette.text,
            fontSize = labelSize,
            lineHeight = labelSize * 1.25f,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(shadow = shadow),
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke(this)
    }
}

/** Small, quiet section label used between alphabetical groups. */
@Composable
fun LetterHeader(
    letter: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    Text(
        text = letter,
        color = palette.tertiary,
        fontSize = 12.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        style = TextStyle(
            shadow = Shadow(
                color = palette.shadow,
                offset = androidx.compose.ui.geometry.Offset(0f, 1f),
                blurRadius = 8f,
            ),
        ),
        modifier = modifier.padding(start = 12.dp, top = 20.dp, bottom = 4.dp),
    )
}

/** Section label before the full alphabetical list. */
@Composable
fun AllAppsHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 30.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(),
            color = palette.tertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            style = TextStyle(
                shadow = Shadow(
                    color = palette.shadow,
                    offset = androidx.compose.ui.geometry.Offset(0f, 1f),
                    blurRadius = 8f,
                ),
            ),
        )
    }
}

/** Empty-state hint shown where favorites would be. */
@Composable
fun FavoritesHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 6.dp, bottom = 8.dp),
    ) {
        Text(
            text = text,
            color = palette.tertiary,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            style = TextStyle(
                shadow = Shadow(
                    color = palette.shadow,
                    offset = androidx.compose.ui.geometry.Offset(0f, 1f),
                    blurRadius = 8f,
                ),
            ),
        )
    }
}
