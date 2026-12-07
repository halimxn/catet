package id.catet.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.fmt
import id.catet.app.ui.theme.K
import java.util.Calendar

/*
 * Date pickers: [CalendarCard] (one day, optionally with a time) and [PeriodCard] (week, month, year or a range).
 */

private val WEEKDAYS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

/**
 * "Pilih tanggal" sheet, styled like the spending calendar: quick chips (Hari ini / Kemarin / 2 hari lalu),
 * a white month card where each day is tinted by that day's spending (when [d] is given), days of the
 * previous/next month drawn with a dashed border (tap one to jump there), then the time chip, Batal and "Pilih d MMM".
 */
@Composable
fun CalendarCard(initial: Long, onDismiss: () -> Unit, withTime: Boolean = true, d: id.catet.app.data.AppData? = null, onConfirm: (Long) -> Unit) {
    var picked by remember { mutableLongStateOf(initial) }
    var shown by remember { mutableLongStateOf(initial) } // any time inside the month on screen
    var showTimePicker by remember { mutableStateOf(false) }
    fun sameDay(a: Long, b: Long): Boolean {
        val x = Calendar.getInstance().apply { timeInMillis = a }; val y = Calendar.getInstance().apply { timeInMillis = b }
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR)
    }
    /** [picked]'s clock time moved onto the day of [day]. */
    fun onDay(day: Long): Long {
        val t = Calendar.getInstance().apply { timeInMillis = picked }
        return Calendar.getInstance().apply {
            timeInMillis = day
            set(Calendar.HOUR_OF_DAY, t.get(Calendar.HOUR_OF_DAY)); set(Calendar.MINUTE, t.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val dayMs = 86_400_000L
    val todayStart = id.catet.app.data.startOfDay()
    val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f))

    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader("Pilih tanggal", onDismiss, size = 21)
            Text(if (d != null) "Warna = pengeluaran hari itu" else "Ketuk tanggal", fontSize = 13.sp, color = K.Muted)

            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Hari ini" to 0, "Kemarin" to 1, "2 hari lalu" to 2).forEach { (label, back) ->
                    val day = todayStart - back * dayMs
                    val on = sameDay(picked, day)
                    Box(
                        Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(if (on) K.Primary else K.Field)
                            .pressable { picked = onDay(day); shown = day }.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (on) K.OnPrimary else K.Ink2) }
                }
            }

            val first = Calendar.getInstance().apply { timeInMillis = shown; set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
            val firstMs = first.timeInMillis
            val lead = (first.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
            val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
            val cells = ((lead + days + 6) / 7) * 7
            val spent = remember(firstMs, d) {
                LongArray(days).also { arr ->
                    d?.txns?.forEach { t ->
                        if (t.kind == "out" && t.time >= firstMs) {
                            val c = Calendar.getInstance().apply { timeInMillis = t.time }
                            if (c.get(Calendar.YEAR) == first.get(Calendar.YEAR) && c.get(Calendar.MONTH) == first.get(Calendar.MONTH)) arr[c.get(Calendar.DAY_OF_MONTH) - 1] += t.amount
                        }
                    }
                }
            }
            val peak = spent.maxOrNull() ?: 0L
            fun step(by: Int) { shown = Calendar.getInstance().apply { timeInMillis = firstMs; add(Calendar.MONTH, by) }.timeInMillis }

            Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(26.dp)).background(K.Card).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CRoundButton(Icons.Rounded.ChevronLeft, "Bulan sebelumnya", { step(-1) }, size = 34.dp, outlined = true)
                    Text(fmt(firstMs, "MMMM yyyy"), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f))
                    CRoundButton(Icons.Rounded.ChevronRight, "Bulan berikutnya", { step(1) }, size = 34.dp, outlined = true)
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    WEEKDAYS.forEach { w -> Text(w, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = K.Muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(6.dp))
                (0 until cells).chunked(7).forEach { week ->
                    Row(Modifier.padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        week.forEach { cell ->
                            val dayMsOf = Calendar.getInstance().apply { timeInMillis = firstMs; add(Calendar.DAY_OF_MONTH, cell - lead) }.timeInMillis
                            val dayNum = Calendar.getInstance().apply { timeInMillis = dayMsOf }.get(Calendar.DAY_OF_MONTH)
                            val inMonth = cell - lead in 0 until days
                            val future = dayMsOf > todayStart
                            val on = sameDay(picked, dayMsOf)
                            val level = if (!inMonth || peak <= 0L) 0 else spent[cell - lead].let { v -> if (v <= 0L) 0 else ((v * 4 + peak - 1) / peak).toInt().coerceIn(1, 4) }
                            val shape = RoundedCornerShape(11.dp)
                            Box(
                                Modifier.weight(1f).height(38.dp).let { m ->
                                    when {
                                        !inMonth -> m.drawBehind {
                                            drawRoundRect(K.PrimaryTrack, cornerRadius = androidx.compose.ui.geometry.CornerRadius(11.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx(), pathEffect = dash))
                                        }
                                        future -> m.clip(shape).background(K.Field)
                                        else -> m.clip(shape).background(K.Heat[level])
                                    }
                                }.let { m -> if (on) m.border(2.5.dp, K.Ink, shape) else m }
                                    .clip(shape).pressable { picked = onDay(dayMsOf); if (!inMonth) shown = dayMsOf },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "$dayNum", fontSize = 13.5.sp, fontWeight = if (inMonth) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = when { !inMonth || future -> K.Muted.copy(alpha = 0.6f); level >= 3 -> K.OnPrimary; else -> K.Ink },
                                )
                            }
                        }
                    }
                }
                if (d != null) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Sedikit", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = K.Muted)
                    K.Heat.forEach { Box(Modifier.padding(start = 4.dp).size(16.dp, 9.dp).clip(RoundedCornerShape(3.dp)).background(it)) }
                    Text("Banyak", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = K.Muted, modifier = Modifier.padding(start = 4.dp).weight(1f))
                    Box(Modifier.size(16.dp, 11.dp).drawBehind {
                        drawRoundRect(K.PrimaryTrack, cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx(), pathEffect = dash))
                    })
                    Text(" bulan lain", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = K.Muted)
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (withTime) {
                    Row(
                        Modifier.height(50.dp).clip(RoundedCornerShape(16.dp)).background(K.Field).pressable { showTimePicker = true }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Schedule, "Ubah jam", tint = K.Primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(fmt(picked, "HH.mm"), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
                    }
                }
                COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                CButton("Pilih " + fmt(picked, "d MMM"), Modifier.weight(1.2f)) { onConfirm(picked) }
            }
        }
    }
    if (showTimePicker) {
        val pc = Calendar.getInstance().apply { timeInMillis = picked }
        TimePickerCard(
            initialHour = pc.get(Calendar.HOUR_OF_DAY),
            initialMinute = pc.get(Calendar.MINUTE),
            onDismiss = { showTimePicker = false },
        ) { h, m ->
            picked = Calendar.getInstance().apply {
                timeInMillis = picked
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
            }.timeInMillis
            showTimePicker = false
        }
    }
}

