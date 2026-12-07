package id.catet.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.ui.theme.K
import id.catet.app.ui.theme.Tone

/*
 * Everything that floats over a screen: the in-app overlay host, bottom sheets ([SheetCard]), small dialogs
 * ([FloatingCard], [DialogTitle]) and the dropdown menu anchored to a button ([CDropdown], [DropdownItem]).
 */

/**
 * Overlays are drawn by [OverlayHostView] on top of the whole app, inside the app's own window:
 * the scrim reaches under the status and navigation bars, and there is no system dialog animation.
 */
class OverlayHost { internal val layers = androidx.compose.runtime.mutableStateListOf<OverlayLayer>() }
class OverlayLayer { internal var content: @Composable () -> Unit by mutableStateOf({}) }
val LocalOverlayHost = androidx.compose.runtime.staticCompositionLocalOf<OverlayHost?> { null }

/** Place once, as the last child of the app's root box. */
@Composable
fun OverlayHostView(host: OverlayHost) {
    host.layers.forEach { layer -> androidx.compose.runtime.key(layer) { layer.content() } }
}

@Composable
private fun InAppLayer(content: @Composable () -> Unit) {
    val host = LocalOverlayHost.current ?: run { content(); return }
    val layer = remember { OverlayLayer() }
    androidx.compose.runtime.SideEffect { layer.content = content }
    androidx.compose.runtime.DisposableEffect(host) {
        host.layers.add(layer)
        onDispose { host.layers.remove(layer) }
    }
}

/**
 * Full-screen overlay with a warm scrim. Content is placed at the bottom (sheets, cards) unless
 * [center] is set. Back and tapping the scrim call [onDismiss].
 */
@Composable
fun Overlay(onDismiss: () -> Unit, center: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    InAppLayer {
        androidx.activity.compose.BackHandler(onBack = onDismiss)
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(K.Scrim).clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss))
            Box(
                Modifier.fillMaxSize().imePadding().let { if (center) it.statusBarsPadding().navigationBarsPadding().padding(16.dp) else it.statusBarsPadding() },
                contentAlignment = if (center) Alignment.Center else Alignment.BottomCenter, content = content,
            )
        }
    }
}

/**
 * Bottom sheet used inside [Overlay], same look as [CatetSheet] (r7): rounded top, small handle, sheet colour.
 * The content scrolls when it is taller than the sheet ([scroll]).
 */
@Composable
fun SheetCard(modifier: Modifier = Modifier, scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        modifier.widthIn(max = 640.dp).fillMaxWidth().heightIn(max = 760.dp).clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(K.Sheet)
            .clickable(remember { MutableInteractionSource() }, null) {}.padding(start = 20.dp, end = 20.dp, bottom = 20.dp + navBottom),
    ) {
        CHandle(Modifier.align(Alignment.CenterHorizontally))
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().let { if (scroll) it.verticalScroll(rememberScrollState()) else it }.padding(top = 14.dp),
            content = content,
        )
    }
}

/** Floating card (small dialogs): sheet colour, rounded, floating above the bottom edge; a hairline keeps it apart in dark mode. */
@Composable
fun FloatingCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.padding(start = 16.dp, end = 16.dp, bottom = 28.dp + navBottom).widthIn(max = 560.dp).fillMaxWidth()
            .clip(shape).background(K.Sheet).border(1.dp, K.Line, shape)
            .clickable(remember { MutableInteractionSource() }, null) {}.padding(horizontal = 22.dp, vertical = 22.dp),
        content = content,
    )
}

/**
 * One option in a [CDropdown]: sticker [icon] or UI [glyph] in a soft circle, the label and an optional [sub] line.
 * The picked one gets a soft yellow row and a check; [danger] (Hapus) is red.
 */
@Composable
fun DropdownItem(
    label: String, tone: Tone, selected: Boolean, onClick: () -> Unit, icon: String? = null, sub: String? = null,
    glyph: ImageVector? = null, danger: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (sub != null) 56.dp else 48.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) K.SunSoft else Color.Transparent).pressable(onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            icon != null -> Box(Modifier.size(34.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) { CatIcon(icon, 22.dp) }
            glyph != null -> Box(Modifier.size(34.dp).clip(CircleShape).background(if (danger) K.DangerSoft else K.Wash), contentAlignment = Alignment.Center) {
                Icon(glyph, null, tint = if (danger) K.Danger else K.Navy, modifier = Modifier.size(19.dp))
            }
            else -> Spacer(Modifier.width(4.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (danger) K.Danger else K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = K.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.Check, null, tint = K.Navy, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * Small menu that floats next to [anchor] (window bounds of the tapped element): a white card with a shadow,
 * as wide as its longest option (at least 168dp, at most [width]). Build options with [DropdownItem].
 */
@Composable
fun CDropdown(anchor: Rect?, onDismiss: () -> Unit, width: Dp = 236.dp, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    InAppLayer {
        androidx.activity.compose.BackHandler(onBack = onDismiss)
        val density = LocalDensity.current
        val marginPx = with(density) { 12.dp.roundToPx() }
        val shape = RoundedCornerShape(18.dp)
        Box(Modifier.fillMaxSize()) {
            // lighter than the sheet scrim: the menu is small and stays next to what was tapped
            Box(Modifier.fillMaxSize().background(K.Scrim.copy(alpha = K.Scrim.alpha * .55f)).clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss))
            Layout(content = {
                Column(
                    Modifier.widthIn(min = 168.dp, max = width).width(IntrinsicSize.Max).heightIn(max = 520.dp)
                        .shadow(14.dp, shape, ambientColor = K.ShadowTint, spotColor = K.ShadowTint)
                        .clip(shape).background(K.Card).border(1.dp, K.Line, shape)
                        .clickable(remember { MutableInteractionSource() }, null) {}
                        .verticalScroll(rememberScrollState()).padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (title != null) {
                        Text(title, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Muted, modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 4.dp))
                    }
                    content()
                }
            }) { measurables, constraints ->
                val p = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
                val w = constraints.maxWidth; val h = constraints.maxHeight
                val a = anchor ?: Rect(w / 2f, h / 2f, w / 2f, h / 2f)
                // Horizontally: start at the anchor's left edge when it sits on the left half, else end at its right edge.
                val x = (if (a.center.x < w / 2f) a.left.toInt() else a.right.toInt() - p.width).coerceIn(marginPx, (w - p.width - marginPx).coerceAtLeast(marginPx))
                // Vertically: below the anchor if it fits, otherwise above it, otherwise centered.
                val below = a.bottom.toInt() + marginPx
                val above = a.top.toInt() - marginPx - p.height
                val y = when {
                    below + p.height <= h - marginPx -> below
                    above >= marginPx -> above
                    else -> ((h - p.height) / 2).coerceAtLeast(marginPx)
                }
                layout(w, h) { p.place(IntOffset(x, y)) }
            }
        }
    }
}

/** Title of a small dialog ([FloatingCard]). */
@Composable
fun DialogTitle(text: String, size: androidx.compose.ui.unit.TextUnit = 20.sp, modifier: Modifier = Modifier) {
    Text(text, fontSize = size, fontWeight = FontWeight.ExtraBold, color = K.Ink, modifier = modifier)
}

/** Remembers the window bounds of an element so a [CDropdown] can float next to it. */
class Anchor { var rect by mutableStateOf<Rect?>(null) }

@Composable
fun rememberAnchor() = remember { Anchor() }

fun Modifier.anchor(a: Anchor): Modifier = onGloballyPositioned { a.rect = it.boundsInWindow() }
