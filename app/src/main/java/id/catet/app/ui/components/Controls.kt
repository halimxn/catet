package id.catet.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.Prefs
import id.catet.app.ui.theme.K

/*
 * Small controls shared by every screen: segmented choice, main / outline / danger buttons, the switch and the
 * keypad tick. Colors come from [K] only.
 */

/** Segmented choice: light blue track, the selected option on a [K.Primary] chip. */
@Composable
fun CSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, fill: Boolean = false, fontSize: androidx.compose.ui.unit.TextUnit = 15.sp) {
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(K.Field).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                (if (fill) Modifier.weight(1f) else Modifier).height(36.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (on) K.Primary else Color.Transparent).pressable { onSelect(i) }.padding(horizontal = if (fontSize.value < 15f) 10.dp else 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, fontSize = fontSize, fontWeight = FontWeight.SemiBold, color = if (on) K.OnPrimary else K.Ink2, maxLines = 1, softWrap = false) }
        }
    }
}

/** Main button: [K.Primary] fill with white text; a pale track and inert while [enabled] is false. */
@Composable
fun CButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.height(50.dp).clip(shape).background(if (enabled) K.Primary else K.PrimaryTrack)
            .let { if (enabled) it.pressable(onClick) else it },
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.OnPrimary, maxLines = 1) }
}

/** Secondary button: navy outline on white. */
@Composable
fun COutlineButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.height(50.dp).clip(RoundedCornerShape(16.dp)).background(K.Card).border(1.6.dp, K.Navy, RoundedCornerShape(16.dp)).pressable(onClick), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Navy, maxLines = 1)
    }
}

/** Switch: white thumb on a [K.Primary] track when on, on a [K.Notch] track when off. */
@Composable
fun CToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        Modifier.width(52.dp).height(32.dp).clickable(remember { MutableInteractionSource() }, null) { onChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(15.dp)).background(if (checked) K.Primary else K.Notch))
        Box(Modifier.offset(x = if (checked) 25.dp else 3.dp).size(24.dp).clip(CircleShape).background(Color.White))
    }
}

/** Haptic tick for keypads and toggles (respects the "Getar keyboard" preference). */
@Composable
fun rememberTick(): () -> Unit {
    val view = LocalView.current
    return remember(view) { { if (Prefs.haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) } }
}

/** Delete button: red text on white with a soft red outline, or a solid red fill when [filled]. */
@Composable
fun CDangerButton(label: String, modifier: Modifier = Modifier, filled: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier.height(50.dp).clip(shape).background(if (filled) K.Danger else K.Card)
            .let { if (filled) it else it.border(1.5.dp, K.c(0xFFC9A49E, 0xFF7A4A44), shape) }.pressable(onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (filled) K.OnPrimary else K.Danger, maxLines = 1) }
}
