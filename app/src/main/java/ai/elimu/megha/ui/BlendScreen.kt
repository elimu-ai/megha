package ai.elimu.megha.ui

import ai.elimu.megha.lesson.LetterSound
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

private val TILE_WIDTH = 128.dp
private val TILE_HEIGHT = 136.dp

@Composable
fun BlendScreen(viewModel: GameViewModel, turn: Turn, heroHeight: Dp) {
    val syllable = turn.step.syllable
    TopBar(onReplay = { viewModel.replay(turn) }, onHome = viewModel::goHome, progress = turn.progress)
    Astronaut(viewModel.mood, viewModel.mouth, heroHeight)
    BoxWithConstraints(Modifier.fillMaxWidth().height(220.dp)) {
        val width = min(maxWidth, 440.dp)
        if (turn.merged) {
            MergedSyllable(syllable.text) { viewModel.sayBlend(syllable) }
        } else {
            // How far each tile has been dragged towards the other
            var leftDrag by remember(turn) { mutableFloatStateOf(0f) }
            var rightDrag by remember(turn) { mutableFloatStateOf(0f) }
            var dragging by remember(turn) { mutableStateOf(false) }
            val density = LocalDensity.current
            fun drag(isLeft: Boolean, delta: Float) {
                if (turn.merging) return
                with(density) {
                    val limit = (width - TILE_WIDTH).toPx()
                    if (isLeft) leftDrag = (leftDrag + delta).coerceIn(0f, limit)
                    else rightDrag = (rightDrag - delta).coerceIn(0f, limit)
                    val gap = (width - TILE_WIDTH * 2).toPx() - leftDrag - rightDrag
                    if (gap < 8.dp.toPx()) viewModel.merge(turn)
                }
            }

            fun release() {
                dragging = false
                if (!turn.merging) {
                    leftDrag = 0f
                    rightDrag = 0f
                }
            }

            val meeting = width / 2 - TILE_WIDTH / 2
            val spec = if (dragging && !turn.merging) snap<Dp>() else tween(300)
            val leftX by animateDpAsState(
                if (turn.merging) meeting else with(density) { leftDrag.toDp() }, spec, label = "left"
            )
            val rightX by animateDpAsState(
                if (turn.merging) meeting else with(density) { rightDrag.toDp() }, spec, label = "right"
            )

            // Each tile starts on the side where its sound is read
            fun Modifier.side(isLeft: Boolean, scope: BoxScope) = with(scope) {
                if (isLeft) align(Alignment.TopStart).offset(leftX, 30.dp)
                else align(Alignment.TopEnd).offset(-rightX, 30.dp)
            }

            Box(Modifier.size(width, 220.dp).align(Alignment.TopCenter)) {
                GameText("+", 52, Modifier.align(Alignment.TopCenter).padding(top = 62.dp), Cream)
                SoundTile(
                    letter = syllable.first.spokenLetters,
                    hint = vowelSignHint(syllable.first),
                    colors = listOf(Color(0xFFFFD9B8), Color(0xFFF08A5B)),
                    modifier = Modifier.side(true, this),
                    onTap = { viewModel.tapSound(turn, isFirst = true) },
                    onDrag = { drag(true, it) },
                    onDragStarted = { dragging = true },
                    onDragStopped = { release() },
                )
                SoundTile(
                    letter = syllable.second.spokenLetters,
                    hint = vowelSignHint(syllable.second),
                    colors = listOf(Color(0xFFD5FBF2), Color(0xFF5FBFAE)),
                    modifier = Modifier.side(false, this),
                    onTap = { viewModel.tapSound(turn, isFirst = false) },
                    onDrag = { drag(false, it) },
                    onDragStarted = { dragging = true },
                    onDragStopped = { release() },
                )
            }
        }
    }
    RaisedButton(
        onClick = viewModel::advance,
        modifier = Modifier.size(130.dp, 88.dp),
        description = "Next",
        fill = Brush.linearGradient(listOf(Color(0xFF6EE06A), Color(0xFF6EE06A))),
        enabled = turn.merged,
        dimmed = if (turn.merged) 1f else 0.35f,
    ) { Icon(GameIcon.Next, 50.dp) }
}

/** How the letters are written within a syllable, if that differs from how they are on their own. */
private fun vowelSignHint(letterSound: LetterSound) =
    "◌${letterSound.letters}".takeIf { letterSound.letters != letterSound.spokenLetters }

/** A sound with a face, which can be tapped to hear it or dragged to the other one. */
@Composable
private fun SoundTile(
    letter: String,
    colors: List<Color>,
    modifier: Modifier,
    onTap: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragStarted: () -> Unit,
    onDragStopped: () -> Unit,
    hint: String? = null,
) {
    val dragState = rememberDraggableState(onDrag)
    RaisedButton(
        onClick = onTap,
        modifier = modifier.size(TILE_WIDTH, TILE_HEIGHT).draggable(
            state = dragState,
            orientation = Orientation.Horizontal,
            onDragStarted = { onDragStarted() },
            onDragStopped = { onDragStopped() },
        ),
        shape = CircleShape,
        fill = Brush.radialGradient(colors),
    ) {
        Box(Modifier.size(TILE_WIDTH, TILE_HEIGHT)) {
            Eyes()
            GameText(letter, 68, Modifier.align(Alignment.Center).padding(top = 18.dp))
            if (hint != null) {
                GameText(hint, 22, Modifier.align(Alignment.BottomCenter).alpha(0.7f))
            }
        }
    }
}

@Composable
private fun BoxScope.Eyes() {
    Canvas(Modifier.matchParentSize()) {
        listOf(36.dp, TILE_WIDTH - 49.dp).forEach { left ->
            drawOval(Ink, Offset(left.toPx(), 14.dp.toPx()), Size(13.dp.toPx(), 17.dp.toPx()))
            drawCircle(Color.White, 3.dp.toPx(), Offset(left.toPx() + 5.dp.toPx(), 19.dp.toPx()))
        }
    }
}

@Composable
private fun BoxScope.MergedSyllable(text: String, onClick: () -> Unit) {
    val scale = remember(text) { Animatable(0.2f) }
    LaunchedEffect(text) {
        scale.animateTo(1f, keyframes {
            durationMillis = 450
            1.12f at 315
        })
    }
    Box(
        Modifier.align(Alignment.TopCenter).size(210.dp, 200.dp).graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        contentAlignment = Alignment.Center,
    ) {
        // Glow
        Box(
            Modifier.size(260.dp).background(
                Brush.radialGradient(0.6f to Color(0xAAFFD56A), 1f to Color.Transparent), CircleShape
            )
        )
        RaisedButton(
            onClick = onClick,
            modifier = Modifier.size(200.dp),
            shape = CircleShape,
            fill = Brush.radialGradient(listOf(Color(0xFFFFFBE0), Color(0xFFFFD56A))),
        ) { GameText(text, 110) }
    }
}
