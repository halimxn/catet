package id.catet.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.Brokers
import id.catet.app.data.Holding
import id.catet.app.data.InvKind
import id.catet.app.data.InvTxn
import id.catet.app.data.Position
import id.catet.app.data.Prefs
import id.catet.app.data.Prices
import id.catet.app.data.fmt
import id.catet.app.data.grouped
import id.catet.app.ui.Nav
import id.catet.app.ui.R
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CField
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CList
import id.catet.app.ui.components.CNote
import id.catet.app.ui.components.CRoundButton
import id.catet.app.ui.components.CSection
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.components.SelOpt
import id.catet.app.ui.components.CPicker
import id.catet.app.ui.components.CalendarCard
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetSheet
import id.catet.app.ui.components.COutlineButton
import id.catet.app.ui.components.CToggle
import id.catet.app.ui.components.Money
import id.catet.app.ui.components.Overlay
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.SheetHeader
import id.catet.app.ui.components.pressable
import id.catet.app.ui.theme.K
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

private val BondTone get() = K.c(0xFFE8A79C, 0xFFF0907F)

private fun pct(v: Double): String = (if (v >= 0) "+" else "−") + String.format(Locale("in", "ID"), "%.1f", abs(v)) + "%"
private fun gainColor(v: Double) = if (v < 0) K.Danger else K.ChartIn
private fun kindColor(kind: String) = when (kind) { "stock" -> K.Primary; "gold" -> K.Sun; "bond" -> BondTone; else -> K.PrimaryMid }

/** Small status badge (background, text) for a position. */
private fun badge(p: Position): Pair<Color, Color> = when (p.h.kind) {
    "gold" -> K.SunSoft to K.OnSun
    "bond", "fund" -> K.Field to K.Ink2
    else -> if (p.gain < 0) K.DangerSoft to K.Danger else K.IncomeSoft to K.Income
}

/** Groups plain digits with dots while typing ("1500000" shows as "1.500.000"); the cursor stays where it was typed. */
private object GroupedDigits : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val s = text.text
        if (s.isEmpty() || !s.all { it.isDigit() }) return TransformedText(text, OffsetMapping.Identity)
        val out = StringBuilder()
        val toOut = IntArray(s.length + 1)
        s.forEachIndexed { i, c ->
            if (i > 0 && (s.length - i) % 3 == 0) out.append('.')
            toOut[i] = out.length
            out.append(c)
        }
        toOut[s.length] = out.length
        val toIn = IntArray(out.length + 1)
        var n = 0
        for (t in 0..out.length) { toIn[t] = n; if (t < out.length && out[t] != '.') n++ }
        return TransformedText(AnnotatedString(out.toString()), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = toOut[offset.coerceIn(0, s.length)]
            override fun transformedToOriginal(offset: Int) = toIn[offset.coerceIn(0, out.length)]
        })
    }
}

@Composable
private fun Badge(p: Position, size: Int = 42) {
    val (bg, fg) = badge(p)
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(14.dp)).background(bg), contentAlignment = Alignment.Center) {
        Text(if (p.h.kind == "gold") "Au" else p.h.code.take(4), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
    }
}

/**
 * "Investasi" block on Aset: header with show switch and refresh (↻ + price time), a white portfolio card
 * (value, today and total gain in percent, allocation bar) and the holdings list. Hidden when the switch is off.
 */
