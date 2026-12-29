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

/** Sizes of the liquid bodies, all measured from the cluster centre. */
data class LiquidDropGeometry(
    val plusRx: Dp,
    val plusRy: Dp,
    val dropDistance: Dp,
    val dropRx: Dp,
    val dropRy: Dp,
    val blendRadius: Dp = 9.dp,
    val topDropDistance: Dp = 0.dp,
    val topDropRx: Dp = 0.dp,
    val topDropRy: Dp = 0.dp,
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


/** One blob of a liquid body; [x] and [y] are measured from the canvas centre. */
private data class LiquidLobe(val x: Dp, val rx: Dp, val ry: Dp, val y: Dp = 0.dp)

private class Blob(
    val x: Float,
    val rx: Float,
    val ry: Float,
    val y: Float = 0f,
    val capsule: Boolean = false,
)

/**
 * Draws the plus, its side droplets and its optional top droplet as one liquid body: a smooth
 * union of ellipses, so the blobs bud out of the plus, stretch into necks while they detach, and
 * pinch apart on their own once the gap exceeds the blend radius.
 */
@Composable
fun LiquidDropBackdrop(
    geometry: LiquidDropGeometry,
    modifier: Modifier = Modifier,
    accent: Float = 1f,
) {
    val lobes =
        buildList {
            add(LiquidLobe(0.dp, geometry.plusRx, geometry.plusRy))
            add(LiquidLobe(-geometry.dropDistance, geometry.dropRx, geometry.dropRy))
            add(LiquidLobe(geometry.dropDistance, geometry.dropRx, geometry.dropRy))
            if (geometry.topDropRx > 0.dp && geometry.topDropRy > 0.dp) {
                add(
                    LiquidLobe(
                        x = 0.dp,
                        y = -geometry.topDropDistance,
                        rx = geometry.topDropRx,
                        ry = geometry.topDropRy,
                    )
                )
            }
        }
    LiquidLobesBackdrop(
        lobes = lobes,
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
                step = 1.dp.toPx(),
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
                step = 1.dp.toPx(),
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
                    y = it.y.toPx(),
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
                step = 1.5.dp.toPx(),
            )
        if (contours.isEmpty()) return@Canvas
        drawLiquidGlass(contours, palette, accent)
    }
}

