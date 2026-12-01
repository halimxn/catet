package id.catet.app.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Budget, rollover, daily allowance and investment average price. Times are relative to now. */
class MoneyTest {
    private val day = 86_400_000L
    private val food = Category(id = 1, name = "Makan", icon = "food", tone = "", kind = "out")
    private val snack = Category(id = 2, name = "Jajan", icon = "food", tone = "", kind = "out", parentId = 1)
    private val fun_ = Category(id = 3, name = "Hiburan", icon = "fun", tone = "", kind = "out")
    private fun out(amount: Long, time: Long, cat: Long = 1) = Txn(amount = amount, kind = "out", categoryId = cat, accountId = 1, time = time)
    private fun data(txns: List<Txn>, budgets: List<Budget> = emptyList()) =
        AppData(categories = listOf(food, snack, fun_), txns = txns, budgets = budgets, loaded = true)

    @Before fun calendar() { Cycle.payday = 1 }
    @After fun reset() { Cycle.payday = 1 }

    @Test fun spentForCountsSubcategoriesInsideThePeriod() {
        val now = System.currentTimeMillis()
        val b = Budget(name = "Makan", period = "month", categoryIds = "1", amount = 1_000_000)
        val d = data(listOf(out(100_000, now), out(50_000, now, cat = 2), out(70_000, now, cat = 3), out(999_000, cycleStart() - day)), listOf(b))
        assertEquals(150_000, d.spentFor(b))
    }

    @Test fun rolloverCarriesLeftoverButNotOverspendUnlessAsked() {
        val prev = cycleShift(cycleStart(), -1) + day
        val under = Budget(name = "a", period = "month", categoryIds = "1", amount = 1_000_000, rollover = 1)
        assertEquals(400_000, data(listOf(out(600_000, prev)), listOf(under)).carryFor(under))
        assertEquals(1_400_000, data(listOf(out(600_000, prev)), listOf(under)).limitOf(under))

        val over = data(listOf(out(1_300_000, prev)), listOf(under))
        assertEquals(0, over.carryFor(under))
        val take = under.copy(rolloverOver = 1)
        assertEquals(-300_000, data(listOf(out(1_300_000, prev)), listOf(take)).carryFor(take))
        assertEquals(0, data(emptyList(), listOf(under.copy(rollover = 0))).carryFor(under.copy(rollover = 0)))
    }

    @Test fun safePerDaySplitsWhatIsLeftOverTheDaysLeft() {
        val now = System.currentTimeMillis()
        val b = Budget(name = "Bulanan", period = "month", categoryIds = "1,3", amount = 3_000_000)
        val d = data(listOf(out(500_000, now)), listOf(b))
        assertEquals(2_500_000, d.leftToSpend)
        assertEquals(2_500_000L / cycleDaysLeft() / 500 * 500, d.safePerDay)
        assertEquals(0, d.safePerDay % 500) // rounded down to Rp500
        // overspent: never negative
        assertEquals(0, data(listOf(out(4_000_000, now)), listOf(b)).safePerDay)
    }

    @Test fun safePerDayFollowsThePaydayCycle() {
        Cycle.payday = 25
        val now = System.currentTimeMillis()
        val b = Budget(name = "Bulanan", period = "month", categoryIds = "1", amount = 3_100_000)
        val d = data(listOf(out(100_000, now)), listOf(b))
        assertEquals(3_000_000L / cycleDaysLeft(now) / 500 * 500, d.safePerDay)
        assertEquals(cycleDay(now), d.dailySpend.size)
    }

    @Test fun monthTotalsSkipFutureCycles() {
        val d = data(listOf(out(100_000, System.currentTimeMillis()), out(200_000, cycleEnd() + day)))
        assertEquals(100_000, d.spentMonth)
    }

    @Test fun averagePriceIsWeightedAndSellsKeepIt() {
        val h = Holding(id = 1, kind = "stock", code = "BBCA", name = "BCA")
        val t = listOf(
            InvTxn(holdingId = 1, type = "buy", qty = 100.0, price = 9_000, time = 1),
            InvTxn(holdingId = 1, type = "buy", qty = 300.0, price = 10_000, time = 2),
            InvTxn(holdingId = 1, type = "sell", qty = 200.0, price = 11_000, time = 3),
        )
        val p = Position.of(h, t)
        assertEquals(200.0, p.qty, 0.001)
        assertEquals(9_750.0, p.avg, 0.001) // (100×9.000 + 300×10.000) ÷ 400
        assertEquals(250_000, p.realized) // 200 × (11.000 − 9.750)
    }
}
