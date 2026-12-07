package id.catet.app.ui.screens

import id.catet.app.data.short

import id.catet.app.data.startOfDay

import id.catet.app.data.startOfWeek

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.ui.draw.drawBehind

import androidx.compose.foundation.border

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.Prefs
import id.catet.app.data.Txn
import id.catet.app.data.ViewPeriod
import id.catet.app.data.dayOfMonth
import id.catet.app.data.Cycle
import id.catet.app.data.cycleDaysLeft
import id.catet.app.data.cycleName
import id.catet.app.data.cycleNameMonth
import id.catet.app.data.cycleRange
import id.catet.app.data.fmt
import id.catet.app.data.grouped
import id.catet.app.data.monthKey
import id.catet.app.ui.Nav
import id.catet.app.ui.R
import id.catet.app.ui.components.*
import androidx.compose.foundation.layout.PaddingValues
import id.catet.app.ui.components.BudgetRing
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CSection
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetLogo
import id.catet.app.ui.components.Money
import id.catet.app.ui.components.PeriodSheet
import id.catet.app.ui.components.CDropdown
import id.catet.app.ui.components.DropdownItem
import id.catet.app.ui.components.RecordDetailCard
import id.catet.app.ui.components.RecordTimeline
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.anchor
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.rememberAnchor
import id.catet.app.ui.theme.K
import id.catet.app.ui.theme.Tone

/**
 * Beranda: ledger pill, viewed month as the title, the blue hero card (left this month, income/expense,
 * budget ring), the menu grid, the "Menunggu dicatat" card for detections and bills due, the Jatah harian card for the
 * daily allowance, then the latest records. Every tap leads to one clear place.
 */