/**
 * Report period picker: Minggu / Bulan / Tahun / Rentang. Month grid (or weeks of the month), year stepper;
 * Rentang has quick choices and two dates. Returns the mode ("week" | "month" | "year" | "range"), a time inside
 * the chosen period (the start for a range) and, for a range only, its end (exclusive).
 */
@Composable
fun PeriodCard(mode: String, anchor: Long, onDismiss: () -> Unit, rangeEnd: Long = 0L, onConfirm: (String, Long, Long) -> Unit) {
    var m by remember { mutableStateOf(mode) }
    // month / week / year grids open on the period shown; for a range that is the month it ends in
    val start = Calendar.getInstance().apply { timeInMillis = if (mode == "range" && rangeEnd > 0) rangeEnd - 1 else anchor }
    var year by remember { mutableIntStateOf(start.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(start.get(Calendar.MONTH)) }
    var week by remember { mutableIntStateOf((start.get(Calendar.DAY_OF_MONTH) - 1) / 7) }
    var page by remember { mutableIntStateOf(maxOf(start.get(Calendar.YEAR), Calendar.getInstance().get(Calendar.YEAR))) } // last year shown in the year grid
    val dayMs = 86_400_000L
    val today = id.catet.app.data.startOfDay()
    var rFrom by remember { mutableLongStateOf(if (mode == "range") id.catet.app.data.startOfDay(anchor) else today - 29 * dayMs) }
    var rLast by remember { mutableLongStateOf(if (mode == "range" && rangeEnd > 0) id.catet.app.data.startOfDay(rangeEnd - 1) else today) }
    var pickFrom by remember { mutableStateOf(false) }
    var pickLast by remember { mutableStateOf(false) }
    val now = Calendar.getInstance().apply { timeInMillis = id.catet.app.data.cycleNameMonth(id.catet.app.data.cycleStart()) }
    val nowYear = now.get(Calendar.YEAR); val nowMonth = now.get(Calendar.MONTH)
    val full = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")
    val days = Calendar.getInstance().apply { clear(); set(year, month, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
    val weeks = (days + 6) / 7
    val w = week.coerceAtMost(weeks - 1)

    @Composable
    fun Cell(label: String, on: Boolean, dim: Boolean, modifier: Modifier, onClick: () -> Unit) {
        Box(
            modifier.height(40.dp).let { mm ->
                if (dim && !on) mm.drawBehind {
                    drawRoundRect(K.PrimaryTrack, cornerRadius = androidx.compose.ui.geometry.CornerRadius(13.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))))
                } else mm.clip(RoundedCornerShape(13.dp)).background(if (on) K.Primary else K.Field)
            }.clip(RoundedCornerShape(13.dp)).pressable(onClick),
            contentAlignment = Alignment.Center,
        ) { Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = if (on) K.OnPrimary else if (dim) K.Muted.copy(alpha = 0.7f) else K.Ink2, maxLines = 1) }
    }

    @Composable
    fun DateTile(label: String, time: Long, modifier: Modifier, onClick: () -> Unit) {
        Column(modifier.clip(RoundedCornerShape(16.dp)).background(K.Field).pressable(onClick).padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = K.Muted)
            Text(fmt(time, "d MMM yyyy"), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1)
        }
    }

    val modes = listOf("week", "month", "year", "range")
    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader("Periode laporan", onDismiss, size = 21)
            CSegmented(
                listOf("Minggu", "Bulan", "Tahun", "Rentang"), modes.indexOf(m),
                { m = modes[it] }, Modifier.padding(top = 14.dp).fillMaxWidth(), fill = true, fontSize = 14.sp,
            )
            if (m == "range") {
                // quick choices, then the two dates
                fun back(field: Int, n: Int) = Calendar.getInstance().apply { timeInMillis = today; add(field, -n); add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
                val presets = listOf(
                    "7 hari terakhir" to (today - 6 * dayMs),
                    "30 hari terakhir" to (today - 29 * dayMs),
                    "3 bulan terakhir" to back(Calendar.MONTH, 3),
                    "6 bulan terakhir" to back(Calendar.MONTH, 6),
                    "Tahun ini" to id.catet.app.data.startOfYear(),
                    "12 bulan terakhir" to back(Calendar.YEAR, 1),
                )
                Column(
                    Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(22.dp)).background(K.Card).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (label, f) -> Cell(label, rFrom == f && rLast == today, false, Modifier.weight(1f)) { rFrom = f; rLast = today } }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateTile("Dari", rFrom, Modifier.weight(1f)) { pickFrom = true }
                    DateTile("Sampai", rLast, Modifier.weight(1f)) { pickLast = true }
                }
                val n = Math.round((rLast - rFrom).toDouble() / dayMs).toInt() + 1
                Text("$n hari", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    CRoundButton(Icons.Rounded.ChevronLeft, if (m == "year") "Sebelumnya" else "Tahun sebelumnya", { if (m == "year") page -= 6 else year-- }, size = 36.dp)
                    Text(
                        if (m == "year") "${page - 5} – $page" else "$year", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f),
                    )
                    CRoundButton(Icons.Rounded.ChevronRight, if (m == "year") "Berikutnya" else "Tahun berikutnya", { if (m == "year") page += 6 else year++ }, size = 36.dp)
                }
                Column(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(22.dp)).background(K.Card).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (m == "year") {
                        (page - 5..page).chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { y -> Cell("$y", y == year, y > nowYear, Modifier.weight(1f)) { year = y } }
                            }
                        }
                    } else {
                        (0..11).chunked(6).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { i -> Cell(full[i].take(3), i == month, year > nowYear || (year == nowYear && i > nowMonth), Modifier.weight(1f)) { month = i } }
                            }
                        }
                    }
                }
                if (m == "week") {
                    Text("Minggu ke", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink2, modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(K.Card).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (0 until weeks).forEach { i -> Cell("${i * 7 + 1}–${minOf(days, i * 7 + 7)}", i == w, false, Modifier.weight(1f)) { week = i } }
                    }
                }
            }
            val label = when (m) {
                "year" -> "Lihat $year"
                "week" -> "Lihat ${w * 7 + 1}–${minOf(days, w * 7 + 7)} ${full[month].take(3)}"
                "range" -> "Lihat rentang"
                else -> "Lihat ${full[month]} $year"
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                CButton(label, Modifier.weight(1.6f)) {
                    if (m == "range") {
                        onConfirm(m, rFrom, rLast + dayMs)
                    } else {
                        val day = if (m == "week") w * 7 + 1 else 1
                        val chosen = Calendar.getInstance().apply {
                            clear()
                            set(year, if (m == "year") 0 else month, day, 12, 0, 0)
                        }.timeInMillis
                        onConfirm(m, chosen, 0L)
                    }
                }
            }
        }
    }
    if (pickFrom) CalendarCard(rFrom, { pickFrom = false }, withTime = false) { t ->
        rFrom = id.catet.app.data.startOfDay(t); if (rLast < rFrom) rLast = rFrom; pickFrom = false
    }
    if (pickLast) CalendarCard(rLast, { pickLast = false }, withTime = false) { t ->
        rLast = id.catet.app.data.startOfDay(t); if (rFrom > rLast) rFrom = rLast; pickLast = false
    }
}
