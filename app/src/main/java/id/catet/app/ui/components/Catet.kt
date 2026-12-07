package id.catet.app.ui.components

import androidx.compose.runtime.setValue

import androidx.compose.runtime.getValue

import androidx.compose.runtime.remember

import androidx.compose.runtime.mutableStateOf

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
 * catet building blocks ("Biru Cerah" r7): one bright blue hero card per screen, white cards with a soft navy
 * shadow, icon tiles in menu grids, light blue inputs ([CField]) and white info cards ([CNote]). Screens are built
 * from these plus Controls.kt (CSegmented, CButton, COutlineButton, CDangerButton, CToggle), Overlays.kt (sheets,
 * dialogs, CDropdown) and Calendar.kt (date pickers).
 */

/** Soft navy-tinted elevation used by white cards and round buttons. */
fun Modifier.soft(shape: androidx.compose.ui.graphics.Shape, elevation: Dp = 5.dp): Modifier =
    this.shadow(elevation, shape, clip = false, ambientColor = K.ShadowTint, spotColor = K.ShadowTint)

/** Screen background with the light blue band fading in from the top (put it before verticalScroll, so it stays put). */
fun Modifier.screenBg(color: Color = K.Bg): Modifier = this.background(color).drawBehind {
    val h = 320.dp.toPx().coerceAtMost(size.height)
    drawRect(Brush.verticalGradient(listOf(K.Band, color), startY = 0f, endY = h), size = Size(size.width, h))
}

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
 * Bright blue top card of a screen (Biru Cerah r7): white text, soft coin circles, a yellow accent,
 * a blue shadow and a thin lighter card peeking out underneath ([peek], adds 8dp below), so it floats.
 * Everything inside defaults to white; use [HeroBox] / [K.HeroBox] for inner boxes and chips.
 * The yellow accent is a small blob in the bottom-right corner ([blob]; small, so it never sits under the boxes
 * or the button of the bottom row), a dot at the top right ([dot]) when that corner is busy, or, on Beranda only,
 * a large coin with a rim at the top right ([coin]), leaving the arrow button alone on the blue at the bottom.
 */
@Composable
fun CHero(
    modifier: Modifier = Modifier, blob: Boolean = true, dot: Boolean = false, padding: PaddingValues = PaddingValues(18.dp),
    peek: Boolean = true, coin: Boolean = false, content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(modifier.fillMaxWidth().padding(bottom = if (peek) 8.dp else 0.dp)) {
        if (peek) Box(
            Modifier.matchParentSize().offset(y = 8.dp).padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)).background(K.HeroPeek),
        )
        Column(
            Modifier.fillMaxWidth().shadow(12.dp, shape, clip = false, ambientColor = K.HeroShadow, spotColor = K.HeroShadow)
                .clip(shape).drawBehind {
                    val w = size.width; val h = size.height
                    // tone-on-tone light from the top-left corner (no loud gradient)
                    drawRect(Brush.linearGradient(listOf(K.HeroLight, K.Hero, K.HeroDeep), start = Offset.Zero, end = Offset(w, h)))
                    // faint coin rings kept to the top edge, so they never sit under boxes, chips or buttons
                    val sw = 9.dp.toPx(); val ring = Color.White.copy(alpha = .09f)
                    drawCircle(ring, w * .075f, Offset(w * .06f, 0f), style = Stroke(sw))
                    drawCircle(ring, w * .05f, Offset(w * .66f, h * .10f), style = Stroke(sw))
                    drawCircle(ring, w * .03f, Offset(w * .40f, h * .04f), style = Stroke(sw))
                    if (coin) {
                        // catet's coin (like the logo's yellow dot), half out of the corner, clear of the budget ring
                        val center = Offset(w - 2.dp.toPx(), -12.dp.toPx())
                        drawCircle(K.Sun, 50.dp.toPx(), center)
                        drawCircle(K.SunRim, 37.dp.toPx(), center, style = Stroke(6.dp.toPx()))
                    } else if (blob) drawCircle(K.Sun, 44.dp.toPx(), Offset(w + 14.dp.toPx(), h + 14.dp.toPx()))
                    if (dot) drawCircle(K.Sun, w * .075f, Offset(w * .955f, h * .06f))
                }.padding(padding),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Color.White) { content() }
        }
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

