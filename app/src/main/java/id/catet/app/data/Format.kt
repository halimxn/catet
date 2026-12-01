package id.catet.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

val ID: Locale = Locale.forLanguageTag("id-ID")

/** 4221000 -> "4.221.000" */
fun Long.grouped(): String = NumberFormat.getIntegerInstance(ID).format(this)
fun Int.grouped(): String = toLong().grouped()

/** 4221000 -> "Rp4.221.000"; negative values get a real minus sign. */
fun Long.rupiah(): String = (if (this < 0) "−" else "") + "Rp" + abs(this).grouped()

/** Compact Indonesian units: 350000 -> "350 rb", 1600000 -> "1,6 jt". */
fun Long.short(): String {
    val a = abs(this)
    val s = when {
        a >= 1_000_000_000 -> trim(a / 1_000_000_000.0) + " M"
        a >= 1_000_000 -> trim(a / 1_000_000.0) + " jt"
        a >= 1_000 -> trim(a / 1_000.0) + " rb"
        else -> a.toString()
    }
    return if (this < 0) "−$s" else s
}

private fun trim(v: Double): String {
    val r = Math.round(v * 10) / 10.0
    return if (r % 1.0 == 0.0) r.toLong().toString() else r.toString().replace('.', ',')
}

fun monthKey(time: Long = System.currentTimeMillis()): Int {
    val c = Calendar.getInstance().apply { timeInMillis = time }
    return c.get(Calendar.YEAR) * 100 + (c.get(Calendar.MONTH) + 1)
}

