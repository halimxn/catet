package id.catet.app.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * The one backup format (JSON, "app": "kantong", version 2) used by every path: Buat cadangan and the sync file. Holds everything except notification drafts. [restore] replaces all data in one transaction,
 * so a broken file never leaves the app half empty.
 */
object Backup {
    /** All data, rows sorted by id (stable, so [signature] only changes when the data does). No "exportedAt". */
    suspend fun json(ctx: Context): JSONObject = withContext(Dispatchers.IO) {
        val dao = Db.get(ctx).dao()
        val root = JSONObject().put("app", "kantong").put("version", 2).put("payday", Prefs.payday)
        root.put("accounts", JSONArray(dao.allAccounts().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("name", it.name).put("type", it.type).put("openingBalance", it.openingBalance).put("tone", it.tone).put("icon", it.icon).put("remark", it.remark) }))
        root.put("categories", JSONArray(dao.allCategories().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("name", it.name).put("icon", it.icon).put("tone", it.tone).put("kind", it.kind).put("budget", it.budget).put("sortOrder", it.sortOrder).put("parentId", it.parentId) }))
        root.put("transactions", JSONArray(dao.allTransactions().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("amount", it.amount).put("kind", it.kind).put("categoryId", it.categoryId ?: JSONObject.NULL).put("accountId", it.accountId).put("toAccountId", it.toAccountId ?: JSONObject.NULL).put("merchant", it.merchant).put("note", it.note).put("time", it.time).put("ledgerId", it.ledgerId).put("reimburse", it.reimburse).put("starred", it.starred).put("fee", it.fee).put("photo", it.photo).put("items", it.items) }))
        root.put("ledgers", JSONArray(dao.allLedgers().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("name", it.name).put("icon", it.icon).put("tone", it.tone).put("archived", it.archived).put("sortOrder", it.sortOrder) }))
        root.put("budgets", JSONArray(dao.allBudgets().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("name", it.name).put("period", it.period).put("categoryIds", it.categoryIds).put("amount", it.amount).put("start", it.start).put("end", it.end).put("rollover", it.rollover).put("rolloverOver", it.rolloverOver) }))
        root.put("holdings", JSONArray(dao.allHoldings().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("kind", it.kind).put("code", it.code).put("name", it.name).put("lastPrice", it.lastPrice).put("prevClose", it.prevClose).put("priceTime", it.priceTime).put("targetPrice", it.targetPrice).put("accountId", it.accountId).put("coupon", it.coupon) }))
        root.put("invTxns", JSONArray(dao.allInvTxns().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("holdingId", it.holdingId).put("type", it.type).put("qty", it.qty).put("price", it.price).put("fee", it.fee).put("time", it.time).put("txnId", it.txnId) }))
        root.put("debts", JSONArray(dao.allDebts().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("person", it.person).put("direction", it.direction).put("amount", it.amount).put("time", it.time).put("dueDate", it.dueDate).put("note", it.note).put("installments", it.installments).put("firstDue", it.firstDue).put("settled", it.settled).put("txnId", it.txnId).put("sourceTxnId", it.sourceTxnId) }))
        root.put("debtPays", JSONArray(dao.allDebtPays().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("debtId", it.debtId).put("amount", it.amount).put("time", it.time).put("txnId", it.txnId) }))
        root.put("goals", JSONArray(dao.allGoals().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("name", it.name).put("icon", it.icon).put("tone", it.tone).put("target", it.target).put("saved", it.saved).put("deadline", it.deadline ?: JSONObject.NULL) }))
        root.put("bills", JSONArray(dao.allBills().sortedBy { it.id }.map { JSONObject().put("id", it.id).put("name", it.name).put("amount", it.amount).put("dueDay", it.dueDay).put("categoryId", it.categoryId ?: JSONObject.NULL).put("icon", it.icon).put("tone", it.tone).put("paidMonthKey", it.paidMonthKey) }))
        root
    }

    /** Hash of the whole data (any edit changes it, not only counts and sums). */
    fun signature(data: JSONObject): String =
        MessageDigest.getInstance("SHA-256").digest(data.toString().toByteArray()).joinToString("") { "%02x".format(it) }

    /** Replaces all data with the backup in [text]. Throws (and changes nothing) if it is not a valid catet backup. */
    suspend fun restore(ctx: Context, text: String) = withContext(Dispatchers.IO) {
        val db = Db.get(ctx)
        val dao = db.dao()
        val root = JSONObject(text)
        db.withTransaction {
            require(root.optString("app") == "kantong") { "Bukan file cadangan catet" }
            fun JSONObject.longOrNull(k: String): Long? = if (isNull(k)) null else getLong(k)
            fun arr(k: String): List<JSONObject> = root.getJSONArray(k).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
            fun arrOrEmpty(k: String): List<JSONObject> = if (root.has(k)) arr(k) else emptyList()
            val accounts = arr("accounts").map { Account(it.getLong("id"), it.getString("name"), it.getString("type"), it.getLong("openingBalance"), it.optString("tone", "SKY"), it.optString("icon"), it.optString("remark")) }
            val cats = arr("categories").map { Category(it.getLong("id"), it.getString("name"), it.getString("icon"), it.getString("tone"), it.getString("kind"), it.getLong("budget"), it.optInt("sortOrder"), it.optLong("parentId")) }
            val txns = arr("transactions").map { Txn(it.getLong("id"), it.getLong("amount"), it.getString("kind"), it.longOrNull("categoryId"), it.getLong("accountId"), it.longOrNull("toAccountId"), it.optString("merchant"), it.optString("note"), it.getLong("time"), it.optLong("ledgerId", 1), it.optInt("reimburse"), it.optBoolean("starred"), it.optLong("fee"), it.optString("photo"), it.optString("items")) }
            val ledgers = arrOrEmpty("ledgers").map { Ledger(it.getLong("id"), it.getString("name"), it.getString("icon"), it.getString("tone"), it.optBoolean("archived"), it.optInt("sortOrder")) }.ifEmpty { Seed.ledgers() }
            val budgets = arrOrEmpty("budgets").map { Budget(it.getLong("id"), it.getString("name"), it.getString("period"), it.getString("categoryIds"), it.getLong("amount"), it.optLong("start"), it.optLong("end"), it.optInt("rollover"), it.optInt("rolloverOver")) }
                .ifEmpty { cats.filter { it.kind == "out" && it.budget > 0 }.map { Budget(name = it.name, period = "month", categoryIds = it.id.toString(), amount = it.budget) } }
            val goals = arr("goals").map { Goal(it.getLong("id"), it.getString("name"), it.getString("icon"), it.getString("tone"), it.getLong("target"), it.getLong("saved"), it.longOrNull("deadline")) }
            val bills = arr("bills").map { Bill(it.getLong("id"), it.getString("name"), it.getLong("amount"), it.getInt("dueDay"), it.longOrNull("categoryId"), it.getString("icon"), it.getString("tone"), it.optInt("paidMonthKey")) }
            dao.clearTxns(); dao.clearBills(); dao.clearGoals(); dao.clearCategories(); dao.clearAccounts(); dao.clearLedgers(); dao.clearBudgets()
            dao.insertAccounts(accounts); dao.insertCategories(cats); dao.insertTxns(txns); dao.insertGoals(goals); dao.insertBills(bills)
            dao.insertLedgers(ledgers); dao.insertBudgets(budgets)
            val holdings = arrOrEmpty("holdings").map { Holding(it.getLong("id"), it.getString("kind"), it.getString("code"), it.getString("name"), it.optLong("lastPrice"), it.optLong("prevClose"), it.optLong("priceTime"), it.optLong("targetPrice"), it.optLong("accountId"), it.optDouble("coupon", 0.0)) }
            val invTxns = arrOrEmpty("invTxns").map { InvTxn(it.getLong("id"), it.getLong("holdingId"), it.getString("type"), it.getDouble("qty"), it.getLong("price"), it.optLong("fee"), it.getLong("time"), it.optLong("txnId")) }
            // older sync files had no investments or debts: keep what is on the phone instead of emptying it
            if (root.has("holdings")) { dao.clearHoldings(); dao.clearInvTxns(); dao.insertHoldings(holdings); dao.insertInvTxns(invTxns) }
            val debts = arrOrEmpty("debts").map { Debt(it.getLong("id"), it.getString("person"), it.getString("direction"), it.getLong("amount"), it.getLong("time"), it.optLong("dueDate"), it.optString("note"), it.optInt("installments"), it.optLong("firstDue"), it.optInt("settled"), it.optLong("txnId"), it.optLong("sourceTxnId")) }
            val pays = arrOrEmpty("debtPays").map { DebtPay(it.getLong("id"), it.getLong("debtId"), it.getLong("amount"), it.getLong("time"), it.optLong("txnId")) }
            if (root.has("debts")) { dao.clearDebts(); dao.clearDebtPays(); dao.insertDebts(debts); dao.insertDebtPays(pays) }
            dao.clearDetected()
        }
        root.optInt("payday", 0).takeIf { it in 1..28 }?.let { p -> withContext(Dispatchers.Main) { Prefs.payday = p } }
    }
}
