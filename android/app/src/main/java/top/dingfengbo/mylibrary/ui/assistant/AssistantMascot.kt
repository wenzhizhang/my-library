package top.dingfengbo.mylibrary.ui.assistant

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import top.dingfengbo.mylibrary.R

private const val IdleBeforeSleepMillis = 60_000L
private const val SleepPhaseMillis = 60_000L

/** Mirrors the web mascot: one minute idle starts sleep, then awake/sleep alternate each minute. */
internal fun sleepingFoxSleeping(idleMillis: Long): Boolean {
    if (idleMillis < IdleBeforeSleepMillis) return false
    val phase = (idleMillis - IdleBeforeSleepMillis) / SleepPhaseMillis
    return phase % 2 == 0L
}

@Stable
internal class SleepingFoxState {
    var sleeping by mutableStateOf(false)
        private set

    private var lastActivity = System.currentTimeMillis()

    fun touch() {
        lastActivity = System.currentTimeMillis()
        sleeping = false
    }

    fun tick(now: Long = System.currentTimeMillis()) {
        sleeping = sleepingFoxSleeping(now - lastActivity)
    }
}

@Composable
internal fun rememberSleepingFox(): SleepingFoxState {
    val state = remember { SleepingFoxState() }
    LaunchedEffect(state) {
        while (true) {
            delay(1_000L)
            state.tick()
        }
    }
    return state
}

/** The assistant's fox avatar, using the same awake and sleeping animations as the web panel. */
@Composable
internal fun AssistantMascot(
    sleeping: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    AsyncImage(
        model = if (sleeping) R.raw.assistant_fox_sleep else R.raw.assistant_fox,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier =
            modifier.size(
                width = if (sleeping) size * (6f / 7f) else size,
                height = if (sleeping) size * (8f / 7f) else size,
            ),
    )
}
