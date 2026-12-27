package top.dingfengbo.mylibrary.ui.common

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.dingfengbo.mylibrary.theme.GlassPalette
import top.dingfengbo.mylibrary.theme.glassPalette
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.min

/** Sizes of the three liquid bodies, all measured from the cluster centre. */
data class LiquidDropGeometry(
    val plusRx: Dp,
    val plusRy: Dp,
    val dropDistance: Dp,
    val dropRx: Dp,
    val dropRy: Dp,
    val blendRadius: Dp = 9.dp,
)

private val BlendRadius = 9.dp

/** A flow hand-off from one selected control to another, shared by the bottom bar and segmented rows. */
data class LiquidFlow<T>(val from: T, val to: T)

/**
 * Owns the two-phase liquid flow: travel to the midpoint, commit the selection, then settle over
 * the destination. External selection changes cancel a flow that did not originate from it.
 */
@Stable
class LiquidFlowHandle<T> internal constructor(
    internal val state: MutableState<LiquidFlow<T>?>,
    internal val anim: Animatable<Float, AnimationVector1D>,
) {
    val flow: LiquidFlow<T>? get() = state.value
    val progress: Float get() = if (state.value != null) anim.value else 0f
    val flowing: Boolean get() = state.value != null

    fun start(from: T, to: T) {
        state.value = LiquidFlow(from, to)
    }
}

@Composable
fun <T> rememberLiquidFlow(
    durationMillis: Int,
    current: T?,
    onCommit: (T) -> Unit,
): LiquidFlowHandle<T> {
    val state = remember { mutableStateOf<LiquidFlow<T>?>(null) }
    val active = state.value
    val anim = remember(active) { Animatable(0f) }
    val commit by rememberUpdatedState(onCommit)
    LaunchedEffect(active) {
        val running = active ?: return@LaunchedEffect
        anim.animateTo(0.5f, tween(durationMillis / 2, easing = LinearEasing))
        commit(running.to)
        anim.animateTo(1f, tween(durationMillis / 2, easing = LinearEasing))
        state.value = null
    }
    LaunchedEffect(current) {
        val running = state.value
        if (running != null && current != running.from && current != running.to) {
            state.value = null
        }
    }
    return remember(state, anim) { LiquidFlowHandle(state, anim) }
}

/** How strongly a control should show the selected accent while a drop is in flight. */
fun <T> liquidFlowAccent(option: T, selected: T?, flow: LiquidFlow<T>?, progress: Float): Float {
    if (flow == null) return if (option == selected) 1f else 0f
    return when (option) {
        flow.from -> 1f - liquidSmooth(0.04f, 0.3f, progress)
        flow.to -> liquidSmooth(0.72f, 0.98f, progress)
        else -> 0f
    }
}


/** One blob of a liquid body; [x] is measured horizontally from the canvas centre. */
private data class LiquidLobe(val x: Dp, val rx: Dp, val ry: Dp)

private class Blob(
    val x: Float,
    val rx: Float,
    val ry: Float,
    val capsule: Boolean = false,
)

/**
 * Draws the plus and its two side droplets as one liquid body: a smooth union of ellipses, so the
 * side blobs bud out of the plus, stretch into necks while they detach, and pinch apart on their
 * own once the gap exceeds the blend radius.
 */
@Composable
fun LiquidDropBackdrop(
    geometry: LiquidDropGeometry,
    modifier: Modifier = Modifier,
    accent: Float = 1f,
) {
    LiquidLobesBackdrop(
        lobes =
            listOf(
                LiquidLobe(0.dp, geometry.plusRx, geometry.plusRy),
                LiquidLobe(-geometry.dropDistance, geometry.dropRx, geometry.dropRy),
                LiquidLobe(geometry.dropDistance, geometry.dropRx, geometry.dropRy),
            ),
        blendRadius = geometry.blendRadius,
        modifier = modifier,
        accent = accent,
    )
}

