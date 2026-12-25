package top.dingfengbo.mylibrary.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * The app's Liquid Glass theme.
 *
 * The Material scheme paints ordinary controls; [GlassPalette] supplies the translucent material
 * tokens. The window background is always transparent so the aurora layer painted behind the
 * navigation host reads through every Scaffold and Surface.
 *
 * [dynamicColor] stays opt-in: when enabled the accent ramp follows the wallpaper while the glass
 * materials keep their structure.
 */
@Composable
fun MyLibraryTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColors
      else -> LightColors
    }

  val glassPalette =
    remember(colorScheme, darkTheme) {
      glassPaletteFor(dark = darkTheme, colors = colorScheme)
    }

  CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
    MaterialTheme(
      colorScheme = colorScheme.copy(background = Color.Transparent),
      typography = Typography,
      shapes = AppShapes,
      content = content,
    )
  }
}
