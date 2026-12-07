package id.catet.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.Prefs
import id.catet.app.data.dayOfMonth
import id.catet.app.data.daysInMonth
import id.catet.app.data.fmt
import id.catet.app.data.startOfDay
import id.catet.app.data.startOfMonth
import id.catet.app.ui.Nav
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CRoundButton
import id.catet.app.ui.components.CSection
import id.catet.app.ui.components.CTitle
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetSheet
import id.catet.app.ui.components.HeroBox
import id.catet.app.ui.components.HeroButton
import id.catet.app.ui.components.Overlay
import id.catet.app.ui.components.ProgressBar
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.theme.K
import java.util.Calendar
import kotlin.math.roundToInt

private const val DAY = 86_400_000L

/** Days with at least one record, the running streak (alive until a whole day passes without one) and the record. */
internal class StreakInfo(val days: Set<Long>, val current: Int, val longest: Int, val today: Boolean)

internal fun streakOf(d: AppData): StreakInfo {
    val days = d.allTxns.map { startOfDay(it.time) }.toSet()
    val today = startOfDay()
    var day = if (today in days) today else startOfDay(today - DAY / 2)
    var cur = 0
    while (day in days) { cur++; day = startOfDay(day - DAY / 2) }
    var best = 0; var run = 0; var prev = 0L
    days.sorted().forEach { x -> run = if (prev != 0L && ((x - prev).toDouble() / DAY).roundToInt() == 1) run + 1 else 1; best = maxOf(best, run); prev = x }
    return StreakInfo(days, cur, best, today in days)
}

/** Badge groups on the Pencapaian screen: recording habit, and money goals. */
internal enum class BadgeGroup(val label: String) { HABIT("Kebiasaan mencatat"), MONEY("Keuangan") }

/** One badge: [met] is true when the data shows it right now; once met it is kept in [Prefs] for good. */
internal class Badge(
    val key: String, val name: String, val desc: String, val icon: String, val group: BadgeGroup,
    val progress: Float, val progressText: String, val remaining: String?, val met: Boolean,
) {
    val earnedAt: Long get() = Prefs.badgeTime(key)
    val earned: Boolean get() = met || earnedAt > 0
    /** Not earned and nothing done towards it yet: drawn with a lock. */
    val locked: Boolean get() = !earned && progress <= 0f
    /** Short figure: "12/30" for counts, "86%" for everything else. */
    val short: String get() = Regex("^(\\d+) / (\\d+)").find(progressText)?.let { "${it.groupValues[1]}/${it.groupValues[2]}" } ?: "${(progress * 100).roundToInt()}%"
    /** One line under a badge, so its state never rests on colour alone. */
    val status: String get() = when {
        earned -> earnedAt.takeIf { it > 0 }?.let { "Didapat " + fmt(it, "d MMM") } ?: "Didapat"
        locked -> "Belum mulai"
        else -> short
    }
}

