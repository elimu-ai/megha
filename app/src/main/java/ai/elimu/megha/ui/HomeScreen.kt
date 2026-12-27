package ai.elimu.megha.ui

import ai.elimu.megha.lesson.Level
import ai.elimu.megha.lesson.isUnlocked
import ai.elimu.megha.lesson.starsOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp

private val planetColors = listOf(0xFFF6A26B, 0xFF7FD0C4, 0xFFD7A8EE, 0xFFF59AB5, 0xFFA9C8F5).map(::Color)

@Composable
fun HomeScreen(viewModel: GameViewModel, heroHeight: androidx.compose.ui.unit.Dp) {
    TopBar(onReplay = viewModel::sayHomeInstruction)
    Astronaut(viewModel.mood, viewModel.mouth, heroHeight)
    Column(
        Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        val levels = viewModel.syllabary?.levels
        // Nothing can be blended yet
        if (levels?.isEmpty() == true) {
            RaisedButton(
                onClick = viewModel::sayHomeInstruction,
                modifier = Modifier.align(Alignment.CenterHorizontally).size(120.dp),
                description = "Learn letter sounds first",
                shape = CircleShape,
            ) { GameText("🔒", 56) }
        }
        levels.orEmpty().chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { level -> LevelButton(viewModel, levels.orEmpty(), level) }
                // Keep the second row in the same columns as the first
                repeat(3 - row.size) { Spacer(Modifier.size(96.dp)) }
            }
        }
    }
    Spacer(Modifier.size(1.dp))
}

@Composable
private fun LevelButton(viewModel: GameViewModel, levels: List<Level>, level: Level) {
    val unlocked = isUnlocked(level, levels, viewModel.recall)
    val stars = starsOf(level, viewModel.stars)
    RaisedButton(
        onClick = { viewModel.chooseLevel(level) },
        modifier = Modifier.size(96.dp),
        description = if (unlocked) "Level ${level.label}" else "Locked level",
        shape = CircleShape,
        fill = SolidColor(planetColors[levels.indexOf(level) % planetColors.size]),
        dimmed = if (unlocked) 1f else 0.45f,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GameText(if (unlocked) level.label else "🔒", 40)
            GameText(if (stars > 0) "★".repeat(stars) else "☆☆☆", 15)
        }
    }
}
