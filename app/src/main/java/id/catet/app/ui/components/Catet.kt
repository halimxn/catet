package id.catet.app.ui.components

import androidx.compose.runtime.setValue

import androidx.compose.runtime.getValue

import androidx.compose.runtime.remember

import androidx.compose.runtime.mutableStateOf

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.grouped
import id.catet.app.ui.theme.K
import kotlin.math.abs

/*
 * catet building blocks (R89 reference): big rounded pastel cards, cream list cards, green primary,
 * outlined secondary, round icon buttons, money with a small "Rp". Screens should be built from these
 * plus the restyled helpers in Meow.kt (MeowSegmented, RedButton, CreamButton, MeowToggle, IconTile).
 */

/** Soft navy-tinted elevation used by white cards and round buttons. */
fun Modifier.soft(shape: androidx.compose.ui.graphics.Shape, elevation: Dp = 3.dp): Modifier =
    this.shadow(elevation, shape, clip = false, ambientColor = K.ShadowTint, spotColor = K.ShadowTint)

/** Big rounded card (summary, pending, budget, list...). White cards get a soft shadow. */
@Composable
fun CCard(
    color: Color, modifier: Modifier = Modifier, radius: Dp = 14.dp, padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(modifier.fillMaxWidth().let { if (color == K.Card) it.soft(shape) else it }.clip(shape).background(color).padding(padding), content = content)
}

/**
 * Bright blue top card of a screen (Biru Cerah): white text, soft coin circles and a yellow blob in the corner.
 * Everything inside defaults to white; use [K.HeroBox] for inner boxes and chips.
 */
@Composable
fun CHero(
    modifier: Modifier = Modifier, blob: Boolean = true, dot: Boolean = false, padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(K.Hero).drawBehind {
            // faint coin rings kept to the top edge, so they never sit under boxes, chips or buttons
            val w = size.width; val h = size.height; val sw = 9.dp.toPx(); val ring = Color.White.copy(alpha = .09f)
            drawCircle(ring, w * .075f, Offset(w * .06f, 0f), style = Stroke(sw))
            drawCircle(ring, w * .05f, Offset(w * .66f, h * .10f), style = Stroke(sw))
            drawCircle(ring, w * .03f, Offset(w * .40f, h * .04f), style = Stroke(sw))
            if (blob) drawCircle(K.Sun, w * .18f, Offset(w * 1.0f, h * 1.07f))
            if (dot) drawCircle(K.Sun, w * .075f, Offset(w * .955f, h * .06f))
        }.padding(padding),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Color.White) { content() }
    }
}

/** Translucent navy box on the hero card: small label over a bold white value. */
@Composable
fun HeroBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(K.HeroBox).padding(horizontal = 11.dp, vertical = 9.dp)) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), maxLines = 1)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Round translucent arrow button in the hero card's corner. */
@Composable
fun HeroArrow(desc: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = .38f)).pressable(desc, onClick), contentAlignment = Alignment.Center) {
        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

/** Panel of shortcut tiles, four per row (icon over label), like a bank app's menu grid. */
class GridItem(val icon: String, val label: String, val onClick: () -> Unit)

@Composable
fun CMenuGrid(items: List<GridItem>, modifier: Modifier = Modifier, bg: Color = K.Field) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.fillMaxWidth().let { if (bg == K.Card) it.soft(shape) else it }.clip(shape).background(bg).padding(top = 14.dp, bottom = 2.dp)) {
        items.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { g ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).pressable(g.onClick).padding(top = 2.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CatIcon(g.icon, 36.dp)
                        Text(
                            g.label, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = K.Label, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 12.dp, start = 1.dp, end = 1.dp),
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Pill chip; [selected] turns it green. */
@Composable
fun CChip(
    text: String, modifier: Modifier = Modifier, icon: String? = null, bg: Color = K.Card, border: Boolean = false,
    selected: Boolean = false, height: Dp = 36.dp, onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(height / 2)
    Row(
        modifier.height(height).clip(shape).background(if (selected) K.Green else bg)
            .let { if (border && !selected) it.border(1.5.dp, K.Notch, shape) else it }
            .let { if (onClick != null) it.pressable(onClick) else it }
            .padding(start = if (icon != null) 8.dp else 13.dp, end = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { CatIcon(icon, 22.dp); Spacer(Modifier.width(6.dp)) }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (selected) K.OnGreen else K.Ink, maxLines = 1)
    }
}

/** Round icon button (close, back, search, add). */
@Composable
fun CRoundButton(icon: ImageVector, desc: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 42.dp, outlined: Boolean = false) {
    Box(
        modifier.size(size).let { if (outlined) it else it.soft(CircleShape, 2.dp) }.clip(CircleShape).background(if (outlined) K.Sheet else K.Card)
            .let { if (outlined) it.border(1.5.dp, K.Notch, CircleShape) else it }.pressable(onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = K.Navy, modifier = Modifier.size(size * 0.5f)) }
}

/** Money with a small "Rp": e.g. Money(7004500, 52.sp). */
@Composable
fun Money(
    value: Long, size: TextUnit, modifier: Modifier = Modifier, color: Color = K.Navy, hidden: Boolean = false,
    sign: String = if (value < 0) "−" else "", weight: FontWeight = FontWeight.ExtraBold,
) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontSize = size * 0.45f)) { append(sign + "Rp") }
            append(if (hidden) "•••••" else abs(value).grouped())
        },
        modifier, fontSize = size, fontWeight = weight, color = color, maxLines = 1, letterSpacing = (-size.value * 0.03f).sp,
    )
}

