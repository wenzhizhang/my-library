package top.dingfengbo.mylibrary.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil3.compose.AsyncImage
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.theme.GlassPalette
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.theme.glassPalette

/** How opaque a glass surface should read. Mirrors the web's regular / strong / soft / input tokens. */
enum class GlassTone { Regular, Strong, Soft, Field }

/**
 * The one glass material: translucent diagonal fill, bright specular border, coloured soft shadow.
 *
 * Compose can only blur a node's own content, not what is painted behind it. The frosted look is
 * therefore assembled from the aurora backdrop and these three layers, which keeps text legible on
 * every screen without paying for a RenderEffect on a full-size backdrop per card.
 */
@Composable
fun Modifier.glassSurface(
  shape: Shape = MaterialTheme.shapes.large,
  tone: GlassTone = GlassTone.Regular,
  elevation: Dp = 12.dp,
  tint: Color = Color.Unspecified,
  borderColor: Color? = null,
  solidity: Float = 0f,
): Modifier {
  val palette = glassPalette()
  val top =
    when (tone) {
      GlassTone.Regular -> palette.fillTop
      GlassTone.Strong -> palette.fillStrongTop
      GlassTone.Soft -> palette.fillSoft
      GlassTone.Field -> palette.fillField
    }
  val bottom =
    when (tone) {
      GlassTone.Regular -> palette.fillBottom
      GlassTone.Strong -> palette.fillStrongBottom
      GlassTone.Soft -> palette.fillSoft.copy(alpha = palette.fillSoft.alpha * 0.55f)
      GlassTone.Field -> palette.fillField.copy(alpha = palette.fillField.alpha * 0.82f)
    }
  val extra = solidity.coerceIn(0f, 1f)
  fun Color.solidified() = copy(alpha = alpha + (1f - alpha) * extra)
  val fill =
    Brush.linearGradient(
      listOf(top.solidified(), bottom.solidified()),
      start = Offset.Zero,
      end = Offset.Infinite,
    )
  val border =
    if (borderColor != null) {
      SolidColor(borderColor)
    } else {
      Brush.linearGradient(
        listOf(
          palette.borderBright,
          palette.borderSoft,
          palette.borderBright.copy(alpha = palette.borderBright.alpha * 0.6f),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
      )
    }
  val shadowAlpha = if (palette.isDark) 0.4f else 0.22f
  return this
    .shadow(
      elevation = elevation,
      shape = shape,
      clip = false,
      ambientColor = palette.shadow.copy(alpha = shadowAlpha),
      spotColor = palette.shadow.copy(alpha = shadowAlpha),
    )
    .clip(shape)
    .background(fill, shape)
    .then(if (tint != Color.Unspecified) Modifier.background(tint, shape) else Modifier)
    .border(1.dp, border, shape)
}

private fun liquidGlassAccentBodyColors(palette: GlassPalette): List<Color> =
  listOf(
    palette.accentStart.copy(alpha = 0.74f),
    palette.accentMid.copy(alpha = 0.68f),
    palette.accentEnd.copy(alpha = 0.76f),
  )

internal fun liquidGlassBodyColors(palette: GlassPalette, accent: Boolean): List<Color> =
  if (accent) {
    liquidGlassAccentBodyColors(palette)
  } else {
    listOf(palette.fillTop, palette.fillBottom)
  }

internal fun liquidGlassBodyColors(palette: GlassPalette, accent: Float): List<Color> {
  val amount = accent.coerceIn(0f, 1f)
  if (amount <= 0f) return listOf(palette.fillTop, palette.fillBottom)
  if (amount >= 1f) return liquidGlassAccentBodyColors(palette)
  val clear =
    listOf(palette.fillTop, lerp(palette.fillTop, palette.fillBottom, 0.5f), palette.fillBottom)
  return clear.zip(liquidGlassAccentBodyColors(palette)) { from, to -> lerp(from, to, amount) }
}

internal fun liquidGlassRimColors(accent: Boolean): List<Color> =
  listOf(
    Color.White.copy(alpha = if (accent) 0.78f else 0.88f),
    Color.White.copy(alpha = 0.22f),
    Color.White.copy(alpha = if (accent) 0.5f else 0.42f),
  )

internal fun liquidGlassRimColors(accent: Float): List<Color> {
  val amount = accent.coerceIn(0f, 1f)
  return listOf(
    Color.White.copy(alpha = 0.88f + (0.78f - 0.88f) * amount),
    Color.White.copy(alpha = 0.22f),
    Color.White.copy(alpha = 0.42f + (0.5f - 0.42f) * amount),
  )
}

internal fun liquidAccentGradient(palette: GlassPalette): Brush =
  Brush.linearGradient(
    listOf(
      palette.accentStart.copy(alpha = 0.78f),
      palette.accentMid.copy(alpha = 0.72f),
      palette.accentEnd.copy(alpha = 0.78f),
    ),
    start = Offset.Zero,
    end = Offset.Infinite,
  )

internal fun DrawScope.drawLiquidGlassGloss(bounds: Rect, palette: GlassPalette, accent: Boolean) {
  drawLiquidGlassGloss(bounds, palette, if (accent) 1f else 0f)
}

internal fun DrawScope.drawLiquidGlassGloss(bounds: Rect, palette: GlassPalette, accent: Float) {
  if (bounds.width <= 0f || bounds.height <= 0f) return
  val amount = accent.coerceIn(0f, 1f)
  val maxDimension = maxOf(bounds.width, bounds.height)
  drawRect(
    brush =
      Brush.radialGradient(
        colors =
          listOf(
            Color.White.copy(alpha = 0.5f + (0.42f - 0.5f) * amount),
            Color.Transparent,
          ),
        center = Offset(bounds.left + bounds.width * 0.28f, bounds.top + bounds.height * 0.04f),
        radius = maxDimension * 0.78f,
      ),
    topLeft = bounds.topLeft,
    size = bounds.size,
  )
  drawRect(
    brush =
      Brush.radialGradient(
        colors =
          listOf(
            lerp(palette.accentMid, palette.accentStart, amount)
              .copy(alpha = if (palette.isDark) 0.28f else 0.14f),
            Color.Transparent,
          ),
        center = Offset(bounds.left + bounds.width * 0.86f, bounds.top + bounds.height * 0.94f),
        radius = maxDimension * 0.8f,
      ),
    topLeft = bounds.topLeft,
    size = bounds.size,
  )
  drawRect(
    brush =
      Brush.verticalGradient(
        colors =
          listOf(
            Color.White.copy(alpha = 0.24f + (0.18f - 0.24f) * amount),
            Color.Transparent,
          ),
        startY = bounds.top,
        endY = bounds.top + bounds.height * 0.62f,
      ),
    topLeft = bounds.topLeft,
    size = bounds.size,
  )
}

/**
 * Liquid-glass button body: a translucent pill with a bright top-left bloom, a coloured refraction
 * at the bottom-right, a glossy top sheen and a specular rim. [accent] turns it into a tinted drop
 * for the selected tab or the primary action; otherwise it stays clear glass.
 */
@Composable
fun Modifier.liquidGlassSurface(
  shape: Shape = CircleShape,
  accent: Boolean = false,
  elevation: Dp = 10.dp,
): Modifier {
  val palette = glassPalette()
  val glow = if (accent) palette.accentGlow else palette.shadow
  val glowAlpha = if (accent) 0.46f else if (palette.isDark) 0.34f else 0.18f
  val body = liquidGlassBodyColors(palette, accent)
  val rim = Brush.linearGradient(liquidGlassRimColors(accent), start = Offset.Zero, end = Offset.Infinite)
  return this
    .shadow(
      elevation = elevation,
      shape = shape,
      clip = false,
      ambientColor = glow.copy(alpha = glowAlpha),
      spotColor = glow.copy(alpha = glowAlpha),
    )
    .clip(shape)
    .drawBehind {
      val bounds = Rect(Offset.Zero, size)
      drawRect(brush = Brush.linearGradient(body, start = Offset.Zero, end = Offset(size.width, size.height)))
      drawLiquidGlassGloss(bounds, palette, accent)
    }
    .border(1.dp, rim, shape)
}

/** Rounded glass panel with standard inner padding. */
@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = MaterialTheme.shapes.large,
  tone: GlassTone = GlassTone.Regular,
  elevation: Dp = 12.dp,
  tint: Color = Color.Unspecified,
  contentPadding: PaddingValues = PaddingValues(Spacing.lg),
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val base = modifier.glassSurface(shape = shape, tone = tone, elevation = elevation, tint = tint)
  Column(
    modifier = (if (onClick != null) base.clickable(onClick = onClick) else base).padding(contentPadding),
    content = content,
  )
}