internal fun badgesOf(d: AppData, s: StreakInfo): List<Badge> {
    val n = d.allTxns.size
    val monthStart = startOfMonth()
    val cycle = id.catet.app.data.cycleStart()
    val prevStart = id.catet.app.data.cycleShift(cycle, -1)
    val prevSpent = d.allTxns.filter { it.kind == "out" && it.time >= prevStart && it.time < cycle }
    val budget = d.budgetTotal
    val underBudget = budget > 0 && prevSpent.size >= 5 && prevSpent.sumOf { it.amount } <= budget
    val goalBest = d.goals.filter { it.target > 0 }.maxOfOrNull { (it.saved.toFloat() / it.target).coerceAtMost(1f) } ?: 0f
    val sedekahTarget = Prefs.sedekahTarget
    val sedekah = d.allTxns.filter { it.time >= cycle && isSedekah(d, it) }.sumOf { it.amount }
    val borrow = d.debtStates.filter { it.debt.direction == "borrow" }
    val borrowTotal = borrow.sumOf { it.debt.amount }
    val borrowPaid = borrow.sumOf { it.debt.amount - it.remaining }
    // a finished calendar month with a record on every day
    val first = s.days.minOrNull()
    var fullMonth = false
    if (first != null) {
        var m = startOfMonth(first)
        while (m < monthStart && !fullMonth) {
            val len = daysInMonth(m)
            fullMonth = (0 until len).all { i -> Calendar.getInstance().apply { timeInMillis = m; add(Calendar.DAY_OF_MONTH, i) }.timeInMillis.let { startOfDay(it) } in s.days }
            m = Calendar.getInstance().apply { timeInMillis = m; add(Calendar.MONTH, 1) }.timeInMillis
        }
    }
    val doneThisMonth = s.days.count { it >= monthStart }
    val safe = budget > 0 && d.spentMonth <= budget
    fun streakBadge(key: String, name: String, goal: Int) = Badge(
        key, name, "Mencatat $goal hari berturut-turut", "flame", BadgeGroup.HABIT,
        (s.current.toFloat() / goal).coerceAtMost(1f), "${minOf(s.current, goal)} / $goal hari",
        (goal - s.current).takeIf { it > 0 }?.let { "$it hari lagi" }, s.longest >= goal,
    )
    return listOf(
        Badge("first", "Langkah pertama", "Membuat catatan pertama", "pencil", BadgeGroup.HABIT, if (n > 0) 1f else 0f, "${minOf(n, 1)} / 1 catatan", null, n > 0),
        streakBadge("streak7", "Seminggu penuh", 7),
        streakBadge("streak30", "Sebulan penuh", 30),
        Badge(
            "records100", "100 catatan", "Membuat 100 catatan", "bill", BadgeGroup.HABIT, (n / 100f).coerceAtMost(1f), "${minOf(n, 100)} / 100 catatan",
            (100 - n).takeIf { it > 0 }?.let { "$it catatan lagi" }, n >= 100,
        ),
        Badge(
            "fullmonth", "Tanpa absen", "Mencatat setiap hari selama satu bulan", "history", BadgeGroup.HABIT,
            doneThisMonth.toFloat() / daysInMonth(), "$doneThisMonth / ${daysInMonth()} hari bulan ini", null, fullMonth,
        ),
        Badge(
            "budget", "Pas anggaran", "Pengeluaran sebulan penuh tidak melewati anggaran", "envelope", BadgeGroup.MONEY,
            if (safe) id.catet.app.data.cycleDay().toFloat() / id.catet.app.data.cycleDays() else 0f,
            when { budget <= 0 -> "Atur anggaran dulu"; safe -> "Aman ${id.catet.app.data.cycleDay()} / ${id.catet.app.data.cycleDays()} hari"; else -> "Bulan ini lewat anggaran" },
            if (safe) (id.catet.app.data.cycleDaysLeft() - 1).takeIf { it > 0 }?.let { "$it hari lagi" } else null, underBudget,
        ),
        Badge(
            "goal", "Target tercapai", "Satu target tabungan terkumpul penuh", "jar", BadgeGroup.MONEY, goalBest,
            if (d.goals.isEmpty()) "Belum ada target tabungan" else "Target terdekat ${(goalBest * 100).roundToInt()}%", null, goalBest >= 1f,
        ),
        Badge(
            "sedekah", "Rajin berbagi", "Target sedekah sebulan terpenuhi", "charity", BadgeGroup.MONEY,
            if (sedekahTarget > 0) (sedekah.toFloat() / sedekahTarget).coerceAtMost(1f) else 0f,
            if (sedekahTarget > 0) "${(sedekah * 100 / sedekahTarget).coerceAtMost(100)}% dari target" else "Atur target sedekah dulu", null,
            sedekahTarget > 0 && sedekah >= sedekahTarget,
        ),
        Badge(
            "debtfree", "Bebas utang", "Semua utang lunas", "card", BadgeGroup.MONEY,
            if (borrowTotal > 0) (borrowPaid.toFloat() / borrowTotal).coerceIn(0f, 1f) else 0f,
            if (borrow.isEmpty()) "Belum ada utang tercatat" else "${borrow.count { !it.done }} utang belum lunas", null,
            borrow.isNotEmpty() && borrow.all { it.done },
        ),
    )
}

@Composable
internal fun BadgeIcon(key: String, size: Dp, tint: Color = K.ChartOut) {
    if (key == "flame") Icon(Icons.Rounded.LocalFireDepartment, null, tint = tint, modifier = Modifier.size(size)) else CatIcon(key, size)
}

/**
 * Round medal. Earned: yellow ring, soft yellow face and a green check. In progress: a blue progress ring. Not started:
 * faded icon and a lock. The glyphs carry the state, so it does not rest on colour alone.
 */
