package id.catet.app.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** Payday cycle date math ("bulan" from gajian to the day before the next gajian). */
class CycleTest {
    private fun at(y: Int, m: Int, d: Int, h: Int = 10): Long = Calendar.getInstance().apply { clear(); set(y, m - 1, d, h, 0, 0) }.timeInMillis
    private fun day(t: Long) = fmt(t, "yyyy-MM-dd")

    @After fun reset() { Cycle.payday = 1 }

    @Test fun calendarMonthWhenPaydayIsOne() {
        Cycle.payday = 1
        val now = at(2026, 11, 22)
        assertEquals("2026-11-01", day(cycleStart(now)))
        assertEquals("2026-12-01", day(cycleEnd(now)))
        assertEquals(30, cycleDays(now))
        assertEquals(22, cycleDay(now))
        assertEquals(9, cycleDaysLeft(now))
        assertEquals("November 2026", cycleName(cycleStart(now)))
    }

    @Test fun lateMonthPaydayStartsInThePreviousMonth() {
        Cycle.payday = 25
        val now = at(2026, 11, 22)
        assertEquals("2026-10-25", day(cycleStart(now)))
        assertEquals("2026-11-25", day(cycleEnd(now)))
        assertEquals(31, cycleDays(now)) // 25 Okt .. 24 Nov
        assertEquals(29, cycleDay(now))
        assertEquals(3, cycleDaysLeft(now)) // 22, 23, 24 Nov
        // most of its days are in November, so it is named November
        assertEquals("November 2026", cycleName(cycleStart(now)))
    }

    @Test fun paydayItselfOpensANewCycle() {
        Cycle.payday = 25
        val now = at(2026, 11, 25, 0)
        assertEquals("2026-11-25", day(cycleStart(now)))
        assertEquals(1, cycleDay(now))
        assertEquals("Desember 2026", cycleName(cycleStart(now)))
    }

    @Test fun earlyPaydayIsNamedAfterItsStartMonth() {
        Cycle.payday = 10
        val start = cycleStart(at(2026, 11, 22))
        assertEquals("2026-11-10", day(start))
        assertEquals("November 2026", cycleName(start))
        assertEquals("10 Nov – 9 Des", cycleRange(start))
    }

    @Test fun cycleOfMonthMatchesTheName() {
        for (p in listOf(1, 5, 16, 17, 25, 28)) {
            Cycle.payday = p
            for (m in 1..12) {
                val s = cycleOfMonth(at(2026, m, 15))
                assertEquals("payday $p month $m", fmt(at(2026, m, 1), "MMMM yyyy"), cycleName(s))
            }
        }
    }

    @Test fun shiftWalksWholeCycles() {
        Cycle.payday = 25
        val s = cycleStart(at(2026, 1, 30)) // 25 Jan
        assertEquals("2025-12-25", day(cycleShift(s, -1)))
        assertEquals("2026-02-25", day(cycleShift(s, 1)))
        assertEquals("2026-03-25", day(cycleShift(s, 2)))
    }

    @Test fun februaryCycleLength() {
        Cycle.payday = 28
        assertEquals(31, cycleDays(at(2026, 2, 1))) // 28 Jan .. 27 Feb
        assertEquals(28, cycleDays(at(2026, 3, 1))) // 28 Feb .. 27 Mar
    }

    @Test fun paydayAboveTwentyEightIsClamped() {
        Cycle.payday = 31
        assertEquals("2026-11-28", day(cycleStart(at(2026, 11, 29))))
    }

    @Test fun monthBudgetsUseTheCycle() {
        Cycle.payday = 25
        val (from, to) = periodRange("month", now = at(2026, 11, 22))
        assertEquals("2026-10-25", day(from))
        assertEquals("2026-11-25", day(to))
    }

    @Test fun previousRangeHasTheSameShape() {
        Cycle.payday = 25
        val from = cycleStart(at(2026, 11, 22))
        val (pf, pt) = previousRange("month", from, cycleEnd(from))
        assertEquals("2026-09-25", day(pf)); assertEquals(from, pt)
        val (rf, rt) = previousRange("range", at(2026, 11, 1, 0), at(2026, 11, 11, 0))
        assertEquals("2026-10-22", day(rf)); assertEquals(at(2026, 11, 1, 0), rt)
        val (wf, _) = previousRange("week", startOfWeek(at(2026, 11, 22)), startOfWeek(at(2026, 11, 22)) + 7 * 86_400_000L)
        assertTrue(wf < startOfWeek(at(2026, 11, 22)))
    }
}