/** Gradient call-to-action used for the one primary action on a screen. */
enum class GlassButtonTone { Primary, Danger }

@Composable
fun GlassButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  tone: GlassButtonTone = GlassButtonTone.Primary,
  content: @Composable RowScope.() -> Unit,
) {
  val palette = glassPalette()
  val shape = CircleShape
  val glow = if (tone == GlassButtonTone.Danger) palette.dangerStart else palette.accentGlow
  val gradient =
    if (tone == GlassButtonTone.Danger) {
      Brush.linearGradient(
        listOf(palette.dangerStart.copy(alpha = 0.88f), palette.dangerEnd.copy(alpha = 0.88f)),
        start = Offset.Zero,
        end = Offset.Infinite,
      )
    } else {
      liquidAccentGradient(palette)
    }
  val disabledFill =
    Brush.linearGradient(
      listOf(
        if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFB7C3D6).copy(alpha = 0.35f),
        if (palette.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFB7C3D6).copy(alpha = 0.22f),
      )
    )
  Row(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .shadow(
          elevation = if (enabled) 14.dp else 0.dp,
          shape = shape,
          ambientColor = glow.copy(alpha = 0.42f),
          spotColor = glow.copy(alpha = 0.42f),
        )
        .clip(shape)
        .background(if (enabled) gradient else disabledFill, shape)
        .border(
          1.dp,
          Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.10f))),
          shape,
        )
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    GlassButtonLabels(
      color = if (enabled) palette.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
      content = content,
    )
  }
}

