package ai.elimu.megha.ui

import ai.elimu.megha.R
import ai.elimu.megha.audio.MouthFrame
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// The size of astronaut.png, which mouth positions refer to
private const val ART_WIDTH = 486f
private const val ART_HEIGHT = 547f

/** The guide. It floats, spins when happy, wobbles on a mistake, and moves its mouth with the sounds. */
@Composable
fun Astronaut(mood: Mood, mouth: MouthFrame?, height: Dp, modifier: Modifier = Modifier) {
    val floating by rememberInfiniteTransition(label = "float").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "float",
    )
    val reaction = remember { Animatable(0f) }
    LaunchedEffect(mood) {
        reaction.snapTo(0f)
        when (mood) {
            Mood.HAPPY -> reaction.animateTo(1f, tween(1100))
            Mood.OH -> reaction.animateTo(2f, tween(1000, easing = LinearEasing))
            Mood.SMILE -> Unit
        }
    }
    // Zoom in while talking, so the mouth is easy to watch
    val zoom by animateFloatAsState(if (mouth == null) 1f else 1.2f, tween(250), label = "zoom")

    Box(
        modifier
            .size(height * (ART_WIDTH / ART_HEIGHT), height)
            .graphicsLayer {
                val drift = (1f - cos(2f * PI.toFloat() * floating)) / 2f
                val value = reaction.value
                translationY = -14f * density * drift
                rotationZ = 5f * drift
                if (mood == Mood.HAPPY) {
                    val jump = sin(PI.toFloat() * value)
                    rotationZ += 360f * value
                    translationY -= 20f * density * jump
                    scaleX = 1f + 0.12f * jump
                    scaleY = scaleX
                } else if (mood == Mood.OH) {
                    rotationZ += 9f * sin(2f * PI.toFloat() * value)
                }
            }
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                transformOrigin = TransformOrigin(0.58f, 0.45f)
            }
        ) {
            Image(
                painter = painterResource(if (mouth == null) R.drawable.astronaut else R.drawable.astronaut_nomouth),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
            if (mouth != null) {
                Canvas(Modifier.fillMaxSize()) {
                    val factor = size.width / ART_WIDTH
                    withTransform({
                        scale(factor, factor, pivot = Offset.Zero)
                        translate(281f, 247f)
                        rotate(-28f, pivot = Offset.Zero)
                        scale(1.1f, 1.1f * mouth.open, pivot = Offset.Zero)
                    }) { drawMouth(mouth.shape) }
                }
            }
        }
    }
}

private val Lip = Color(0xFF3A1830)
private val RoundLip = Color(0xFFB8405C)
private val Inside = Color(0xFF5B1F3A)
private val Tongue = Color(0xFFF0718A)

private val closedLips = PathParser().parsePathString("M-30-2Q0 7 30-2").toPath()
private val raisedTongue =
    PathParser().parsePathString("M-15 15Q-9 6-2 0Q0-12 5-11Q10-6 7 2Q12 9 16 15Q0 22-15 15Z").toPath()

private fun DrawScope.ellipse(rx: Float, ry: Float, color: Color, centerY: Float = 0f) =
    drawOval(color, Offset(-rx, centerY - ry), Size(rx * 2, ry * 2))

private fun DrawScope.opening(rx: Float, ry: Float, lip: Color = Lip, lipWidth: Float = 6f) {
    ellipse(rx, ry, Inside)
    drawOval(lip, Offset(-rx, -ry), Size(rx * 2, ry * 2), style = Stroke(lipWidth))
}

private fun DrawScope.teeth(width: Float, top: Float) =
    drawRoundRect(Color.White, Offset(-width / 2, top), Size(width, 9f), CornerRadius(4f))

/** One mouth shape per sound, drawn around (0, 0). */
private fun DrawScope.drawMouth(shape: String) {
    when (shape) {
        "m" -> drawPath(closedLips, Lip, style = Stroke(10f, cap = StrokeCap.Round))
        "n" -> { opening(25f, 13f); teeth(32f, -11f); ellipse(14f, 7f, Tongue) }
        "s" -> { opening(33f, 12f); teeth(48f, -9f); teeth(46f, 1f) }
        "l" -> { opening(25f, 20f); teeth(30f, -18f); drawPath(raisedTongue, Tongue) }
        "r" -> { opening(22f, 15f); ellipse(13f, 6f, Tongue, centerY = 4f) }
        "aa" -> { opening(27f, 31f); teeth(32f, -28f); ellipse(17f, 9f, Tongue, centerY = 18f) }
        "ii" -> { opening(39f, 13f); teeth(56f, -10f) }
        "uu" -> opening(13f, 13f, RoundLip, 10f)
        "e" -> { opening(33f, 19f); teeth(44f, -16f); ellipse(18f, 6f, Tongue, centerY = 10f) }
        "o" -> opening(19f, 23f, RoundLip, 8f)
    }
}