@Composable
internal fun Medal(b: Badge, size: Dp) {
    val inner = size * 0.76f
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = this.size.minDimension * 0.085f
            val tl = Offset(w / 2, w / 2); val sz = Size(this.size.width - w, this.size.height - w)
            if (b.earned) drawArc(K.Sun, 0f, 360f, false, tl, sz, style = Stroke(w))
            else {
                drawArc(K.Line, 0f, 360f, false, tl, sz, style = Stroke(w))
                if (b.progress > 0f) drawArc(K.Primary, -90f, 360f * b.progress, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        Box(Modifier.size(inner).clip(CircleShape).background(if (b.earned) K.SunSoft else K.Field), contentAlignment = Alignment.Center) {
            Box(Modifier.alpha(when { b.earned -> 1f; b.locked -> 0.35f; else -> 0.6f })) { BadgeIcon(b.icon, inner * 0.6f, if (b.earned) K.ChartOut else K.Muted) }
        }
        if (b.earned || b.locked) Box(
            Modifier.align(Alignment.BottomEnd).size(size * 0.32f).clip(CircleShape).background(K.Card).padding(size * 0.025f)
                .clip(CircleShape).background(if (b.earned) K.Income else K.Muted),
            contentAlignment = Alignment.Center,
        ) { Icon(if (b.earned) Icons.Rounded.Check else Icons.Rounded.Lock, null, tint = K.Card, modifier = Modifier.size(size * 0.18f)) }
    }
}

private val WEEK = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

@Composable
fun AchieveScreen(d: AppData, nav: Nav, onAdd: () -> Unit = {}) {
    val day = id.catet.app.ui.theme.AppClock.day
    val s = remember(d, day) { streakOf(d) }
    val badges = remember(d, day) { badgesOf(d, s) }
    var open by remember { mutableStateOf<Badge?>(null) }
    val monthStart = startOfMonth()
    val today = dayOfMonth()
    val len = daysInMonth()
    val monthDays = s.days.count { it >= monthStart }
    val next = badges.filter { !it.earned && it.progress > 0f }.maxByOrNull { it.progress }
    val status = when {
        s.today && s.current > 1 -> "Hari ini sudah tercatat. Pertahankan ya."
        s.today -> "Awal yang bagus. Catat lagi besok supaya berlanjut."
        s.current > 0 -> "Belum ada catatan hari ini. Satu catatan saja sudah cukup."
        s.longest > 0 -> "Hitungan mulai lagi dari awal. Rekor terbaikmu tetap ${s.longest} hari."
        else -> "Mulai dari satu catatan. Lencana pertamamu menunggu."
    }

    Column(Modifier.fillMaxSize().screenBg(K.Sheet).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { CRoundButton(Icons.Rounded.ChevronLeft, "Kembali", { nav.back() }, size = 44.dp) }
        CTitle("Pencapaian", Modifier.padding(top = 8.dp))

        // streak: days in a row, today's state, best run and this month's count
        CHero(Modifier.padding(top = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Mencatat berturut-turut", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${s.current}", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, lineHeight = 48.sp)
                        Text(" hari", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 7.dp))
                    }
                }
                // bright flame once today has a record, a faint one while it waits
                Box(Modifier.size(62.dp).clip(CircleShape).background(if (s.today) K.Card else K.HeroBox), contentAlignment = Alignment.Center) {
                    BadgeIcon("flame", 36.dp, if (s.today) K.ChartOut else Color.White.copy(alpha = .75f))
                }
            }
            Text(status, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroBox("Rekor terbaik", "${s.longest} hari", Modifier.weight(1f))
                HeroBox("Tercatat bulan ini", "$monthDays dari $today hari", Modifier.weight(1f))
            }
            if (!s.today) HeroButton("Catat sekarang", Modifier.padding(top = 12.dp).fillMaxWidth()) { onAdd() }
        }

        // this month as a real calendar (weeks start on Monday, like the date picker)
        CSection("Bulan ini", Modifier.padding(top = 26.dp, bottom = 10.dp))
        CCard(K.Card, padding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(fmt(monthStart, "MMMM yyyy"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink, modifier = Modifier.weight(1f))
                Text("$monthDays hari tercatat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WEEK.forEach { Text(it, Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, textAlign = TextAlign.Center) }
            }
            val lead = (Calendar.getInstance().apply { timeInMillis = monthStart }.get(Calendar.DAY_OF_WEEK) + 5) % 7
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (List(lead) { 0 } + (1..len)).chunked(7).forEach { week ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        week.forEach { n ->
                            if (n == 0) Spacer(Modifier.weight(1f))
                            else {
                                val t = startOfDay(Calendar.getInstance().apply { timeInMillis = monthStart; set(Calendar.DAY_OF_MONTH, n) }.timeInMillis)
                                DayCell(n, done = t in s.days, isToday = n == today, future = n > today)
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Legend("Tercatat", K.Primary)
                Legend("Terlewat", K.Field)
                Legend("Hari ini", Color.Transparent, dashed = true)
            }
        }

        // the badge closest to done
        next?.let { b ->
            CSection("Berikutnya", Modifier.padding(top = 26.dp, bottom = 10.dp))
            CCard(K.Card, Modifier.pressable("${b.name}, ${b.short}") { open = b }, padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Medal(b, 56.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(b.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1, modifier = Modifier.weight(1f))
                            Text(b.short, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
                        }
                        // the figure is already on the right, so the line says what is left or what the badge asks for
                        Text(
                            b.remaining?.let { "Tinggal $it." } ?: "${b.desc}.", fontSize = 13.sp, fontWeight = FontWeight.Normal, color = K.Muted,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        ProgressBar(b.progress, K.Primary, Modifier.padding(top = 8.dp), track = K.Field)
                    }
                }
            }
        }

        // all badges, by group
        Row(Modifier.padding(top = 26.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CSection("Lencana", Modifier.weight(1f))
            Text("${badges.count { it.earned }} dari ${badges.size}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = K.Muted)
        }
        BadgeGroup.entries.forEach { g ->
            CCard(K.Card, Modifier.padding(bottom = 12.dp), padding = PaddingValues(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 8.dp)) {
                Text(g.label.uppercase(), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = K.Muted, letterSpacing = 0.6.sp, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp))
                badges.filter { it.group == g }.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { b -> BadgeCell(b, Modifier.weight(1f)) { open = b } }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(110.dp))
    }
    open?.let { b -> BadgeSheet(b, isNew = false) { open = null } }
}

/** A day in the month calendar: filled = recorded, light = missed, dashed = today without a record yet. */
@Composable
private fun RowScope.DayCell(n: Int, done: Boolean, isToday: Boolean, future: Boolean) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.weight(1f).height(34.dp).clip(shape)
            .background(when { done -> K.Primary; isToday || future -> Color.Transparent; else -> K.Field })
            .let { if (isToday && done) it.border(2.dp, K.Sun, shape) else it }
            .drawBehind {
                if (isToday && !done) drawRoundRect(
                    K.Primary, cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$n", fontSize = 13.sp, fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
            color = when { done -> K.OnPrimary; isToday -> K.Navy; future -> K.Muted.copy(alpha = .55f); else -> K.Muted },
        )
    }
}

@Composable
private fun Legend(text: String, fill: Color, dashed: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(fill).drawBehind {
                if (dashed) drawRoundRect(
                    K.Primary, cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))),
                )
            },
        )
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
    }
}