@Composable
fun InvestSection(d: AppData, vm: AppViewModel, nav: Nav, hidden: Boolean) {
    var adding by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val show = Prefs.showInvest
    val positions = d.positions
    val stocks = d.holdings.filter { InvKind.live(it.kind, it.code) }

    Row(Modifier.fillMaxWidth().padding(top = 26.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        CSection("Investasi", Modifier.weight(1f))
        if (show && stocks.isNotEmpty()) {
            val t = stocks.maxOf { it.priceTime }
            Row(
                Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(K.Field).pressable {
                    if (busy) return@pressable
                    busy = true
                    scope.launch {
                        val n = vm.refreshPrices(d.holdings)
                        withContext(Dispatchers.IO) { runCatching { Prices.quote("^JKSE", raw = true) }.getOrNull() }?.let { q -> Prefs.ihsg = "${q.price}|${q.prevClose}|${q.time}" }
                        busy = false
                        note = if (n == 0) "Gagal memperbarui harga. Cek koneksi internet." else null
                        if (note != null) { delay(4000); note = null }
                    }
                }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.Icon(Icons.Rounded.Refresh, "Perbarui harga", tint = K.Navy, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (busy) "…" else if (t > 0) fmt(t, "HH.mm") else "Perbarui", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
            }
            Spacer(Modifier.width(8.dp))
        }
        CToggle(show) { Prefs.showInvest = it }
    }
    note?.let { Text(it, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.Danger, modifier = Modifier.padding(start = 4.dp, top = 6.dp)) }
    Spacer(Modifier.height(10.dp))

    if (!show) {
        CNote("Kekayaan bersih hanya menghitung uang di rekening, dompet, dan e-wallet.", title = "Investasi disembunyikan", icon = "invest")
        return
    }

    if (positions.isEmpty()) {
        CNote(
            "Catat setiap pembelian; harga rata-rata dan untung/rugi dihitung otomatis. Harga saham BEI bisa diperbarui dengan sekali ketuk.",
            title = "Pantau saham, emas, dan obligasi", icon = "invest",
        ) {
            CButton("Tambah investasi", Modifier.fillMaxWidth()) { adding = true }
        }
    } else {
        val value = positions.sumOf { it.value }
        val cost = positions.sumOf { it.cost }
        val day = positions.sumOf { it.dayGain }
        Prefs.ihsg.split("|").takeIf { it.size == 3 }?.let { (pv, pc, tm) ->
            val pr = pv.toLongOrNull() ?: 0L; val prev = pc.toLongOrNull() ?: 0L
            if (pr > 0) {
                val ch = if (prev > 0) (pr - prev) * 100.0 / prev else 0.0
                CCard(K.Card, Modifier.padding(bottom = 12.dp), padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("IHSG", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink2)
                        Spacer(Modifier.width(8.dp))
                        Text(pr.grouped(), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, modifier = Modifier.weight(1f))
                        Text(pct(ch) + " hari ini", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = gainColor(ch))
                        tm.toLongOrNull()?.takeIf { it > 0 }?.let { Text(" · " + fmt(it, "HH.mm"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted) }
                    }
                }
            }
        }
        CCard(K.Card) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Nilai portofolio", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
                    Money(value, 32.sp, hidden = hidden)
                }
                Box(Modifier.size(54.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) { CatIcon("invest", 34.dp) }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val dayPct = if (value - day > 0) day * 100.0 / (value - day) else 0.0
                val totPct = if (cost > 0) (value - cost) * 100.0 / cost else 0.0
                PctBox("Hari ini", dayPct, Modifier.weight(1f))
                PctBox("Total untung", totPct, Modifier.weight(1f))
            }
            if (value > 0) {
                val byKind = positions.groupBy { it.h.kind }.mapValues { (_, v) -> v.sumOf { it.value } }.filterValues { it > 0 }
                Row(Modifier.fillMaxWidth().padding(top = 14.dp).height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    byKind.forEach { (k, v) -> Box(Modifier.weight(v.toFloat()).fillMaxSize().clip(RoundedCornerShape(4.dp)).background(kindColor(k))) }
                }
                Row(Modifier.padding(top = 7.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    byKind.forEach { (k, v) -> Text("${InvKind.label(k)} ${Math.round(v * 100.0 / value)}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = K.Muted) }
                }
            }
        }
        CList(Modifier.padding(top = 12.dp)) {
            positions.forEachIndexed { i, p ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
                Row(Modifier.fillMaxWidth().pressable { nav.go(R.holding(p.h.id)) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Badge(p)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.h.name.ifBlank { p.h.code }, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row {
                            Text(InvKind.qtyText(p.h.kind, p.qty), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
                            if (p.h.prevClose > 0 && p.h.lastPrice > 0 && p.h.prevClose != p.h.lastPrice) Text(
                                " · ${InvKind.priceText(p.h.kind, p.h.lastPrice.toDouble())} " + pct(p.dayPct), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = gainColor(p.dayPct), maxLines = 1,
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(if (hidden) "•••••" else p.value.grouped(), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1)
                        Text(pct(p.gainPct), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = gainColor(p.gainPct))
                    }
                }
            }
        }
        COutlineButton("+ Tambah investasi", Modifier.padding(top = 12.dp).fillMaxWidth()) { adding = true }
    }

    if (adding) InvTxnSheet(d, vm, null, null, "new") { adding = false }
}

@Composable
private fun PctBox(label: String, v: Double, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(K.Field).padding(horizontal = 12.dp, vertical = 9.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
        Text(pct(v), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = gainColor(v))
    }
}

/** Detail of one investment: price card with chart (average and target lines), key numbers, history, Jual / Dividen / Beli lagi. */
@Composable
fun HoldingScreen(d: AppData, vm: AppViewModel, nav: Nav, id: Long) {
    val h = d.holding(id)
    if (h == null) { LaunchedEffect(Unit) { nav.back() }; return }
    val p = d.position(h)
    val hidden = Prefs.hideAmounts
    var sheet by remember { mutableStateOf<String?>(null) }
    var edit by remember { mutableStateOf<String?>(null) } // price | target
    var range by remember { mutableStateOf("1mo") }
    var closes by remember { mutableStateOf<List<Double>>(emptyList()) }
    var removeTx by remember { mutableStateOf<InvTxn?>(null) }
    var removeAll by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val live = InvKind.live(h.kind, h.code)
    val chart = h.kind == "stock"

    if (chart && Prefs.showInvest) LaunchedEffect(range, h.code) {
        closes = withContext(Dispatchers.IO) { runCatching { Prices.closes(h.code, range) }.getOrDefault(emptyList()) }
    }

    Column(Modifier.fillMaxSize().screenBg(K.Sheet).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CRoundButton(Icons.Rounded.ChevronLeft, "Kembali", { nav.back() }, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Badge(p, 44)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(h.name.ifBlank { h.code }, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${InvKind.label(h.kind)} · ${h.code}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
            }
            if (live) CRoundButton(Icons.Rounded.Refresh, "Perbarui harga", { scope.launch { vm.refreshPrices(listOf(h)) } }, size = 40.dp, outlined = true)
        }

        CHero(Modifier.padding(top = 16.dp), blob = false, dot = true) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (h.kind == "gold" && live) "Harga buyback / gram · Galeri24" else if (h.kind == "bond" && live) "Harga wajar per Rp1 jt · IBPA" else if (h.kind == "bond") "Nilai nominal (tidak diperdagangkan)" else if (live) "Harga sekarang" else "Harga (diisi manual)",
                        fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f),
                    )
                    Text(InvKind.priceText(h.kind, h.lastPrice.toDouble()), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
                }
                if (live && h.prevClose > 0 && h.prevClose != h.lastPrice) Text(
                    (if (h.lastPrice >= h.prevClose) "+" else "−") + abs(h.lastPrice - h.prevClose).grouped() + " · " + pct(p.dayPct).drop(1),
                    fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(K.HeroBox).padding(horizontal = 10.dp, vertical = 4.dp),
                ) else if (!live) Text(
                    "Ubah harga", fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = K.OnSunButton,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(K.Sun).pressable { edit = "price" }.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            if (chart) {
                PriceChart(closes, p.avg, h.targetPrice.toDouble(), Modifier.padding(top = 10.dp).fillMaxWidth().height(80.dp))
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (p.avg > 0) Text("- - rata-rata ${Math.round(p.avg).grouped()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = .92f))
                    if (h.targetPrice > 0) Text("- - target ${h.targetPrice.grouped()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = K.Sun)
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("5d" to "1M", "1mo" to "1B", "3mo" to "3B", "1y" to "1T").forEach { (r, l) ->
                        Box(
                            Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(12.dp)).background(if (range == r) K.HeroBox else Color.Transparent).pressable { range = r },
                            contentAlignment = Alignment.Center,
                        ) { Text(l, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = if (range == r) Color.White else Color.White.copy(alpha = .75f)) }
                    }
                }
            }
        }

        CCard(K.Card, Modifier.padding(top = 6.dp), padding = PaddingValues(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("Jumlah · rata-rata", "${InvKind.qtyText(h.kind, p.qty)} · ${InvKind.priceText(h.kind, p.avg)}", Modifier.weight(1f))
                Stat("Untung", if (hidden) "•••••" else (if (p.gain >= 0) "+" else "−") + abs(p.gain).grouped(), Modifier.weight(1f), gainColor(p.gain.toDouble()))
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("Modal", if (hidden) "•••••" else p.cost.grouped(), Modifier.weight(1f))
                if (h.kind == "stock") Stat("Dividen diterima", if (hidden) "•••••" else "Rp" + p.dividends.grouped(), Modifier.weight(1f))
                else if (h.kind == "bond" && h.coupon > 0) {
                    // SBN retail coupons are taxed 10% final; paid monthly.
                    val monthly = (p.cost * h.coupon / 100.0 / 12.0 * 0.9).toLong()
                    Stat("Kupon bersih / bulan", if (hidden) "•••••" else "±Rp" + monthly.grouped(), Modifier.weight(1f), K.ChartIn)
                } else Stat("Nilai", if (hidden) "•••••" else p.value.grouped(), Modifier.weight(1f))
            }
            if (h.kind == "bond" && h.coupon > 0 && p.history.isNotEmpty()) {
                val first = p.history.minOf { it.time }
                val months = ((System.currentTimeMillis() - first) / (30.44 * 86_400_000L)).toInt().coerceAtLeast(0)
                val monthly = (p.cost * h.coupon / 100.0 / 12.0 * 0.9).toLong()
                Text(
                    "Kupon ${String.format(java.util.Locale("in", "ID"), "%.2f", h.coupon)}%/tahun · perkiraan diterima sejauh ini ±Rp${(monthly * months).grouped()} ($months bulan)",
                    fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = K.Ink2,
                    modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(K.Field).padding(12.dp),
                )
            }
            if (h.kind == "stock") Row(
                Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(K.Field).pressable { edit = "target" }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Target jual", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
                    Text(if (h.targetPrice > 0) h.targetPrice.grouped() + if (h.lastPrice >= h.targetPrice) " · tercapai" else "" else "Belum diatur", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = if (h.targetPrice > 0 && h.lastPrice >= h.targetPrice) K.ChartIn else K.Ink)
                }
                Text("Atur ›", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
            }
        }

        Row(Modifier.padding(top = 24.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CSection("Riwayat", Modifier.weight(1f))
            Text("${p.history.size} transaksi", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, modifier = Modifier.padding(end = 2.dp))
        }
        CList {
            if (p.history.isEmpty()) Text("Belum ada transaksi.", fontSize = 13.sp, color = K.Muted, modifier = Modifier.padding(vertical = 14.dp))
            p.history.forEachIndexed { i, t ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
                val (label, bg, fg) = when (t.type) { "buy" -> Triple("Beli", K.IncomeSoft, K.Income); "sell" -> Triple("Jual", K.DangerSoft, K.Danger); else -> Triple("Dividen", K.SunSoft, K.OnSun) }
                Row(Modifier.fillMaxWidth().pressable { removeTx = t }.padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = fg, modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 9.dp, vertical = 3.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (t.type == "dividend") "Rp${t.price.grouped()} × ${t.qty.toLong().grouped()} lembar" else "${InvKind.qtyText(h.kind, t.qty)} × ${InvKind.priceText(h.kind, t.price.toDouble())}",
                            fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1,
                        )
                        Text(fmt(t.time, "d MMM yyyy") + (d.account(d.allTxns.firstOrNull { it.id == t.txnId }?.let { it.toAccountId ?: it.accountId })?.let { " · ${it.name}" } ?: ""), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
                    }
                    val amt = (t.qty * t.price).toLong()
                    Text(
                        if (hidden) "•••••" else (if (t.type == "buy") "" else "+") + amt.grouped(), fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold,
                        color = if (t.type == "buy") K.Ink else K.ChartIn,
                    )
                }
            }
        }

        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            COutlineButton("Jual", Modifier.weight(1f)) { if (p.qty > 0) sheet = "sell" }
            if (h.kind == "stock") COutlineButton("Dividen", Modifier.weight(1f)) { if (p.qty > 0) sheet = "dividend" }
            CButton("Beli lagi", Modifier.weight(1.3f)) { sheet = "buy" }
        }
        Text(
            "Hapus investasi", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = K.Danger, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(12.dp)).pressable { removeAll = true }.padding(10.dp),
        )
        Spacer(Modifier.height(100.dp))
    }

    sheet?.let { m -> InvTxnSheet(d, vm, h, p, m) { sheet = null } }
    edit?.let { e ->
        NumberSheet(
            if (e == "price") "Ubah harga" else "Target jual",
            if (e == "price") "Harga per ${if (h.kind == "gold") "gram" else "unit"}" else "Harga target per lembar",
            if (e == "price") h.lastPrice else h.targetPrice,
            onDismiss = { edit = null },
        ) { v -> vm.saveHolding(if (e == "price") h.copy(lastPrice = v, priceTime = System.currentTimeMillis()) else h.copy(targetPrice = v)); edit = null }
    }
    removeTx?.let { t ->
        ConfirmSheet("Hapus transaksi ini?", "Catatan uang terkait ikut dihapus.", onDismiss = { removeTx = null }) { vm.deleteInvTxn(t); removeTx = null }
    }
    if (removeAll) ConfirmSheet("Hapus ${h.code}?", "Semua riwayat beli, jual, dan dividen ikut dihapus.", onDismiss = { removeAll = false }) {
        vm.deleteHolding(h, p.history); removeAll = false; nav.back()
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier, valueColor: Color = K.Ink) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(K.Field).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, maxLines = 1)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Daily closes as a white line on the hero card with the average buy price (white, dashed) and target (yellow, dashed). */
@Composable
private fun PriceChart(closes: List<Double>, avg: Double, target: Double, modifier: Modifier) {
    if (closes.size < 2) {
        Box(modifier, contentAlignment = Alignment.Center) { Text("Grafik muncul setelah harga dimuat", fontSize = 12.sp, color = Color.White.copy(alpha = .85f)) }
        return
    }
    val refs = listOfNotNull(avg.takeIf { it > 0 }, target.takeIf { it > 0 })
    val lo = (closes + refs).min(); val hi = (closes + refs).max()
    val span = (hi - lo).takeIf { it > 0 } ?: 1.0
    Canvas(modifier) {
        fun y(v: Double) = (size.height - 6f) - ((v - lo) / span * (size.height - 12f)).toFloat()
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        if (avg > 0) drawLine(Color.White.copy(alpha = .6f), Offset(0f, y(avg)), Offset(size.width, y(avg)), 4f, pathEffect = dash)
        if (target > 0) drawLine(K.Sun, Offset(0f, y(target)), Offset(size.width, y(target)), 4f, pathEffect = dash)
        val path = Path()
        closes.forEachIndexed { i, v ->
            val x = i * size.width / (closes.size - 1)
            if (i == 0) path.moveTo(x, y(v)) else path.lineTo(x, y(v))
        }
        drawPath(path, Color.White, style = Stroke(6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(Color.White, 9f, Offset(size.width, y(closes.last())))
    }
}

/** Number input ([CField]): label above, value grouped with dots while typing; allows a decimal comma when [decimal]. */
@Composable
internal fun NumField(label: String, text: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, decimal: Boolean = false, suffix: String = "", prefix: String = "") {
    CField(
        text, { v -> onChange(v.filter { it.isDigit() || (decimal && it == ',') }.trimStart('0').take(14)) }, modifier,
        label = label, hint = "0", keyboard = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
        prefix = prefix.ifEmpty { null }, suffix = suffix.ifEmpty { null }, visual = if (decimal) VisualTransformation.None else GroupedDigits,
    )
}

internal fun String.num(): Double = replace(".", "").replace(',', '.').toDoubleOrNull() ?: 0.0

/**
 * Buy / sell / dividend sheet, or a new investment ([mode] = "new"). Shows the effect live:
 * average before → after for a buy, realised gain for a sell, total for a dividend.
 */
@Composable
fun InvTxnSheet(d: AppData, vm: AppViewModel, h: Holding?, p: Position?, mode: String, onDismiss: () -> Unit) {
    var kind by remember { mutableStateOf(h?.kind ?: "stock") }
    var code by remember { mutableStateOf(h?.code ?: "") }
    var name by remember { mutableStateOf(h?.name ?: "") }
    var quote by remember { mutableStateOf<Prices.Quote?>(null) }
    var checking by remember { mutableStateOf(false) }
    var qty by remember {
        mutableStateOf(
            if (mode == "sell" && p != null) {
                if (h!!.kind == "bond") Math.round(p.qty * 1_000_000).toString()
                else (p.qty / InvKind.step(h.kind)).let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString().replace('.', ',') }
            } else "",
        )
    }
    fun pctStr(v: Double) = String.format(Locale("in", "ID"), "%.2f", v)
    var price by remember { mutableStateOf(if (mode != "dividend" && (h?.lastPrice ?: 0) > 0) (if (h!!.kind == "bond") pctStr(h.lastPrice / 10_000.0) else h.lastPrice.toString()) else "") }
    var fee by remember { mutableStateOf("") }
    var feeEdited by remember { mutableStateOf(false) }
    var broker by remember { mutableStateOf(Prefs.broker) }
    var gold by remember { mutableStateOf<Map<String, Prices.Gold>?>(null) }
    var bondNote by remember { mutableStateOf<String?>(null) }
    var coupon by remember { mutableStateOf(h?.coupon?.takeIf { it > 0 }?.toString()?.replace('.', ',') ?: "") }
    var time by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pickDate by remember { mutableStateOf(false) }
    val accounts = d.accounts.filter { d.balanceOf(it) >= 0 || it.type != "credit" }
    var accountId by remember { mutableLongStateOf(h?.accountId?.takeIf { it > 0 } ?: accounts.firstOrNull { it.type == "bank" }?.id ?: 0L) }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val k = h?.kind ?: kind
    val step = InvKind.step(k)
    // Bonds: nominal in rupiah (stored per Rp1 juta) and price in % of par (stored per Rp1 juta).
    val q = if (k == "bond") qty.num() / 1_000_000.0 else qty.num() * step
    val pr = if (k == "bond") Math.round(price.num() * 10_000) else price.num().toLong()
    // Broker preset fills the fee for stocks until the user types their own.
    val presetFee = if (k == "stock" && mode in listOf("new", "buy", "sell")) Math.round(q * pr * (if (mode == "sell") Brokers.of(broker).sell else Brokers.of(broker).buy) / 100.0) else 0L
    val fe = if (feeEdited) fee.num().toLong() else presetFee
    val title = when (mode) { "new" -> "Tambah investasi"; "buy" -> "Beli lagi ${h?.code}"; "sell" -> "Jual ${h?.code}"; else -> "Dividen ${h?.code}" }

    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader(title, onDismiss, size = 20)
            Text(
                when (mode) { "dividend" -> "Masuk ke akun yang dipilih"; "sell" -> "Rata-rata beli tidak berubah"; else -> "Harga rata-rata dihitung otomatis" },
                fontSize = 13.sp, color = K.Muted,
            )
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                if (mode == "new") Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InvKind.all.forEach { (key, label) ->
                        Text(
                            label, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (kind == key) K.OnPrimary else K.Ink2,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(if (kind == key) K.Primary else K.Field).pressable { if (kind != key) { kind = key; quote = null; code = ""; name = ""; price = ""; fee = ""; feeEdited = false; coupon = ""; err = null } }.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
                CCard(K.Card, Modifier.padding(top = 12.dp), padding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (mode == "new" && kind == "gold") {
                            CPicker(
                                "Penjual · harga dari Galeri24",
                                Prices.GOLD_VENDORS.keys.map { key -> SelOpt(key, Prices.goldName(key).removePrefix("Emas ") + if (key == "GALERI24") " · Pegadaian" else "", gold?.get(key)?.let { "jual Rp${it.sell.grouped()} · buyback Rp${it.buyback.grouped()} /g" } ?: "harga online") } +
                                    SelOpt("OTHER", "Lainnya", "harga diisi manual"),
                                if (code in Prices.GOLD_VENDORS) code else if (code.isNotEmpty()) "OTHER" else "", title = "Pilih penjual emas",
                            ) { key ->
                                err = null
                                if (key == "OTHER") { code = "EMAS"; name = "Emas" } else {
                                    code = key; name = Prices.goldName(key)
                                    checking = true
                                    scope.launch {
                                        val t = gold ?: withContext(Dispatchers.IO) { runCatching { Prices.gold() }.getOrNull() }
                                        gold = t; checking = false
                                        t?.get(key)?.let { g -> price = g.sell.toString() } ?: run { err = "Harga emas belum bisa diambil. Isi harga manual." }
                                    }
                                }
                            }
                            if (checking) Text("Mengambil harga…", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.Muted, modifier = Modifier.padding(start = 4.dp))
                            if (code.isNotEmpty() && code !in Prices.GOLD_VENDORS) CField(
                                name, { name = it.take(40) }, Modifier.fillMaxWidth(), label = "Nama", hint = "Contoh: Emas perhiasan", sentences = true,
                            )
                        } else if (mode == "new") {
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CField(
                                    code, { code = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(10); quote = null }, Modifier.weight(1f),
                                    label = if (kind == "stock") "Kode saham" else if (kind == "bond") "Kode seri" else "Kode / nama singkat",
                                    hint = if (kind == "stock") "Contoh: BBCA" else if (kind == "bond") "Contoh: ORI025T6" else "Contoh: RDPU",
                                )
                                if (kind == "stock" || kind == "bond") Box(
                                    Modifier.height(52.dp).clip(RoundedCornerShape(15.dp)).background(K.Primary).pressable {
                                        if (code.isBlank() || checking) return@pressable
                                        checking = true; err = null
                                        scope.launch {
                                            if (kind == "bond") {
                                                if (!Prices.bondTradable(code)) {
                                                    checking = false; bondNote = "$code tidak diperdagangkan, nilai tetap nominal (100%)."
                                                    if (price.isBlank()) price = "100"; if (name.isBlank()) name = code
                                                    return@launch
                                                }
                                                val found = withContext(Dispatchers.IO) { runCatching { Prices.findBond(Prices.bonds(), code) }.getOrNull() }
                                                checking = false
                                                found?.let { (c, b) ->
                                                    code = c; name = c; price = pctStr(b.pricePct); coupon = String.format(Locale("in", "ID"), "%.2f", b.coupon)
                                                    bondNote = "✓ Harga ${String.format(Locale("in", "ID"), "%.2f", b.pricePct)}% · kupon ${String.format(Locale("in", "ID"), "%.2f", b.coupon)}%/tahun"
                                                } ?: run { err = "Seri tidak ada di daftar harga IBPA. Isi harga dan kupon manual." }
                                            } else {
                                                quote = withContext(Dispatchers.IO) { runCatching { Prices.quote(code) }.getOrNull() }
                                                checking = false
                                                quote?.let { qt -> if (name.isBlank()) name = qt.name; if (price.isBlank()) price = qt.price.toString() } ?: run { err = "Kode tidak ditemukan atau tidak ada internet" }
                                            }
                                        }
                                    }.padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) { Text(if (checking) "…" else "Cek", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = K.OnPrimary) }
                            }
                            bondNote?.let { Text(it, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.ChartIn, modifier = Modifier.padding(start = 4.dp)) }
                            quote?.let { Text("✓ ${it.name} · ${it.price.grouped()}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.ChartIn, modifier = Modifier.padding(start = 4.dp)) }
                            if (kind != "stock" && kind != "bond") CField(
                                name, { name = it.take(40) }, Modifier.fillMaxWidth(), label = "Nama", hint = "Contoh: Reksa dana pasar uang", sentences = true,
                            )
                        }
                        if (mode == "new" && kind == "bond") NumField("Kupon per tahun", coupon, { coupon = it }, Modifier.fillMaxWidth(), decimal = true, suffix = "%")
                        if (mode == "dividend") {
                            NumField("Dividen per lembar (sebelum pajak)", price, { price = it }, Modifier.fillMaxWidth(), suffix = "× ${(p?.qty ?: 0.0).toLong().grouped()} lembar")
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField(if (k == "bond") "Nominal (Rp)" else "Jumlah ${InvKind.unit(k)}", qty, { qty = it }, Modifier.weight(1.3f), decimal = k != "stock" && k != "bond")
                                NumField(if (k == "gold") "Harga / gram" else if (k == "stock") "Harga / lembar" else if (k == "bond") "Harga (% nominal)" else "Harga / unit", price, { price = it }, Modifier.weight(1f), decimal = k == "bond")
                            }
                            if (k == "stock") CPicker(
                                "Broker", Brokers.all.map { b -> SelOpt(b.key, b.name, if (b.buy == 0.0) "tanpa biaya" else "beli ${pctTxt(b.buy)} · jual ${pctTxt(b.sell)}") },
                                broker, title = "Pilih broker",
                            ) { key -> broker = key; Prefs.broker = key; feeEdited = false }
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField(
                                    if (k == "stock") (if (feeEdited) "Biaya · diisi manual" else "Biaya · otomatis ${pctTxt(if (mode == "sell") Brokers.of(broker).sell else Brokers.of(broker).buy)}") else "Biaya (opsional)",
                                    if (feeEdited) fee else if (presetFee > 0) presetFee.toString() else "", { fee = it; feeEdited = true }, Modifier.weight(1f),
                                )
                                if (k == "stock" && feeEdited) Box(Modifier.padding(bottom = 12.dp)) { Pill("Otomatis") { feeEdited = false; fee = "" } }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (mode != "dividend" && (h?.lastPrice ?: quote?.price ?: 0L) > 0) Pill("Pakai harga sekarang") { val v = h?.lastPrice?.takeIf { it > 0 } ?: quote?.price ?: 0L; price = if (k == "bond") pctStr(v / 10_000.0) else v.toString() }
                            Pill(fmt(time, "d MMM yyyy") + " ▾") { pickDate = true }
                        }
                    }
                }

                // effect preview
                CCard(K.Card, Modifier.padding(top = 12.dp, bottom = 6.dp), padding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val old = p
                        when (mode) {
                            "buy", "new" -> {
                                val oq = old?.qty ?: 0.0; val oc = old?.cost?.toDouble() ?: 0.0
                                val nq = oq + q
                                val navg = if (nq > 0) (oc + q * pr + fe) / nq else 0.0
                                if (old != null && oq > 0) PreviewRow("Rata-rata", "${InvKind.priceText(k, old.avg)} → ${InvKind.priceText(k, navg)}", true)
                                else PreviewRow("Rata-rata beli", InvKind.priceText(k, navg), true)
                                PreviewRow("Total", if (old != null && oq > 0) "${InvKind.qtyText(k, oq)} → ${InvKind.qtyText(k, nq)}" else InvKind.qtyText(k, nq))
                                PreviewRow("Uang keluar", "Rp" + (q * pr + fe).toLong().grouped())
                            }
                            "sell" -> {
                                val gain = (q * pr - fe - (old?.avg ?: 0.0) * q).toLong()
                                PreviewRow("Untung/rugi jual", (if (gain >= 0) "+Rp" else "−Rp") + abs(gain).grouped(), true, if (gain < 0) K.Danger else K.ChartIn)
                                PreviewRow("Sisa", InvKind.qtyText(k, ((old?.qty ?: 0.0) - q).coerceAtLeast(0.0)))
                                if (k == "stock" && fe > 0) PreviewRow("Biaya (termasuk pajak 0,1%)", "−Rp" + fe.grouped() + " · pajak Rp" + Math.round(q * pr * 0.001).grouped())
                                PreviewRow("Uang masuk", "Rp" + (q * pr - fe).toLong().coerceAtLeast(0).grouped())
                            }
                            else -> {
                                val gross = ((old?.qty ?: 0.0) * pr).toLong()
                                PreviewRow("Dividen kotor", "Rp" + gross.grouped())
                                PreviewRow("Pajak final 10%", "−Rp" + (gross / 10).grouped())
                                PreviewRow("Diterima", "Rp" + (gross - gross / 10).grouped(), true, K.ChartIn)
                            }
                        }
                        CPicker(
                            if (mode == "buy" || mode == "new") "Dicatat dari" else "Masuk ke",
                            accounts.map { a -> SelOpt(a.id.toString(), a.name, "Saldo Rp" + d.balanceOf(a).grouped()) } + SelOpt("0", "Tanpa akun", "saldo tidak berubah"),
                            accountId.toString(), Modifier.padding(top = 8.dp), title = "Pilih akun",
                        ) { accountId = it.toLongOrNull() ?: 0L }
                    }
                }
            }
            err?.let { Text(it, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.Danger, modifier = Modifier.padding(top = 8.dp)) }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                CButton(if (mode == "sell") "Simpan penjualan" else if (mode == "dividend") "Simpan dividen" else "Simpan pembelian", Modifier.weight(1.5f)) {
                    err = when {
                        mode == "new" && code.isBlank() -> "Isi kode dulu"
                        mode != "dividend" && q <= 0 -> "Isi jumlah dulu"
                        pr <= 0 -> "Isi harga dulu"
                        mode == "sell" && q > (p?.qty ?: 0.0) + 0.0001 -> "Jumlah melebihi yang dimiliki"
                        else -> null
                    }
                    if (err != null) return@CButton
                    val holding = h ?: Holding(
                        kind = kind, code = code.trim(), name = name.trim().ifBlank { quote?.name ?: code.trim() },
                        lastPrice = if (kind == "gold") gold?.get(code)?.buyback ?: pr else quote?.price ?: pr, prevClose = quote?.prevClose ?: 0, priceTime = quote?.time ?: System.currentTimeMillis(),
                        coupon = if (kind == "bond") coupon.num() else 0.0,
                    )
                    val type = if (mode == "new") "buy" else mode
                    val tq = if (mode == "dividend") p?.qty ?: 0.0 else q
                    // Dividends are recorded net of the 10% final tax.
                    val savePrice = if (mode == "dividend") Math.round(pr * 0.9) else pr
                    vm.addInvTxn(holding, InvTxn(holdingId = holding.id, type = type, qty = tq, price = savePrice, fee = if (mode == "dividend") 0 else fe, time = time), accountId, newHolding = h == null)
                    onDismiss()
                }
            }
        }
    }
    if (pickDate) CalendarCard(time, onDismiss = { pickDate = false }, withTime = false) { time = it; pickDate = false }
}

