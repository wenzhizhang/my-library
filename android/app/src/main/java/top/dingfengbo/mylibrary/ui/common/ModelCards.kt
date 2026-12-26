package top.dingfengbo.mylibrary.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.MediaUrls
import top.dingfengbo.mylibrary.theme.CardElevation
import top.dingfengbo.mylibrary.theme.GridMinCellWidth
import top.dingfengbo.mylibrary.theme.NumericTextStyle
import top.dingfengbo.mylibrary.theme.RowArtworkSize
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.theme.glassPalette

/** The icon panel that stands in for a book cover on catalog, collection and plan cards. */
@Composable
internal fun ModelArtwork(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    image: String? = null,
) {
    val palette = glassPalette()
    val shape = MaterialTheme.shapes.medium
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val artworkUrl = MediaUrls.image(image)
    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        primary.copy(alpha = if (palette.isDark) 0.30f else 0.14f),
                        secondary.copy(alpha = if (palette.isDark) 0.18f else 0.06f),
                    )
                )
            )
            .border(
                width = 1.dp,
                color = primary.copy(alpha = if (palette.isDark) 0.30f else 0.18f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (artworkUrl != null) {
            val inset = minOf(maxWidth, maxHeight) * 0.08f
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(inset),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(minOf(maxWidth, maxHeight) * 0.42f),
            )
        }
    }
}

@Composable
internal fun ModelRowCard(
    icon: ImageVector,
    title: String,
    detail: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    extras: (@Composable ColumnScope.() -> Unit)? = null,
    image: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(shape = MaterialTheme.shapes.large, tone = GlassTone.Regular, elevation = CardElevation)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModelArtwork(icon, Modifier.size(RowArtworkSize), image = image)
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            ModelCardText(title = title, detail = detail, compact = false, extras = extras)
        }
    }
}

@Composable
internal fun ModelGridCard(
    icon: ImageVector,
    title: String,
    detail: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    extras: (@Composable ColumnScope.() -> Unit)? = null,
    image: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(shape = MaterialTheme.shapes.large, tone = GlassTone.Regular, elevation = CardElevation)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(Spacing.sm),
    ) {
        ModelArtwork(icon, Modifier.fillMaxWidth().aspectRatio(1f), image = image)
        Spacer(Modifier.height(Spacing.sm))
        ModelCardText(title = title, detail = detail, compact = true, extras = extras)
    }
}

@Composable
private fun ColumnScope.ModelCardText(
    title: String,
    detail: String?,
    compact: Boolean,
    extras: (@Composable ColumnScope.() -> Unit)?,
) {
    Text(
        text = title,
        style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    extras?.invoke(this)
    if (!detail.isNullOrBlank()) {
        Text(
            text = detail,
            style =
                if (compact) MaterialTheme.typography.bodySmall
                else MaterialTheme.typography.labelSmall.merge(NumericTextStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The list/grid switch shared by the model pages, matching the book list's control row. */
@Composable
internal fun ModelViewToggle(
    grid: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    createLabel: String? = null,
    onCreate: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassFilterChip(selected = false, onClick = onToggle) {
            Text(
                text = stringResource(if (grid) R.string.books_view_list else R.string.books_view_grid),
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (createLabel != null && onCreate != null) {
            GlassFilterChip(selected = false, onClick = onCreate) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(Spacing.lg),
                )
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    text = createLabel,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** Tracks which rows already played their entrance, so scrolling back does not replay it. */
internal class ListRevealState {
    private val seen = mutableSetOf<Any>()
    private var lastClaimAt = 0L
    private var slot = 0

    fun claim(key: Any): Int {
        if (!seen.add(key)) return -1
        val now = System.nanoTime()
        if (now - lastClaimAt > RevealWaveGapNanos) slot = 0
        lastClaimAt = now
        return slot++
    }

    private companion object {
        const val RevealWaveGapNanos = 500_000_000L
    }
}

/** List-mode rows enter from the left, one after another in the order they are composed. */
@Composable
internal fun Modifier.listReveal(key: Any, state: ListRevealState): Modifier {
    val slot = remember(key) { state.claim(key) }
    val progress = remember(key) { Animatable(if (slot < 0) 1f else 0f) }
    LaunchedEffect(key, slot) {
        if (slot >= 0) {
            val delaySlot = slot.coerceAtMost(MaxRevealSlots)
            if (delaySlot > 0) delay(delaySlot * RevealStaggerMillis)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            )
        }
    }
    return graphicsLayer {
        translationX = -(1f - progress.value) * size.width
        alpha = 0.35f + 0.65f * progress.value
    }
}

private const val MaxRevealSlots = 12
private const val RevealStaggerMillis = 45L

/** The book list's grid geometry, reused so every model page has the same rhythm. */
@Composable
internal fun ModelGrid(
    grid: Boolean,
    state: LazyGridState,
    modifier: Modifier = Modifier,
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = if (grid) GridCells.Adaptive(minSize = GridMinCellWidth) else GridCells.Fixed(1),
        state = state,
        contentPadding = PaddingValues(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = modifier,
        content = content,
    )
}
