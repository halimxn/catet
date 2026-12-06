package id.catet.app.data

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.collectLatest

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object Db {
    @Volatile private var db: CatetDb? = null
    fun get(ctx: Context): CatetDb = db ?: synchronized(this) {
        db ?: Room.databaseBuilder(ctx.applicationContext, CatetDb::class.java, "catet.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) = Sync.install(db) // sync bookkeeping next to Room's tables
            })
            .build().also { db = it }
    }
}

/**
 * Everything the UI reads, as one snapshot. [txns] may be narrowed to one ledger with [forLedger];
 * [allTxns] always holds every record (account balances never depend on the ledger filter).
 */
data class AppData(
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val txns: List<Txn> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val loaded: Boolean = false,
    val ledgers: List<Ledger> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val allTxns: List<Txn> = txns,
    val holdings: List<Holding> = emptyList(),
    val invTxns: List<InvTxn> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val debtPays: List<DebtPay> = emptyList(),
    val detected: List<Detected> = emptyList(),
) {
    /** Notification detections still waiting to be saved or skipped, newest first. */
    val pendingDetected: List<Detected> get() = detected.filter { it.status == 0 }

    // ----- debts -----
    fun debt(id: Long): Debt? = debts.firstOrNull { it.id == id }
    fun debtState(x: Debt): DebtState = DebtState.of(x, debtPays.filter { it.debtId == x.id })
    val debtStates: List<DebtState> get() = debts.map { debtState(it) }
    /** Still owed to me (+) minus what I still owe (−). */
    val receivable: Long get() = debtStates.filter { it.debt.direction == "lend" && !it.done }.sumOf { it.remaining }
    val payable: Long get() = debtStates.filter { it.debt.direction == "borrow" && !it.done }.sumOf { it.remaining }

    // ----- investments -----
    fun holding(id: Long): Holding? = holdings.firstOrNull { it.id == id }
    fun position(h: Holding): Position = Position.of(h, invTxns.filter { it.holdingId == h.id })
    val positions: List<Position> get() = holdings.map { position(it) }.filter { it.qty > 0.0001 || it.h.kind != "stock" || invTxns.none { t -> t.holdingId == it.h.id } }
    val investValue: Long get() = positions.sumOf { it.value }

    /** Same snapshot with records limited to one ledger (0 = all ledgers). */
    fun forLedger(ledgerId: Long): AppData = if (ledgerId == 0L) this else copy(txns = allTxns.filter { it.ledgerId == ledgerId })

    fun ledger(id: Long?): Ledger? = ledgers.firstOrNull { it.id == id }
    val activeLedgers: List<Ledger> get() = ledgers.filter { !it.archived }

    // ----- categories & subcategories -----
    fun topCategories(kind: String): List<Category> = categories.filter { it.kind == kind && it.parentId == 0L }
    fun subsOf(parentId: Long): List<Category> = categories.filter { it.parentId == parentId }.sortedBy { it.sortOrder }
    /** The main category of [categoryId] (itself when it already is one). */
    fun rootOf(categoryId: Long?): Category? = category(categoryId)?.let { c -> if (c.parentId == 0L) c else category(c.parentId) ?: c }

    // ----- budgets -----
    /** Start (inclusive) and end (exclusive) of the budget's current period. */
    fun periodOf(b: Budget): Pair<Long, Long> = periodRange(b.period, b.start, b.end)
    fun spentFor(b: Budget): Long = spentIn(b, periodOf(b))
    /** Leftover of the previous period carried into this one (0 when rollover is off or for custom periods). */
    fun carryFor(b: Budget): Long {
        if (b.rollover != 1 || b.period == "custom") return 0
        val (from, _) = periodOf(b)
        val prev = periodRange(b.period, b.start, b.end, now = from - 1)
        val left = b.amount - spentIn(b, prev)
        return if (left >= 0 || b.rolloverOver == 1) left else 0
    }
    /** Amount available this period: limit plus carried leftover. */
    fun limitOf(b: Budget): Long = b.amount + carryFor(b)
    private fun spentIn(b: Budget, range: Pair<Long, Long>): Long {
        val (from, to) = range
        val ids = b.categoryIdList.toSet()
        return allTxns.filter { it.kind == "out" && it.time in from until to && (rootOf(it.categoryId)?.id in ids || it.categoryId in ids) }.sumOf { it.amount }
    }

    // ----- reimburse & bookmarks -----
    val toReimburse: List<Txn> get() = allTxns.filter { it.reimburse == 1 }
    val reimbursed: List<Txn> get() = allTxns.filter { it.reimburse == 2 }
    val starred: List<Txn> get() = allTxns.filter { it.starred }

    private val monthStart get() = cycleStart()
    val monthTxns: List<Txn> get() = monthStart.let { s -> val e = cycleEnd(s); txns.filter { it.time in s until e } }
    val spentMonth: Long get() = monthTxns.filter { it.kind == "out" }.sumOf { it.amount }
    val incomeMonth: Long get() = monthTxns.filter { it.kind == "in" }.sumOf { it.amount }
    val spentToday: Long get() = txns.filter { it.kind == "out" && it.time >= startOfDay() }.sumOf { it.amount }
    val budgetTotal: Long get() = budgets.filter { it.period == "month" }.sumOf { limitOf(it) }
    val leftToSpend: Long get() = (budgetTotal - spentMonth)
    val safePerDay: Long get() {
        // rounded down to Rp500: easier to read, never more than what is really left
        return (leftToSpend / cycleDaysLeft() / 500 * 500).coerceAtLeast(0)
    }

    fun category(id: Long?): Category? = categories.firstOrNull { it.id == id }
    fun account(id: Long?): Account? = accounts.firstOrNull { it.id == id }
    fun spentIn(categoryId: Long): Long = monthTxns.filter { it.kind == "out" && (it.categoryId == categoryId || rootOf(it.categoryId)?.id == categoryId) }.sumOf { it.amount }

    fun balanceOf(a: Account): Long = a.openingBalance +
        allTxns.sumOf {
            when {
                it.kind == "in" && it.accountId == a.id -> it.amount
                it.kind == "out" && it.accountId == a.id -> -it.amount
                it.kind == "transfer" && it.accountId == a.id -> -it.amount - it.fee
                it.kind == "transfer" && it.toAccountId == a.id -> it.amount
                else -> 0L
            }
        }
    /** Sum of positive balances. */
    val assetsTotal: Long get() = accounts.sumOf { balanceOf(it).coerceAtLeast(0) }
    /** Sum of negative balances (a negative number). */
    val liabilitiesTotal: Long get() = accounts.sumOf { balanceOf(it).coerceAtMost(0) }
    val totalBalance: Long get() = accounts.sumOf { balanceOf(it) }
    val savedInGoals: Long get() = goals.sumOf { it.saved }

    /** Spending per day of the current money month, index 0 = its first day, up to today. */
    val dailySpend: List<Long> get() {
        val today = cycleDay()
        val arr = LongArray(today)
        monthTxns.filter { it.kind == "out" }.forEach { val d = cycleDay(it.time) - 1; if (d in arr.indices) arr[d] += it.amount }
        return arr.toList()
    }
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = Db.get(app).dao()

    val data: StateFlow<AppData> = combine(
        combine(dao.accounts(), dao.categories(), dao.transactions(), dao.goals(), dao.bills()) { a, c, t, g, b -> AppData(a, c, t, g, b, loaded = true) },
        combine(dao.ledgers(), dao.budgets(), dao.holdings(), dao.invTxns()) { l, b, h, it2 -> listOf(l, b, h, it2) },
        combine(dao.debts(), dao.debtPays(), dao.detected()) { x, p, n -> Triple(x, p, n) },
    ) { d, rest, dp ->
        @Suppress("UNCHECKED_CAST")
        d.copy(
            ledgers = rest[0] as List<Ledger>, budgets = rest[1] as List<Budget>, holdings = rest[2] as List<Holding>,
            invTxns = rest[3] as List<InvTxn>, debts = dp.first, debtPays = dp.second, detected = dp.third,
        )
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppData())

    /** One-shot filter handed to Riwayat when another screen opens it for a category. */
    private var pendingHistoryCat: Long? = null
    fun openHistoryFor(categoryId: Long?) { pendingHistoryCat = categoryId }
    fun takeHistoryCat(): Long? = pendingHistoryCat.also { pendingHistoryCat = null }

    /** Period Laporan is showing (from, until, label), so "Semua kategori" shows the same numbers. */
    var reportPeriod: Triple<Long, Long, String>? = null

    /** One-shot kind ("out" | "in" | "transfer") for the next Catat screen, e.g. the Transfer chip on Aset. */
    private var pendingAddKind: String? = null
    fun startAdd(kind: String) { pendingAddKind = kind }
    fun takeAddKind(): String? = pendingAddKind.also { pendingAddKind = null }
    private var pendingAddCat: Long = 0L
    fun startAddCategory(id: Long) { pendingAddCat = id }
    fun takeAddCategory(): Long = pendingAddCat.also { pendingAddCat = 0L }

    init {
        // Keep home-screen widgets in step with the data (debounced).
        viewModelScope.launch {
            data.collectLatest { d -> if (d.loaded) { kotlinx.coroutines.delay(800); id.catet.app.widget.CatetWidgets.refresh(getApplication()) } }
        }
        // Send changes to the account a few seconds after they happen (no-op without an account).
        viewModelScope.launch { data.collect { d -> if (d.loaded) Sync.request(getApplication()) } }
        // Receipt photos were removed as a feature: clear any files left from testing (records keep an unused name).
        viewModelScope.launch(Dispatchers.IO) { runCatching { java.io.File(app.filesDir, "receipts").deleteRecursively() } }
        viewModelScope.launch(Dispatchers.IO) {
            val empty = dao.categoryCount() == 0 && dao.allLedgers().isEmpty() && dao.allAccounts().isEmpty()
            if (empty && Cloud.enabled) {
                Seed.defaults(dao) // with an account, no sample data: it would be sent to the server
            } else if (empty) {
                // offline build: sample data so every screen has something to show
                dao.insertAccounts(Seed.accounts()); dao.insertCategories(Seed.categories())
                dao.insertLedgers(Seed.ledgers()); dao.insertBudgets(Seed.budgets())
                dao.insertGoals(Seed.goals())
                // Bills already due earlier this month start as paid, so the home screen shows what is still upcoming.
                dao.insertBills(Seed.bills().map { if (it.dueDay < dayOfMonth()) it.copy(paidMonthKey = monthKey()) else it })
                dao.insertTxns(Seed.transactions())
            }
        }
    }

    fun saveTxn(t: Txn) = viewModelScope.launch(Dispatchers.IO) { dao.upsertTxn(t) }
    /** Saves a notification detection as a record (with the category/account the user picked). */
    fun saveDetected(x: Detected, categoryId: Long?, accountId: Long) =
        viewModelScope.launch(Dispatchers.IO) { Detector.save(getApplication(), x.id, categoryId, accountId) }
    fun skipDetected(ids: List<Long>) = viewModelScope.launch(Dispatchers.IO) { ids.forEach { Detector.skip(getApplication(), it) } }
    /** The record deleted last, offered back for a few seconds ("Urungkan"); null when there is nothing to undo. */
    var undoTxn by androidx.compose.runtime.mutableStateOf<Txn?>(null)
        private set
    fun deleteTxn(t: Txn) { undoTxn = t; viewModelScope.launch(Dispatchers.IO) { dao.deleteTxn(t) } }
    /** Puts the last deleted record back with its own id, so links to it stay valid. */
    fun undoDelete() { val t = undoTxn ?: return; undoTxn = null; viewModelScope.launch(Dispatchers.IO) { dao.upsertTxn(t) } }
    fun dismissUndo() { undoTxn = null }
    fun saveCategory(c: Category) = viewModelScope.launch(Dispatchers.IO) { dao.upsertCategory(c) }
    fun saveGoal(g: Goal) = viewModelScope.launch(Dispatchers.IO) { dao.upsertGoal(g) }
    fun saveAccount(a: Account) = viewModelScope.launch(Dispatchers.IO) { dao.upsertAccount(a) }
    fun saveLedger(l: Ledger) = viewModelScope.launch(Dispatchers.IO) { dao.upsertLedger(l) }
    /** Deletes a ledger; its records move to [moveTo] so no money disappears from the books. */
    fun deleteLedger(l: Ledger, moveTo: Long) = viewModelScope.launch(Dispatchers.IO) { dao.moveLedger(l.id, moveTo); dao.deleteLedger(l) }
    fun saveBudget(b: Budget) = viewModelScope.launch(Dispatchers.IO) { dao.upsertBudget(b) }
    fun deleteBudget(b: Budget) = viewModelScope.launch(Dispatchers.IO) { dao.deleteBudget(b) }

    // ----- investments -----
    fun saveHolding(h: Holding) = viewModelScope.launch(Dispatchers.IO) { dao.upsertHolding(h) }
    /** Deletes an investment with its history and the cash records it created. */
    fun deleteHolding(h: Holding, txns: List<InvTxn>) = viewModelScope.launch(Dispatchers.IO) {
        txns.filter { it.txnId > 0 }.forEach { dao.deleteTxnById(it.txnId) }
        dao.deleteInvTxnsOf(h.id); dao.deleteHolding(h)
    }
    /**
     * Saves a buy / sell / dividend. With an account, money moves too: a buy is a transfer out of the account,
     * a sell or dividend a transfer into it, so reports and budgets don't count them as spending or income.
     */
    fun addInvTxn(h: Holding, t: InvTxn, accountId: Long, newHolding: Boolean = false) = viewModelScope.launch(Dispatchers.IO) {
        val hid = if (newHolding) dao.upsertHolding(h.copy(accountId = accountId)) else h.id.also { if (accountId != h.accountId) dao.upsertHolding(h.copy(accountId = accountId)) }
        val gross = (t.qty * t.price).toLong()
        val label = when (t.type) { "buy" -> "Beli"; "sell" -> "Jual"; else -> "Dividen" } + " " + h.code
        val txnId = if (accountId <= 0) 0L else dao.upsertTxn(
            when (t.type) {
                "buy" -> Txn(amount = gross, kind = "transfer", categoryId = null, accountId = accountId, toAccountId = null, merchant = label, time = t.time, fee = t.fee)
                "sell" -> Txn(amount = gross - t.fee, kind = "transfer", categoryId = null, accountId = 0, toAccountId = accountId, merchant = label, time = t.time)
                else -> Txn(amount = gross, kind = "transfer", categoryId = null, accountId = 0, toAccountId = accountId, merchant = label, time = t.time)
            },
        )
        dao.upsertInvTxn(t.copy(holdingId = hid, txnId = txnId))
    }
    /** Zakat or sedekah as a spending record; the category ("Zakat" / "Sedekah") is created when missing. */
    fun recordCharity(categoryName: String, amount: Long, accountId: Long, note: String, time: Long) = viewModelScope.launch(Dispatchers.IO) {
        val cat = dao.allCategories().firstOrNull { it.kind == "out" && it.parentId == 0L && it.name.equals(categoryName, true) }
        val catId = cat?.id ?: dao.upsertCategory(Category(name = categoryName, icon = "charity", tone = "PEACH", kind = "out", sortOrder = 99))
        dao.upsertTxn(Txn(amount = amount, kind = "out", categoryId = catId, accountId = accountId, merchant = note, time = time, ledgerId = if (Prefs.ledger > 0) Prefs.ledger else 1))
    }

    // ----- debts -----
    /** Saves a new loan; with an account the money moves (lend = out of it, borrow = into it) as a transfer. */
    fun addDebt(x: Debt, accountId: Long) = viewModelScope.launch(Dispatchers.IO) {
        val txnId = if (accountId <= 0) 0L else dao.upsertTxn(
            if (x.direction == "lend") Txn(amount = x.amount, kind = "transfer", categoryId = null, accountId = accountId, toAccountId = null, merchant = "Pinjamkan ke ${x.person}", time = x.time)
            else Txn(amount = x.amount, kind = "transfer", categoryId = null, accountId = 0, toAccountId = accountId, merchant = "Pinjam dari ${x.person}", time = x.time),
        )
        dao.upsertDebt(x.copy(txnId = txnId))
    }
    fun saveDebt(x: Debt) = viewModelScope.launch(Dispatchers.IO) { dao.upsertDebt(x) }
    /** Records a repayment; money moves the opposite way of the loan. */
    fun payDebt(x: Debt, amount: Long, time: Long, accountId: Long) = viewModelScope.launch(Dispatchers.IO) {
        val txnId = if (accountId <= 0) 0L else dao.upsertTxn(
            if (x.direction == "lend") Txn(amount = amount, kind = "transfer", categoryId = null, accountId = 0, toAccountId = accountId, merchant = "Cicilan dari ${x.person}", time = time)
            else Txn(amount = amount, kind = "transfer", categoryId = null, accountId = accountId, toAccountId = null, merchant = "Bayar utang ke ${x.person}", time = time),
        )
        dao.upsertDebtPay(DebtPay(debtId = x.id, amount = amount, time = time, txnId = txnId))
    }
    fun deleteDebtPay(p: DebtPay) = viewModelScope.launch(Dispatchers.IO) { if (p.txnId > 0) dao.deleteTxnById(p.txnId); dao.deleteDebtPay(p) }
    fun deleteDebt(x: Debt, pays: List<DebtPay>) = viewModelScope.launch(Dispatchers.IO) {
        pays.filter { it.txnId > 0 }.forEach { dao.deleteTxnById(it.txnId) }
        if (x.txnId > 0) dao.deleteTxnById(x.txnId)
        dao.deleteDebtPaysOf(x.id); dao.deleteDebt(x)
    }
    /**
     * Patungan: the spending record keeps only my share; each friend's share becomes a loan (piutang) paid from
     * the same account, so the account balance stays exactly the same.
     */
    fun splitTxn(t: Txn, myShare: Long, friends: List<Pair<String, Long>>) = viewModelScope.launch(Dispatchers.IO) {
        dao.upsertTxn(t.copy(amount = myShare))
        friends.filter { it.second > 0 && it.first.isNotBlank() }.forEach { (name, amt) ->
            val txnId = dao.upsertTxn(Txn(amount = amt, kind = "transfer", categoryId = null, accountId = t.accountId, toAccountId = null, merchant = "Patungan · ${name.trim()}", time = t.time, ledgerId = t.ledgerId))
            dao.upsertDebt(Debt(person = name.trim(), direction = "lend", amount = amt, time = t.time, note = "Patungan " + t.merchant.ifBlank { t.note }, txnId = txnId, sourceTxnId = t.id))
        }
    }

    fun deleteInvTxn(t: InvTxn) = viewModelScope.launch(Dispatchers.IO) { if (t.txnId > 0) dao.deleteTxnById(t.txnId); dao.deleteInvTxn(t) }

    /**
     * Fetches the latest prices: IDX stocks from Yahoo Finance, gold (Antam / UBS / Galeri24) from galeri24.co.id
     * valued at the buyback price. Returns how many were updated.
     */
    suspend fun refreshPrices(holdings: List<Holding>): Int = withContext(Dispatchers.IO) {
        var n = 0
        holdings.filter { it.kind == "stock" }.forEach { h ->
            runCatching { Prices.quote(h.code) }.getOrNull()?.let { q ->
                dao.upsertHolding(h.copy(lastPrice = q.price, prevClose = q.prevClose, priceTime = q.time)); n++
            }
        }
        val bonds = holdings.filter { it.kind == "bond" && Prices.bondTradable(it.code) }
        if (bonds.isNotEmpty()) runCatching { Prices.bonds() }.getOrNull()?.let { all ->
            bonds.forEach { h ->
                Prices.findBond(all, h.code)?.let { (_, b) ->
                    val prev = if (h.lastPrice > 0 && b.perJuta != h.lastPrice) h.lastPrice else h.prevClose
                    dao.upsertHolding(h.copy(lastPrice = b.perJuta, prevClose = prev, priceTime = System.currentTimeMillis(), coupon = if (h.coupon > 0) h.coupon else b.coupon)); n++
                }
            }
        }
        val golds = holdings.filter { it.kind == "gold" && it.code in Prices.GOLD_VENDORS }
        if (golds.isNotEmpty()) runCatching { Prices.gold() }.getOrNull()?.let { table ->
            golds.forEach { h ->
                table[h.code]?.let { g ->
                    val prev = if (h.lastPrice > 0 && g.buyback != h.lastPrice) h.lastPrice else h.prevClose
                    dao.upsertHolding(h.copy(lastPrice = g.buyback, prevClose = prev, priceTime = System.currentTimeMillis())); n++
                }
            }
        }
        n
    }
    /** Deletes a category and its subcategories. Records keep their amount but show as "Tanpa kategori". */
    fun deleteCategory(c: Category) = viewModelScope.launch(Dispatchers.IO) { dao.deleteSubcategories(c.id); dao.deleteCategory(c) }
    /** Only accounts without records can be deleted (balances must stay explainable). */
    fun deleteAccount(a: Account) = viewModelScope.launch(Dispatchers.IO) {
        if (dao.allTransactions().none { it.accountId == a.id || it.toAccountId == a.id }) dao.deleteAccount(a)
    }
    fun saveBill(b: Bill) = viewModelScope.launch(Dispatchers.IO) { dao.upsertBill(b) }
    fun deleteBill(b: Bill) = viewModelScope.launch(Dispatchers.IO) { dao.deleteBill(b) }
    fun toggleStar(t: Txn) = viewModelScope.launch(Dispatchers.IO) { dao.upsertTxn(t.copy(starred = !t.starred)) }
    fun setReimburse(t: Txn, state: Int) = viewModelScope.launch(Dispatchers.IO) { dao.upsertTxn(t.copy(reimburse = state)) }

    /** Move money into a goal: records a transfer-like note and raises the goal's saved amount. */
    fun deposit(goal: Goal, amount: Long) = viewModelScope.launch(Dispatchers.IO) {
        dao.upsertGoal(goal.copy(saved = (goal.saved + amount).coerceAtLeast(0)))
    }

    fun payBill(b: Bill, accountId: Long) = viewModelScope.launch(Dispatchers.IO) {
        dao.upsertTxn(Txn(amount = b.amount, kind = "out", categoryId = b.categoryId, accountId = accountId, merchant = b.name, note = "Tagihan", time = System.currentTimeMillis()))
        dao.upsertBill(b.copy(paidMonthKey = monthKey()))
    }

    // ---------- Backup: one JSON file the user saves anywhere via the system picker (e.g. Google Drive). ----------

    suspend fun exportTo(uri: Uri) = withContext(Dispatchers.IO) {
        val root = Backup.json(getApplication()).put("exportedAt", System.currentTimeMillis())
        getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(root.toString(2).toByteArray()) }
    }

    /** Replaces all data with the backup's content. Throws if the file is not a catet backup. */
    suspend fun importFrom(uri: Uri) = withContext(Dispatchers.IO) {
        val text = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
        Backup.restore(getApplication(), text)
    }
}
