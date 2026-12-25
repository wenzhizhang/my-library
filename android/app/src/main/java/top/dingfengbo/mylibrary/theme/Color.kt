package top.dingfengbo.mylibrary.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Liquid Glass palette: cool teal ink over airy light, with a teal-green → cyan-blue → blue accent
 * family. Material roles stay tonal so stock components inherit the same colours; the glass
 * materials themselves live in [GlassPalette].
 */
internal val LightColors =
  lightColorScheme(
    primary = Color(0xFF0E9B8A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEFEA),
    onPrimaryContainer = Color(0xFF04382F),
    secondary = Color(0xFF1E86D8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E9FF),
    onSecondaryContainer = Color(0xFF082F55),
    tertiary = Color(0xFF3567DE),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCE5FF),
    onTertiaryContainer = Color(0xFF0B1F55),
    error = Color(0xFFE0342B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE1DE),
    onErrorContainer = Color(0xFF5C0A06),
    background = Color(0xFFEBF7F8),
    onBackground = Color(0xFF071B1F),
    surface = Color(0xFFF2FBFC),
    onSurface = Color(0xFF071B1F),
    surfaceVariant = Color(0xFFD6EAEC),
    onSurfaceVariant = Color(0xFF4D6670),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5FDFD),
    surfaceContainer = Color(0xFFECF8F9),
    surfaceContainerHigh = Color(0xFFE2F2F4),
    surfaceContainerHighest = Color(0xFFD8EBEE),
    outline = Color(0xFF6F8791),
    outlineVariant = Color(0xFFBED7DC),
    inverseSurface = Color(0xFF12282D),
    inverseOnSurface = Color(0xFFEDF9FA),
    inversePrimary = Color(0xFF58C9D1),
    scrim = Color(0xFF000000),
  )

internal val DarkColors =
  darkColorScheme(
    primary = Color(0xFF5FD8CE),
    onPrimary = Color(0xFF04382F),
    primaryContainer = Color(0xFF0A5D55),
    onPrimaryContainer = Color(0xFFCDEFEA),
    secondary = Color(0xFF8BC4FF),
    onSecondary = Color(0xFF082F55),
    secondaryContainer = Color(0xFF164A85),
    onSecondaryContainer = Color(0xFFD5E9FF),
    tertiary = Color(0xFFA6C0FF),
    onTertiary = Color(0xFF0B1F55),
    tertiaryContainer = Color(0xFF28438F),
    onTertiaryContainer = Color(0xFFDCE5FF),
    error = Color(0xFFFF7A70),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF061619),
    onBackground = Color(0xFFE3F7F8),
    surface = Color(0xFF0A1F24),
    onSurface = Color(0xFFE3F7F8),
    surfaceVariant = Color(0xFF18363D),
    onSurfaceVariant = Color(0xFFAECBD1),
    surfaceContainerLowest = Color(0xFF041013),
    surfaceContainerLow = Color(0xFF081A1F),
    surfaceContainer = Color(0xFF0D252B),
    surfaceContainerHigh = Color(0xFF143039),
    surfaceContainerHighest = Color(0xFF1B3D47),
    outline = Color(0xFF7D9AA3),
    outlineVariant = Color(0xFF2F4D55),
    inverseSurface = Color(0xFFE3F7F8),
    inverseOnSurface = Color(0xFF122A30),
    inversePrimary = Color(0xFF0D929C),
    scrim = Color(0xFF000000),
  )

/**
 * Translucent material tokens. Compose cannot sample what is already drawn behind a view, so the
 * backdrop-blur look from the web is rebuilt from three layers: a full-screen aurora background
 * ([top.dingfengbo.mylibrary.ui.common.LiquidGlassBackground]), a translucent gradient fill, and a
 * bright top-left border highlight with a soft coloured shadow.
 */
@Immutable
data class GlassPalette(
  val isDark: Boolean,
  val fillTop: Color,
  val fillBottom: Color,
  val fillStrongTop: Color,
  val fillStrongBottom: Color,
  val fillSoft: Color,
  val fillField: Color,
  val borderBright: Color,
  val borderSoft: Color,
  val shadow: Color,
  val accentStart: Color,
  val accentMid: Color,
  val accentEnd: Color,
  val onAccent: Color,
  val accentGlow: Color,
  val dangerStart: Color,
  val dangerEnd: Color,
  val scrim: Color,
)

