package top.dingfengbo.mylibrary.ui.books

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.dingfengbo.mylibrary.api.models.BookCard
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.LiquidGlassBackground
import top.dingfengbo.mylibrary.ui.common.SimpleBookRowContent
import top.dingfengbo.mylibrary.ui.common.glassSurface
import kotlin.math.roundToInt

/** The round trip between a card cell and the full detail page. */
const val CardMorphMillis = 380

enum class CardMorphLayout { Grid, Row, Simple, Similar }

/** Where a detail page started: the card's cell in root coordinates, plus what the card showed. */
data class CardMorphOrigin(
    val bookId: Int,
    val bounds: Rect,
    val cornerRadiusPx: Float,
    val card: BookCard,
    val layout: CardMorphLayout,
    val readState: String? = null,
    val sharedCount: Int? = null,
)

enum class CardMorphPhase { None, Entering, Open, Leaving }

/**
 * Coordinates the one morph that leaves the grid: which card it started from and whether the
 * container is currently growing, resting full-screen or shrinking back. The back stack stays the
 * single source of truth for navigation; this only carries the visual hand-off.
 */
@Stable
class CardMorphState {
    var origin by mutableStateOf<CardMorphOrigin?>(null)
        private set
    var phase by mutableStateOf(CardMorphPhase.None)
        private set

    val isAnimating: Boolean
        get() = phase == CardMorphPhase.Entering || phase == CardMorphPhase.Leaving

    fun begin(origin: CardMorphOrigin) {
        this.origin = origin
        phase = CardMorphPhase.Entering
    }

    fun markOpen() {
        if (phase == CardMorphPhase.Entering) phase = CardMorphPhase.Open
    }

    fun requestLeave() {
        if (origin != null && phase != CardMorphPhase.Leaving) phase = CardMorphPhase.Leaving
    }

    fun finishLeave(origin: CardMorphOrigin) {
        if (this.origin === origin) {
            this.origin = null
            phase = CardMorphPhase.None
        }
    }

    fun originFor(bookId: Int): CardMorphOrigin? = origin?.takeIf { it.bookId == bookId }
}

/**
 * Draws its [content] as a container that grows from [origin] to the full page (and back when
 * leaving): the page is laid out at full size and scaled into the animated rounded rect, while the
 * card it came from stays on top for the first moments and fades away as the detail content arrives.
 */
