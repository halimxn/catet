package id.catet.app.ui.screens

import id.catet.app.ui.components.*
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import id.catet.app.data.startOfWeek

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.Category
import id.catet.app.data.ID
import id.catet.app.data.Prefs
import id.catet.app.data.Txn
import id.catet.app.data.ViewPeriod
import id.catet.app.data.fmt
import id.catet.app.data.grouped
import id.catet.app.data.reportRange
import id.catet.app.data.rupiah
import id.catet.app.data.startOfDay
import id.catet.app.data.cycleDays
import id.catet.app.data.cycleEnd
import id.catet.app.data.cycleNameMonth
import id.catet.app.data.cycleOfMonth
import id.catet.app.data.cycleShift
import id.catet.app.data.cycleStart
import id.catet.app.data.previousRange
import id.catet.app.ui.Nav
import id.catet.app.ui.R
import id.catet.app.ui.components.BarGroup
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CList
import id.catet.app.ui.components.CListRow
import id.catet.app.ui.components.CRoundButton
import id.catet.app.ui.components.DailyLine
import id.catet.app.ui.components.Donut
import id.catet.app.ui.components.GroupedBars
import id.catet.app.ui.components.CSegmented
import id.catet.app.ui.components.Money
import id.catet.app.ui.components.MonthHeatmap
import id.catet.app.ui.components.PeriodCard
import id.catet.app.ui.components.CDropdown
import id.catet.app.ui.components.DropdownItem
import id.catet.app.ui.components.XLabel
import id.catet.app.ui.components.anchor
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.rememberAnchor
import id.catet.app.ui.theme.K
import id.catet.app.ui.theme.Tone
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToLong

private const val DAY = 86_400_000L

/**
 * Laporan tab: period chip (week / month / year; months follow [ViewPeriod]), Ringkasan / Pengeluaran /
 * Pemasukan, then cash flow, 6-period bars, stat tiles, daily line, category donut and a month heatmap.
 */
