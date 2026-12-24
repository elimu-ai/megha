package ai.elimu.megha.ui

import ai.elimu.megha.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF24123A)
val Cream = Color(0xFFFFF4E2)
private val ShadowColor = Color(0xFF170A27)
private val Devanagari = FontFamily(Font(R.font.noto_sans_devanagari_bold, FontWeight.Bold))

/** Text in the game's font. The font scale is fixed by the theme, so sizes match the layout. */
@Composable
fun GameText(text: String, size: Int, modifier: Modifier = Modifier, color: Color = Ink) {
    Text(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontFamily = Devanagari,
            fontWeight = FontWeight.Bold,
            fontSize = size.sp,
            lineHeight = (size * 1.25f).sp,
            textAlign = TextAlign.Center,
        ),
    )
}

/** A chunky button which sinks when pressed. */
@Composable
fun RaisedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    shape: Shape = RoundedCornerShape(26.dp),
    fill: Brush = SolidColor(Cream),
    enabled: Boolean = true,
    dimmed: Float = 1f,
    content: @Composable () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    Box(modifier.alpha(dimmed)) {
        Box(Modifier.matchParentSize().offset(y = 6.dp).background(ShadowColor, shape))
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = if (pressed) 4.dp else 0.dp)
                .clip(shape)
                .background(fill)
                .border(4.dp, Ink, shape)
                .clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { if (description != null) contentDescription = description },
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

/** An icon drawn from SVG path data on a 24 x 24 grid. */
class GameIcon(val filled: String? = null, val stroked: String? = null, val strokeWidth: Float = 2f) {
    companion object {
        val Home = GameIcon(filled = "M3 11l9-8 9 8v10h-6v-6H9v6H3z")
        val Speaker = GameIcon(filled = "M3 9h4l5-5v16l-5-5H3z", stroked = "M15 8q4 4 0 8M18 5q7 7 0 14")
        val Tick = GameIcon(stroked = "M4 13l5 5L20 6", strokeWidth = 4f)
        val Next = GameIcon(filled = "M7 4l14 8-14 8z")
    }
}

@Composable
fun Icon(icon: GameIcon, size: Dp) {
    val filled = remember(icon) { icon.filled?.let { PathParser().parsePathString(it).toPath() } }
    val stroked = remember(icon) { icon.stroked?.let { PathParser().parsePathString(it).toPath() } }
    Canvas(Modifier.size(size)) {
        val factor = this.size.width / 24f
        scale(factor, factor, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            filled?.let { drawPath(it, Ink) }
            stroked?.let { drawPath(it, Ink, style = Stroke(icon.strokeWidth, cap = StrokeCap.Round)) }
        }
    }
}

@Composable
fun RoundButton(icon: GameIcon, description: String, onClick: () -> Unit, size: Dp = 58.dp, iconSize: Dp = 30.dp) {
    RaisedButton(onClick, Modifier.size(size), description, CircleShape) { Icon(icon, iconSize) }
}

/** Home button, progress through the level and replay button. Home and progress are only shown in a level. */
@Composable
fun TopBar(onReplay: () -> Unit, onHome: (() -> Unit)? = null, progress: Float = 0f) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onHome == null) {
            Spacer(Modifier.weight(1f))
        } else {
            RoundButton(GameIcon.Home, "Home", onHome)
            val bar = RoundedCornerShape(12.dp)
            Box(Modifier.weight(1f).height(18.dp).clip(bar).background(Color.White).border(3.dp, Ink, bar)) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(Brush.horizontalGradient(listOf(Color(0xFFA83E60), Color(0xFFF08A4B))))
                )
            }
        }
        RoundButton(GameIcon.Speaker, "Listen again", onReplay)
    }
}