/** Soft glass button for secondary actions (archive, cancel, pickers). */
@Composable
fun GlassOutlinedButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  contentColor: Color = MaterialTheme.colorScheme.primary,
  content: @Composable RowScope.() -> Unit,
) {
  val effectiveColor = if (enabled) contentColor else contentColor.copy(alpha = 0.45f)
  Row(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .glassSurface(
          shape = CircleShape,
          tone = GlassTone.Soft,
          elevation = 0.dp,
          borderColor = contentColor.copy(alpha = if (enabled) 0.32f else 0.14f),
        )
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    GlassButtonLabels(color = effectiveColor, content = content)
  }
}

@Composable
private fun RowScope.GlassButtonLabels(
  color: Color,
  content: @Composable RowScope.() -> Unit,
) {
  CompositionLocalProvider(LocalContentColor provides color) {
    ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)) {
      content()
    }
  }
}

/** Small accent spinner matching the liquid-glass material. */
@Composable
fun GlassSpinner(
  modifier: Modifier = Modifier,
  strokeWidth: Dp = 2.dp,
  color: Color = Color.Unspecified,
) {
  val palette = glassPalette()
  val tint = if (color == Color.Unspecified) palette.accentMid else color
  val transition = rememberInfiniteTransition(label = "glass-spinner")
  val angle by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
      label = "glass-spinner-angle",
    )
  Canvas(modifier) {
    val stroke = strokeWidth.toPx()
    val inset = stroke / 2f
    val arcSize = Size((size.width - stroke).coerceAtLeast(0f), (size.height - stroke).coerceAtLeast(0f))
    rotate(angle) {
      drawArc(
        brush =
          Brush.sweepGradient(
            listOf(
              tint.copy(alpha = 0.12f),
              tint.copy(alpha = 0.45f),
              tint,
              tint.copy(alpha = 0.12f),
            ),
            center = center,
          ),
        startAngle = 0f,
        sweepAngle = 280f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round),
      )
    }
  }
}

