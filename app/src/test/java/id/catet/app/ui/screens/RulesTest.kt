package id.catet.app.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

/** Zakat thresholds and the PIN wait schedule. */
class RulesTest {
    @Test fun zakatOnlyFromTheNisabUp() {
        val nisab = 85L * 1_500_000 // 85 g × Rp1,5 jt
        assertEquals(0, zakatDue(nisab - 1, nisab, 0))
        assertEquals(nisab * 25 / 1000, zakatDue(nisab, nisab, 0))
        assertEquals(500_000, zakatDue(100_000_000 + nisab, 100_000_000 + nisab, (100_000_000 + nisab) * 25 / 1000 - 500_000))
        assertEquals(0, zakatDue(200_000_000, nisab, 99_000_000)) // already paid more than due
        assertEquals(0, zakatDue(200_000_000, 0, 0)) // no gold price yet
    }

    @Test fun incomeZakatUsesAMonthlyNisab() {
        val nisab = 85L * 1_500_000
        assertEquals(0, zakatDue(nisab / 12 - 1, nisab / 12, 0))
        assertEquals(12_000_000L * 25 / 1000, zakatDue(12_000_000, nisab / 12, 0))
    }

    @Test fun pinWaitStartsAfterFiveMistakesAndDoubles() {
        assertEquals(0, AppLock.waitAfter(4))
        assertEquals(30, AppLock.waitAfter(5))
        assertEquals(60, AppLock.waitAfter(6))
        assertEquals(120, AppLock.waitAfter(7))
        assertEquals(900, AppLock.waitAfter(12)) // capped at 15 minutes
        assertEquals(900, AppLock.waitAfter(100))
    }
}
