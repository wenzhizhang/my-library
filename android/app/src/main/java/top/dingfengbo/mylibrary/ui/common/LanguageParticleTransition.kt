package top.dingfengbo.mylibrary.ui.common

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

const val LanguageDissolveMillis = 900
const val LanguageRebuildMillis = 703

private const val TravelDuration = 0.55f
private const val MaxDelay = 1f - TravelDuration
private const val DelayBuckets = 20
private const val ColorLevels = 4

enum class LanguageParticlePhase { Dissolve, Rebuild }

class LanguageParticleBatch(
    val sweep: Float,
    val color: Int,
    val large: Boolean,
    val srcX: FloatArray,
    val srcY: FloatArray,
    val dx: FloatArray,
    val dy: FloatArray,
    val curveX: FloatArray,
    val curveY: FloatArray,
) {
    val points = FloatArray(srcX.size * 2)
}

class LanguageParticleField(
    val batches: List<LanguageParticleBatch>,
    val cellPx: Float,
    val width: Int,
    val height: Int,
)

data class LanguageParticleFrame(
    val phase: LanguageParticlePhase,
    val bitmap: Bitmap?,
    val field: LanguageParticleField?,
)

private class BatchBuilder(val sweep: Float, val color: Int, val large: Boolean) {
    val srcX = ArrayList<Float>()
    val srcY = ArrayList<Float>()
    val dx = ArrayList<Float>()
    val dy = ArrayList<Float>()
    val curveX = ArrayList<Float>()
    val curveY = ArrayList<Float>()

    fun build() =
        LanguageParticleBatch(
            sweep = sweep,
            color = color,
            large = large,
            srcX = srcX.toFloatArray(),
            srcY = srcY.toFloatArray(),
            dx = dx.toFloatArray(),
            dy = dy.toFloatArray(),
            curveX = curveX.toFloatArray(),
            curveY = curveY.toFloatArray(),
        )
}

/** Samples the page into fine dust particles with varied drift paths and sizes. */
fun buildLanguageParticleField(
    bitmap: Bitmap,
    sampleStepPx: Float,
    seed: Long = System.nanoTime(),
): LanguageParticleField? {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return null
    val step = sampleStepPx.coerceAtLeast(2f)
    val cols = ceil(width / step).toInt()
    val rows = ceil(height / step).toInt()
    val random = Random(seed)
    val builders = HashMap<Int, BatchBuilder>()
    for (row in 0 until rows) {
        val y = (row * step + step / 2f).coerceIn(0f, height - 1f)
        for (col in 0 until cols) {
            val x = (col * step + step / 2f).coerceIn(0f, width - 1f)
            val pixel =
                bitmap.getPixel(
                    x.roundToInt().coerceIn(0, width - 1),
                    y.roundToInt().coerceIn(0, height - 1),
                )
            val sweep = ((width - x) / width).coerceIn(0f, 1f)
            val sweepJitter =
                (sweep + (random.nextFloat() - 0.5f) * 0.05f).coerceIn(0f, 1f)
            val delayBucket = (sweepJitter * (DelayBuckets - 1)).roundToInt()
            val bucketSweep = delayBucket / (DelayBuckets - 1).toFloat()
            val r = ((pixel ushr 16) and 0xFF) * ColorLevels / 256
            val g = ((pixel ushr 8) and 0xFF) * ColorLevels / 256
            val b = (pixel and 0xFF) * ColorLevels / 256
            val qr = (r shl 6) + 32
            val qg = (g shl 6) + 32
            val qb = (b shl 6) + 32
            val color = (0xFF shl 24) or (qr shl 16) or (qg shl 8) or qb
            val colorBucket = r * ColorLevels * ColorLevels + g * ColorLevels + b
            val large = random.nextFloat() < 0.22f
            val key = (delayBucket * 64 + colorBucket) * 2 + if (large) 1 else 0
            val builder =
                builders.getOrPut(key) {
                    BatchBuilder(sweep = bucketSweep, color = color, large = large)
                }
            val angle = (-60f + random.nextFloat() * 65f) * (Math.PI.toFloat() / 180f)
            val reach = random.nextFloat().pow(1.35f)
            val distance = width * (0.08f + reach * 0.62f)
            val curve = width * 0.045f * (random.nextFloat() - 0.5f)
            builder.srcX.add(x)
            builder.srcY.add(y)
            builder.dx.add(cos(angle) * distance)
            builder.dy.add(-sin(angle) * distance)
            builder.curveX.add(curve)
            builder.curveY.add(curve * (0.4f + random.nextFloat() * 0.8f))
        }
    }
    return LanguageParticleField(
        batches = builders.values.map { it.build() },
        cellPx = step,
        width = width,
        height = height,
    )
}

