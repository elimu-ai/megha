package ai.elimu.megha.ui

import ai.elimu.megha.R
import ai.elimu.megha.lesson.Step
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

@Composable
fun GameApp(viewModel: GameViewModel) {
    val screen = viewModel.screen
    BackHandler(enabled = screen != Screen.Home) { viewModel.goHome() }

    // Letters are sized to fit their buttons, so the system font size is not applied
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1f)) {
        Box(Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(R.drawable.bg),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                val heroHeight = if (maxHeight < 620.dp) maxHeight * 0.2f else min(maxHeight * 0.27f, 260.dp)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (screen) {
                        Screen.Home -> HomeScreen(viewModel, heroHeight)
                        is Screen.Playing -> key(screen.turn) {
                            when (screen.turn.step) {
                                is Step.Blend -> BlendScreen(viewModel, screen.turn, heroHeight)
                                is Step.Listen -> ListenScreen(viewModel, screen.turn, heroHeight)
                                is Step.Read -> ReadScreen(viewModel, screen.turn, heroHeight)
                            }
                        }
                        is Screen.Finished -> FinishedScreen(viewModel, screen.syllables, screen.stars, heroHeight)
                    }
                }
            }
            if (screen is Screen.Finished) Celebration()
        }
    }
}