/** Circular / square glass hit target for standalone icon actions. */
@Composable
fun GlassIconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  size: Dp = 42.dp,
  content: @Composable () -> Unit,
) {
  val palette = glassPalette()
  Box(
    modifier =
      modifier
        .size(size)
        .glassSurface(shape = CircleShape, tone = GlassTone.Soft, elevation = 0.dp)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    CompositionLocalProvider(
      LocalContentColor provides
        if (enabled) MaterialTheme.colorScheme.onSurface else palette.borderBright
    ) {
      content()
    }
  }
}

/** A borderless icon button for top bars and dialog headers: glyph only, full touch target. */
@Composable
fun BorderlessIconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  size: Dp = 48.dp,
  content: @Composable () -> Unit,
) {
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    CompositionLocalProvider(
      LocalContentColor provides
        if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    ) {
      content()
    }
  }
}

/**
 * Glass input. Mirrors the Material text field's contract (single/multi line, error, supporting
 * text, leading/trailing icons) but draws its own rounded glass shell, focus glow and label.
 */
@Composable
fun GlassTextField(
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  label: String? = null,
  placeholder: String? = null,
  singleLine: Boolean = true,
  minLines: Int = 1,
  maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  isError: Boolean = false,
  textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  supportingText: (@Composable () -> Unit)? = null,
  shape: Shape = RoundedCornerShape(12.dp),
  solidity: Float = 0f,
) {
  val palette = glassPalette()
  val interactionSource = remember { MutableInteractionSource() }
  val focused by interactionSource.collectIsFocusedAsState()
  val accent = MaterialTheme.colorScheme.primary
  val borderColor =
    when {
      isError -> MaterialTheme.colorScheme.error
      focused -> accent.copy(alpha = 0.62f)
      else -> null
    }
  Column(modifier) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = 56.dp)
          .glassSurface(
            shape = shape,
            tone = GlassTone.Field,
            elevation = if (focused) 6.dp else 0.dp,
            borderColor = borderColor,
            solidity = solidity,
          )
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      leadingIcon?.let { icon ->
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
          Box(Modifier.padding(end = 10.dp), contentAlignment = Alignment.Center) { icon() }
        }
      }
      Column(Modifier.weight(1f)) {
        if (label != null) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color =
              when {
                isError -> MaterialTheme.colorScheme.error
                focused -> accent
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
            modifier = Modifier.padding(bottom = 2.dp),
          )
        }
        BasicTextField(
          value = value,
          onValueChange = onValueChange,
          modifier = Modifier.fillMaxWidth(),
          enabled = enabled,
          readOnly = readOnly,
          singleLine = singleLine,
          minLines = minLines,
          maxLines = maxLines,
          textStyle =
            textStyle.copy(
              color =
                if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            ),
          cursorBrush = SolidColor(accent),
          visualTransformation = visualTransformation,
          keyboardOptions = keyboardOptions,
          keyboardActions = keyboardActions,
          interactionSource = interactionSource,
          decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
              if (value.isEmpty() && placeholder != null) {
                Text(
                  text = placeholder,
                  style = textStyle,
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                  maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              innerTextField()
            }
          },
        )
      }
      trailingIcon?.let { icon ->
        Box(Modifier.padding(start = 6.dp), contentAlignment = Alignment.Center) { icon() }
      }
    }
    if (supportingText != null) {
      CompositionLocalProvider(
        LocalContentColor provides
          if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
      ) {
        ProvideTextStyle(MaterialTheme.typography.bodySmall) {
          Box(Modifier.padding(start = 14.dp, top = 4.dp)) { supportingText() }
        }
      }
    }
  }
}

private fun <T> List<T>.indexOfOrFirst(selected: T): Int = indexOf(selected).coerceAtLeast(0)

@Composable
private fun <T> GlassTabLabel(
  option: T,
  selected: Boolean,
  color: Color,
  style: TextStyle,
  label: @Composable (T) -> String,
  modifier: Modifier = Modifier,
  horizontalArrangement: Arrangement.Horizontal = Arrangement.Center,
  fillText: Boolean = false,
  trailing: (@Composable (T) -> Unit)? = null,
) {
  CompositionLocalProvider(LocalContentColor provides color) {
    Row(
      modifier = modifier,
      horizontalArrangement = horizontalArrangement,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label(option),
        style = style,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = if (fillText) Modifier.weight(1f, fill = false) else Modifier,
      )
      trailing?.invoke(option)
    }
  }
}