private val LightGlassPalette =
  GlassPalette(
    isDark = false,
    fillTop = Color(0x8AFFFFFF),
    fillBottom = Color(0x47FFFFFF),
    fillStrongTop = Color(0xA8FFFFFF),
    fillStrongBottom = Color(0x66FFFFFF),
    fillSoft = Color(0x47FFFFFF),
    fillField = Color(0x70FFFFFF),
    borderBright = Color(0xD9FFFFFF),
    borderSoft = Color(0x59FFFFFF),
    shadow = Color(0xFF0C4A52),
    accentStart = Color(0xFF0E9B8A),
    accentMid = Color(0xFF1E86D8),
    accentEnd = Color(0xFF3567DE),
    onAccent = Color(0xFFFFFFFF),
    accentGlow = Color(0xFF0E9B8A),
    dangerStart = Color(0xFFFF5A4F),
    dangerEnd = Color(0xFFE0342B),
    scrim = Color(0x6610181C),
  )

private val DarkGlassPalette =
  GlassPalette(
    isDark = true,
    fillTop = Color(0x99102B34),
    fillBottom = Color(0x730B2028),
    fillStrongTop = Color(0xB312323E),
    fillStrongBottom = Color(0x8C0E2630),
    fillSoft = Color(0x1AFFFFFF),
    fillField = Color(0x24142C35),
    borderBright = Color(0x4DFFFFFF),
    borderSoft = Color(0x14FFFFFF),
    shadow = Color(0xFF010A0D),
    accentStart = Color(0xFF0A5D55),
    accentMid = Color(0xFF164A85),
    accentEnd = Color(0xFF28438F),
    onAccent = Color(0xFFCDEFEA),
    accentGlow = Color(0xFF1E86D8),
    dangerStart = Color(0xFFFF6A5E),
    dangerEnd = Color(0xFFD70015),
    scrim = Color(0x8C030D10),
  )

val LocalGlassPalette = staticCompositionLocalOf { LightGlassPalette }

/** The glass tokens for the active theme. */
@Composable
fun glassPalette(): GlassPalette = LocalGlassPalette.current

/** Recolours the accent ramp from a Material scheme; used by dynamic colour and by both static themes. */
internal fun glassPaletteFor(dark: Boolean, colors: ColorScheme): GlassPalette {
  val base = if (dark) DarkGlassPalette else LightGlassPalette
  return base.copy(
    accentStart = if (dark) colors.primaryContainer else colors.primary,
    accentMid = if (dark) colors.secondaryContainer else colors.secondary,
    accentEnd = if (dark) colors.tertiaryContainer else colors.tertiary,
    onAccent = if (dark) colors.onPrimaryContainer else colors.onPrimary,
    accentGlow = if (dark) colors.secondaryContainer else colors.primary,
  )
}

/**
 * Status tints the app shows outside Material's own roles (reading progress, wishlist, archived).
 * The dark steps are the same hues lifted to stay readable over deep glass.
 */
internal data class StatusPalette(
  val read: Color,
  val reading: Color,
  val unread: Color,
  val wishlist: Color,
  val archived: Color,
)

private val LightStatus =
  StatusPalette(
    read = Color(0xFF1F8A57),
    reading = Color(0xFF9A6A00),
    unread = Color(0xFF5A667C),
    wishlist = Color(0xFFB23A7A),
    archived = Color(0xFF5C6470),
  )

private val DarkStatus =
  StatusPalette(
    read = Color(0xFF7BE3B0),
    reading = Color(0xFFFFD36B),
    unread = Color(0xFFBEC9DE),
    wishlist = Color(0xFFFF9BCB),
    archived = Color(0xFFC2CBD6),
  )

/** The tints for the theme in use, so one call site reads correctly in light and in dark. */
@Composable
internal fun statusColors(): StatusPalette =
  if (LocalGlassPalette.current.isDark) DarkStatus else LightStatus
