package top.dingfengbo.mylibrary.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.auth.Session
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.theme.glassPalette
import top.dingfengbo.mylibrary.ui.common.GlassButton
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.drawSoftBlob
import top.dingfengbo.mylibrary.ui.common.glassSurface
import top.dingfengbo.mylibrary.ui.common.liquidGlassSurface
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * The landing page is deliberately offline: it only composes the reader's greeting, a daily line
 * and the ways into the app, so opening it never waits for the library to load.
 */
@Composable
fun HomeScreen(
    session: Session,
    onOpenBooks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val now by produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            delay(60_000L)
            value = LocalDateTime.now()
        }
    }
    val locale = Locale.getDefault()
    val dateText = remember(now.toLocalDate(), locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
            .withLocale(locale)
            .format(now.toLocalDate())
    }
    val date = LocalDate.of(now.year, now.month, now.dayOfMonth)
    val greetingRes = when (now.hour) {
        in 5..11 -> R.string.home_greeting_morning
        in 12..17 -> R.string.home_greeting_afternoon
        in 18..22 -> R.string.home_greeting_evening
        else -> R.string.home_greeting_night
    }
    val greeting = stringResource(greetingRes, session.username)
    val quoteRes = when (Math.floorMod(date.dayOfYear, 4)) {
        0 -> R.string.home_quote_1
        1 -> R.string.home_quote_2
        2 -> R.string.home_quote_3
        else -> R.string.home_quote_4
    }

    var appeared by remember { mutableStateOf(false) }
    val entrance by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "home entrance",
    )
    LaunchedEffect(Unit) { appeared = true }

    Box(modifier.fillMaxSize()) {
        HomeAmbientGlow(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .statusBarsPadding()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.lg)
                    .graphicsLayer {
                        alpha = entrance
                        translationY = (1f - entrance) * 20.dp.toPx()
                    },
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HomeHeader(dateText = dateText, username = session.username)
                    Spacer(Modifier.height(Spacing.sm))
                    HomeHeroArt(Modifier.fillMaxWidth().height(148.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = stringResource(R.string.home_headline),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    Text(
                        text = stringResource(quoteRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = Spacing.xs),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    GlassButton(onClick = onOpenBooks, modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(Spacing.sm))
                        Text(stringResource(R.string.home_open_library))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(dateText: String, username: String) {
    val initial = username.trim().take(1).uppercase(Locale.getDefault()).ifEmpty { "?" }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .glassSurface(shape = CircleShape, tone = GlassTone.Soft, elevation = 0.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .liquidGlassSurface(shape = CircleShape, accent = true, elevation = 10.dp)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = glassPalette().onAccent,
            )
        }
    }
}

/** Three slow light blooms behind the welcome content, so the page keeps breathing while idle. */
@Composable
private fun HomeAmbientGlow(modifier: Modifier = Modifier) {
    val palette = glassPalette()
    val transition = rememberInfiniteTransition(label = "home ambient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 14000, easing = LinearEasing)),
        label = "home ambient phase",
    )
    Canvas(modifier.clearAndSetSemantics { }) {
        val w = size.width
        val h = size.height
        val dx = sin(phase) * w * 0.06f
        val dy = cos(phase) * h * 0.03f
        drawSoftBlob(palette.accentStart, Offset(w * 0.14f + dx, h * 0.30f - dy), w * 0.72f, 0.20f)
        drawSoftBlob(palette.accentEnd, Offset(w * 0.88f - dx, h * 0.24f + dy), w * 0.66f, 0.16f)
        drawSoftBlob(palette.accentMid, Offset(w * 0.50f + dx * 0.5f, h * 0.64f + dy * 0.5f), w * 0.80f, 0.12f)
    }
}

@Composable
private fun HomeHeroArt(modifier: Modifier = Modifier) {
    val palette = glassPalette()
    val transition = rememberInfiniteTransition(label = "home hero")
    val bob by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "home hero bob",
    )
    val sway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "home hero sway",
    )
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 20000, easing = LinearEasing)),
        label = "home hero orbit",
    )
    val bobStep = with(LocalDensity.current) { 4.dp.toPx() }

    Box(modifier.clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(158.dp)
                .graphicsLayer {
                    val scale = 1f + bob * 0.03f
                    scaleX = scale
                    scaleY = scale
                    alpha = 0.76f + bob * 0.10f
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accentGlow.copy(alpha = 0.36f),
                            palette.accentEnd.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                    ),
                    shape = CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .size(166.dp)
                .graphicsLayer { rotationZ = orbit * 0.6f }
                .border(
                    width = 1.dp,
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.White.copy(alpha = 0.65f),
                            Color.Transparent,
                            palette.accentStart.copy(alpha = 0.55f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.65f),
                        )
                    ),
                    shape = CircleShape,
                ),
        )
        Box(
            modifier = Modifier
                .size(140.dp)
                .graphicsLayer { rotationZ = -orbit * 0.35f }
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
        )

        OrbitingDroplet(
            orbit = orbit,
            radiusX = 92f,
            radiusY = 56f,
            size = 14.dp,
            phase = 0f,
            colors = listOf(Color.White.copy(alpha = 0.92f), palette.accentStart.copy(alpha = 0.8f)),
            drift = bob * bobStep * 0.5f,
        )
        OrbitingDroplet(
            orbit = orbit,
            radiusX = 86f,
            radiusY = 52f,
            size = 9.dp,
            phase = 190f,
            colors = listOf(palette.accentEnd.copy(alpha = 0.95f), palette.accentMid.copy(alpha = 0.8f)),
            drift = -bob * bobStep * 0.5f,
        )

        HeroBook(
            width = 84.dp,
            height = 108.dp,
            offsetX = 36.dp,
            offsetY = (-4).dp,
            rotation = 11f + sway * 1.6f,
            cover = Brush.linearGradient(
                listOf(
                    palette.accentEnd.copy(alpha = 0.58f),
                    palette.accentStart.copy(alpha = 0.32f),
                    palette.fillStrongTop,
                )
            ),
            modifier = Modifier.graphicsLayer { translationY = -bob * bobStep * 0.7f },
            translucent = true,
        ) {
            BookTitleLines(alpha = 0.55f, inset = 18.dp)
        }
        HeroBook(
            width = 82.dp,
            height = 104.dp,
            offsetX = (-38).dp,
            offsetY = 2.dp,
            rotation = -11f - sway * 1.6f,
            cover = Brush.linearGradient(
                listOf(
                    palette.accentEnd.copy(alpha = 0.52f),
                    palette.accentMid.copy(alpha = 0.34f),
                    palette.fillStrongTop,
                )
            ),
            modifier = Modifier.graphicsLayer { translationY = bob * bobStep * 0.55f },
            translucent = true,
        ) {
            BookTitleLines(alpha = 0.5f, inset = 18.dp)
        }
        HeroBook(
            width = 104.dp,
            height = 132.dp,
            offsetX = 0.dp,
            offsetY = 0.dp,
            rotation = -3.5f + sway * 0.8f,
            cover = Brush.linearGradient(
                listOf(palette.accentStart, palette.accentMid, palette.accentEnd)
            ),
            modifier = Modifier.graphicsLayer { translationY = -bob * bobStep },
        ) {
            BookTitleLines(alpha = 0.78f, inset = 22.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 14.dp)
                    .width(7.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(Color.White.copy(alpha = 0.34f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
            )
        }
    }
}

