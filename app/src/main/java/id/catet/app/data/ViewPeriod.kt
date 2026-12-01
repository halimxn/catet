package id.catet.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue

/**
 * Money month (see [Cycle]) being viewed on Beranda and Laporan, chosen in the period sheet. 0 = the current one.
 * Not persisted: the app always opens on the current month.
 */
object ViewPeriod {
    var monthStart by mutableLongStateOf(0L)

    /** Start of the viewed money month. */
    fun start(): Long = if (monthStart == 0L) cycleStart() else cycleStart(monthStart)

    /** End (exclusive) of the viewed month. */
    fun end(): Long = cycleEnd(start())

    fun isCurrent(): Boolean = start() == cycleStart()

    /** Views the money month holding [time] (0 when it is the current one). */
    fun show(time: Long) { val s = cycleStart(time); monthStart = if (s == cycleStart()) 0L else s }
}
