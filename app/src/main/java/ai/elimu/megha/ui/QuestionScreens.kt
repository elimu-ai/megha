package ai.elimu.megha.ui

import ai.elimu.megha.lesson.Syllable
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Hear a syllable, then tap its letters. */
@Composable
fun ListenScreen(viewModel: GameViewModel, turn: Turn, heroHeight: Dp) {
    TopBar(onReplay = { viewModel.replay(turn) }, onHome = viewModel::goHome, progress = turn.progress)
    Astronaut(viewModel.mood, viewModel.mouth, heroHeight)
    RoundButton(GameIcon.Speaker, "Hear the syllable", { viewModel.replay(turn) }, size = 120.dp, iconSize = 64.dp)
    Choices(turn) { option ->
        Choice(turn, option, onClick = { viewModel.answer(turn, option) }) { GameText(option.text, 52) }
    }
}

/** Read a syllable, then find its sound and confirm. */
@Composable
fun ReadScreen(viewModel: GameViewModel, turn: Turn, heroHeight: Dp) {
    TopBar(onReplay = { viewModel.replay(turn) }, onHome = viewModel::goHome, progress = turn.progress)
    Astronaut(viewModel.mood, viewModel.mouth, heroHeight)
    val shape = RoundedCornerShape(40.dp)
    Box(
        Modifier
            .widthIn(min = 200.dp)
            .background(Cream, shape)
            .border(5.dp, Ink, shape)
            // The vertical padding keeps matras above the letter from being covered by the border
            .padding(horizontal = 36.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { GameText(turn.step.syllable.text, 108) }
    Choices(turn) { option ->
        Choice(turn, option, onClick = { viewModel.pick(turn, option) }) { Icon(GameIcon.Speaker, 48.dp) }
    }
    val ready = turn.picked != null && turn.correct == null
    RaisedButton(
        onClick = { turn.picked?.let { viewModel.answer(turn, it) } },
        modifier = Modifier.size(130.dp, 88.dp),
        description = "Check",
        fill = SolidColor(Color(0xFF6EE06A)),
        enabled = ready,
        dimmed = if (ready) 1f else 0.35f,
    ) { Icon(GameIcon.Tick, 50.dp) }
}

@Composable
private fun Choices(turn: Turn, choice: @Composable (Syllable) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        turn.options.forEach { choice(it) }
    }
}

/** One of three choices. Turns green, or red with a shake and a vibration, once it has been answered. */
@Composable
private fun Choice(turn: Turn, option: Syllable, onClick: () -> Unit, content: @Composable () -> Unit) {
    val picked = turn.picked == option
    val color = when {
        !picked -> Cream
        turn.correct == true -> Color(0xFF9FF08F)
        turn.correct == false -> Color(0xFFFFB0A8)
        else -> Color(0xFFFFE27A)
    }
    val wrong = picked && turn.correct == false
    val shake = remember(turn, option) { Animatable(0f) }
    val vibrator = LocalContext.current.getSystemService(Vibrator::class.java)
    LaunchedEffect(wrong) {
        if (wrong) {
            vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
            shake.animateTo(0f, keyframes {
                durationMillis = 500
                -16f at 60
                16f at 160
                -12f at 260
                12f at 350
                -6f at 430
            })
        }
    }
    RaisedButton(
        onClick = onClick,
        modifier = Modifier.size(100.dp, 112.dp).graphicsLayer { translationX = shake.value * density },
        description = "Choice ${turn.options.indexOf(option) + 1}",
        fill = SolidColor(color),
    ) { content() }
}
