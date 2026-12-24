package ai.elimu.megha.ui

import ai.elimu.megha.lesson.Consonant
import ai.elimu.megha.lesson.Syllable
import ai.elimu.megha.lesson.Vowel
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/** The end of a level: the child reads the level's syllables aloud to someone. */
@Composable
fun FinishedScreen(viewModel: GameViewModel, level: Consonant, stars: Int, heroHeight: Dp) {
    GameText("★".repeat(stars) + "☆".repeat(3 - stars), 52, color = Color(0xFFFFC94A))
    Astronaut(viewModel.mood, viewModel.mouth, heroHeight)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Vowel.entries.map { Syllable(level, it) }.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { syllable ->
                    RaisedButton(onClick = { viewModel.say(syllable) }, modifier = Modifier.size(92.dp)) {
                        GameText(syllable.text, 46)
                    }
                }
            }
        }
    }
    RaisedButton(
        onClick = viewModel::goHome,
        modifier = Modifier.size(130.dp, 88.dp),
        description = "Home",
        fill = SolidColor(Color(0xFF6EE06A)),
    ) { Icon(GameIcon.Home, 50.dp) }
}

/** Stars and rockets falling once. */
@Composable
fun Celebration() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight
        repeat(24) { index ->
            val x = remember { Random.nextFloat() * 0.92f }
            val y = remember { Random.nextFloat() * 0.15f }
            val start = remember { Random.nextInt(400) }
            val fall = remember { Animatable(0f) }
            LaunchedEffect(Unit) { fall.animateTo(1f, tween(1500, delayMillis = start)) }
            if (fall.value < 1f) {
                GameText(
                    listOf("⭐", "🚀", "✨", "🪐")[index % 4],
                    30,
                    Modifier
                        .offset(width * x, height * (y + 0.7f * fall.value))
                        .graphicsLayer {
                            rotationZ = 360f * fall.value
                            alpha = 1f - fall.value
                        },
                )
            }
        }
    }
}