@Composable
fun ReportsScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    var mode by rememberSaveable { mutableStateOf("month") }
    var anchor by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var rangeTo by rememberSaveable { mutableLongStateOf(0L) } // end (exclusive) of a "range"; its start is [anchor]
    val tab = 0
    var summaryKind by rememberSaveable { mutableStateOf("out") }
    var ledgerMenu by remember { mutableStateOf(false) }
    var periodOpen by remember { mutableStateOf(false) }
    var pdfOpen by remember { mutableStateOf(false) }
    val ledgerAnchor = rememberAnchor()

    val v = d.forLedger(Prefs.ledger)
    val ledger = d.ledger(Prefs.ledger)
    val (from, to) = when (mode) {
        "month" -> ViewPeriod.start() to ViewPeriod.end()
        "range" -> startOfDay(anchor) to maxOf(rangeTo, startOfDay(anchor) + DAY)
        else -> reportRange(mode, anchor)
    }
    val now = System.currentTimeMillis()
    val slots = dayIndex(to - 1, from) + 1
    val elapsed = when { now < from -> 0; now >= to -> slots; else -> dayIndex(now, from) + 1 }
    val today = if (now in from until to) dayIndex(now, from) else -1

    val records = v.txns.filter { it.time in from until to && it.kind != "transfer" }
    val income = records.filter { it.kind == "in" }.sumOf { it.amount }
    val spent = records.filter { it.kind == "out" }.sumOf { it.amount }
    val focus = when (tab) { 2 -> "in"; 1 -> "out"; else -> summaryKind }
    val focusRecs = records.filter { it.kind == focus }
    val focusTotal = focusRecs.sumOf { it.amount }
    val daily = LongArray(slots).also { arr -> focusRecs.forEach { t -> dayIndex(t.time, from).let { if (it in arr.indices) arr[it] += t.amount } } }.toList()
    val perDay = if (elapsed > 0) focusTotal / elapsed else 0L
    val word = when (mode) { "week" -> "mingguan"; "year" -> fmt(from, "yyyy"); "range" -> ""; else -> fmt(cycleNameMonth(from), "MMMM") }
    val range = rangeText(mode, from, to, elapsed)
    val openCat: (Category) -> Unit = { vm.openHistoryFor(it.id); nav.go(R.SEARCH) }
    val openTypes = { vm.reportPeriod = Triple(from, to, range); nav.go(R.types(focus)) }
    val setMonth: (Long) -> Unit = { t -> ViewPeriod.show(t) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        // Title, ledger, search and period.
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Laporan", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, letterSpacing = (-0.3).sp, maxLines = 1)
                if (d.activeLedgers.size > 1 || Prefs.ledger != 0L) {
                    Text(
                        "${ledger?.name ?: "Semua buku"} ▾", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = K.Muted, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.anchor(ledgerAnchor).pressable { ledgerMenu = true },
                    )
                }
            }
            CRoundButton(Icons.Rounded.Description, "Ekspor PDF", { pdfOpen = true }, size = 38.dp)
            Spacer(Modifier.width(8.dp))
            CRoundButton(Icons.Rounded.Search, "Cari", { nav.go(R.SEARCH) }, size = 38.dp)
        }

        // Period: kind tabs, then the viewed period with ‹ › (tap the label for the full picker).
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("week" to "Minggu", "month" to "Bulan", "year" to "Tahun", "range" to "Rentang").forEach { (k, label) ->
                val on = mode == k
                Text(
                    label, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = if (on) K.OnPrimary else K.Ink2, maxLines = 1,
                    modifier = Modifier.let { if (on) it else it.soft(RoundedCornerShape(12.dp), 2.dp) }.clip(RoundedCornerShape(12.dp))
                        .background(if (on) K.Navy else K.Card)
                        .pressable { if (k == "range") periodOpen = true else { if (mode == "range" || k != mode) anchor = System.currentTimeMillis(); mode = k } }
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                )
            }
        }
        val shift: (Int) -> Unit = { dir ->
            when (mode) {
                "month" -> setMonth(if (dir < 0) from - 1 else to)
                "range" -> { val len = to - from; anchor += dir * len; rangeTo += dir * len }
                else -> anchor = if (dir < 0) from - 1 else to
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp).soft(RoundedCornerShape(16.dp), 2.dp).clip(RoundedCornerShape(16.dp)).background(K.Card).padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(K.Field).pressable("Periode sebelumnya") { shift(-1) }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = K.Navy, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f).pressable { periodOpen = true }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(periodLabel(mode, from, to) + " ▾", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1)
                Text(range, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.Muted, maxLines = 1)
            }
            Box(Modifier.size(36.dp).clip(CircleShape).background(K.Field).pressable("Periode berikutnya") { shift(1) }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = K.Navy, modifier = Modifier.size(22.dp))
            }
        }

        // 1) Cash flow (Ringkasan) or the total of the focused kind.
        Spacer(Modifier.height(12.dp))
        CHero(blob = false, dot = true) {
            if (tab == 0) {
                Text("Arus kas $word".trim(), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("Sisa = masuk − keluar", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Money(income - spent, 36.sp, Modifier.padding(top = 10.dp), color = Color.White)
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroBox("↓ Masuk", income.grouped(), Modifier.weight(1f))
                    HeroBox("↑ Keluar" + if (income > 0) " · " + percent(spent, income) else "", spent.grouped(), Modifier.weight(1f))
                }
                CompareLine(v.txns, mode, from, to, elapsed, spent, Modifier.padding(top = 10.dp))
            } else {
                Text(((if (focus == "out") "Pengeluaran " else "Pemasukan ") + word).trim(), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Money(focusTotal, 36.sp, Modifier.padding(top = 10.dp), color = Color.White)
                val sub = when {
                    focus == "in" -> "Sisa ${(income - spent).rupiah()} setelah pengeluaran"
                    income > 0 -> "${percent(spent, income)} dari pemasukan"
                    else -> "Belum ada pemasukan di periode ini"
                }
                Text(sub, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 6.dp))
            }
        }

        // 2) Last 6 months / weeks (12 months in year mode).
        // Stable window: the latest 6 periods while the chosen one is among them, so tapping a bar never shifts the chart.
        val latest = buckets(mode, if (mode == "week") startOfWeek() else cycleStart())
        val buckets = if (mode != "year" && latest.any { from in it.from until it.to }) latest else buckets(mode, from)
        val series = if (tab == 0) listOf("in", "out") else listOf(focus)
        val colors = series.map { if (it == "in") K.ChartIn else K.ChartOut }
        val groups = buckets.map { b -> BarGroup(b.label, series.map { k -> v.txns.filter { it.kind == k && it.time in b.from until b.to }.sumOf { it.amount } }) }
        val selected = if (mode == "year") (if (today >= 0) Calendar.getInstance().get(Calendar.MONTH) else 11) else buckets.indexOfFirst { (if (mode == "range") to - 1 else from) in it.from until it.to }.takeIf { it >= 0 } ?: buckets.lastIndex
        Spacer(Modifier.height(14.dp))
        CCard(K.Card, radius = 20.dp, padding = CardPad) {
            CardHead(
                when (tab) { 0 -> "Masuk vs keluar"; 1 -> "Pengeluaran"; else -> "Pemasukan" },
                when (mode) { "week" -> "6 minggu"; "year" -> "12 bulan"; else -> "6 bulan" },
            )
            if (series.size > 1) {
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LegendKey(K.ChartIn, "Masuk"); LegendKey(K.ChartOut, "Keluar")
                }
            }
            GroupedBars(groups, colors, selected, Modifier.padding(top = 8.dp)) { i ->
                val b = buckets[i]
                when (mode) {
                    "week" -> anchor = b.from
                    "year" -> { mode = "month"; setMonth(cycleOfMonth(b.from)) }
                    else -> { mode = "month"; setMonth(b.from) }
                }
            }
            val filled = groups.count { g -> g.values.any { it != 0L } }
            val selFilled = groups.getOrNull(selected)?.values?.any { it != 0L } == true
            val note = when {
                filled == 0 -> "Belum ada catatan di rentang grafik ini"
                !selFilled && mode != "year" -> "Belum ada catatan di periode ini · ketuk batang lain"
                filled == 1 && (mode == "month" || mode == "range") -> "Bulan-bulan sebelumnya belum ada catatan"
                else -> null
            }
            if (note != null) Text(
                note, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = K.Muted,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }

        // Ringkasan: choose whether the charts below show spending or income.
        if (tab == 0) {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("GRAFIK", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, letterSpacing = 0.5.sp, modifier = Modifier.weight(1f))
                CSegmented(listOf("Pemasukan", "Pengeluaran"), if (summaryKind == "in") 0 else 1, { summaryKind = if (it == 0) "in" else "out" }, fontSize = 14.sp)
            }
        }

        // 3) Stat tiles.
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            StatTile("history", "Per hari", compactRp(perDay))
            StatTile("bolt", if (focus == "out") "Hari terboros" else "Hari teramai", busiestWeekday(focusRecs))
            StatTile("pencil", "Catatan", (if (tab == 0) records.size else focusRecs.size).toLong().grouped())
        }

        // 4) Daily line.
        Spacer(Modifier.height(12.dp))
        CCard(K.Card, radius = 20.dp, padding = CardPad) {
            CardHead(if (focus == "out") "Pengeluaran harian" else "Pemasukan harian", "rata-rata ${compactRp(perDay)}")
            if (focusTotal == 0L) {
                EmptyText(if (focus == "out") "Belum ada pengeluaran di periode ini." else "Belum ada pemasukan di periode ini.")
            } else {
                val monthBudget = if (focus == "out") v.budgetTotal else 0L
                val limit = if (monthBudget > 0) monthBudget / cycleDays(from) else 0L
                DailyLine(
                    daily.take(elapsed), slots, if (focus == "out") K.ChartOut else K.ChartIn, K.Card, xLabels(mode, from, slots, today),
                    peakText = { i, amount -> "${fmt(from + i * DAY + DAY / 2, "d MMM")} · ${compactRp(amount)}" },
                    modifier = Modifier.padding(top = 6.dp), limit = limit,
                    limitText = if (limit > 0) "batas ${compactRp(limit)}" else "", today = today,
                )
            }
        }

        // 5) Per category.
        val slices = reportSlices(v, records, focus)
        Spacer(Modifier.height(12.dp))
        CCard(K.Card, radius = 20.dp, padding = CardPad) {
            CardHead("Per kategori", action = "Semua ›") { openTypes() }
            if (focusTotal == 0L) {
                EmptyText(if (focus == "out") "Belum ada pengeluaran untuk dibagi per kategori." else "Belum ada pemasukan untuk dibagi per kategori.", icon = "category")
            } else {
                CategoryDonut(slices, focusTotal, focus, openCat) { openTypes() }
            }
        }
        if (slices.size > 5) {
            Spacer(Modifier.height(12.dp))
            CList {
                slices.forEachIndexed { i, s ->
                    CListRow(
                        s.icon, s.name, "${percent(s.amount, focusTotal)} · ${s.count} catatan", divider = i > 0,
                        onClick = s.cat?.let { c -> { openCat(c) } },
                        trailing = { Text(s.amount.grouped(), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1) },
                    )
                }
            }
        }

        // 6) Month heatmap (month view only).
        if (mode == "month") {
            Spacer(Modifier.height(12.dp))
            CCard(K.Card, radius = 20.dp, padding = CardPad) {
                CardHead(if (focus == "out") "Kalender pengeluaran" else "Kalender pemasukan", fmt(cycleNameMonth(from), "MMMM"))
                MonthHeatmap(from, daily, elapsed, today)
            }
        }
        Spacer(Modifier.height(100.dp))
    }

    if (ledgerMenu) {
        CDropdown(ledgerAnchor.rect, { ledgerMenu = false }) {
            DropdownItem("Semua buku", Tone.PEACH, Prefs.ledger == 0L, { Prefs.ledger = 0L; ledgerMenu = false }, icon = "ledger")
            d.activeLedgers.forEach { l ->
                DropdownItem(l.name, Tone.of(l.tone), Prefs.ledger == l.id, { Prefs.ledger = l.id; ledgerMenu = false }, icon = l.icon)
            }
            DropdownItem("Kelola buku kas", Tone.PEACH, false, { ledgerMenu = false; nav.go(R.LEDGERS) }, glyph = Icons.Rounded.Settings)
        }
    }
    if (pdfOpen) PdfExportSheet(d, from) { pdfOpen = false }
    if (periodOpen) {
        PeriodCard(mode, if (mode == "month") cycleNameMonth(from) else anchor, { periodOpen = false }, rangeEnd = rangeTo) { m, a, e ->
            mode = m
            when (m) {
                "month" -> setMonth(cycleOfMonth(a))
                "range" -> { anchor = a; rangeTo = e }
                else -> anchor = a
            }
            periodOpen = false
        }
    }
}