/** Button on a [CHero]: yellow with navy text ([primary]) or a white outline. */
@Composable
fun HeroButton(label: String, modifier: Modifier = Modifier, primary: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier.height(46.dp).clip(shape).let { if (primary) it.background(K.Sun) else it.border(1.6.dp, Color.White, shape) }.pressable(label, onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = if (primary) K.OnSunButton else Color.White, maxLines = 1) }
}

/** Shortcut in a [CMenuGrid]: icon tile over a label. */
class GridItem(val icon: String, val label: String, val onClick: () -> Unit)

/** White card of shortcut tiles, four per row (icon tile over label). */
@Composable
fun CMenuGrid(items: List<GridItem>, modifier: Modifier = Modifier, bg: Color = K.Card) {
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.fillMaxWidth().let { if (bg == K.Card) it.soft(shape) else it }.clip(shape).background(bg).padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 4.dp)) {
        items.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { g ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).pressable(g.label, g.onClick).padding(top = 2.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CTile(g.icon)
                        Text(
                            g.label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = K.Label, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp, start = 1.dp, end = 1.dp),
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Light blue icon tile (menu grids, list leading icons in forms): a shade lighter at the top, faint ring, tiny blue shadow. */
@Composable
fun CTile(icon: String, modifier: Modifier = Modifier, size: Dp = 54.dp, iconSize: Dp = size * 0.6f) {
    val shape = RoundedCornerShape(size * 0.31f)
    Box(
        modifier.size(size).shadow(3.dp, shape, clip = false, ambientColor = K.HeroShadow, spotColor = K.HeroShadow).clip(shape)
            .background(Brush.verticalGradient(listOf(K.TileTop, K.TileBottom))).border(1.dp, K.TileRing, shape),
        contentAlignment = Alignment.Center,
    ) { CatIcon(icon, iconSize) }
}

/**
 * Text input used by every form (r7): optional label above, light blue field with a hairline that turns blue on focus,
 * optional leading glyph, "Rp" prefix or unit suffix, and an eye toggle for passwords. Text uses the app font.
 */
@Composable
fun CField(
    value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    label: String? = null, hint: String = "", keyboard: KeyboardType = KeyboardType.Text,
    secret: Boolean = false, icon: ImageVector? = null, prefix: String? = null, suffix: String? = null,
    singleLine: Boolean = true, minLines: Int = 1, big: Boolean = false, bg: Color = K.Field,
    visual: VisualTransformation = VisualTransformation.None, sentences: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    var show by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val shape = RoundedCornerShape(15.dp)
    val size = if (big) 22.sp else 15.sp
    Column(modifier) {
        if (label != null) Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Ink2, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp))
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (big) 60.dp else 52.dp).clip(shape).background(bg)
                .border(if (focused) 1.6.dp else 1.dp, if (focused) K.Primary else K.FieldLine, shape)
                .padding(horizontal = 14.dp, vertical = if (singleLine) 0.dp else 12.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (icon != null) { Icon(icon, null, tint = K.Muted, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
            if (prefix != null) { Text(prefix, fontSize = size * 0.8f, fontWeight = FontWeight.Bold, color = K.Muted); Spacer(Modifier.width(6.dp)) }
            Box(Modifier.weight(1f)) {
                if (value.isEmpty() && hint.isNotEmpty()) Text(hint, fontSize = size, fontWeight = FontWeight.Normal, color = K.Muted, maxLines = if (singleLine) 1 else minLines, overflow = TextOverflow.Ellipsis)
                BasicTextField(
                    value = value, onValueChange = onChange, singleLine = singleLine, minLines = if (singleLine) 1 else minLines,
                    textStyle = TextStyle(fontFamily = id.catet.app.ui.theme.Nunito, fontSize = size, fontWeight = if (big) FontWeight.ExtraBold else FontWeight.SemiBold, color = K.Ink),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboard, capitalization = if (sentences) KeyboardCapitalization.Sentences else KeyboardCapitalization.None),
                    visualTransformation = if (secret && !show) PasswordVisualTransformation() else visual,
                    interactionSource = source, cursorBrush = SolidColor(K.Primary), modifier = Modifier.fillMaxWidth(),
                )
            }
            if (suffix != null) { Spacer(Modifier.width(6.dp)); Text(suffix, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = K.Muted) }
            if (secret) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, tint = K.Navy,
                    modifier = Modifier.size(22.dp).pressable(if (show) "Sembunyikan kata sandi" else "Tampilkan kata sandi") { show = !show },
                )
            }
            trailing?.invoke()
        }
    }
}

