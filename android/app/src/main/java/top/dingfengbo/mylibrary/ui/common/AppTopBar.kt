package top.dingfengbo.mylibrary.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.theme.Spacing

/**
 * Every top bar in the app, so its height, its material and its alignment are decided once.
 *
 * The bar floats directly over the aurora: the title is plain text, and the page content scrolls
 * beneath it instead of being boxed by a glass capsule.
 */
val AppBarHeight = 56.dp

private val BackButtonSize = 48.dp
private val BackIconSize = 30.dp

@Composable
fun AppTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = Spacing.md, vertical = Spacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppBarHeight)
                .padding(start = if (navigationIcon == null) Spacing.lg else 0.dp, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                navigationIcon?.invoke()
                ProvideTextStyle(MaterialTheme.typography.titleLarge) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = if (navigationIcon == null) 0.dp else Spacing.xs),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        title()
                    }
                }
                actions()
            }
        }
    }
}

/** A borderless back chevron: only the glyph, with a full-size touch target around it. */
@Composable
fun AppBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.common_back),
) {
    Box(
        modifier = modifier
            .size(BackButtonSize)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = contentDescription,
            modifier = Modifier.size(BackIconSize),
        )
    }
}