/** Two-arc budget ring: deep green = used, sage = left. */
@Composable
fun BudgetRing(fraction: Float, size: Dp, stroke: Dp, modifier: Modifier = Modifier, track: Color = K.SageMid, fill: Color = K.Green, center: @Composable BoxScope.() -> Unit = {}) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = stroke.toPx(); val d = this.size.minDimension - sw
            val tl = Offset(sw / 2, sw / 2); val sz = Size(d, d)
            val used = (fraction.coerceIn(0f, 1f) * 360f)
            val gap = if (used in 1f..359f) 16f else 0f
            if (used < 360f) drawArc(track, -90f + used + gap / 2, 360f - used - gap, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
            if (used > 0f) drawArc(fill, -90f + gap / 2, (used - gap).coerceAtLeast(0.1f), false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
        }
        center()
    }
}

/** catet logo: a "C" made of the budget ring with a gold coin in its opening. */
@Composable
fun CatetLogo(size: Dp, modifier: Modifier = Modifier, dark: Boolean = false) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 34f
        val sw = 6.5f * u; val r = 11.5f * u; val c = Offset(16f * u, 17f * u)
        val tl = Offset(c.x - r, c.y - r); val sz = Size(2 * r, 2 * r)
        drawArc(if (dark) Color.White else K.Hero, 48f, 150f, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
        drawArc(if (dark) Color.White.copy(alpha = .55f) else Color(0xFF8FD0F5), 205f, 85f, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
        drawCircle(K.Sun, 4.6f * u, Offset(27.5f * u, 17f * u))
        drawCircle(if (dark) Color.White else Color(0xFF0B4F8A), 4.6f * u, Offset(27.5f * u, 17f * u), style = Stroke(1.8f * u))
    }
}

/** Big screen title with optional subtitle. */
@Composable
fun CTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, letterSpacing = (-0.3).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = K.Muted, maxLines = 1)
        }
        trailing()
    }
}

/** Section header: bold title left, green action right. */
@Composable
fun CSection(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = K.Ink, letterSpacing = 0.4.sp, modifier = Modifier.weight(1f))
        if (action != null) Text(action, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = K.Navy, letterSpacing = 0.6.sp, modifier = Modifier.pressable { onAction?.invoke() })
    }
}

/** Small grey label over a group with an optional right value (day headers, account groups). */
@Composable
fun CGroupLabel(left: String, modifier: Modifier = Modifier, right: String? = null, rightColor: Color = K.Muted) {
    Row(modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(left, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, modifier = Modifier.weight(1f), maxLines = 1)
        if (right != null) Text(right, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = rightColor, maxLines = 1)
    }
}

/** Cream list card; put CListRow items inside. */
@Composable
fun CList(modifier: Modifier = Modifier, color: Color = K.Card, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.fillMaxWidth().let { if (color == K.Card) it.soft(shape) else it }.clip(shape).background(color).padding(horizontal = 16.dp), content = content)
}

/** Row in a CList: two-tone icon, title, subtitle, trailing (chevron by default when clickable). */
@Composable
fun CListRow(
    icon: String?, title: String, subtitle: String? = null, divider: Boolean = true, onClick: (() -> Unit)? = null,
    height: Dp = 64.dp, trailing: (@Composable () -> Unit)? = null,
) {
    Column {
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
        Row(
            Modifier.fillMaxWidth().height(height).let { if (onClick != null) it.pressable(onClick) else it },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            if (icon != null) Box(Modifier.size(42.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) { CatIcon(icon, 27.dp) }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, fontSize = 13.sp, fontWeight = FontWeight.Normal, color = K.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            when {
                trailing != null -> trailing()
                onClick != null -> Text("›", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = K.Muted)
            }
        }
    }
}

/** Sheet handle bar. */
@Composable
fun CHandle(modifier: Modifier = Modifier) =
    Box(modifier.padding(top = 10.dp).size(40.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(K.Notch))

/** Empty state: two-tone sticker in a soft circle and one short line, so an empty section never looks blank. */
@Composable
fun CEmpty(text: String, icon: String = "report", modifier: Modifier = Modifier, bg: Color = K.Tile) {
    Column(modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(androidx.compose.foundation.shape.CircleShape).background(bg), contentAlignment = Alignment.Center) { CatIcon(icon, 40.dp) }
        Text(text, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 10.dp, start = 16.dp, end = 16.dp))
    }
}

/** One option of a [CPicker]. */
class SelOpt(val key: String, val label: String, val sub: String? = null, val icon: String? = null)

/**
 * Select row used in every form (same look as the budget form): small label, chosen value (+ optional detail)
 * and "Pilih ›"; tapping opens a menu of options. Replaces sideways chip rows.
 */
@Composable
fun CPicker(
    label: String, options: List<SelOpt>, selected: String, modifier: Modifier = Modifier,
    title: String = label, empty: String = "Pilih", bg: Color = K.Tile, onPick: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val a = rememberAnchor()
    val cur = options.firstOrNull { it.key == selected }
    Row(
        modifier.fillMaxWidth().anchor(a).clip(RoundedCornerShape(16.dp)).background(bg).pressable { open = true }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, maxLines = 1)
            Text(cur?.label ?: empty, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = if (cur == null) K.Muted else K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            cur?.sub?.let { Text(it, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Text("Pilih ›", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
    }
    if (open) PillMenu(a.rect, { open = false }, width = 280.dp, title = title) {
        options.forEach { o -> PillOption(o.label, id.catet.app.ui.theme.Tone.SAGE, o.key == selected, { onPick(o.key); open = false }, icon = o.icon, sub = o.sub) }
    }
}