@Composable
fun HomeScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    var open by remember { mutableStateOf<Txn?>(null) }
    var splitTx by remember { mutableStateOf<Txn?>(null) }
    var budget by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(id.catet.app.data.LaunchAction.review) {
        if (id.catet.app.data.LaunchAction.review) { id.catet.app.data.LaunchAction.review = false; if (d.pendingDetected.isNotEmpty()) review = true }
    }
    androidx.compose.runtime.LaunchedEffect(id.catet.app.data.LaunchAction.budget) {
        if (id.catet.app.data.LaunchAction.budget) { id.catet.app.data.LaunchAction.budget = false; budget = true }
    }
    var period by remember { mutableStateOf(false) }
    var allMenu by remember { mutableStateOf(false) }
    var widgets by remember { mutableStateOf(false) }
    var pdf by remember { mutableStateOf(false) }
    var ledgerMenu by remember { mutableStateOf(false) }
    val ledgerAnchor = rememberAnchor()
    val v = d.forLedger(Prefs.ledger)
    val hidden = Prefs.hideAmounts
    val ledger = d.ledger(Prefs.ledger)
    val from = ViewPeriod.start(); val to = ViewPeriod.end()
    val monthTx = v.txns.filter { it.time in from until to }
    val income = monthTx.filter { it.kind == "in" }.sumOf { it.amount }
    val spent = monthTx.filter { it.kind == "out" }.sumOf { it.amount }
    val current = ViewPeriod.isCurrent()
    val daysLeft = cycleDaysLeft()
    val payday = Cycle.day > 1
    val budgetTotal = v.budgetTotal

    AdaptiveTwoColumn(first = {
        // header: logo left, two-line ledger pill right
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            CatetLogo(30.dp)
            Spacer(Modifier.width(7.dp))
            Text("catet", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy, letterSpacing = (-0.2).sp)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.anchor(ledgerAnchor).height(46.dp).soft(RoundedCornerShape(23.dp), 2.dp).clip(RoundedCornerShape(23.dp)).background(K.Card)
                    .pressable { ledgerMenu = true }.padding(start = 5.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CatIcon(ledger?.icon ?: "ledger", 34.dp)
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(ledger?.name ?: "Semua buku", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1, lineHeight = 15.sp, modifier = Modifier.widthIn(max = 110.dp))
                    Text("Buku kas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, lineHeight = 13.sp)
                }
                Icon(Icons.Rounded.KeyboardArrowDown, "Pilih buku kas", tint = K.Ink, modifier = Modifier.padding(start = 2.dp).size(17.dp))
            }
        }

        // title: viewed month (tap to change) with a date line; two-tone search on the right
        Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).pressable { period = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(cycleName(from), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, letterSpacing = (-0.3).sp, maxLines = 1)
                    Icon(Icons.Rounded.KeyboardArrowDown, "Pilih bulan", tint = K.Ink, modifier = Modifier.size(23.dp))
                }
                Text(
                    when {
                        current && payday -> (if (daysLeft == 1) "Gajian besok" else "Gajian $daysLeft hari lagi") + " · " + fmt(to, "EEEE, d MMM")
                        current -> fmt(System.currentTimeMillis(), "EEEE, d MMM") + " · sisa $daysLeft hari"
                        payday -> "${cycleRange(from)} · ${monthTx.size} catatan"
                        else -> "${monthTx.size} catatan"
                    },
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Muted,
                )
            }
            // streak chip: solid when today is recorded, dashed while it still waits for a record
            val streak = remember(d.allTxns, id.catet.app.ui.theme.AppClock.day) { streakOf(d) }
            Row(
                Modifier.padding(end = 8.dp).height(46.dp).clip(RoundedCornerShape(23.dp)).background(if (streak.today) K.SunSoft else K.Card)
                    .drawBehind {
                        if (!streak.today) drawRoundRect(
                            K.ChartOut, cornerRadius = androidx.compose.ui.geometry.CornerRadius(23.dp.toPx()),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                        )
                    }
                    .pressable { nav.go(R.ACHIEVE) }.padding(start = 10.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, "Pencapaian", tint = K.ChartOut, modifier = Modifier.size(23.dp))
                Spacer(Modifier.width(3.dp))
                Text("${streak.current}", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = if (streak.today) K.Ink else K.Muted)
            }
            Box(
                Modifier.size(46.dp).soft(CircleShape, 2.dp).clip(CircleShape).background(K.Card).pressable("Cari catatan") { nav.go(R.SEARCH) },
                contentAlignment = Alignment.Center,
            ) { CatIcon("search", 28.dp) }
        }

        // bright blue hero (Biru Cerah): what is left this month, budget ring, in/out boxes
        CHero(Modifier.padding(top = 16.dp), coin = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (current) "Sisa uang bulan ini" else "Sisa uang", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                Icon(
                    if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (hidden) "Tampilkan nominal" else "Sembunyikan nominal",
                    tint = Color.White, modifier = Modifier.padding(start = 6.dp).size(28.dp).clip(CircleShape).pressable { Prefs.hideAmounts = !hidden }.padding(4.dp),
                )
            }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Money(income - spent, 40.sp, Modifier.weight(1f), color = Color.White, hidden = hidden)
                if (budgetTotal > 0 && current) {
                    Box(Modifier.clip(CircleShape).pressable("Lihat anggaran") { budget = true }) {
                        BudgetRing(v.spentMonth.toFloat() / budgetTotal, 70.dp, 7.dp, track = Color.White.copy(alpha = .3f), fill = K.Sun) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${(v.spentMonth * 100 / budgetTotal)}%", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, lineHeight = 17.sp)
                                Text("anggaran", fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = Color.White, lineHeight = 12.sp)
                            }
                        }
                    }
                }
            }
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.Bottom) {
                HeroBox("↓ Masuk", if (hidden) "•••••" else income.grouped(), Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                HeroBox("↑ Keluar", if (hidden) "•••••" else spent.grouped(), Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                HeroArrow("Buka laporan", { nav.tab(R.REPORTS) })
            }
        }
        if (budgetTotal > 0 && current) Row(Modifier.fillMaxWidth().padding(top = 12.dp, end = 2.dp), horizontalArrangement = Arrangement.End) {
            Text("Lihat anggaran", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = K.Navy, letterSpacing = 0.6.sp, modifier = Modifier.pressable { budget = true })
        }

        // menu grid: 4 x 2 shortcuts
        CMenuGrid(
            listOf(
                GridItem("coinbag", "Pemasukan") { vm.startAdd("in"); nav.go(R.add()) },
                GridItem("bill", "Pengeluaran") { vm.startAdd("out"); nav.go(R.add()) },
                GridItem("transfer", "Transfer") { vm.startAdd("transfer"); nav.go(R.add()) },
                GridItem("budget", "Anggaran") { budget = true },
                GridItem("history", "Riwayat") { nav.go(R.SEARCH) },
                GridItem("recurring", "Berulang") { nav.go(R.RECURRING) },
                GridItem("jar", "Target") { nav.go(R.GOALS) },
                GridItem("more", "Lainnya") { allMenu = true },
            ),
            Modifier.padding(top = 18.dp),
        )

        // "Menunggu dicatat": everything waiting to be recorded — notification detections first, then bills due
        if (current) {
            val due = d.bills.filter { it.paidMonthKey != monthKey() && it.dueDay <= dayOfMonth() + 3 }.sortedBy { it.dueDay }
            val found = d.pendingDetected
            val waiting = found.size + due.size
            val x = found.firstOrNull()
            val b = due.firstOrNull()
            if (x != null || b != null) {
                val soft = K.Muted
                Row(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 12.dp, start = 2.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("MENUNGGU DICATAT", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = K.Ink, letterSpacing = 0.4.sp, modifier = Modifier.weight(1f))
                    if (waiting > 1) Text("1 dari $waiting", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
                }
                CCard(K.Card, padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(CircleShape).background(K.Hero), contentAlignment = Alignment.Center) {
                            CatIcon(if (x != null) d.category(x.categoryId)?.icon ?: "bill" else b!!.icon.ifBlank { "bill" }, 28.dp, onBlue = true)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(x?.merchant ?: b!!.name, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1)
                            if (x != null) Row(verticalAlignment = Alignment.CenterVertically) {
                                // bell = read from a notification, so it never gets mixed up with a bill
                                Icon(Icons.Rounded.NotificationsActive, null, tint = soft, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${x.app} · ${whenText(x.time)}", fontSize = 13.sp, fontWeight = FontWeight.Normal, color = soft, maxLines = 1)
                            } else Text(
                                if (b!!.dueDay < dayOfMonth()) "Lewat tanggal ${b.dueDay}" else "Jatuh tempo tanggal ${b.dueDay}",
                                fontSize = 13.sp, fontWeight = FontWeight.Normal, color = soft,
                            )
                        }
                        val amt = if (x != null) (if (x.kind == "in") "+" else "−") + x.amount.grouped() else "−" + b!!.amount.grouped()
                        Text(if (hidden) "•••••" else amt, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        // outline for the secondary action; the blue one is the clear next step
                        Box(
                            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(15.dp)).border(1.6.dp, K.Navy, RoundedCornerShape(15.dp))
                                .pressable { if (x != null) review = true else nav.go(R.RECURRING) },
                            contentAlignment = Alignment.Center,
                        ) { Text(if (x != null) "Tinjau" else "Ubah", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Navy) }
                        Row(
                            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(15.dp)).background(K.Primary)
                                .pressable {
                                    if (x != null) vm.saveDetected(x, x.categoryId, x.accountId)
                                    else d.accounts.firstOrNull()?.let { vm.payBill(b!!, it.id) }
                                },
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Check, null, tint = K.OnPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Catat", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.OnPrimary)
                        }
                    }
                }
            }
        }

        // Jatah harian: daily allowance from the monthly budget
        if (current) {
            Row(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 12.dp, start = 2.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("JATAH HARIAN", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = K.Ink, letterSpacing = 0.4.sp, modifier = Modifier.weight(1f))
                if (budgetTotal > 0) Text(
                    "Sisa $daysLeft hari", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Navy,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(K.Wash).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            CCard(K.Card) {
                if (budgetTotal > 0) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Money(v.safePerDay.coerceAtLeast(0), 36.sp, hidden = hidden)
                        Text(" /hari", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Muted, modifier = Modifier.padding(bottom = 5.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    WeekStrip(v, v.safePerDay)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(K.Field).pressable { budget = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CatIcon("budget", 32.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Anggaran terpakai", fontSize = 12.5.sp, fontWeight = FontWeight.Normal, color = K.Muted)
                            Text(
                                if (hidden) "•••••" else "Rp${v.spentMonth.short().replace(" ", "")} dari Rp${budgetTotal.short().replace(" ", "")}",
                                fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1,
                            )
                        }
                        Text("Lihat ›", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = K.Navy)
                    }
                } else {
                    Text("Atur anggaran bulanan supaya tahu jatah belanja per hari sampai " + (if (payday) "gajian." else "akhir bulan."), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = K.Muted, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(12.dp))
                    CButton("Atur anggaran", Modifier.fillMaxWidth()) { budget = true }
                }
            }
        }

    }, second = {
        // latest records
        CSection("Riwayat", Modifier.padding(top = 28.dp, bottom = 4.dp), action = "Lihat semua") { nav.go(R.SEARCH) }
        val recent = monthTx.take(40)
        if (recent.isEmpty()) {
            id.catet.app.ui.components.CEmpty(
                "Belum ada catatan di ${fmt(cycleNameMonth(from), "MMMM")}. Ketuk Pengeluaran atau Pemasukan di atas untuk mulai mencatat.", "pencil",
                Modifier.padding(top = 6.dp).clip(RoundedCornerShape(24.dp)).background(K.Card),
            )
        } else {
            RecordTimeline(d, recent, onOpen = { open = it })
        }
    })

    if (ledgerMenu) {
        CDropdown(ledgerAnchor.rect, onDismiss = { ledgerMenu = false }, title = "Pilih buku kas") {
            DropdownItem("Semua buku", Tone.PEACH, Prefs.ledger == 0L, { Prefs.ledger = 0L; ledgerMenu = false }, icon = "ledger")
            d.activeLedgers.forEach { l ->
                DropdownItem(l.name, Tone.of(l.tone), Prefs.ledger == l.id, { Prefs.ledger = l.id; ledgerMenu = false }, icon = l.icon)
            }
            DropdownItem("Kelola buku kas", Tone.PEACH, false, { ledgerMenu = false; nav.go(R.LEDGERS) }, glyph = Icons.Rounded.Settings)
        }
    }
    if (period) PeriodSheet(onDismiss = { period = false }, d = d)
    if (budget) BudgetSheet(d, vm) { budget = false }
    if (widgets) WidgetSheet { widgets = false }
    if (pdf) PdfExportSheet(d, from) { pdf = false }
    if (allMenu) {
        // every place in the app in one sheet, grouped like the r7 mockup; each item closes the sheet first
        fun go(icon: String, label: String, action: () -> Unit) = GridItem(icon, label) { allMenu = false; action() }
        AllMenuSheet(
            listOf(
                "Catat" to listOf(
                    go("coinbag", "Pemasukan") { vm.startAdd("in"); nav.go(R.add()) },
                    go("bill", "Pengeluaran") { vm.startAdd("out"); nav.go(R.add()) },
                    go("transfer", "Transfer") { vm.startAdd("transfer"); nav.go(R.add()) },
                    go("history", "Riwayat") { nav.go(R.SEARCH) },
                ),
                "Rencana" to listOf(
                    go("budget", "Anggaran") { budget = true },
                    go("recurring", "Berulang") { nav.go(R.RECURRING) },
                    go("jar", "Target") { nav.go(R.GOALS) },
                    go("reimburse", "Reimburse") { nav.go(R.REIMBURSE) },
                ),
                "Aset & utang" to listOf(
                    go("wallet", "Akun") { nav.tab(R.ASSETS) },
                    go("invest", "Investasi") { nav.tab(R.ASSETS) },
                    go("card", "Utang") { nav.go(R.DEBTS) },
                    go("charity", "Zakat") { nav.go(R.ZAKAT) },
                ),
                "Alat" to listOf(
                    go("category", "Kategori") { nav.go(R.CATEGORIES) },
                    go("ledger", "Buku kas") { nav.go(R.LEDGERS) },
                    go("bell", "Deteksi") { nav.go(R.DETECT) },
                    go("bookmark", "Bookmark") { nav.go(R.BOOKMARKS) },
                    go("medal", "Pencapaian") { nav.go(R.ACHIEVE) },
                    go("widget", "Widget") { widgets = true },
                    go("report", "Laporan PDF") { pdf = true },
                    if (id.catet.app.data.Cloud.enabled) go("cloud", "Akun catet") { nav.tab(R.ME) } else go("safe", "Cadangan") { nav.tab(R.ME) },
                ),
            ),
        ) { allMenu = false }
    }
    if (review) DetectReviewSheet(d, vm) { review = false }
    BadgeWatcher(d)
    open?.let { t ->
        val cur = d.allTxns.firstOrNull { it.id == t.id } ?: t
        RecordDetailCard(
            d, cur, onDismiss = { open = null }, onEdit = { open = null; nav.go(R.add(cur.id)) },
            onDelete = { vm.deleteTxn(cur); open = null }, onStar = { vm.toggleStar(cur) }, onReimburse = { vm.setReimburse(cur, it) },
            onSplit = { open = null; splitTx = cur },
        )
    }
    splitTx?.let { s -> SplitSheet(d, vm, s) { splitTx = null } }
}

