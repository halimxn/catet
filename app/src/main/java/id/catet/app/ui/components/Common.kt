package id.catet.app.ui.components

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.catet.app.ui.theme.K

/** [pressable] for a tap target that shows only an icon: [label] is read out by TalkBack. */
@Composable
fun Modifier.pressable(label: String, onClick: () -> Unit): Modifier =
    this.semantics(mergeDescendants = true) { contentDescription = label; role = Role.Button }.pressable(onClick)

/** Soft press feedback (scale 0.96) used by every tappable surface. */
@Composable
fun Modifier.pressable(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, tween(160), label = "press")
    return this.scale(s).clickable(interactionSource = src, indication = null, onClick = onClick)
}

/** Horizontal progress bar. Drawn at its value right away (no replay on every screen visit); animates only when the value changes. */
@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier, track: Color = K.c(0x121D2433, 0x1FFFFFFF), height: Dp = 8.dp) {
    @Suppress("NAME_SHADOWING") val height = height.coerceAtMost(8.dp) // thin, calm bars everywhere
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(450), label = "bar")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height)).background(track)) {
        Box(Modifier.fillMaxWidth(f).height(height).clip(RoundedCornerShape(height)).background(color))
    }
}

/** Small filled triangle: down (expense), up (income) or pointing right (timeline hour marker). */
@Composable
fun Trend(up: Boolean, color: Color, size: Dp = 10.dp, pointRight: Boolean = false) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val p = androidx.compose.ui.graphics.Path().apply {
            when {
                pointRight -> { moveTo(w * .1f, 0f); lineTo(w, h / 2); lineTo(w * .1f, h) }
                up -> { moveTo(w / 2, h * .1f); lineTo(w, h * .9f); lineTo(0f, h * .9f) }
                else -> { moveTo(0f, h * .1f); lineTo(w, h * .1f); lineTo(w / 2, h * .9f) }
            }
            close()
        }
        drawPath(p, color)
    }
}