/** Tone of a [CNote]: the icon circle and title colour change, the card stays white. */
enum class NoteTone { INFO, GOOD, WARN, SUN }

/**
 * White info card (r7), replacing the old green / pink / light blue tinted cards: icon in a tinted circle, optional
 * title, short body, optional link-style action and extra content (buttons) below.
 */
@Composable
fun CNote(
    body: String, modifier: Modifier = Modifier, title: String? = null, icon: String = "info", tone: NoteTone = NoteTone.INFO,
    action: String? = null, onAction: (() -> Unit)? = null, content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val circle = when (tone) { NoteTone.INFO -> K.Wash; NoteTone.GOOD -> K.IncomeSoft; NoteTone.WARN -> K.DangerSoft; NoteTone.SUN -> K.SunSoft }
    val head = when (tone) { NoteTone.INFO -> K.Ink; NoteTone.GOOD -> K.Income; NoteTone.WARN -> K.Danger; NoteTone.SUN -> K.OnSun }
    CCard(K.Card, modifier, padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(circle), contentAlignment = Alignment.Center) { CatIcon(icon, 24.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (title != null) Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = head)
                Text(body, fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal, color = K.Muted, modifier = Modifier.padding(top = if (title != null) 2.dp else 0.dp))
                if (action != null) Text(
                    action, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = K.Navy,
                    modifier = Modifier.padding(top = 8.dp).pressable { onAction?.invoke() },
                )
            }
        }
        if (content != null) { Spacer(Modifier.height(14.dp)); content() }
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
        modifier.height(height).clip(shape).background(if (selected) K.Primary else bg)
            .let { if (border && !selected) it.border(1.5.dp, K.Notch, shape) else it }
            .let { if (onClick != null) it.pressable(onClick) else it }
            .padding(start = if (icon != null) 8.dp else 13.dp, end = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { CatIcon(icon, 22.dp); Spacer(Modifier.width(6.dp)) }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (selected) K.OnPrimary else K.Ink, maxLines = 1)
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
fun BudgetRing(fraction: Float, size: Dp, stroke: Dp, modifier: Modifier = Modifier, track: Color = K.PrimaryMid, fill: Color = K.Primary, center: @Composable BoxScope.() -> Unit = {}) {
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

/** White list card; put CListRow items inside. */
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
    title: String = label, empty: String = "Belum dipilih", bg: Color = K.Field, onPick: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val a = rememberAnchor()
    val cur = options.firstOrNull { it.key == selected }
    Row(
        modifier.fillMaxWidth().anchor(a).clip(RoundedCornerShape(15.dp)).background(bg).border(1.dp, K.FieldLine, RoundedCornerShape(15.dp)).pressable { open = true }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, maxLines = 1)
            Text(cur?.label ?: empty, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = if (cur == null) K.Muted else K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            cur?.sub?.let { Text(it, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Text("Pilih ›", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
    }
    if (open) CDropdown(a.rect, { open = false }, width = 280.dp, title = title) {
        options.forEach { o -> DropdownItem(o.label, id.catet.app.ui.theme.Tone.SAGE, o.key == selected, { onPick(o.key); open = false }, icon = o.icon, sub = o.sub) }
    }
}
