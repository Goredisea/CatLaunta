package com.catlaunta.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.model.AppInfo
import com.catlaunta.ui.theme.LocalLauncherShadow
import com.catlaunta.ui.theme.LocalLauncherFonts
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
    iconSize: Dp = 38.dp,
    labelSize: TextUnit = 18.sp,
    notificationPreview: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val background by animateColorAsState(
        targetValue = if (pressed) palette.rowPressed else Color.Transparent,
        label = "rowPress",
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
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(iconSize),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = app.icon,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(20.dp))
        if (notificationPreview == null) {
            Text(
                text = app.label,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = labelSize,
                lineHeight = labelSize * 1.25f,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = LocalLauncherShadow.current),
                modifier = Modifier.weight(1f),
            )
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    color = palette.text,
                    fontFamily = fonts.body,
                    fontSize = labelSize,
                    lineHeight = labelSize * 1.25f,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                )
                Text(
                    text = notificationPreview,
                    color = palette.text.copy(alpha = 0.75f),
                    fontFamily = fonts.body,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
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
    val fonts = LocalLauncherFonts.current
    Text(
        text = letter,
        color = palette.tertiary,
        fontFamily = fonts.body,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.2.sp,
        style = TextStyle(shadow = LocalLauncherShadow.current),
        modifier = modifier.padding(top = 20.dp, bottom = 4.dp),
    )
}

/** Section label before the full alphabetical list. */
@Composable
fun AllAppsHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 30.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(),
            color = palette.tertiary,
            fontFamily = fonts.body,
            fontSize = 12.sp,
            letterSpacing = 1.4.sp,
            style = TextStyle(shadow = LocalLauncherShadow.current),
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
    val fonts = LocalLauncherFonts.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp),
    ) {
        Text(
            text = text,
            color = palette.tertiary,
            fontFamily = fonts.body,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            style = TextStyle(shadow = LocalLauncherShadow.current),
        )
    }
}