fun startOfMonth(time: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
    timeInMillis = time; set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun startOfDay(time: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
    timeInMillis = time; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun daysInMonth(time: Long = System.currentTimeMillis()): Int = Calendar.getInstance().apply { timeInMillis = time }.getActualMaximum(Calendar.DAY_OF_MONTH)
fun dayOfMonth(time: Long = System.currentTimeMillis()): Int = Calendar.getInstance().apply { timeInMillis = time }.get(Calendar.DAY_OF_MONTH)

fun fmt(time: Long, pattern: String): String = SimpleDateFormat(pattern, ID).format(Date(time))
fun monthName(time: Long = System.currentTimeMillis()): String = fmt(time, "MMMM yyyy")

/** "Hari ini", "Kemarin", or "Senin, 17 Nov". */
fun dayLabel(time: Long): String {
    val today = startOfDay()
    val d = startOfDay(time)
    return when (d) {
        today -> "Hari ini"
        today - 86_400_000L -> "Kemarin"
        else -> fmt(time, "EEEE, d MMM")
    }
}

fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

/** Monday-first weeks (common in Indonesia). */
fun startOfWeek(time: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
    timeInMillis = startOfDay(time)
    firstDayOfWeek = Calendar.MONDAY
    val back = (get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
    add(Calendar.DAY_OF_YEAR, -back)
}.timeInMillis

fun startOfYear(time: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
    timeInMillis = startOfMonth(time); set(Calendar.MONTH, Calendar.JANUARY)
}.timeInMillis

private fun shift(time: Long, field: Int, amount: Int): Long = Calendar.getInstance().apply { timeInMillis = time; add(field, amount) }.timeInMillis

// ----- payday cycle ("bulan" for money) -----

/**
 * The money month runs from payday to the day before the next payday. [payday] 1 = calendar month.
 * Set from [Prefs] at start; kept here (plain Kotlin) so the date math is unit-testable.
 */
object Cycle {
    var payday by androidx.compose.runtime.mutableIntStateOf(1)
    val day: Int get() = payday.coerceIn(1, 28)
}

private const val DAY_MS = 86_400_000L
private fun daysBetween(from: Long, to: Long): Int = Math.round((to - from).toDouble() / DAY_MS).toInt()

/** Start (00.00 on payday) of the money month holding [time]. */
fun cycleStart(time: Long = System.currentTimeMillis(), payday: Int = Cycle.day): Long = Calendar.getInstance().apply {
    timeInMillis = startOfDay(time)
    if (get(Calendar.DAY_OF_MONTH) < payday) add(Calendar.MONTH, -1)
    set(Calendar.DAY_OF_MONTH, payday)
}.timeInMillis

/** End (exclusive) of the money month holding [time] = the next payday. */
fun cycleEnd(time: Long = System.currentTimeMillis(), payday: Int = Cycle.day): Long = shift(cycleStart(time, payday), Calendar.MONTH, 1)

/** Number of days in the money month holding [time]. */
fun cycleDays(time: Long = System.currentTimeMillis(), payday: Int = Cycle.day): Int = cycleStart(time, payday).let { daysBetween(it, shift(it, Calendar.MONTH, 1)) }

/** Day number (1-based) of [time] inside its money month. */
fun cycleDay(time: Long = System.currentTimeMillis()): Int = daysBetween(cycleStart(time), startOfDay(time)) + 1

/** Days left in the current money month, today included. */
fun cycleDaysLeft(now: Long = System.currentTimeMillis()): Int = (cycleDays(now) - cycleDay(now) + 1).coerceAtLeast(1)

/** Calendar month a money month is named after: the one holding most of its days. */
fun cycleNameMonth(start: Long, payday: Int = Cycle.day): Long = if (payday <= 16) startOfMonth(start) else startOfMonth(cycleEnd(start, payday) - 1)

/** "November 2026" for the money month starting at [start]. */
fun cycleName(start: Long, payday: Int = Cycle.day): String = monthName(cycleNameMonth(start, payday))

/** Start of the money month named after the calendar month holding [monthTime]. */
fun cycleOfMonth(monthTime: Long): Long {
    val m = startOfMonth(monthTime)
    return when {
        Cycle.day == 1 -> m
        Cycle.day <= 16 -> m + (Cycle.day - 1) * DAY_MS
        else -> cycleStart(m)
    }.let { cycleStart(it + DAY_MS / 2) }
}

/** The money month [n] steps from the one starting at [start] (negative = earlier). */
fun cycleShift(start: Long, n: Int): Long = cycleStart(shift(cycleStart(start), Calendar.MONTH, n) + DAY_MS / 2)

/** "25 Okt – 24 Nov" (or "1–30 Nov" for calendar months). */
fun cycleRange(start: Long, payday: Int = Cycle.day): String {
    val last = cycleEnd(start, payday) - DAY_MS
    return if (fmt(start, "MM") == fmt(last, "MM")) "${fmt(start, "d")}–${fmt(last, "d MMM")}" else "${fmt(start, "d MMM")} – ${fmt(last, "d MMM")}"
}

/** [from, to) of the current period: day | week | month | year | custom (uses [start]/[end], end inclusive by day). Months follow [Cycle]. */
fun periodRange(period: String, start: Long = 0, end: Long = 0, now: Long = System.currentTimeMillis()): Pair<Long, Long> = when (period) {
    "day" -> startOfDay(now).let { it to shift(it, Calendar.DAY_OF_YEAR, 1) }
    "week" -> startOfWeek(now).let { it to shift(it, Calendar.DAY_OF_YEAR, 7) }
    "year" -> startOfYear(now).let { it to shift(it, Calendar.YEAR, 1) }
    "custom" -> startOfDay(start) to shift(startOfDay(if (end > 0) end else start), Calendar.DAY_OF_YEAR, 1)
    else -> cycleStart(now) to cycleEnd(now)
}

/** Indonesian name of a budget/report period. */
fun periodName(period: String): String = when (period) {
    "day" -> "Harian"; "week" -> "Mingguan"; "year" -> "Tahunan"; "custom" -> "Kustom"; else -> "Bulanan"
}

/** Report window chosen in Laporan: weekly / monthly / yearly around [anchor]. */
fun reportRange(mode: String, anchor: Long): Pair<Long, Long> = when (mode) {
    "week" -> startOfWeek(anchor).let { it to shift(it, Calendar.DAY_OF_YEAR, 7) }
    "year" -> startOfYear(anchor).let { it to shift(it, Calendar.YEAR, 1) }
    else -> cycleStart(anchor) to cycleEnd(anchor)
}

/** The period of the same length right before [from, to): previous money month / week / year, or a range of equal days. */
fun previousRange(mode: String, from: Long, to: Long): Pair<Long, Long> = when (mode) {
    "week" -> shift(from, Calendar.DAY_OF_YEAR, -7) to from
    "year" -> shift(from, Calendar.YEAR, -1) to from
    "month" -> cycleShift(from, -1) to from
    else -> shift(from, Calendar.DAY_OF_YEAR, -daysBetween(from, to)) to from
}