@Composable
fun LanguageParticleOverlay(
    frame: LanguageParticleFrame,
    modifier: Modifier = Modifier,
) {
    val progress = remember(frame) { Animatable(0f) }
    LaunchedEffect(frame) {
        progress.snapTo(0f)
        val duration =
            if (frame.phase == LanguageParticlePhase.Dissolve) LanguageDissolveMillis
            else LanguageRebuildMillis
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(duration, easing = LinearEasing),
        )
    }
    val particlePaint =
        remember {
            Paint().apply {
                isAntiAlias = true
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
        }
    val bitmapPaint =
        remember {
            Paint().apply {
                isAntiAlias = false
                isFilterBitmap = false
            }
        }
    val clipPath = remember { Path() }
    val blocker =
        remember {
            Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
        }
    Canvas(modifier.fillMaxSize().then(blocker)) {
        val p = progress.value
        val field = frame.field ?: return@Canvas
        if (field.width <= 0 || field.height <= 0) return@Canvas
        val canvasWidth = size.width
        val canvasHeight = size.height
        val scaleX = canvasWidth / field.width
        val scaleY = canvasHeight / field.height
        val dissolve = frame.phase == LanguageParticlePhase.Dissolve
        drawIntoCanvas { composeCanvas ->
            val canvas = composeCanvas.nativeCanvas
            if (dissolve) {
                drawDissolvingBitmap(
                    canvas = canvas,
                    bitmap = frame.bitmap,
                    progress = p,
                    canvasWidth = canvasWidth,
                    canvasHeight = canvasHeight,
                    paint = bitmapPaint,
                    path = clipPath,
                )
            }
            val largeStroke = field.cellPx * max(scaleX, scaleY) * 1.25f
            val smallStroke = field.cellPx * max(scaleX, scaleY) * 0.68f
            field.batches.forEach { batch ->
                val delay =
                    if (dissolve) batch.sweep * MaxDelay
                    else (1f - batch.sweep) * MaxDelay
                val raw = (p - delay) / TravelDuration
                val t = raw.coerceIn(0f, 1f)
                val eased = t * t * (3f - 2f * t)
                val moveFactor = if (dissolve) eased else 1f - eased
                val curveFactor = sin(t * Math.PI.toFloat())
                val alpha =
                    if (dissolve) {
                        if (raw <= 0f || raw >= 1f) 0f else (1f - t).pow(0.6f)
                    } else {
                        if (raw <= 0f) 0f else t.pow(0.6f)
                    }
                if (alpha <= 0.008f) return@forEach
                particlePaint.color = batch.color
                particlePaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
                particlePaint.strokeWidth = if (batch.large) largeStroke else smallStroke
                val points = batch.points
                val count = batch.srcX.size
                var index = 0
                for (i in 0 until count) {
                    points[index++] =
                        (batch.srcX[i] +
                                batch.dx[i] * moveFactor +
                                batch.curveX[i] * curveFactor) * scaleX
                    points[index++] =
                        (batch.srcY[i] +
                                batch.dy[i] * moveFactor +
                                batch.curveY[i] * curveFactor) * scaleY
                }
                canvas.drawPoints(points, particlePaint)
            }
            if (!dissolve) {
                val bitmap = frame.bitmap
                if (bitmap != null) {
                    val imageAlpha = ((p - 0.76f) / 0.24f).coerceIn(0f, 1f)
                    if (imageAlpha > 0f) {
                        bitmapPaint.alpha = (imageAlpha * 255f).toInt().coerceIn(0, 255)
                        canvas.drawBitmap(
                            bitmap,
                            null,
                            Rect(0, 0, canvasWidth.toInt(), canvasHeight.toInt()),
                            bitmapPaint,
                        )
                    }
                }
            }
        }
    }
}

private fun drawDissolvingBitmap(
    canvas: android.graphics.Canvas,
    bitmap: Bitmap?,
    progress: Float,
    canvasWidth: Float,
    canvasHeight: Float,
    paint: Paint,
    path: Path,
) {
    if (bitmap == null || progress >= MaxDelay) return
    val baseFront = canvasWidth * (1f - progress / MaxDelay)
    if (baseFront <= -canvasWidth * 0.08f) return
    val maxNoise = canvasWidth * 0.055f
    val steps = 160
    path.reset()
    path.moveTo(0f, 0f)
    val widthNorm = canvasWidth.coerceAtLeast(1f)
    for (i in 0..steps) {
        val y = canvasHeight * i / steps
        val yNorm = y / canvasHeight.coerceAtLeast(1f)
        val phase = progress / MaxDelay * 4f
        val noise =
            (sin(yNorm * 11f + phase) * 0.45f +
                    sin(yNorm * 27f + 1.3f + phase * 0.7f) * 0.32f +
                    sin(yNorm * 63f + 2.7f) * 0.23f) * maxNoise
        val edge = (baseFront + noise).coerceIn(0f, canvasWidth)
        path.lineTo(edge, y)
    }
    path.lineTo(0f, canvasHeight)
    path.close()
    paint.alpha = 255
    canvas.save()
    canvas.clipPath(path)
    canvas.drawBitmap(
        bitmap,
        null,
        Rect(0, 0, canvasWidth.toInt(), canvasHeight.toInt()),
        paint,
    )
    canvas.restore()
}
