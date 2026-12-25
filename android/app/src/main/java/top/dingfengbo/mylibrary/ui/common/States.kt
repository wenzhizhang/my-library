package top.dingfengbo.mylibrary.ui.common

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.theme.Spacing

/**
 * Loading, empty and error, in one place.
 *
 * Skeletons copy the shape of the content they stand in for, and the empty/error panels are strong
 * glass cards so the message stays readable over the aurora or the reader's chosen picture.
 */

/** Tells a screen reader that content is on its way. */
@Composable
private fun Modifier.skeletonSemantics(): Modifier {
  val label = stringResource(R.string.common_loading)
  return semantics(mergeDescendants = true) {
    contentDescription = label
    liveRegion = LiveRegionMode.Polite
  }
}

/** A single shimmering placeholder block. */
@Composable
fun SkeletonBlock(
  modifier: Modifier = Modifier,
  corner: Int = 10,
) {
  val transition = rememberInfiniteTransition(label = "skeleton")
  val alpha by
    transition.animateFloat(
      initialValue = 0.35f,
      targetValue = 0.7f,
      animationSpec =
        infiniteRepeatable(tween(durationMillis = 900), repeatMode = RepeatMode.Reverse),
      label = "skeleton-alpha",
    )
  Box(
    modifier
      .clip(RoundedCornerShape(corner.dp))
      .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha * 0.16f))
  )
}

/**
 * The book list's shape while the first page loads: a cover block, a title line, a meta line. Sized
 * to match the real rows so nothing moves when the data lands.
 */
@Composable
fun BookListSkeleton(modifier: Modifier = Modifier, rows: Int = 6) {
  Column(
    modifier.fillMaxWidth().skeletonSemantics().padding(horizontal = Spacing.lg, vertical = Spacing.sm),
    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
  ) {
    repeat(rows) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .glassSurface(shape = MaterialTheme.shapes.large, tone = GlassTone.Regular, elevation = 4.dp)
          .padding(horizontal = Spacing.md, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SkeletonBlock(Modifier.size(56.dp), corner = 10)
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
          SkeletonBlock(Modifier.fillMaxWidth(0.72f).height(16.dp))
          SkeletonBlock(Modifier.fillMaxWidth(0.42f).height(12.dp))
        }
      }
    }
  }
}

/** A detail or form screen's shape while the record loads: a header block plus a few field rows. */
@Composable
fun DetailSkeleton(modifier: Modifier = Modifier, rows: Int = 5) {
  Column(
    modifier.fillMaxWidth().skeletonSemantics().padding(Spacing.lg),
    verticalArrangement = Arrangement.spacedBy(Spacing.md),
  ) {
    GlassCard(
      modifier = Modifier.fillMaxWidth(),
      tone = GlassTone.Regular,
      contentPadding = PaddingValues(Spacing.lg),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        SkeletonBlock(Modifier.size(88.dp), corner = 14)
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
          SkeletonBlock(Modifier.fillMaxWidth(0.8f).height(22.dp))
          SkeletonBlock(Modifier.fillMaxWidth(0.5f).height(14.dp))
        }
      }
    }
    repeat(rows) {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        tone = GlassTone.Regular,
        elevation = 4.dp,
        contentPadding = PaddingValues(Spacing.md),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
          SkeletonBlock(Modifier.fillMaxWidth(0.3f).height(11.dp))
          SkeletonBlock(Modifier.fillMaxWidth(0.85f).height(16.dp))
        }
      }
    }
  }
}

/**
 * The backing every state message sits on: a strong glass card so words stay readable anywhere.
 * It sizes to its content and never takes a height of its own, because callers put states inside
 * lazy list items.
 */
@Composable
private fun StateSurface(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Spacer(Modifier.height(Spacing.xl))
    GlassCard(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.extraLarge,
      tone = GlassTone.Strong,
      elevation = 16.dp,
      contentPadding = PaddingValues(horizontal = Spacing.xxl, vertical = Spacing.xxl),
    ) {
      Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        content = content,
      )
    }
  }
}

@Composable
private fun StateIcon(
  icon: ImageVector,
  tint: Color,
  containerSize: Dp,
  iconSize: Dp,
) {
  Box(
    modifier = Modifier
      .size(containerSize)
      .glassSurface(shape = CircleShape, tone = GlassTone.Soft, elevation = 0.dp),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(iconSize),
    )
  }
}

/** "Nothing here" with a way out. */
@Composable
fun EmptyState(
  icon: ImageVector,
  title: String,
  hint: String? = null,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  StateSurface(modifier) {
    StateIcon(
      icon = icon,
      tint = MaterialTheme.colorScheme.primary,
      containerSize = 64.dp,
      iconSize = 32.dp,
    )
    Spacer(Modifier.height(Spacing.xs))
    Text(
      title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    if (!hint.isNullOrBlank()) {
      Text(
        hint,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
    if (actionLabel != null && onAction != null) {
      Spacer(Modifier.height(Spacing.xs))
      GlassButton(onClick = onAction) { Text(actionLabel) }
    }
  }
}

/** A failure the reader can act on. */
@Composable
fun ErrorState(
  message: String,
  detail: String? = null,
  onRetry: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  StateSurface(modifier) {
    StateIcon(
      icon = Icons.Default.Warning,
      tint = MaterialTheme.colorScheme.error,
      containerSize = 60.dp,
      iconSize = 28.dp,
    )
    Text(
      message,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
    if (!detail.isNullOrBlank()) {
      Text(
        detail,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
    if (onRetry != null) {
      Spacer(Modifier.height(Spacing.xs))
      GlassOutlinedButton(onClick = onRetry) { Text(stringResource(R.string.error_retry)) }
    }
  }
}
