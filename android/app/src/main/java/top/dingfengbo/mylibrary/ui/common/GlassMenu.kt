package top.dingfengbo.mylibrary.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.dingfengbo.mylibrary.theme.CardElevation
import top.dingfengbo.mylibrary.theme.Spacing
import top.dingfengbo.mylibrary.theme.glassPalette

private const val MenuEnterMillis = 260
private const val MenuEnterStaggerMillis = 34L
private const val MenuHighlightMillis = 110
private const val MenuFlowMillis = 380
private const val MenuExitMillis = 240
private val MenuWidth = 216.dp
private val MenuSlideDistance = 44.dp

/**
 * A frameless vertical menu near the bottom of the screen: each option is its own narrow glass
 * capsule and springs into place in a short cascade. Selecting one highlights it, sends a liquid
 * drop flowing right and swelling, then hands off to [onSelect] while the menu fades away.
 */
@Composable
fun GlassMenuDialog(
    labels: List<String>,
    onDismissRequest: () -> Unit,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = MenuWidth,
) {
    val palette = glassPalette()
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    SideEffect {
        (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
    }

    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    val centers = remember { mutableMapOf<Int, Offset>() }
    var selectedIndex by remember { mutableStateOf(-1) }
    var selectedCenter by remember { mutableStateOf(Offset.Zero) }
    var animating by remember { mutableStateOf(false) }

    val enter = remember { Animatable(0f) }
    val highlight = remember { Animatable(0f) }
    val flow = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(MenuEnterMillis, easing = FastOutSlowInEasing))
    }

    Dialog(
        onDismissRequest = { if (!animating) onDismissRequest() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha =
                        enter.value.coerceIn(0f, 1f) * (1f - exit.value.coerceIn(0f, 1f))
                }
                .onGloballyPositioned { rootOrigin = it.positionInRoot() },
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(palette.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (!animating) onDismissRequest()
                    },
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = Spacing.lg)
                    .width(width),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                labels.forEachIndexed { index, label ->
                    val selected = selectedIndex == index
                    val dimmed = selectedIndex >= 0 && !selected
                    MenuOption(
                        label = label,
                        index = index,
                        highlight = if (selected) highlight.value else 0f,
                        dim = if (dimmed) flow.value else 0f,
                        enabled = !animating,
                        onClick = {
                            if (!animating) {
                                animating = true
                                selectedIndex = index
                                selectedCenter = (centers[index] ?: Offset.Zero) - rootOrigin
                                scope.launch {
                                    highlight.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = MenuHighlightMillis,
                                            easing = FastOutSlowInEasing,
                                        ),
                                    )
                                    flow.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = MenuFlowMillis,
                                            easing = FastOutSlowInEasing,
                                        ),
                                    )
                                    onSelect(index)
                                    exit.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = MenuExitMillis,
                                            easing = FastOutSlowInEasing,
                                        ),
                                    )
                                    onDismissRequest()
                                }
                            }
                        },
                        modifier = Modifier.onGloballyPositioned {
                            centers[index] = it.boundsInRoot().center
                        },
                    )
                }
            }

            if (selectedIndex >= 0 && flow.value > 0f) {
                LiquidTravelDrop(
                    centerX = selectedCenter.x,
                    centerY = selectedCenter.y,
                    progress = flow.value,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun MenuOption(
    label: String,
    index: Int,
    highlight: Float,
    dim: Float,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = glassPalette()
    val appear = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(Unit) {
        if (index > 0) delay(index * MenuEnterStaggerMillis)
        appear.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.5f, stiffness = 360f),
        )
    }
    val labelColor = lerp(
        MaterialTheme.colorScheme.onSurface,
        palette.onAccent,
        highlight.coerceIn(0f, 1f),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val entered = appear.value
                val settled = entered.coerceIn(0f, 1f)
                val pressedScale = 1f + 0.04f * highlight
                scaleX = (0.58f + 0.42f * entered) * pressedScale
                scaleY = (0.58f + 0.42f * entered) * pressedScale
                translationY = (1f - settled) * MenuSlideDistance.toPx()
                alpha = settled * (1f - 0.78f * dim)
            },
    ) {
        Box(
            Modifier
                .matchParentSize()
                .liquidGlassSurface(
                    shape = CircleShape,
                    accent = false,
                    elevation = CardElevation,
                ),
        )
        if (highlight > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(
                        brush = liquidAccentGradient(palette),
                        shape = CircleShape,
                        alpha = highlight.coerceIn(0f, 1f),
                    ),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    onClick = onClick,
                )
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
            )
        }
    }
}