/**
 * The selected-tab drop travelling from [fromX] to [toX], both measured from the canvas centre.
 * The head reaches the midpoint at progress 0.5 while the tail lags, thins and lets go, so the
 * body stretches and pinches like a liquid droplet before rounding out over the destination.
 */
@Composable
fun LiquidFlowBackdrop(
    fromX: Dp,
    toX: Dp,
    progress: Float,
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
) {
    val p = progress.coerceIn(0f, 1f)
    val headX = fromX + (toX - fromX) * easeInOutQuad(p)
    val stretch = liquidSmooth(0.03f, 0.3f, p) * (1f - liquidSmooth(0.72f, 0.96f, p))
    val tailScale = 1f - liquidSmooth(0.42f, 0.72f, p)
    val tailSpan = radius * 1.55f * liquidSmooth(0.02f, 0.28f, p) * (1f - liquidSmooth(0.68f, 0.94f, p))
    val head = LiquidLobe(headX, radius * (1f + 0.22f * stretch), radius * (1f - 0.14f * stretch))
    val lobes =
        buildList {
            add(head)
            if (tailScale > 0.04f && tailSpan > 0.5.dp) {
                val tailX =
                    if (toX >= fromX) maxOf(fromX, headX - tailSpan)
                    else minOf(fromX, headX + tailSpan)
                val tailRadius = radius * 0.82f * tailScale
                add(
                    LiquidLobe(
                        tailX,
                        tailRadius * (1f + 0.45f * stretch),
                        tailRadius * (1f - 0.2f * stretch),
                    )
                )
            }
        }
    LiquidLobesBackdrop(lobes = lobes, modifier = modifier)
}

/**
 * The drop that buds out of a selected menu option and flows right until it clears the capsule.
 * [centerX] and [centerY] are pixel coordinates of the option centre in the canvas; the tail
 * starts there and trails the head while the drop keeps its size.
 */
@Composable
fun LiquidTravelDrop(
    centerX: Float,
    centerY: Float,
    progress: Float,
    modifier: Modifier = Modifier,
    accent: Float = 1f,
) {
    val palette = glassPalette()
    Canvas(modifier) {
        val p = progress.coerceIn(0f, 1f)
        val center = Offset(centerX, centerY)
        val radius = 20.dp.toPx()
        val travel = size.width * 0.30f
        val headX = travel * liquidSmooth(0.02f, 0.9f, p)
        val stretch = liquidSmooth(0.02f, 0.26f, p) * (1f - liquidSmooth(0.62f, 0.96f, p))
        val tailScale = 1f - liquidSmooth(0.36f, 0.78f, p)
        val tailSpan =
            travel * 0.56f * liquidSmooth(0.02f, 0.3f, p) * (1f - liquidSmooth(0.55f, 0.92f, p))
        val blobs =
            buildList {
                add(
                    Blob(
                        x = headX,
                        rx = radius * (1f + 0.22f * stretch),
                        ry = radius * (1f - 0.14f * stretch),
                    )
                )
                if (tailScale > 0.03f && tailSpan > 1f) {
                    val tailRadius = radius * 0.72f * tailScale
                    add(
                        Blob(
                            x = headX - tailSpan,
                            rx = tailRadius * (1f + 0.45f * stretch),
                            ry = tailRadius * (1f - 0.2f * stretch),
                        )
                    )
                }
            }
        val blend = BlendRadius.toPx()
        val contours =
            liquidContours(
                center = center,
                blobs = blobs,
                blend = blend,
                coarseStep = 1.dp.toPx(),
                sampleStep = 0.5.dp.toPx(),
                maxY = radius + blend + 16.dp.toPx(),
            )
        if (contours.isEmpty()) return@Canvas
        drawLiquidGlass(contours, palette, accent)
    }
}

/**
 * The selected pill of a segmented row flowing from [fromX] to [toX] (both measured from the
 * canvas centre): a capsule-shaped drop whose head stretches toward the destination while the
 * source melts into a shrinking tail that blends, then pinches free, like the tab drop.
 */
