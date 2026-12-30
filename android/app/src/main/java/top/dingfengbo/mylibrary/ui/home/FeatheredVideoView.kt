package top.dingfengbo.mylibrary.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import top.dingfengbo.mylibrary.R

private const val MaskWidth = 320
private const val MaskHeight = 180

internal class FeatheredVideoView(context: Context) : FrameLayout(context) {
    private val textureView = TextureView(context)
    private var player: MediaPlayer? =
        MediaPlayer.create(context, R.raw.welcome)?.apply {
            isLooping = true
            setVolume(0f, 0f)
            setOnErrorListener { _, _, _ -> true }
        }
    private val maskBitmap: Bitmap = buildEdgeMask()
    private val maskShader = BitmapShader(maskBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val maskMatrix = Matrix()
    private val maskPaint =
        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
    private var surface: Surface? = null
    private var surfaceReady = false
    private var resumed = true
    private var released = false

    init {
        setWillNotDraw(false)
        textureView.isOpaque = false
        addView(
            textureView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )
        textureView.surfaceTextureListener =
            object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(
                    surfaceTexture: SurfaceTexture,
                    width: Int,
                    height: Int,
                ) {
                    if (released) return
                    val newSurface = Surface(surfaceTexture)
                    surface = newSurface
                    surfaceReady = true
                    runCatching { player?.setSurface(newSurface) }
                    startIfReady()
                }

                override fun onSurfaceTextureSizeChanged(
                    surfaceTexture: SurfaceTexture,
                    width: Int,
                    height: Int,
                ) = Unit

                override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                    surfaceReady = false
                    runCatching { player?.setSurface(null) }
                    surface?.release()
                    surface = null
                    return true
                }

                override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
            }
    }

    fun resume() {
        if (released) return
        resumed = true
        startIfReady()
    }

    fun pause() {
        resumed = false
        runCatching { player?.takeIf { it.isPlaying }?.pause() }
    }

    fun release() {
        if (released) return
        released = true
        textureView.surfaceTextureListener = null
        player?.let { media ->
            runCatching { if (media.isPlaying) media.stop() }
            runCatching { media.release() }
        }
        player = null
        surface?.release()
        surface = null
        maskShader.setLocalMatrix(null)
        maskBitmap.recycle()
    }

    private fun startIfReady() {
        val media = player ?: return
        if (released || !resumed || !surfaceReady) return
        runCatching {
            if (!media.isPlaying) media.start()
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) {
            super.dispatchDraw(canvas)
            return
        }
        val layer = canvas.saveLayer(0f, 0f, w, h, null)
        super.dispatchDraw(canvas)
        maskMatrix.setScale(w / MaskWidth, h / MaskHeight)
        maskShader.setLocalMatrix(maskMatrix)
        maskPaint.shader = maskShader
        canvas.drawRect(0f, 0f, w, h, maskPaint)
        canvas.restoreToCount(layer)
    }

    /** Rounded-rect alpha mask with a wide soft falloff so the scene melts into the page. */
    private fun buildEdgeMask(): Bitmap {
        val pixels = IntArray(MaskWidth * MaskHeight)
        val cx = MaskWidth / 2f
        val cy = MaskHeight / 2f
        val radius = MaskHeight * 0.18f
        val feather = MaskHeight * 0.17f
        for (y in 0 until MaskHeight) {
            val py = abs(y + 0.5f - cy) - (cy - radius)
            for (x in 0 until MaskWidth) {
                val px = abs(x + 0.5f - cx) - (cx - radius)
                val qx = max(px, 0f)
                val qy = max(py, 0f)
                val distance =
                    sqrt(qx * qx + qy * qy) + min(max(px, py), 0f) - radius
                val t = (-distance / feather).coerceIn(0f, 1f)
                val alpha = (t * t * (3f - 2f * t) * 255f).roundToInt()
                pixels[y * MaskWidth + x] = (alpha shl 24) or 0x00FFFFFF
            }
        }
        return Bitmap.createBitmap(pixels, MaskWidth, MaskHeight, Bitmap.Config.ARGB_8888)
    }
}

@Composable
internal fun FeatheredWelcomeVideo(modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var videoView by remember { mutableStateOf<FeatheredVideoView?>(null) }
    AndroidView(
        factory = { context ->
            FeatheredVideoView(context).also { videoView = it }
        },
        onRelease = { it.release() },
        modifier = modifier.clearAndSetSemantics { },
    )
    DisposableEffect(lifecycleOwner, videoView) {
        val view = videoView ?: return@DisposableEffect onDispose {}
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> view.resume()
                    Lifecycle.Event.ON_PAUSE -> view.pause()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}