/**
 * This week (Mon–Sun) against the daily allowance: bar height = spent ÷ allowance, orange when over,
 * today outlined with a dashed border, later days empty.
 */
@Composable
private fun WeekStrip(v: AppData, perDay: Long) {
    val dayMs = 86_400_000L
    val monday = startOfWeek()
    val todayIdx = ((startOfDay() - monday) / dayMs).toInt()
    val spent = (0..6).map { i ->
        val s = monday + i * dayMs
        v.txns.filter { it.kind == "out" && it.time in s until s + dayMs }.sumOf { it.amount }
    }
    val names = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val over = (0..todayIdx).count { perDay > 0 && spent[it] > perDay }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (0..6).forEach { i ->
            val ratio = if (perDay > 0) spent[i].toFloat() / perDay else 0f
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp)).background(K.Field).let { m ->
                        if (i == todayIdx) m.drawBehind {
                            drawRoundRect(
                                K.Primary, cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    1.5.dp.toPx(),
                                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                                ),
                            )
                        } else m
                    },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (i <= todayIdx && spent[i] > 0) Box(
                        Modifier.fillMaxWidth().fillMaxHeight((ratio / 1.4f).coerceIn(0.1f, 1f)).clip(RoundedCornerShape(10.dp))
                            .background(if (ratio > 1f) K.ChartOut else K.Primary),
                    )
                }
                Text(
                    names[i], fontSize = 12.sp, fontWeight = if (i == todayIdx) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (i == todayIdx) K.Navy else K.Muted, modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
    Text(
        if (over > 0) "Minggu ini · $over hari lewat jatah" else "Minggu ini · semua hari sesuai jatah",
        fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, modifier = Modifier.padding(top = 6.dp),
    )
}

/** "Semua menu": every shortcut of the app in groups (Catat, Rencana, Aset & utang, Alat), opened from Lainnya. */
@Composable
private fun AllMenuSheet(groups: List<Pair<String, List<GridItem>>>, onDismiss: () -> Unit) {
    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader("Semua menu", onDismiss)
            Column(Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(bottom = 4.dp)) {
                groups.forEach { (label, items) ->
                    Text(
                        label.uppercase(), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = K.Muted, letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(start = 6.dp, top = 16.dp, bottom = 8.dp),
                    )
                    CMenuGrid(items)
                }
            }
        }
    }
}
