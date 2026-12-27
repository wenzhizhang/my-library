package top.dingfengbo.mylibrary.ui.books

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ScoreRingSize = 104.dp
private val RingStarRadius = 41.dp
private val StarOuterRadius = 6.5.dp
private val StarStrokeWidth = 1.2.dp
private const val RingStarCount = 10
private const val StarInnerRatio = 0.42f
private const val StarFillDurationMs = 700
private const val ScorePopDurationMs = 300
private val ScorePopEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
private val DefaultScore = BigDecimal("0.0")

internal data class ScoreStars(val full: Int, val half: Boolean)

internal fun scoreStars(score: BigDecimal): ScoreStars {
    val clamped = score.coerceIn(BigDecimal.ZERO, BigDecimal(RingStarCount))
    val full = clamped.toInt().coerceIn(0, RingStarCount)
    val half = full < RingStarCount && clamped > BigDecimal(full)
    return ScoreStars(full = full, half = half)
}

@Composable
internal fun DoubanScoreRing(
    score: BigDecimal?,
    modifier: Modifier = Modifier,
    animate: Boolean = false,
    onAnimationFinished: () -> Unit = {},
) {
    val resolvedScore = score ?: DefaultScore
    val scoreText = resolvedScore.toPlainString()
    val filledColor = MaterialTheme.colorScheme.primary
    val emptyColor = filledColor.copy(alpha = 0.35f)
    val fillProgress = remember { Animatable(if (animate) 0f else 1f) }
    val popProgress = remember { Animatable(if (animate) 0f else 1f) }
    var scoreVisible by remember { mutableStateOf(!animate) }
    LaunchedEffect(resolvedScore, animate) {
        if (!animate) {
            fillProgress.snapTo(1f)
            popProgress.snapTo(1f)
            scoreVisible = true
            return@LaunchedEffect
        }
        fillProgress.snapTo(0f)
        popProgress.snapTo(0f)
        scoreVisible = false
        val stars = scoreStars(resolvedScore)
        if (stars.full > 0 || stars.half) {
            fillProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(StarFillDurationMs, easing = LinearEasing),
            )
        } else {
            fillProgress.snapTo(1f)
        }
        scoreVisible = true
        popProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(ScorePopDurationMs, easing = ScorePopEasing),
        )
        onAnimationFinished()
    }
    Box(
        modifier = modifier.size(ScoreRingSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val ringRadius = RingStarRadius.toPx()
            val outerRadius = StarOuterRadius.toPx()
            val innerRadius = outerRadius * StarInnerRatio
            val strokeWidth = StarStrokeWidth.toPx()
            val stars = scoreStars(resolvedScore)
            val filledCount = stars.full + if (stars.half) 1 else 0
            val progress = fillProgress.value
            repeat(RingStarCount) { index ->
                val angle = -PI / 2 + index * 2 * PI / RingStarCount
                val starCenter = Offset(
                    x = center.x + ringRadius * cos(angle).toFloat(),
                    y = center.y + ringRadius * sin(angle).toFloat(),
                )
                val inwardAngle = angle + PI
                val starPath = starPath(
                    center = starCenter,
                    outerRadius = outerRadius,
                    innerRadius = innerRadius,
                    pointAngle = inwardAngle,
                )
                drawPath(starPath, emptyColor, style = Stroke(strokeWidth))
                if (index >= filledCount) return@repeat
                val localProgress = (progress * filledCount - index).coerceIn(0f, 1f)
                if (localProgress <= 0f) return@repeat
                val isHalf = stars.half && index == stars.full
                if (isHalf) {
                    clipPath(halfPlanePath(starCenter, inwardAngle, outerRadius)) {
                        drawPath(starPath, filledColor, alpha = localProgress)
                    }
                } else {
                    drawPath(starPath, filledColor, alpha = localProgress)
                }
            }
        }
        if (scoreVisible) {
            val pop = popProgress.value
            Text(
                text = scoreText,
                color = filledColor,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                fontSize = if (scoreText.length >= 4) 20.sp else 26.sp,
                lineHeight = 28.sp,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    scaleX = pop
                    scaleY = pop
                    alpha = pop.coerceIn(0f, 1f)
                },
            )
        }
    }
}

private fun starPath(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    pointAngle: Double,
): Path {
    val path = Path()
    val step = 2 * PI / 5
    repeat(5) { index ->
        val outerAngle = pointAngle + index * step
        val outer = point(center, outerRadius, outerAngle)
        val inner = point(center, innerRadius, outerAngle + step / 2)
        if (index == 0) path.moveTo(outer.x, outer.y) else path.lineTo(outer.x, outer.y)
        path.lineTo(inner.x, inner.y)
    }
    path.close()
    return path
}

private fun halfPlanePath(center: Offset, axisAngle: Double, radius: Float): Path {
    val axisX = cos(axisAngle).toFloat()
    val axisY = sin(axisAngle).toFloat()
    val perpendicularX = -axisY
    val perpendicularY = axisX
    val extent = radius * 2f
    return Path().apply {
        moveTo(
            center.x - axisX * extent,
            center.y - axisY * extent,
        )
        lineTo(
            center.x + axisX * extent,
            center.y + axisY * extent,
        )
        lineTo(
            center.x + axisX * extent + perpendicularX * extent,
            center.y + axisY * extent + perpendicularY * extent,
        )
        lineTo(
            center.x - axisX * extent + perpendicularX * extent,
            center.y - axisY * extent + perpendicularY * extent,
        )
        close()
    }
}

private fun point(center: Offset, radius: Float, angle: Double): Offset =
    Offset(
        x = center.x + radius * cos(angle).toFloat(),
        y = center.y + radius * sin(angle).toFloat(),
    )
