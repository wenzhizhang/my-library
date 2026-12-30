package top.dingfengbo.mylibrary

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import top.dingfengbo.mylibrary.data.AppLanguage
import top.dingfengbo.mylibrary.data.LanguagePreferences
import top.dingfengbo.mylibrary.theme.MyLibraryTheme
import top.dingfengbo.mylibrary.ui.common.LanguageDissolveMillis
import top.dingfengbo.mylibrary.ui.common.LanguageParticleFrame
import top.dingfengbo.mylibrary.ui.common.LanguageParticleOverlay
import top.dingfengbo.mylibrary.ui.common.LanguageParticlePhase
import top.dingfengbo.mylibrary.ui.common.LanguageRebuildMillis
import top.dingfengbo.mylibrary.ui.common.LiquidGlassBackground
import top.dingfengbo.mylibrary.ui.common.buildLanguageParticleField

private const val DissolveSettleMillis = 40L
private const val RebuildSettleMillis = 60L
private const val FallbackPauseMillis = 120L

private data class LanguageTransitionState(
    val displayedLanguage: AppLanguage,
    val capturing: Boolean = false,
    val contentHidden: Boolean = false,
    val particleFrame: LanguageParticleFrame? = null,
)

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguagePreferences.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = (application as MyLibraryApp).container

        enableEdgeToEdge()
        setContent {
            val background by container.backgroundState.url.collectAsState()
            val dynamicColor by container.uiPreferences.dynamicColor.collectAsState(initial = false)
            val targetLanguage by container.languageController.language.collectAsState()
            val density = LocalDensity.current
            val backgroundLayer = rememberGraphicsLayer()
            val contentLayer = rememberGraphicsLayer()
            var transition by remember {
                mutableStateOf(LanguageTransitionState(displayedLanguage = targetLanguage))
            }
            val displayedLanguage = transition.displayedLanguage

            LaunchedEffect(targetLanguage) {
                if (targetLanguage == transition.displayedLanguage) {
                    transition = transition.copy(capturing = false, contentHidden = false, particleFrame = null)
                    return@LaunchedEffect
                }
                val job = coroutineContext[Job]
                try {
                    val sampleStep = with(density) { 2.dp.toPx() }
                    transition = transition.copy(capturing = true)
                    withFrameNanos { }
                    withFrameNanos { }
                    val pageBackground = backgroundLayer.captureSoftwareBitmap()
                    val oldBitmap =
                        contentLayer.captureSoftwareBitmap()?.let { foreground ->
                            compositePage(pageBackground, foreground)
                        }
                    if (oldBitmap != null) {
                        transition =
                            transition.copy(
                                contentHidden = true,
                                particleFrame =
                                    LanguageParticleFrame(
                                        phase = LanguageParticlePhase.Dissolve,
                                        bitmap = oldBitmap,
                                        field = buildLanguageParticleField(oldBitmap, sampleStep),
                                    ),
                            )
                        delay(LanguageDissolveMillis + DissolveSettleMillis)
                    } else {
                        transition = transition.copy(contentHidden = true)
                        delay(FallbackPauseMillis)
                    }
                    transition = transition.copy(displayedLanguage = targetLanguage)
                    withFrameNanos { }
                    withFrameNanos { }
                    val newBitmap =
                        contentLayer.captureSoftwareBitmap()?.let { foreground ->
                            compositePage(pageBackground, foreground)
                        }
                    if (newBitmap != null) {
                        transition =
                            transition.copy(
                                particleFrame =
                                    LanguageParticleFrame(
                                        phase = LanguageParticlePhase.Rebuild,
                                        bitmap = newBitmap,
                                        field = buildLanguageParticleField(newBitmap, sampleStep),
                                    ),
                            )
                        delay(LanguageRebuildMillis + RebuildSettleMillis)
                    } else {
                        delay(FallbackPauseMillis)
                    }
                } finally {
                    if (job?.isCancelled != true) {
                        transition =
                            transition.copy(capturing = false, contentHidden = false, particleFrame = null)
                    }
                }
            }

            SideEffect { Locale.setDefault(displayedLanguage.locale) }

            val localizedContext =
                remember(displayedLanguage) {
                    LanguagePreferences.localizedContext(this@MainActivity, displayedLanguage)
                }
            val configuration = localizedContext.resources.configuration
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides configuration,
                LocalResources provides localizedContext.resources,
                // The localized configuration context is not the Activity, so keep the registry tied
                // to MainActivity for rememberLauncherForActivityResult callers.
                LocalActivityResultRegistryOwner provides this@MainActivity,
            ) {
                MyLibraryTheme(dynamicColor = dynamicColor) {
                    Box(Modifier.fillMaxSize()) {
                        Box(
                            Modifier.fillMaxSize().then(
                                if (transition.capturing) {
                                    Modifier.drawWithContent {
                                        backgroundLayer.record {
                                            this@drawWithContent.drawContent()
                                        }
                                        drawLayer(backgroundLayer)
                                    }
                                } else {
                                    Modifier
                                }
                            )
                        ) {
                            LiquidGlassBackground(url = background)
                        }
                        Box(
                            Modifier.fillMaxSize().then(
                                if (transition.capturing) {
                                    Modifier.drawWithContent {
                                        val state = transition
                                        contentLayer.record {
                                            this@drawWithContent.drawContent()
                                        }
                                        if (!state.contentHidden) drawLayer(contentLayer)
                                    }
                                } else {
                                    Modifier
                                }
                            )
                        ) {
                            AppNavigation(container, background)
                        }
                        transition.particleFrame?.let { frame ->
                            LanguageParticleOverlay(frame = frame, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

private suspend fun GraphicsLayer.captureSoftwareBitmap(): Bitmap? =
    try {
        val bitmap = toImageBitmap().asAndroidBitmap()
        if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap
        else bitmap.copy(Bitmap.Config.ARGB_8888, false)
    } catch (_: Throwable) {
        null
    }

private fun compositePage(background: Bitmap?, foreground: Bitmap): Bitmap? {
    val width = background?.width ?: foreground.width
    val height = background?.height ?: foreground.height
    if (width <= 0 || height <= 0) return null
    return try {
        val page = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(page)
        if (background != null) canvas.drawBitmap(background, 0f, 0f, null)
        canvas.drawBitmap(foreground, 0f, 0f, null)
        page
    } catch (_: Throwable) {
        null
    }
}
