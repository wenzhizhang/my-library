package top.dingfengbo.mylibrary.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.auth.Session
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.theme.glassPalette
import top.dingfengbo.mylibrary.ui.common.GlassOutlinedButton
import top.dingfengbo.mylibrary.ui.common.GlassTone
import top.dingfengbo.mylibrary.ui.common.drawSoftBlob
import top.dingfengbo.mylibrary.ui.common.glassSurface
import top.dingfengbo.mylibrary.ui.common.liquidGlassSurface

/**
 * The landing page is deliberately offline: it only composes the reader's greeting, a daily line
 * and the ways into the app, so opening it never waits for the library to load.
 */
@Composable
fun HomeScreen(
    session: Session?,
    onLogin: (() -> Unit)? = null,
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
    val greetingRes =
        when (now.hour) {
            in 5..11 ->
                if (session != null) R.string.home_greeting_morning
                else R.string.home_greeting_guest_morning
            in 12..17 ->
                if (session != null) R.string.home_greeting_afternoon
                else R.string.home_greeting_guest_afternoon
            in 18..22 ->
                if (session != null) R.string.home_greeting_evening
                else R.string.home_greeting_guest_evening
            else ->
                if (session != null) R.string.home_greeting_night
                else R.string.home_greeting_guest_night
        }
    val greeting =
        if (session != null) stringResource(greetingRes, session.username)
        else stringResource(greetingRes)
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
                    .then(if (session == null) Modifier.navigationBarsPadding() else Modifier)
                    .padding(vertical = Spacing.lg)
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
                    HomeHeader(
                        dateText = dateText,
                        username = session?.username,
                        modifier = Modifier.padding(horizontal = Spacing.xl),
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    FeatheredWelcomeVideo(
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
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
                            text = stringResource(
                                if (session != null) R.string.home_headline
                                else R.string.home_headline_guest
                            ),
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
                }

                if (session == null && onLogin != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.xl)
                            .padding(top = Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        GlassOutlinedButton(onClick = onLogin, modifier = Modifier.width(200.dp)) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(Spacing.sm))
                            Text(stringResource(R.string.auth_login_action))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    dateText: String,
    username: String?,
    modifier: Modifier = Modifier,
) {
    val initial = username?.trim().orEmpty().take(1).uppercase(Locale.getDefault())
    Row(
        modifier = modifier.fillMaxWidth(),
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
            if (initial.isNotEmpty()) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = glassPalette().onAccent,
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = glassPalette().onAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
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