@Composable
private fun BoxScope.OrbitingDroplet(
    orbit: Float,
    radiusX: Float,
    radiusY: Float,
    size: Dp,
    phase: Float,
    colors: List<Color>,
    drift: Float,
) {
    val palette = glassPalette()
    val angle = Math.toRadians((orbit + phase).toDouble())
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .offset(
                x = (radiusX * cos(angle)).toFloat().dp,
                y = (radiusY * sin(angle)).toFloat().dp,
            )
            .size(size)
            .graphicsLayer { translationY = drift }
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = palette.accentGlow.copy(alpha = 0.4f),
                spotColor = palette.accentGlow.copy(alpha = 0.4f),
            )
            .clip(CircleShape)
            .background(Brush.linearGradient(colors), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
    )
}

@Composable
private fun HeroBook(
    width: Dp,
    height: Dp,
    offsetX: Dp,
    offsetY: Dp,
    rotation: Float,
    cover: Brush,
    modifier: Modifier = Modifier,
    translucent: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val palette = glassPalette()
    val shape = RoundedCornerShape(10.dp)
    val rim = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.82f),
            Color.White.copy(alpha = 0.2f),
            Color.White.copy(alpha = 0.5f),
        ),
        start = Offset.Zero,
        end = Offset.Infinite,
    )
    Box(
        modifier = modifier
            .offset(x = offsetX, y = offsetY)
            .size(width, height)
            .graphicsLayer { rotationZ = rotation },
    ) {
        // The page block peeks out under the cover, so the stack reads as books rather than tiles.
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = shape,
                    ambientColor = palette.shadow.copy(alpha = if (palette.isDark) 0.45f else 0.22f),
                    spotColor = palette.shadow.copy(alpha = if (palette.isDark) 0.45f else 0.22f),
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.78f),
                            Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.46f),
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.4f), shape),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .shadow(
                    elevation = 18.dp,
                    shape = shape,
                    ambientColor = palette.accentGlow.copy(alpha = if (translucent) 0.25f else 0.4f),
                    spotColor = palette.accentGlow.copy(alpha = if (translucent) 0.25f else 0.4f),
                )
                .clip(shape)
                .background(cover)
                .border(width = 1.dp, brush = rim, shape = shape),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.06f),
                            ),
                            start = Offset.Zero,
                            end = Offset.Infinite,
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 11.dp)
                    .fillMaxHeight()
                    .padding(vertical = 12.dp)
                    .width(1.dp)
                    .background(Color.White.copy(alpha = 0.36f)),
            )
            content()
        }
    }
}

@Composable
private fun BoxScope.BookTitleLines(alpha: Float, inset: Dp) {
    Column(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(start = inset, top = 20.dp, end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = alpha)),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.4f)
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = alpha * 0.7f)),
        )
    }
}