private fun liquidContours(
    center: Offset,
    blobs: List<Blob>,
    blend: Float,
    step: Float,
): List<Path> {
    if (blobs.isEmpty()) return emptyList()
    fun field(x: Float, y: Float): Float {
        var value = blobSdf(x - blobs[0].x, y - blobs[0].y, blobs[0])
        for (index in 1 until blobs.size) {
            val blob = blobs[index]
            value = smoothMin(value, blobSdf(x - blob.x, y - blob.y, blob), blend)
        }
        return value
    }

    val margin = blend + 2f * step
    val minX = blobs.minOf { it.x - it.rx } - margin
    val maxX = blobs.maxOf { it.x + it.rx } + margin
    val minY = blobs.minOf { it.y - it.ry } - margin
    val maxY = blobs.maxOf { it.y + it.ry } + margin
    val safeStep = step.coerceAtLeast(0.5f)
    val cols = ceil((maxX - minX) / safeStep).toInt().coerceIn(1, 512)
    val rows = ceil((maxY - minY) / safeStep).toInt().coerceIn(1, 512)
    val cell = maxOf((maxX - minX) / cols, (maxY - minY) / rows)
    val values =
        Array(rows + 1) { row ->
            val y = minY + row * cell
            FloatArray(cols + 1) { col -> field(minX + col * cell, y) }
        }

    val points = HashMap<Int, Offset>()
    fun horizontalEdge(row: Int, col: Int): Int {
        val id = row * cols + col
        if (id !in points) {
            val v0 = values[row][col]
            val v1 = values[row][col + 1]
            val t = if (v0 == v1) 0.5f else (v0 / (v0 - v1)).coerceIn(0f, 1f)
            points[id] =
                Offset(
                    center.x + minX + (col + t) * cell,
                    center.y + minY + row * cell,
                )
        }
        return id
    }

    val verticalBase = (rows + 1) * cols
    fun verticalEdge(row: Int, col: Int): Int {
        val id = verticalBase + row * (cols + 1) + col
        if (id !in points) {
            val v0 = values[row][col]
            val v1 = values[row + 1][col]
            val t = if (v0 == v1) 0.5f else (v0 / (v0 - v1)).coerceIn(0f, 1f)
            points[id] =
                Offset(
                    center.x + minX + col * cell,
                    center.y + minY + (row + t) * cell,
                )
        }
        return id
    }

    val links = HashMap<Int, MutableList<Int>>()
    fun segment(first: Int, second: Int) {
        if (first == second) return
        links.getOrPut(first) { mutableListOf() }.add(second)
        links.getOrPut(second) { mutableListOf() }.add(first)
    }

    for (row in 0 until rows) {
        val topRow = values[row]
        val bottomRow = values[row + 1]
        for (col in 0 until cols) {
            val tl = topRow[col] <= 0f
            val tr = topRow[col + 1] <= 0f
            val br = bottomRow[col + 1] <= 0f
            val bl = bottomRow[col] <= 0f
            val index =
                (if (tl) 1 else 0) or
                    (if (tr) 2 else 0) or
                    (if (br) 4 else 0) or
                    (if (bl) 8 else 0)
            when (index) {
                0, 15 -> Unit
                1 -> segment(verticalEdge(row, col), horizontalEdge(row, col))
                2 -> segment(horizontalEdge(row, col), verticalEdge(row, col + 1))
                3 -> segment(verticalEdge(row, col), verticalEdge(row, col + 1))
                4 -> segment(verticalEdge(row, col + 1), horizontalEdge(row + 1, col))
                5 -> {
                    val centerInside =
                        topRow[col] + topRow[col + 1] + bottomRow[col] + bottomRow[col + 1] <= 0f
                    if (centerInside) {
                        segment(verticalEdge(row, col), horizontalEdge(row + 1, col))
                        segment(horizontalEdge(row, col), verticalEdge(row, col + 1))
                    } else {
                        segment(verticalEdge(row, col), horizontalEdge(row, col))
                        segment(verticalEdge(row, col + 1), horizontalEdge(row + 1, col))
                    }
                }
                6 -> segment(horizontalEdge(row, col), horizontalEdge(row + 1, col))
                7 ->
                    segment(verticalEdge(row, col), horizontalEdge(row + 1, col))
                8 -> segment(horizontalEdge(row + 1, col), verticalEdge(row, col))
                9 -> segment(horizontalEdge(row, col), horizontalEdge(row + 1, col))
                10 -> {
                    val centerInside =
                        topRow[col] + topRow[col + 1] + bottomRow[col] + bottomRow[col + 1] <= 0f
                    if (centerInside) {
                        segment(horizontalEdge(row, col), verticalEdge(row, col))
                        segment(verticalEdge(row, col + 1), horizontalEdge(row + 1, col))
                    } else {
                        segment(horizontalEdge(row, col), verticalEdge(row, col + 1))
                        segment(verticalEdge(row, col), horizontalEdge(row + 1, col))
                    }
                }
                11 ->
                    segment(verticalEdge(row, col + 1), horizontalEdge(row + 1, col))
                12 -> segment(verticalEdge(row, col), verticalEdge(row, col + 1))
                13 -> segment(horizontalEdge(row, col), verticalEdge(row, col + 1))
                14 -> segment(horizontalEdge(row, col), verticalEdge(row, col))
            }
        }
    }

    val contours = mutableListOf<Path>()
    val visited = HashSet<Int>()
    for (start in links.keys) {
        if (start in visited) continue
        val loop = mutableListOf<Offset>()
        var previous = -1
        var current = start
        while (true) {
            if (!visited.add(current)) break
            points[current]?.let(loop::add)
            val neighbors = links[current].orEmpty()
            val next =
                neighbors.firstOrNull { it != previous && it !in visited }
                    ?: neighbors.firstOrNull { it != previous }
                    ?: break
            previous = current
            current = next
            if (current == start) break
        }
        if (loop.size < 3) continue
        val path = Path()
        val last = loop[loop.size - 1]
        val first = loop[0]
        path.moveTo((last.x + first.x) * 0.5f, (last.y + first.y) * 0.5f)
        for (i in loop.indices) {
            val point = loop[i]
            val next = loop[(i + 1) % loop.size]
            path.quadraticTo(
                point.x,
                point.y,
                (point.x + next.x) * 0.5f,
                (point.y + next.y) * 0.5f,
            )
        }
        path.close()
        contours.add(path)
    }
    return contours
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
