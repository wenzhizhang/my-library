package top.dingfengbo.mylibrary.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Every top bar in the app, so its height, its material and its alignment are decided once.
 *
 * The bar is a floating glass capsule rather than an edge-to-edge strip: the aurora stays visible
 * around it, and content scrolling below slides beneath the capsule's shadow instead of a flat fill.
 */
val AppBarHeight = 56.dp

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
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppBarHeight)
                .glassSurface(
                    shape = RoundedCornerShape(28.dp),
                    tone = GlassTone.Strong,
                    elevation = 12.dp,
                )
                .padding(start = if (navigationIcon == null) 18.dp else 2.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                navigationIcon?.invoke()
                ProvideTextStyle(MaterialTheme.typography.titleLarge) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = if (navigationIcon == null) 0.dp else 2.dp),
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