private const val SegmentFlowMillis = 300

/** Row of independent liquid-glass pills that replaces Material's segmented buttons. */
@Composable
fun <T> GlassSegmentedControl(
  options: List<T>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  label: @Composable (T) -> String,
  onReselect: ((T) -> Unit)? = null,
  trailing: (@Composable (T) -> Unit)? = null,
) {
  val palette = glassPalette()
  val gap = 8.dp
  val flow = rememberLiquidFlow(durationMillis = SegmentFlowMillis, current = selected, onCommit = onSelect)
  val activeFlow = flow.flow
  val flowValue = flow.progress
  val flowing = flow.flowing
  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val rowWidth = maxWidth
    val count = options.size
    val segmentWidth = if (count > 0) (rowWidth - gap * (count - 1).toFloat()) / count else 0.dp
    Box(Modifier.fillMaxWidth()) {
      Box(Modifier.matchParentSize()) {
        options.forEachIndexed { index, option ->
          if (!flowing && option == selected) return@forEachIndexed
          Box(
            modifier =
              Modifier
                .align(Alignment.CenterStart)
                .offset(x = (segmentWidth + gap) * index.toFloat())
                .width(segmentWidth)
                .fillMaxHeight()
                .liquidGlassSurface(shape = CircleShape, accent = false, elevation = 8.dp)
          )
        }
        if (activeFlow != null) {
          val fromIndex = options.indexOf(activeFlow.from)
          val toIndex = options.indexOf(activeFlow.to)
          if (fromIndex >= 0 && toIndex >= 0) {
            val fromCenter = (segmentWidth + gap) * fromIndex.toFloat() + segmentWidth / 2
            val toCenter = (segmentWidth + gap) * toIndex.toFloat() + segmentWidth / 2
            LiquidPillFlowBackdrop(
              fromX = fromCenter - rowWidth / 2,
              toX = toCenter - rowWidth / 2,
              pillWidth = segmentWidth,
              progress = flowValue,
              modifier = Modifier.matchParentSize(),
            )
          }
        } else {
          val selectedIndex = options.indexOf(selected)
          if (selectedIndex >= 0) {
            Box(
              modifier =
                Modifier
                  .align(Alignment.CenterStart)
                  .offset(x = (segmentWidth + gap) * selectedIndex.toFloat())
                  .width(segmentWidth)
                  .fillMaxHeight()
                  .liquidGlassSurface(shape = CircleShape, accent = true, elevation = 12.dp)
            )
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        options.forEach { option ->
          val isSelected = option == selected
          val accent = liquidFlowAccent(option, selected, activeFlow, flowValue)
          val labelColor =
            lerp(
              MaterialTheme.colorScheme.onSurface,
              palette.onAccent,
              accent.coerceIn(0f, 1f),
            )
          Box(
            modifier =
              Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .clickable(enabled = enabled && !flowing, role = Role.Tab) {
                  if (option != selected) {
                    flow.start(from = selected, to = option)
                  } else {
                    onReselect?.invoke(option)
                  }
                }
                .padding(horizontal = 4.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            GlassTabLabel(
              option = option,
              selected = isSelected,
              color = labelColor,
              style = MaterialTheme.typography.labelLarge,
              label = label,
              modifier = Modifier.fillMaxWidth(),
              fillText = true,
              trailing = trailing,
            )
          }
        }
      }
    }
  }
}

private const val PillTabSlideMillis = 220

/** Frosted pill bar with a capsule highlight that slides between the options. */
@Composable
fun <T> GlassSlidingTabs(
  options: List<T>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  label: @Composable (T) -> String,
  trailing: (@Composable (T) -> Unit)? = null,
) {
  val palette = glassPalette()
  val outerShape = CircleShape
  val inset = 3.dp
  Box(
    modifier = modifier
      .height(40.dp)
      .glassSurface(shape = outerShape, tone = GlassTone.Soft, elevation = 6.dp)
  ) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(inset)) {
      val count = options.size
      val segmentWidth = if (count > 0) maxWidth / count else 0.dp
      val selectedIndex = options.indexOfOrFirst(selected)
      val indicatorOffset by
        animateDpAsState(
          targetValue = segmentWidth * selectedIndex.toFloat(),
          animationSpec = tween(PillTabSlideMillis, easing = FastOutSlowInEasing),
          label = "pillTabOffset",
        )
      Box(
        Modifier
          .offset(x = indicatorOffset)
          .width(segmentWidth)
          .fillMaxHeight()
          .liquidGlassSurface(shape = CircleShape, accent = true, elevation = 6.dp)
      )
      Row(Modifier.fillMaxSize()) {
        options.forEach { option ->
          val isSelected = option == selected
          val labelColor by
            animateColorAsState(
              targetValue =
                if (isSelected) palette.onAccent else MaterialTheme.colorScheme.onSurface,
              animationSpec = tween(180),
              label = "pillTabColor",
            )
          Box(
            modifier =
              Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(enabled = enabled, role = Role.Tab) { onSelect(option) },
            contentAlignment = Alignment.Center,
          ) {
            GlassTabLabel(
              option = option,
              selected = isSelected,
              color = labelColor,
              style = MaterialTheme.typography.labelMedium,
              label = label,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              trailing = trailing,
            )
          }
        }
      }
    }
  }
}