@Composable
fun LiquidPillFlowBackdrop(
    fromX: Dp,
    toX: Dp,
    pillWidth: Dp,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val palette = glassPalette()
    val p = progress.coerceIn(0f, 1f)
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val halfHeight = size.height / 2f
        val halfWidth = (pillWidth.toPx() / 2f).coerceAtLeast(halfHeight)
        val startX = fromX.toPx()
        val endX = toX.toPx()
        val headX = startX + (endX - startX) * easeInOutQuad(p)
        val stretch = liquidSmooth(0.03f, 0.3f, p) * (1f - liquidSmooth(0.72f, 0.96f, p))
        val tailScale = 1f - liquidSmooth(0.42f, 0.72f, p)
        val blobs =
            buildList {
                add(
                    Blob(
                        x = headX,
                        rx = halfWidth * (1f + 0.06f * stretch),
                        ry = halfHeight * (1f - 0.08f * stretch),
                        capsule = true,
                    )
                )
                if (tailScale > 0.04f && headX != startX) {
                    add(
                        Blob(
                            x = startX,
                            rx = halfWidth * (0.35f + 0.53f * tailScale),
                            ry = halfHeight * (0.38f + 0.50f * tailScale),
                            capsule = true,
                        )
                    )
                }
            }
        val blend = BlendRadius.toPx()
        val contours =
            liquidContours(
                center = center,
                blobs = blobs,
                blend = blend,
                coarseStep = 1.dp.toPx(),
                sampleStep = 0.5.dp.toPx(),
                maxY = halfHeight + blend + 16.dp.toPx(),
            )
        if (contours.isEmpty()) return@Canvas
        drawLiquidGlass(contours, palette)
    }
}

@Composable
private fun LiquidLobesBackdrop(
    lobes: List<LiquidLobe>,
    modifier: Modifier = Modifier,
    blendRadius: Dp = BlendRadius,
    accent: Float = 1f,
) {
    val palette = glassPalette()
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val blobs =
            lobes.map {
                Blob(
                    x = it.x.toPx(),
                    rx = it.rx.toPx().coerceAtLeast(0.5f),
                    ry = it.ry.toPx().coerceAtLeast(0.5f),
                )
            }
        val blend = blendRadius.toPx()
        val contours =
            liquidContours(
                center = center,
                blobs = blobs,
                blend = blend,
                coarseStep = 1.dp.toPx(),
                sampleStep = 0.5.dp.toPx(),
                maxY = blobs.maxOf { it.ry } + blend + 16.dp.toPx(),
            )
        if (contours.isEmpty()) return@Canvas
        drawLiquidGlass(contours, palette, accent)
    }
}

private fun liquidContours(
    center: Offset,
    blobs: List<Blob>,
    blend: Float,
    coarseStep: Float,
    sampleStep: Float,
    maxY: Float,
): List<Path> {
    fun field(x: Float, y: Float): Float {
        var value = blobSdf(x - blobs[0].x, y, blobs[0])
        for (index in 1 until blobs.size) {
            val blob = blobs[index]
            value = smoothMin(value, blobSdf(x - blob.x, y, blob), blend)
        }
        return value
    }

    fun boundaryX(outsideX: Float, insideX: Float): Float {
        var lo = outsideX
        var hi = insideX
        repeat(12) {
            val mid = (lo + hi) * 0.5f
            if (field(mid, 0f) <= 0f) hi = mid else lo = mid
        }
        return (lo + hi) * 0.5f
    }

    fun topY(x: Float): Float {
        if (field(x, 0f) > 0f) return 0f
        var lo = 0f
        var hi = maxY
        repeat(14) {
            val mid = (lo + hi) * 0.5f
            if (field(x, mid) <= 0f) lo = mid else hi = mid
        }
        return (lo + hi) * 0.5f
    }

    val extent = blobs.maxOf { abs(it.x) + it.rx } + blend + 4f * coarseStep
    val steps = ceil(2f * extent / coarseStep).toInt().coerceAtLeast(2)
    val xAt: (Int) -> Float = { index -> -extent + (2f * extent) * index / steps }
    val inside = BooleanArray(steps + 1) { field(xAt(it), 0f) <= 0f }

    val paths = mutableListOf<Path>()
    var index = 0
    while (index <= steps) {
        if (!inside[index]) {
            index++
            continue
        }
        val start = index
        while (index < steps && inside[index + 1]) index++
        val end = index

        val xLeft =
            if (start == 0) xAt(0) else boundaryX(xAt(start - 1), xAt(start))
        val xRight =
            if (end == steps) xAt(steps) else boundaryX(xAt(end + 1), xAt(end))
        val width = xRight - xLeft
        if (width > 0.05f) {
            val count = ceil(width / sampleStep).toInt().coerceIn(12, 360)
            val tops = FloatArray(count + 1)
            for (k in 1 until count) {
                tops[k] = topY(xLeft + width * k / count)
            }
            val path = Path()
            path.moveTo(center.x + xLeft, center.y)
            for (k in 1 until count) {
                path.lineTo(center.x + xLeft + width * k / count, center.y - tops[k])
            }
            path.lineTo(center.x + xRight, center.y)
            for (k in count - 1 downTo 1) {
                path.lineTo(center.x + xLeft + width * k / count, center.y + tops[k])
            }
            path.close()
            paths.add(path)
        }
        index++
    }
    return paths
}