private val CardPad = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp)

/** Day number (0-based) of [time] counted from [from] (a start of day). */
private fun dayIndex(time: Long, from: Long): Int = ((startOfDay(time) - from + DAY / 2) / DAY).toInt()

private fun plus(time: Long, field: Int, amount: Int): Long = Calendar.getInstance().apply { timeInMillis = time; add(field, amount) }.timeInMillis

/** Chip text: "Nov 2026", "17–23 Nov", "2026" or "30 hari" (a range; its dates are on the cash-flow card). */
private fun periodLabel(mode: String, from: Long, to: Long): String = when (mode) {
    "week" -> weekText(from, to)
    "year" -> fmt(from, "yyyy")
    "range" -> "${dayIndex(to - 1, from) + 1} hari"
    else -> fmt(cycleNameMonth(from), "MMM yyyy")
}

/** "3–9 Nov", "25 Okt – 24 Nov" or "1 Des 2025 – 28 Nov 2026" for the days [first]..[last]. */
private fun spanText(first: Long, last: Long): String = when {
    fmt(first, "yyyy") != fmt(last, "yyyy") -> "${fmt(first, "d MMM yyyy")} – ${fmt(last, "d MMM yyyy")}"
    fmt(first, "MM") == fmt(last, "MM") -> if (startOfDay(first) == startOfDay(last)) fmt(first, "d MMM") else "${fmt(first, "d")}–${fmt(last, "d MMM")}"
    else -> "${fmt(first, "d MMM")} – ${fmt(last, "d MMM")}"
}