/** Selectable glass pill used where the app previously used Material FilterChip. */
@Composable
fun GlassFilterChip(
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  content: @Composable RowScope.() -> Unit,
) {
  val palette = glassPalette()
  val accent = liquidAccentGradient(palette)
  Row(
    modifier =
      modifier
        .heightIn(min = 38.dp)
        .then(
          if (selected) {
            Modifier.shadow(
              elevation = 8.dp,
              shape = CircleShape,
              ambientColor = palette.accentGlow.copy(alpha = 0.32f),
              spotColor = palette.accentGlow.copy(alpha = 0.32f),
            )
          } else {
            Modifier
          }
        )
        .clip(CircleShape)
        .then(
          if (selected) {
            Modifier.background(accent, CircleShape)
          } else {
            Modifier.glassSurface(
              shape = CircleShape,
              tone = GlassTone.Soft,
              elevation = 0.dp,
              borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
            )
          }
        )
        .clickable(enabled = enabled, onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CompositionLocalProvider(
      LocalContentColor provides
        if (selected) palette.onAccent
        else if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    ) {
      content()
    }
  }
}

/** Floating action button with the accent ramp. */
@Composable
fun GlassFab(
  onClick: () -> Unit,
  icon: ImageVector,
  label: String,
  modifier: Modifier = Modifier,
) {
  val palette = glassPalette()
  val shape = CircleShape
  val gradient = liquidAccentGradient(palette)
  Row(
    modifier =
      modifier
        .heightIn(min = 52.dp)
        .shadow(
          elevation = 16.dp,
          shape = shape,
          ambientColor = palette.accentGlow.copy(alpha = 0.42f),
          spotColor = palette.accentGlow.copy(alpha = 0.42f),
        )
        .clip(shape)
        .background(gradient, shape)
        .border(
          1.dp,
          Brush.linearGradient(listOf(Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.1f))),
          shape,
        )
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    CompositionLocalProvider(LocalContentColor provides palette.onAccent) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

/** Gradient progress track used on plan cards and detail headers. */
@Composable
fun GlassProgressBar(progress: Float, modifier: Modifier = Modifier) {
  val palette = glassPalette()
  val fraction = progress.coerceIn(0f, 1f)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(CircleShape)
        .background(
          MaterialTheme.colorScheme.onSurface.copy(alpha = if (palette.isDark) 0.14f else 0.08f)
        )
  ) {
    Box(
      Modifier
        .fillMaxWidth(fraction)
        .fillMaxHeight()
        .clip(CircleShape)
        .background(
          Brush.horizontalGradient(listOf(palette.accentStart, palette.accentMid, palette.accentEnd))
        )
    )
  }
}

/** Row style shared by the bottom sheets: soft glass card, accent icon disc, readable label. */
@Composable
fun GlassSheetItem(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: (@Composable () -> Unit)? = null,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = Spacing.lg, vertical = Spacing.xs)
        .glassSurface(shape = RoundedCornerShape(14.dp), tone = GlassTone.Regular, elevation = 8.dp)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (icon != null) {
      Box(
        modifier =
          Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
          icon()
        }
      }
      Spacer(Modifier.width(Spacing.md))
    }
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