@Composable
fun CardMorphContainer(
    origin: CardMorphOrigin,
    phase: CardMorphPhase,
    backgroundUrl: String?,
    onExpanded: () -> Unit,
    onCollapsed: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val progress = remember(origin) {
        Animatable(if (phase == CardMorphPhase.Entering) 0f else 1f)
    }
    LaunchedEffect(phase) {
        when (phase) {
            CardMorphPhase.Entering -> {
                progress.animateTo(1f, tween(CardMorphMillis, easing = FastOutSlowInEasing))
                // Let the paired navigation transition drop the grid behind the page before the
                // container's own backdrop steps aside.
                withFrameNanos { }
                onExpanded()
            }
            CardMorphPhase.Leaving -> {
                progress.animateTo(0f, tween(CardMorphMillis, easing = FastOutSlowInEasing))
            }
            else -> Unit
        }
    }
    // The entry is removed when the pop transition finishes; that is what ends the morph, rather
    // than a timer that could race with a slow frame.
    DisposableEffect(origin, phase) {
        onDispose {
            if (phase == CardMorphPhase.Leaving) onCollapsed()
        }
    }

    var rootOffset by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned {
                rootOffset = it.positionInRoot()
                rootSize = it.size
            },
    ) {
        if (rootSize.width == 0 || rootSize.height == 0) return@Box

        val fullWidth = rootSize.width.toFloat()
        val fullHeight = rootSize.height.toFloat()
        val startLeft = origin.bounds.left - rootOffset.x
        val startTop = origin.bounds.top - rootOffset.y
        val startWidth = origin.bounds.width.coerceAtLeast(1f)
        val startHeight = origin.bounds.height.coerceAtLeast(1f)

        val p = progress.value.coerceIn(0f, 1f)
        val left = startLeft * (1f - p)
        val top = startTop * (1f - p)
        val rectWidth = startWidth + (fullWidth - startWidth) * p
        val rectHeight = startHeight + (fullHeight - startHeight) * p
        val scaleX = rectWidth / fullWidth
        val scaleY = rectHeight / fullHeight
        val cornerPx = origin.cornerRadiusPx * (1f - p)
        val detailAlpha = ((p - 0.06f) / 0.46f).coerceIn(0f, 1f)
        val replicaAlpha = (1f - p / 0.34f).coerceIn(0f, 1f)

        // The grid behind must not show through the page while the container is effectively
        // full-screen: during the entering/leaving morph the container carries its own copy of
        // the backdrop, clipped to the growing rect but not scaled with it, so it lines up with
        // the real backdrop visible around the container at every size.
        if (phase == CardMorphPhase.Entering || phase == CardMorphPhase.Leaving || p < 0.999f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        clip = true
                        shape = MorphRectShape(
                            left = left,
                            top = top,
                            width = rectWidth,
                            height = rectHeight,
                            cornerRadius = cornerPx,
                        )
                    },
            ) {
                LiquidGlassBackground(url = backgroundUrl)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = left
                    translationY = top
                    transformOrigin = TransformOrigin(0f, 0f)
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                    clip = true
                    shape = MorphClipShape(
                        radiusX = cornerPx / scaleX.coerceAtLeast(0.001f),
                        radiusY = cornerPx / scaleY.coerceAtLeast(0.001f),
                    )
                },
        ) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = detailAlpha }) { content() }
        }

        if (replicaAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(startLeft.roundToInt(), startTop.roundToInt()) }
                    .size(
                        width = with(density) { startWidth.toDp() },
                        height = with(density) { startHeight.toDp() },
                    )
                    .graphicsLayer { alpha = replicaAlpha },
            ) {
                MorphSourceCard(origin)
            }
        }
    }
}

/** The card content at the cell's own bounds, so the hand-off starts on what was tapped. */
@Composable
private fun MorphSourceCard(origin: CardMorphOrigin) {
    when (origin.layout) {
        CardMorphLayout.Grid -> MorphCardSurface {
            BookGridContent(origin.card, Modifier.fillMaxSize())
        }
        CardMorphLayout.Row -> MorphCardSurface {
            BookRowContent(origin.card, Modifier.fillMaxSize())
        }
        CardMorphLayout.Simple -> MorphCardSurface(elevation = 8.dp) {
            SimpleBookRowContent(
                title = origin.card.title,
                titleCn = origin.card.titleCn,
                thumbImage = origin.card.thumbImage,
                authors = origin.card.authors,
                readState = origin.readState,
                modifier = Modifier.fillMaxSize(),
            )
        }
        CardMorphLayout.Similar -> MorphCardSurface(
            shape = MaterialTheme.shapes.medium,
            elevation = 8.dp,
        ) {
            SimilarBookContent(origin.card, origin.sharedCount, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun MorphCardSurface(
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.large,
    elevation: androidx.compose.ui.unit.Dp = 10.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .glassSurface(shape = shape, tone = GlassTone.Regular, elevation = elevation),
    ) {
        content()
    }
}

private class MorphRectShape(
    private val left: Float,
    private val top: Float,
    private val width: Float,
    private val height: Float,
    private val cornerRadius: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val rect = Rect(left, top, left + width, top + height)
        return if (cornerRadius <= 0.01f) {
            Outline.Rectangle(rect)
        } else {
            Outline.Rounded(RoundRect(rect = rect, cornerRadius = CornerRadius(cornerRadius, cornerRadius)))
        }
    }
}

private class MorphClipShape(
    private val radiusX: Float,
    private val radiusY: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline =
        if (radiusX <= 0.01f && radiusY <= 0.01f) {
            Outline.Rectangle(Rect(Offset.Zero, size))
        } else {
            Outline.Rounded(
                RoundRect(
                    rect = Rect(Offset.Zero, size),
                    cornerRadius = CornerRadius(radiusX, radiusY),
                )
            )
        }
}