/**
 * "Keluar ▲12% vs Okt" against the period before. While the period is still running, both sides cover the same
 * number of days ("… pada 4 hari pertama"), so a half-finished month is not compared with a full one.
 */
@Composable
private fun CompareLine(txns: List<Txn>, mode: String, from: Long, to: Long, elapsed: Int, spent: Long, modifier: Modifier) {
    val days = dayIndex(to - 1, from) + 1
    if (elapsed <= 0) return
    val (pf, pt) = previousRange(mode, from, to)
    val cut = if (elapsed < days) minOf(pt, pf + elapsed * DAY) else pt
    val before = txns.filter { it.kind == "out" && it.time in pf until cut }.sumOf { it.amount }
    if (before <= 0L) return
    val change = ((spent - before) * 100 / before)
    val name = when (mode) {
        "week" -> "minggu lalu"
        "year" -> fmt(pf, "yyyy")
        "month" -> fmt(cycleNameMonth(pf), "MMM")
        else -> "$days hari sebelumnya"
    }
    val up = change > 0
    val text = when {
        change == 0L -> "Keluar sama dengan $name"
        else -> "Keluar ${if (up) "▲" else "▼"}${abs(change)}% vs $name"
    } + if (elapsed < days) ", pada $elapsed hari pertama" else ""
    Text(
        text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 2,
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(K.HeroBox).padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

private fun weekText(from: Long, to: Long): String {
    val last = to - DAY
    return if (fmt(from, "MM") == fmt(last, "MM")) "${fmt(from, "d")}–${fmt(last, "d MMM")}" else "${fmt(from, "d MMM")} – ${fmt(last, "d MMM")}"
}

/** Covered part of the period: "1–21 Nov", "17–23 Nov", "Jan–Nov 2026". */
private fun rangeText(mode: String, from: Long, to: Long, elapsed: Int): String = when (mode) {
    "week" -> weekText(from, to)
    "year" -> if (elapsed in 1 until dayIndex(to - 1, from) + 1) "${fmt(from, "MMM")}–${fmt(from + (elapsed - 1) * DAY, "MMM yyyy")}" else fmt(from, "yyyy")
    else -> {
        val days = dayIndex(to - 1, from) + 1
        val last = if (elapsed in 1 until days) elapsed else days
        spanText(from, from + (last - 1) * DAY)
    }
}

private class Bucket(val label: String, val from: Long, val to: Long)

/** Bar groups: the last 6 months / weeks ending at the viewed one, or the 12 months of the viewed year. */
private fun buckets(mode: String, from: Long): List<Bucket> = when (mode) {
    "week" -> (5 downTo 0).map { i -> plus(from, Calendar.DAY_OF_YEAR, -7 * i).let { s -> Bucket(fmt(s, "d/M"), s, plus(s, Calendar.DAY_OF_YEAR, 7)) } }
    "year" -> (0 until 12).map { i -> plus(from, Calendar.MONTH, i).let { s -> Bucket(fmt(s, "MMM").take(3), s, plus(s, Calendar.MONTH, 1)) } }
    else -> (5 downTo 0).map { i -> cycleShift(from, -i).let { s -> Bucket(fmt(cycleNameMonth(s), "MMM").take(3), s, cycleEnd(s)) } }
}

/** X labels of the daily line: weekdays (week), 1/8/15/22/last + today (month), quarter months (year). */
private fun xLabels(mode: String, from: Long, slots: Int, today: Int): List<XLabel> = when {
    slots <= 7 -> (0 until slots).map { XLabel(it, fmt(from + it * DAY + DAY / 2, "EEE").take(3), it == today) }
    mode == "year" -> listOf(0, 3, 6, 9).map { m -> plus(from, Calendar.MONTH, m).let { XLabel(dayIndex(it, from), fmt(it, "MMM").take(3)) } }
    else -> {
        val pat = if (slots > 31) "d/M" else "d"
        fun day(i: Int) = fmt(from + i * DAY + DAY / 2, pat)
        val marks = if (slots > 31) listOf(0, slots / 3, 2 * slots / 3, slots - 1) else listOf(0, 7, 14, 21, slots - 1)
        marks.filter { it in 0 until slots }.distinct().filter { it == 0 || it == slots - 1 || slots - 1 - it >= 3 }
            .filter { today < 0 || abs(it - today) >= 3 }.map { XLabel(it, day(it)) } +
            (if (today >= 0) listOf(XLabel(today, day(today), bold = true)) else emptyList())
    }
}

/** Weekday name with the highest total, or "–". */
private fun busiestWeekday(records: List<Txn>): String =
    records.groupBy { Calendar.getInstance().apply { timeInMillis = it.time }.get(Calendar.DAY_OF_WEEK) }
        .maxByOrNull { (_, list) -> list.sumOf { it.amount } }?.value?.first()?.let { fmt(it.time, "EEEE") } ?: "–"

private fun frac(v: Long, top: Long): Float = if (top > 0) (v.toDouble() / top).toFloat().coerceIn(0f, 1f) else 0f

/** "34%" (whole percent; "<1%" for tiny shares). */
private fun percent(part: Long, whole: Long): String {
    if (whole <= 0) return "0%"
    val p = part * 100.0 / whole
    return if (p > 0 && p < 0.5) "<1%" else "${p.roundToLong()}%"
}

/** Compact amount: 1680000 -> "1,68jt", 875000 -> "875rb". */
private fun compact(v: Long): String {
    val a = abs(v)
    val s = when {
        a >= 1_000_000_000L -> dec2(a / 1e9) + "M"
        a >= 1_000_000L -> dec2(a / 1e6) + "jt"
        a >= 1_000L -> (a / 1e3).roundToLong().toString() + "rb"
        else -> a.toString()
    }
    return if (v < 0) "−$s" else s
}

private fun dec2(x: Double): String = String.format(ID, "%.2f", x).trimEnd('0').trimEnd(',')

private fun compactRp(v: Long): String = (if (v < 0) "−" else "") + "Rp" + compact(abs(v))

/** Card header: bold title, muted note or a green action on the right. */
@Composable
private fun CardHead(title: String, note: String? = null, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (note != null) Text(note, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.Muted, maxLines = 1)
        if (action != null) Text(action, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy, maxLines = 1, modifier = Modifier.pressable { onAction?.invoke() })
    }
}

/** Empty state: a two-tone sticker in a soft circle with a short line, so a section never looks blank. */
@Composable
private fun EmptyText(text: String, icon: String = "report") {
    id.catet.app.ui.components.CEmpty(text, icon)
}

@Composable
private fun LegendKey(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.Muted)
    }
}