/** Glass dialog replacing Material's AlertDialog: dimmed aurora behind one strong glass panel. */
@Composable
fun GlassAlertDialog(
  onDismissRequest: () -> Unit,
  title: (@Composable () -> Unit)? = null,
  text: (@Composable () -> Unit)? = null,
  confirmButton: @Composable () -> Unit,
  dismissButton: (@Composable () -> Unit)? = null,
) {
  val palette = glassPalette()
  val view = LocalView.current
  SideEffect {
    (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
  }
  val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.84f).dp
  Dialog(
    onDismissRequest = onDismissRequest,
    properties =
      DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(palette.scrim)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismissRequest,
          )
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 20.dp, vertical = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .heightIn(max = maxHeight)
            .glassSurface(
              shape = MaterialTheme.shapes.extraLarge,
              tone = GlassTone.Strong,
              elevation = 24.dp,
            )
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
      ) {
        Column(
          modifier =
            Modifier
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
          title?.let {
            ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
              CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface
              ) {
                it()
              }
            }
          }
          text?.let {
            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
              CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
              ) {
                it()
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          dismissButton?.invoke()
          if (dismissButton != null) Spacer(Modifier.width(Spacing.sm))
          confirmButton()
        }
      }
    }
  }
}

/** Bottom sheet wrapped in a strong glass panel with its own drag handle. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  solidity: Float = 0f,
  content: @Composable ColumnScope.() -> Unit,
) {
  val palette = glassPalette()
  ModalBottomSheet(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    containerColor = Color.Transparent,
    contentColor = MaterialTheme.colorScheme.onSurface,
    tonalElevation = 0.dp,
    scrimColor = palette.scrim,
    dragHandle = null,
    contentWindowInsets = { WindowInsets(0) },
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .glassSurface(
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            tone = GlassTone.Strong,
            elevation = 0.dp,
            solidity = solidity,
          )
          .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
          .padding(top = 10.dp, bottom = Spacing.xl),
    ) {
      Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          Modifier
            .size(width = 44.dp, height = 5.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
        )
      }
      content()
    }
  }
}

/**
 * The full-screen Liquid Glass backdrop: aurora colour blobs over a cool base, optionally with the
 * reader's photograph blurred and washed underneath (the picture still belongs to the reader; the
 * aurora and mist simply sit over it so glass cards keep their lift).
 */
@Composable
fun LiquidGlassBackground(url: String?, modifier: Modifier = Modifier) {
  val palette = glassPalette()
  val dark = palette.isDark
  val fallback = if (dark) Color(0xFF061619) else Color(0xFFEBF7F8)
  Box(modifier.fillMaxSize().background(fallback)) {
    if (url != null) {
      AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier
            .fillMaxSize()
            .graphicsLayer(scaleX = 1.12f, scaleY = 1.12f)
            .blur(16.dp),
      )
      Box(
        Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              if (dark) listOf(Color(0xCC061619), Color(0xCC061619))
              else listOf(Color(0x99F2FBFC), Color(0xCCEBF7F8))
            )
          )
      )
    }
    Canvas(Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      if (url == null) {
        drawRect(
          brush =
            Brush.linearGradient(
              if (dark) listOf(Color(0xFF061619), Color(0xFF08232B), Color(0xFF0A1E38))
              else listOf(Color(0xFFF4FCFC), Color(0xFFE2F4F6), Color(0xFFE6F0FF)),
              start = Offset.Zero,
              end = Offset(w, h),
            )
        )
      }
      val blue = Color(0xFF2F7DF0)
      val cyan = Color(0xFF1FA8E8)
      val teal = Color(0xFF12C2A4)
      val green = Color(0xFF30D39A)
      val boost = if (dark) 1.25f else 1f
      drawSoftBlob(cyan, Offset(w * 0.10f, h * 0.10f), w * 0.80f, 0.36f * boost)
      drawSoftBlob(teal, Offset(w * 0.92f, h * 0.18f), w * 0.74f, 0.34f * boost)
      drawSoftBlob(blue, Offset(w * 0.18f, h * 0.88f), w * 0.68f, 0.24f * boost)
      drawSoftBlob(green, Offset(w * 0.90f, h * 0.84f), w * 0.62f, 0.20f * boost)
    }
    Box(
      Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              Color.White.copy(alpha = if (dark) 0.05f else 0.38f),
              Color.Transparent,
              Color.White.copy(alpha = if (dark) 0.02f else 0.12f),
            )
          )
        )
    )
  }
}