private fun blobSdf(x: Float, y: Float, blob: Blob): Float =
    if (blob.capsule) capsuleSdf(x, y, blob.rx, blob.ry)
    else ellipseSdf(x, y, blob.rx, blob.ry)

private fun ellipseSdf(x: Float, y: Float, rx: Float, ry: Float): Float {
    val nx = x / rx
    val ny = y / ry
    return (hypot(nx, ny) - 1f) * min(rx, ry)
}

private fun capsuleSdf(x: Float, y: Float, halfWidth: Float, halfHeight: Float): Float {
    val radius = min(halfWidth, halfHeight)
    val straight = (halfWidth - radius).coerceAtLeast(0f)
    val dx = (abs(x) - straight).coerceAtLeast(0f)
    return hypot(dx, y) - radius
}

private fun smoothMin(a: Float, b: Float, k: Float): Float {
    val h = ((k - abs(a - b)) / k).coerceIn(0f, 1f)
    return min(a, b) - h * h * k * 0.25f
}

private fun DrawScope.drawLiquidGlass(
    contours: List<Path>,
    palette: GlassPalette,
    accent: Float = 1f,
) {
    val amount = accent.coerceIn(0f, 1f)
    val shadowAlpha =
        if (palette.isDark) 0.34f + (0.32f - 0.34f) * amount
        else 0.18f + (0.42f - 0.18f) * amount
    val shadowPaint =
        android.graphics.Paint().apply {
            isAntiAlias = true
            color = lerp(palette.shadow, palette.accentGlow, amount).copy(alpha = shadowAlpha).toArgb()
            maskFilter = BlurMaskFilter(9.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
        }
    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        contours.forEach { path ->
            native.save()
            native.translate(0f, 2.dp.toPx())
            native.drawPath(path.asAndroidPath(), shadowPaint)
            native.restore()
        }
    }

    val bodyColors = liquidGlassBodyColors(palette, accent = amount)
    val rimColors = liquidGlassRimColors(accent = amount)

    contours.forEach { path ->
        val bounds = path.getBounds()
        drawPath(
            path = path,
            brush = Brush.linearGradient(bodyColors, start = bounds.topLeft, end = bounds.bottomRight),
        )
        clipPath(path) { drawLiquidGlassGloss(bounds, palette, accent = amount) }
        drawPath(
            path = path,
            brush = Brush.linearGradient(rimColors, start = bounds.topLeft, end = bounds.bottomRight),
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
        )
    }
}

internal fun liquidSmooth(edge0: Float, edge1: Float, value: Float): Float {
    val t = ((value - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun easeInOutQuad(value: Float): Float =
    if (value < 0.5f) 2f * value * value
    else 1f - (-2f * value + 2f) * (-2f * value + 2f) / 2f