@Composable
private fun RowScope.StatTile(icon: String, label: String, value: String) {
    Column(Modifier.weight(1f).soft(RoundedCornerShape(18.dp), 2.dp).clip(RoundedCornerShape(18.dp)).background(K.Card).padding(horizontal = 11.dp, vertical = 12.dp)) {
        Box(Modifier.padding(bottom = 8.dp).size(34.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) { CatIcon(icon, 22.dp) }
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.Muted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Total of one main category (records of its subcategories included). [cat] is null for uncategorized records. */
private class ReportSlice(val cat: Category?, val amount: Long, val count: Int) {
    val name get() = cat?.name ?: "Tanpa kategori"
    val icon get() = cat?.icon ?: "other"
}

private fun reportSlices(d: AppData, records: List<Txn>, kind: String): List<ReportSlice> =
    records.filter { it.kind == kind }
        .groupBy { d.rootOf(it.categoryId)?.id }
        .map { (id, list) -> ReportSlice(id?.let { d.category(it) }, list.sumOf { it.amount }, list.size) }
        .sortedByDescending { it.amount }

/** Donut in fixed category colors (5th slot folds the rest into "Lainnya") with a legend of amount and share. */
@Composable
private fun CategoryDonut(slices: List<ReportSlice>, total: Long, kind: String, onOpen: (Category) -> Unit, onOthers: () -> Unit) {
    val shown = if (slices.size > 5) slices.take(4) else slices
    val rest = if (slices.size > 5) slices.drop(4).sumOf { it.amount } else 0L
    val rows = shown.mapIndexed { i, s -> Triple(s.name, s.amount, K.ChartCats[i]) } +
        (if (rest > 0) listOf(Triple("Lainnya", rest, K.ChartCats[4])) else emptyList())
    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Donut(rows.map { it.second.toFloat() to it.third }, size = 120.dp, stroke = 20.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (kind == "out") "Keluar" else "Masuk", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
                Text(compactRp(total), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            rows.forEachIndexed { i, (name, amount, color) ->
                val cat = shown.getOrNull(i)?.cat
                val click: (() -> Unit)? = when {
                    i >= shown.size -> onOthers
                    cat != null -> { { onOpen(cat) } }
                    else -> null
                }
                Row(
                    Modifier.fillMaxWidth().height(24.dp).let { if (click != null) it.pressable(click) else it },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
                    Spacer(Modifier.width(7.dp))
                    Text(name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(compact(amount), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1)
                    Text(percent(amount, total), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = K.Muted, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
                }
            }
        }
    }
}