/** Monogram badge shown on the sign-in screen: accent gradient disc with the app's first glyph. */
@Composable
fun GlassBrandMark(modifier: Modifier = Modifier, size: Dp = 72.dp) {
  val palette = glassPalette()
  val glyph = stringResource(R.string.app_name).take(1)
  Box(
    modifier =
      modifier
        .size(size)
        .shadow(
          elevation = 18.dp,
          shape = CircleShape,
          ambientColor = palette.accentGlow.copy(alpha = 0.42f),
          spotColor = palette.accentGlow.copy(alpha = 0.42f),
        )
        .clip(CircleShape)
        .background(
          Brush.linearGradient(
            listOf(palette.accentStart, palette.accentMid, palette.accentEnd),
            start = Offset.Zero,
            end = Offset.Infinite,
          ),
          CircleShape,
        )
        .border(
          1.dp,
          Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.12f))),
          CircleShape,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = glyph,
      color = Color.White,
      fontSize = (size.value * 0.42f).sp,
      fontWeight = FontWeight.Black,
    )
  }
}

/** Small pulsing glass orb used while the session is being restored. */
@Composable
fun GlassLoadingOrb(modifier: Modifier = Modifier) {
  val palette = glassPalette()
  val transition = rememberInfiniteTransition(label = "glass-orb")
  val scale by
    transition.animateFloat(
      initialValue = 0.86f,
      targetValue = 1.08f,
      animationSpec = infiniteRepeatable(tween(900), repeatMode = RepeatMode.Reverse),
      label = "glass-orb-scale",
    )
  Box(
    modifier
      .size(48.dp)
      .graphicsLayer(scaleX = scale, scaleY = scale)
      .shadow(
        elevation = 18.dp,
        shape = CircleShape,
        ambientColor = palette.accentGlow.copy(alpha = 0.5f),
        spotColor = palette.accentGlow.copy(alpha = 0.5f),
      )
      .clip(CircleShape)
      .background(
        Brush.linearGradient(listOf(palette.accentStart, palette.accentMid, palette.accentEnd)),
        CircleShape,
      )
      .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
  )
}

/** Small rounded tag for statuses (read / reading / wishlist…). */
@Composable
fun GlassTag(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .glassSurface(
          shape = CircleShape,
          tone = GlassTone.Soft,
          elevation = 0.dp,
          tint = color.copy(alpha = 0.14f),
          borderColor = color.copy(alpha = 0.28f),
        )
        .padding(horizontal = 10.dp, vertical = 4.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
    )
  }
}

internal fun DrawScope.drawSoftBlob(color: Color, center: Offset, radius: Float, alpha: Float) {
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.45f), Color.Transparent),
        center = center,
        radius = radius,
      ),
    radius = radius,
    center = center,
  )
}

/** Convenience for a full-width glass notice / inline message. */
@Composable
fun GlassNotice(
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.primary,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .glassSurface(
          shape = MaterialTheme.shapes.medium,
          tone = GlassTone.Soft,
          elevation = 0.dp,
          tint = color.copy(alpha = 0.12f),
          borderColor = color.copy(alpha = 0.24f),
        )
        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    content = content,
  )
}