@Composable
private fun BadgeCell(b: Badge, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).pressable("${b.name}, ${b.status}", onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Medal(b, 64.dp)
        Text(
            b.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (b.earned) K.Ink else K.Ink2, textAlign = TextAlign.Center,
            lineHeight = 16.sp, maxLines = 2, modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            b.status, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (b.earned) K.Income else K.Muted,
            textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(top = 1.dp),
        )
    }
}

/** Badge detail; the same sheet greets a newly earned badge. */
@Composable
internal fun BadgeSheet(b: Badge, isNew: Boolean, onDismiss: () -> Unit) {
    Overlay(onDismiss) {
        CatetSheet {
            Column(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Medal(b, 104.dp)
                if (isNew) Text("Lencana baru", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = K.Muted, modifier = Modifier.padding(top = 14.dp))
                Text(b.name, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, modifier = Modifier.padding(top = if (isNew) 2.dp else 14.dp))
                Text("${b.desc}.", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = K.Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                if (!b.earned && b.progress > 0f) ProgressBar(b.progress, K.Primary, Modifier.padding(top = 14.dp).width(220.dp), track = K.Field)
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (b.earned) {
                        val at = b.earnedAt.takeIf { it > 0 } ?: System.currentTimeMillis()
                        SheetChip("Didapat ${fmt(at, "d MMM yyyy")}", K.IncomeSoft, K.Income)
                    } else {
                        SheetChip(b.progressText, K.Field, K.Navy)
                        b.remaining?.let { SheetChip(it, K.SunSoft, K.OnSun) }
                    }
                }
            }
            CButton(if (isNew) "Lanjutkan" else "Tutup", Modifier.padding(top = 20.dp).fillMaxWidth()) { onDismiss() }
        }
    }
}

@Composable
private fun SheetChip(text: String, bg: Color, fg: Color) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = fg, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(bg).padding(horizontal = 14.dp, vertical = 7.dp))
}

/**
 * Keeps earned badges in [Prefs] and greets a new one with [BadgeSheet]. The very first run marks everything already
 * earned as seen, so long-time users are not flooded.
 */
@Composable
internal fun BadgeWatcher(d: AppData) {
    var fresh by remember { mutableStateOf<Badge?>(null) }
    LaunchedEffect(d) {
        if (!d.loaded) return@LaunchedEffect
        // off the main thread: the full-month check walks every day since the first record
        val met = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { badgesOf(d, streakOf(d)) }.filter { it.met && Prefs.badgeTime(it.key) == 0L }
        if (met.isEmpty()) { if (!Prefs.badgesInit) Prefs.badgesInit = true; return@LaunchedEffect }
        val now = System.currentTimeMillis()
        met.forEach { Prefs.earnBadge(it.key, now) }
        if (Prefs.badgesInit) fresh = met.first() else Prefs.badgesInit = true
    }
    fresh?.let { b -> BadgeSheet(b, isNew = true) { fresh = null } }
}