@Composable
internal fun Pill(text: String, onClick: () -> Unit) {
    Text(text, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy, modifier = Modifier.clip(RoundedCornerShape(50)).background(K.Field).pressable(onClick).padding(horizontal = 12.dp, vertical = 6.dp))
}

@Composable
private fun PreviewRow(label: String, value: String, strong: Boolean = false, color: Color = K.Ink) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, modifier = Modifier.weight(1f))
        Text(value, fontSize = if (strong) 16.sp else 13.5.sp, fontWeight = FontWeight.ExtraBold, color = if (strong && color == K.Ink) K.Navy else color, maxLines = 1)
    }
}

/** One-number sheet (manual price, target price). */
@Composable
private fun NumberSheet(title: String, label: String, initial: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var v by remember { mutableStateOf(if (initial > 0) initial.toString() else "") }
    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader(title, onDismiss, size = 20)
            CCard(K.Card, Modifier.padding(top = 12.dp), padding = PaddingValues(14.dp)) {
                NumField(label, v, { v = it }, Modifier.fillMaxWidth())
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                CButton("Simpan", Modifier.weight(1f)) { onSave(v.num().toLong()) }
            }
        }
    }
}

@Composable
internal fun ConfirmSheet(title: String, body: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader(title, onDismiss, size = 19)
            Text(body, fontSize = 14.sp, color = K.Muted, modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                CButton("Hapus", Modifier.weight(1f), onClick = onConfirm)
            }
        }
    }
}

private fun pctTxt(v: Double) = String.format(Locale("in", "ID"), "%.2f", v).trimEnd('0').trimEnd(',') + "%"
