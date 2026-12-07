package id.catet.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Two-way sync between Room (the phone's copy, which the UI reads) and the Supabase tables.
 *
 * - Every local insert, update and delete is queued by SQLite triggers in `sync_queue` (one row per record),
 *   so no screen or DAO needs to know about sync. Writes made by the sync itself set `applying` and are not queued.
 * - Local ids (Long) stay as they are; `sync_ids` maps each one to the uuid used on the server. References
 *   (categoryId, accountId, ...) are translated both ways. A reference to a row that has not arrived yet is kept
 *   in `sync_pending` until it does, and is sent as its uuid meanwhile, so it is never lost or overwritten.
 * - Push sends queued rows (upsert) and deletions (soft delete); pull fetches rows with `rev` above the last one
 *   seen, per table, plus anything written in the last minutes (late commits). A record still waiting to be sent
 *   wins over the server copy, except a deletion: deleted stays deleted (also enforced on the server).
 * - The bookkeeping tables are plain SQLite tables next to Room's, not Room entities, so Room's schema is unchanged.
 */
object Sync {
    private class T(
        val name: String,
        val refs: Map<String, String> = emptyMap(),
        val nullable: Set<String> = emptySet(),
        val bools: Set<String> = emptySet(),
        val lists: Map<String, String> = emptyMap(),
        val rename: Map<String, String> = emptyMap(),
    ) {
        fun target(col: String): String? = refs[col] ?: lists[col]
        /** Value written while the referenced row is unknown. */
        fun placeholder(col: String): Long? = if (col in nullable) null else if (col == "ledgerId") 1L else 0L
    }

    // Parents before children, so a pulled row finds the local ids of what it points to.
    private val TABLES = listOf(
        T("ledgers", bools = setOf("archived")),
        T("accounts"),
        T("categories", refs = mapOf("parentId" to "categories")),
        T("holdings", refs = mapOf("accountId" to "accounts")),
        T(
            "transactions",
            refs = mapOf("categoryId" to "categories", "accountId" to "accounts", "toAccountId" to "accounts", "ledgerId" to "ledgers"),
            nullable = setOf("categoryId", "toAccountId"), bools = setOf("starred"),
        ),
        T("debts", refs = mapOf("txnId" to "transactions", "sourceTxnId" to "transactions")),
        T("debt_pays", refs = mapOf("debtId" to "debts", "txnId" to "transactions")),
        T("inv_txns", refs = mapOf("holdingId" to "holdings", "txnId" to "transactions")),
        T("bills", refs = mapOf("categoryId" to "categories"), nullable = setOf("categoryId")),
        T("budgets", lists = mapOf("categoryIds" to "categories"), rename = mapOf("start" to "start_at", "end" to "end_at")),
        T("goals"),
    )
    private val BY_NAME = TABLES.associateBy { it.name }
    private val NAMES = TABLES.joinToString(",") { "'${it.name}'" }

    /** Creates the bookkeeping tables and the triggers that queue local changes. Runs on every open; idempotent. */
    fun install(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS sync_ids (tbl TEXT NOT NULL, lid INTEGER NOT NULL, uid TEXT NOT NULL, PRIMARY KEY (tbl, lid))")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS sync_ids_uid ON sync_ids (tbl, uid)")
        db.execSQL("CREATE TABLE IF NOT EXISTS sync_queue (seq INTEGER PRIMARY KEY AUTOINCREMENT, tbl TEXT NOT NULL, lid INTEGER NOT NULL, op TEXT NOT NULL, UNIQUE (tbl, lid) ON CONFLICT REPLACE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS sync_pending (tbl TEXT NOT NULL, lid INTEGER NOT NULL, col TEXT NOT NULL, uid TEXT NOT NULL, PRIMARY KEY (tbl, lid, col, uid))")
        db.execSQL("CREATE TABLE IF NOT EXISTS sync_meta (k TEXT PRIMARY KEY NOT NULL, v TEXT NOT NULL)")
        val live = "(SELECT v FROM sync_meta WHERE k = 'applying') IS NOT '1'"
        for (t in TABLES) {
            val n = t.name
            db.execSQL("CREATE TRIGGER IF NOT EXISTS sq_${n}_i AFTER INSERT ON $n WHEN $live BEGIN INSERT INTO sync_queue (tbl, lid, op) VALUES ('$n', NEW.id, 'u'); END")
            db.execSQL("CREATE TRIGGER IF NOT EXISTS sq_${n}_u AFTER UPDATE ON $n WHEN $live BEGIN INSERT INTO sync_queue (tbl, lid, op) VALUES ('$n', NEW.id, 'u'); END")
            db.execSQL("CREATE TRIGGER IF NOT EXISTS sq_${n}_d AFTER DELETE ON $n WHEN $live BEGIN INSERT INTO sync_queue (tbl, lid, op) VALUES ('$n', OLD.id, 'd'); END")
        }
    }

    // ---------- state shown in the UI ----------

    /** Account whose data this phone holds (set after the first sync). Empty = none. */
    var owner by mutableStateOf("")
        private set
    var loaded by mutableStateOf(false)
        private set
    var running by mutableStateOf(false)
        private set
    var signingOut by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
        private set
    var lastSync by mutableLongStateOf(0L)
        private set
    var pending by mutableIntStateOf(0)
        private set
    /** Email of the account whose data is on the phone, shown when someone else signs in. */
    var ownerEmail by mutableStateOf("")
        private set

    /** The phone holds the signed-in account's data: the app may open. */
    val ready: Boolean get() = Cloud.signedIn && owner.isNotEmpty() && owner == Cloud.userId
    /** The phone holds an account's data but the session ended: the app stays usable, sync waits for a new sign-in. */
    val expired: Boolean get() = !Cloud.signedIn && owner.isNotEmpty()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private var scheduled: Job? = null

    fun init(ctx: Context) {
        val app = ctx.applicationContext
        scope.launch {
            val sql = Db.get(app).openHelper.writableDatabase
            owner = sql.meta("owner").orEmpty()
            ownerEmail = sql.meta("owner_email").orEmpty()
            lastSync = sql.meta("last_sync")?.toLongOrNull() ?: 0L
            pending = sql.queueCount()
            loaded = true
        }
    }

    /**
     * Asks for a sync soon; calls within [delayMs] merge into one. Skipped when nothing waits to be sent and the
     * last sync is recent, so data changes caused by a pull do not start another round.
     */
    fun request(ctx: Context, delayMs: Long = 2_500, freshFor: Long = 60_000) {
        if (!Cloud.enabled || !ready) return
        val app = ctx.applicationContext
        scheduled?.cancel()
        scheduled = scope.launch {
            delay(delayMs)
            withContext(NonCancellable) {
                val sql = Db.get(app).openHelper.writableDatabase
                val stale = System.currentTimeMillis() - lastSync > freshFor
                if (stale || needsPush(sql)) now(app)
            }
        }
    }

    /** Syncs now. Returns false (and sets [error]) when it failed; queued changes stay for the next try. */
    suspend fun now(ctx: Context): Boolean = withContext(NonCancellable + Dispatchers.IO) {
        lock.withLock {
            val db = Db.get(ctx.applicationContext)
            running = true
            try {
                if (!ready) return@withLock false
                once(db)
                error = ""
                true
            } catch (e: Exception) {
                error = (e as? Cloud.CloudError)?.message ?: "Sinkron gagal: ${e.message}"
                false
            } finally {
                pending = db.openHelper.writableDatabase.queueCount()
                running = false
            }
        }
    }

    private suspend fun once(db: CatetDb) {
        val sql = db.openHelper.writableDatabase
        // A rejected row must not stop the rest: pull still runs, then the push problem is reported.
        var pushError: Cloud.CloudError? = null
        val rejected = try { push(sql) } catch (e: Cloud.CloudError) {
            if (e.auth || e.code == 0) throw e
            pushError = e; 0
        }
        settings(sql)
        pull(db, replace = false)
        lastSync = System.currentTimeMillis()
        sql.setMeta("last_sync", lastSync.toString())
        pushError?.let { throw it }
        if (rejected > 0) throw Cloud.CloudError("$rejected perubahan ditolak server dan belum terkirim.")
    }

    // ---------- first sign-in on this phone ----------

    enum class Start { DONE, ASK, OTHER }

    /**
     * Joins this phone and the signed-in account. An empty account receives the phone's data; a phone without
     * data of its own takes the account's data. When both hold data, returns [Start.ASK] and the user picks
     * [choose]. When the phone holds another account's data, returns [Start.OTHER] unless [dropOther] (the user
     * agreed to clear it). Safe to call again after a failure.
     */
    suspend fun begin(ctx: Context, dropOther: Boolean = false): Start = withContext(NonCancellable + Dispatchers.IO) {
        lock.withLock {
            val db = Db.get(ctx.applicationContext)
            val sql = db.openHelper.writableDatabase
            running = true
            try {
                val was = sql.meta("owner")
                if (was != null && was != Cloud.userId) {
                    if (!dropOther) return@withLock Start.OTHER
                    reset(db)
                    resetPrefs()
                }
                val serverHas = Cloud.select("categories", "select=id&deleted=is.false&limit=1").length() > 0
                when {
                    !serverHas -> { queueAll(sql); claim(sql); once(db); Start.DONE }
                    !hasData(db) -> { takeServer(db); Start.DONE }
                    else -> Start.ASK
                }
            } finally {
                pending = sql.queueCount()
                running = false
            }
        }
    }

    /**
     * [merge]: send this phone's data to the account and take the rest; ledgers, accounts and categories with the
     * same name become one and keep the account's version. Otherwise the phone's data is replaced by the account's.
     */
    suspend fun choose(ctx: Context, merge: Boolean) = withContext(NonCancellable + Dispatchers.IO) {
        lock.withLock {
            val db = Db.get(ctx.applicationContext)
            val sql = db.openHelper.writableDatabase
            running = true
            try {
                if (merge) {
                    val same = adopt(sql)
                    queueAll(sql)
                    same.forEach { (tbl, lid) -> sql.execSQL("DELETE FROM sync_queue WHERE tbl = ? AND lid = ?", arrayOf(tbl, lid)) }
                    claim(sql)
                    once(db)
                } else takeServer(db)
            } finally {
                pending = sql.queueCount()
                running = false
            }
        }
    }

    /** The account's data replaces the phone's. Everything is downloaded before anything here is cleared. */
    private suspend fun takeServer(db: CatetDb) {
        val sql = db.openHelper.writableDatabase
        pull(db, replace = true)
        settings(sql)
        claim(sql)
        lastSync = System.currentTimeMillis()
        sql.setMeta("last_sync", lastSync.toString())
        withContext(Dispatchers.Main) { Prefs.onboarded = true; Prefs.ledger = 0L }
    }

    /**
     * Signs out: sends what is waiting, then clears this phone (the data stays in the account). With unsent changes
     * and no connection it returns false unless [force], and nothing is cleared. Finishes even if the screen that
     * started it goes away.
     */
    suspend fun signOut(ctx: Context, force: Boolean): Boolean = withContext(NonCancellable + Dispatchers.IO) {
        now(ctx)
        val db = Db.get(ctx.applicationContext)
        lock.withLock {
            val sql = db.openHelper.writableDatabase
            if (!force && sql.queueCount() > 0) {
                runCatching { push(sql) } // changes made while the last sync ran
                if (sql.queueCount() > 0) { pending = sql.queueCount(); return@withLock false }
            }
            signingOut = true
            try {
                val token = Cloud.endSession()
                reset(db)
                resetPrefs()
                error = ""; lastSync = 0L; pending = 0
                Cloud.logoutServer(token)
            } finally {
                signingOut = false
            }
            true
        }
    }

    private fun claim(sql: SupportSQLiteDatabase) {
        sql.setMeta("owner", Cloud.userId)
        sql.setMeta("owner_email", Cloud.email)
        ownerEmail = Cloud.email
        owner = Cloud.userId
    }

    /** Settings that belong to an account go back to their defaults when its data leaves the phone. */
    private suspend fun resetPrefs() = withContext(Dispatchers.Main) {
        Prefs.payday = 1; Prefs.haulStart = 0L; Prefs.zakatGold = 0L; Prefs.sedekahTarget = 0L
        Prefs.broker = "ajaib"; Prefs.showInvest = true; Prefs.ledger = 0L
    }

    /** Anything beyond the empty defaults ([Seed.defaults]): records, balances, own accounts, ledgers or categories. */
    private suspend fun hasData(db: CatetDb): Boolean {
        val sql = db.openHelper.writableDatabase
        val records = sql.query(
            "SELECT (SELECT COUNT(*) FROM transactions) + (SELECT COUNT(*) FROM goals) + (SELECT COUNT(*) FROM bills) + " +
                "(SELECT COUNT(*) FROM budgets) + (SELECT COUNT(*) FROM holdings) + (SELECT COUNT(*) FROM debts)",
        ).use { it.moveToFirst() && it.getLong(0) > 0 }
        if (records) return true
        val dao = db.dao()
        val accounts = dao.allAccounts()
        if (accounts.size != 1 || accounts[0].name != "Dompet" || accounts[0].openingBalance != 0L) return true
        val ledgers = dao.allLedgers()
        if (ledgers.size != 1 || ledgers[0].name != "Harian") return true
        fun key(c: Category) = "${c.kind}|${c.parentId}|${c.name}"
        return dao.allCategories().map(::key).toSet() != Seed.categories().map(::key).toSet()
    }

    /** Empties every synced table and the bookkeeping without queueing deletions, then puts back the defaults. */
    private suspend fun reset(db: CatetDb) {
        val sql = db.openHelper.writableDatabase
        db.withTransaction {
            sql.setMeta("applying", "1")
            try {
                clearLocal(sql)
                Seed.defaults(db.dao())
            } finally {
                sql.setMeta("applying", null)
            }
        }
        owner = ""
        ownerEmail = ""
    }

    private fun clearLocal(sql: SupportSQLiteDatabase) {
        for (t in TABLES) sql.execSQL("DELETE FROM ${t.name}")
        sql.execSQL("DELETE FROM detected")
        runCatching { sql.execSQL("DELETE FROM sqlite_sequence WHERE name IN ($NAMES)") } // ids start at 1 again
        sql.execSQL("DELETE FROM sync_ids")
        sql.execSQL("DELETE FROM sync_queue")
        sql.execSQL("DELETE FROM sync_pending")
        sql.execSQL("DELETE FROM sync_meta WHERE k != 'applying'")
    }

    private fun queueAll(sql: SupportSQLiteDatabase) {
        for (t in TABLES) sql.execSQL("INSERT INTO sync_queue (tbl, lid, op) SELECT '${t.name}', id, 'u' FROM ${t.name}")
    }

    /**
     * Before a merge: a local ledger, account or category with the same name as one in the account takes its uuid.
     * Returns those rows; they are not sent, so the account's version (balance, icon) wins.
     */
    private suspend fun adopt(sql: SupportSQLiteDatabase): List<Pair<String, Long>> {
        suspend fun live(t: String, cols: String) = Cloud.select(t, "select=id,$cols&deleted=is.false&limit=5000")
        fun JSONArray.objs() = (0 until length()).map { getJSONObject(it) }
        fun key(vararg p: String) = p.joinToString("|") { it.trim().lowercase() }
        val taken = mutableListOf<Pair<String, Long>>()
        fun take(tbl: String, lid: Long, uid: String) {
            if (sql.uidIfAny(tbl, lid) == null && sql.lidOf(tbl, uid) == null) {
                sql.execSQL("INSERT INTO sync_ids (tbl, lid, uid) VALUES (?, ?, ?)", arrayOf(tbl, lid, uid))
                taken += tbl to lid
            }
        }
        val ledgers = live("ledgers", "name").objs().associate { key(it.getString("name")) to it.getString("id") }
        sql.query("SELECT id, name FROM ledgers").use { c -> while (c.moveToNext()) ledgers[key(c.getString(1))]?.let { take("ledgers", c.getLong(0), it) } }
        val accounts = live("accounts", "name,type").objs().associate { key(it.getString("name"), it.getString("type")) to it.getString("id") }
        sql.query("SELECT id, name, type FROM accounts").use { c -> while (c.moveToNext()) accounts[key(c.getString(1), c.getString(2))]?.let { take("accounts", c.getLong(0), it) } }
        val cats = live("categories", "name,kind,parent_id").objs()
        val tops = cats.filter { it.isNull("parent_id") }.associate { key(it.getString("name"), it.getString("kind")) to it.getString("id") }
        val subs = cats.filter { !it.isNull("parent_id") }.associate { key(it.getString("parent_id"), it.getString("name")) to it.getString("id") }
        sql.query("SELECT id, name, kind FROM categories WHERE parentId = 0").use { c -> while (c.moveToNext()) tops[key(c.getString(1), c.getString(2))]?.let { take("categories", c.getLong(0), it) } }
        sql.query("SELECT id, name, parentId FROM categories WHERE parentId != 0").use { c ->
            while (c.moveToNext()) {
                val parent = sql.uidIfAny("categories", c.getLong(2)) ?: continue
                subs[key(parent, c.getString(1))]?.let { take("categories", c.getLong(0), it) }
            }
        }
        return taken
    }

    // ---------- push ----------

    private class Q(val seq: Long, val tbl: String, val lid: Long, val op: String)

    /** Sends the queue. Returns how many rows the server rejected (they stay queued). */
    private suspend fun push(sql: SupportSQLiteDatabase): Int {
        val queue = sql.query("SELECT seq, tbl, lid, op FROM sync_queue ORDER BY seq").use { c ->
            buildList { while (c.moveToNext()) add(Q(c.getLong(0), c.getString(1), c.getLong(2), c.getString(3))) }
        }
        var rejected = 0
        for (t in TABLES) {
            val mine = queue.filter { it.tbl == t.name }
            if (mine.isEmpty()) continue
            val done = mutableListOf<Q>()
            val ups = mine.filter { it.op == "u" }.map { it to sql.rowJson(t, it.lid) }
            done += ups.filter { it.second == null }.map { it.first } // row gone since: its deletion is queued anew
            for (part in ups.filter { it.second != null }.chunked(500)) {
                try {
                    Cloud.upsert(t.name, JSONArray(part.map { it.second }))
                    done += part.map { it.first }
                } catch (e: Cloud.CloudError) {
                    if (e.auth || e.code !in 400..499) throw e
                    // one bad row must not hold back the others: send one by one, keep the rejected ones queued
                    for ((q, row) in part) {
                        try { Cloud.upsert(t.name, JSONArray().put(row)); done += q } catch (one: Cloud.CloudError) {
                            if (one.auth || one.code !in 400..499) throw one
                            rejected++
                        }
                    }
                }
            }
            val dels = mine.filter { it.op == "d" }
            val gone = dels.mapNotNull { q -> sql.uidIfAny(t.name, q.lid)?.let { q to it } }
            gone.chunked(500).forEach { part -> Cloud.rpc("catet_mark_deleted", JSONObject().put("tbl", t.name).put("ids", JSONArray(part.map { it.second }))) }
            gone.forEach { (q, _) ->
                sql.execSQL("DELETE FROM sync_ids WHERE tbl = ? AND lid = ?", arrayOf(t.name, q.lid))
                sql.execSQL("DELETE FROM sync_pending WHERE tbl = ? AND lid = ?", arrayOf(t.name, q.lid))
            }
            done += dels // never sent (no uuid) or sent now
            // A record changed again while sending got a new seq and stays queued.
            done.chunked(500).forEach { part -> sql.execSQL("DELETE FROM sync_queue WHERE seq IN (${part.joinToString(",") { it.seq.toString() }})") }
        }
        return rejected
    }

    private fun needsPush(sql: SupportSQLiteDatabase): Boolean = sql.queueCount() > 0 || prefsJson().toString() != sql.meta("prefs_sent")

    /** A local row as the server row: uuid ids, snake_case names, booleans, uuid arrays. */
    private fun SupportSQLiteDatabase.rowJson(t: T, lid: Long): JSONObject? = query("SELECT * FROM ${t.name} WHERE id = ?", arrayOf(lid)).use { c ->
        if (!c.moveToFirst()) return null
        val waiting = pendingOf(t.name, lid)
        val o = JSONObject().put("id", uidOf(t.name, lid)).put("lid", lid).put("deleted", false)
        for (i in 0 until c.columnCount) {
            val col = c.getColumnName(i)
            if (col == "id") continue
            val ref = t.refs[col]
            val list = t.lists[col]
            o.put(t.rename[col] ?: snake(col), when {
                ref != null -> {
                    val v = if (c.isNull(i)) null else c.getLong(i)
                    val held = waiting[col]?.firstOrNull()
                    when {
                        held != null && v == t.placeholder(col) -> held // still waiting for that row: keep pointing at it
                        v == null || v == 0L -> JSONObject.NULL
                        else -> uidOf(ref, v)
                    }
                }
                list != null -> JSONArray(
                    (c.getString(i).orEmpty().split(',').mapNotNull { it.trim().toLongOrNull() }.map { uidOf(list, it) } + waiting[col].orEmpty()).distinct(),
                )
                col in t.bools -> c.getLong(i) != 0L
                else -> when (c.getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                    Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                    Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i).takeIf { it.isFinite() } ?: 0.0
                    else -> c.getString(i)
                }
            })
        }
        o
    }

    // ---------- pull ----------

    /**
     * Fetches what changed and applies it in one transaction. [replace]: fetch everything first, then clear the
     * phone and take the account's data (nothing is cleared if the download fails).
     */
    private suspend fun pull(db: CatetDb, replace: Boolean) {
        val sql = db.openHelper.writableDatabase
        val fetched = TABLES.map { t ->
            if (replace) t to since(t.name, 0L, null)
            else t to since(t.name, sql.meta("rev:${t.name}")?.toLongOrNull() ?: 0L, sql.meta("at:${t.name}"))
        }
        if (!replace && fetched.all { it.second.length() == 0 }) return
        db.withTransaction {
            sql.setMeta("applying", "1")
            try {
                if (replace) clearLocal(sql)
                val queued = sql.query("SELECT tbl, lid FROM sync_queue").use { c ->
                    buildList { while (c.moveToNext()) add(c.getString(0) to c.getLong(1)) }.groupBy({ it.first }, { it.second }).mapValues { it.value.toSet() }
                }
                for ((t, rows) in fetched) {
                    if (rows.length() == 0) continue
                    sql.applyRows(t, rows, queued[t.name].orEmpty())
                    var rev = sql.meta("rev:${t.name}")?.toLongOrNull() ?: 0L
                    var at = sql.meta("at:${t.name}")?.let { runCatching { Instant.parse(it) }.getOrNull() }
                    for (i in 0 until rows.length()) {
                        val r = rows.getJSONObject(i)
                        rev = maxOf(rev, r.getLong("rev"))
                        val u = runCatching { OffsetDateTime.parse(r.getString("updated_at")).toInstant() }.getOrNull()
                        if (u != null && (at == null || u.isAfter(at))) at = u
                    }
                    sql.setMeta("rev:${t.name}", rev.toString())
                    if (at != null) sql.setMeta("at:${t.name}", at.toString())
                }
                sql.resolvePending()
            } finally {
                sql.setMeta("applying", null)
            }
        }
    }

    /**
     * Rows of [table] with rev above [rev], oldest first, plus rows written in the 10 minutes before [at] that may
     * have committed after a later rev was already seen (applying a row twice changes nothing).
     */
    private suspend fun since(table: String, rev: Long, at: String?): JSONArray {
        val all = JSONArray()
        var last = rev
        while (true) {
            val page = Cloud.select(table, "select=*&rev=gt.$last&order=rev.asc&limit=1000")
            for (i in 0 until page.length()) all.put(page.getJSONObject(i))
            if (page.length() < 1000) break
            last = page.getJSONObject(page.length() - 1).getLong("rev")
        }
        val from = at?.let { runCatching { Instant.parse(it).minusSeconds(600) }.getOrNull() }
        if (from != null && rev > 0) {
            val late = Cloud.select(table, "select=*&rev=lte.$rev&updated_at=gt.$from&order=rev.asc&limit=1000")
            val merged = (0 until late.length()).map { late.getJSONObject(it) } + (0 until all.length()).map { all.getJSONObject(it) }
            return JSONArray(merged.sortedBy { it.getLong("rev") })
        }
        return all
    }

    private fun SupportSQLiteDatabase.applyRows(t: T, rows: JSONArray, queued: Set<Long>) {
        for (i in 0 until rows.length()) {
            val o = rows.getJSONObject(i)
            val uid = o.getString("id")
            val local = lidOf(t.name, uid)
            if (o.optBoolean("deleted")) {
                // deleted stays deleted, even over a change waiting here
                if (local != null) {
                    delete(t.name, "id = ?", arrayOf(local))
                    forget(t.name, local)
                    execSQL("DELETE FROM sync_queue WHERE tbl = ? AND lid = ?", arrayOf(t.name, local))
                }
                continue
            }
            if (local != null && local in queued) continue // a local change waits to be sent: it wins
            val missing = mutableListOf<Pair<String, String>>()
            val v = values(t, o, missing)
            var id = local
            if (id != null) {
                execSQL("DELETE FROM sync_pending WHERE tbl = ? AND lid = ?", arrayOf(t.name, id))
                if (update(t.name, SQLiteDatabase.CONFLICT_NONE, v, "id = ?", arrayOf(id)) == 0) {
                    forget(t.name, id) // mapped to a row that is no longer here: insert it again
                    id = null
                }
            }
            if (id == null) {
                // keep the id it has on the other devices when it is free here (ledger 1 is the default ledger)
                val want = o.optLong("lid")
                if (want > 0 && free(t.name, want)) v.put("id", want)
                val n = insert(t.name, SQLiteDatabase.CONFLICT_ABORT, v)
                check(n > 0) { "Data ${t.name} dari server tidak bisa disimpan" } // rolls the whole pull back
                execSQL("INSERT OR REPLACE INTO sync_ids (tbl, lid, uid) VALUES (?, ?, ?)", arrayOf(t.name, n, uid))
                id = n
            }
            missing.forEach { (col, refUid) -> execSQL("INSERT OR IGNORE INTO sync_pending (tbl, lid, col, uid) VALUES (?, ?, ?, ?)", arrayOf(t.name, id, col, refUid)) }
        }
    }

    /** A server row as local column values. References to rows not here yet go to [missing] as (column, uuid). */
    private fun SupportSQLiteDatabase.values(t: T, o: JSONObject, missing: MutableList<Pair<String, String>>): ContentValues {
        val v = ContentValues()
        for ((name, real) in columns(t.name)) {
            if (name == "id") continue
            val key = t.rename[name] ?: snake(name)
            if (!o.has(key)) continue
            val ref = t.refs[name]
            val list = t.lists[name]
            when {
                ref != null -> {
                    val uid = if (o.isNull(key)) null else o.getString(key)
                    val local = uid?.let { lidOf(ref, it) }
                    when {
                        local != null -> v.put(name, local)
                        else -> t.placeholder(name)?.let { v.put(name, it) } ?: v.putNull(name)
                    }
                    if (uid != null && local == null) missing += name to uid
                }
                list != null -> {
                    val a = o.optJSONArray(key) ?: JSONArray()
                    val ids = (0 until a.length()).map { a.getString(it) }
                    v.put(name, ids.mapNotNull { lidOf(list, it) }.joinToString(","))
                    ids.filter { lidOf(list, it) == null }.forEach { missing += name to it }
                }
                name in t.bools -> v.put(name, if (o.optBoolean(key)) 1 else 0)
                o.isNull(key) -> v.putNull(name)
                real -> v.put(name, o.getDouble(key))
                else -> when (val x = o.get(key)) {
                    is Boolean -> v.put(name, if (x) 1 else 0)
                    is Number -> v.put(name, x.toLong())
                    else -> v.put(name, x.toString())
                }
            }
        }
        return v
    }

    private data class Ref(val tbl: String, val lid: Long, val col: String, val uid: String)

    /** Fills in references whose rows have arrived; a value the user changed meanwhile is left alone. */
    private fun SupportSQLiteDatabase.resolvePending() {
        for (t in TABLES) execSQL("DELETE FROM sync_pending WHERE tbl = '${t.name}' AND lid NOT IN (SELECT id FROM ${t.name})")
        val rows = query("SELECT tbl, lid, col, uid FROM sync_pending").use { c ->
            buildList { while (c.moveToNext()) add(Ref(c.getString(0), c.getLong(1), c.getString(2), c.getString(3))) }
        }
        for ((tbl, lid, col, uid) in rows) {
            val t = BY_NAME[tbl] ?: continue
            val local = lidOf(t.target(col) ?: continue, uid) ?: continue
            if (col in t.lists) {
                val now = query("SELECT $col FROM $tbl WHERE id = ?", arrayOf(lid)).use { if (it.moveToFirst()) it.getString(0).orEmpty() else "" }
                val ids = now.split(',').mapNotNull { it.trim().toLongOrNull() }
                if (local !in ids) execSQL("UPDATE $tbl SET $col = ? WHERE id = ?", arrayOf((ids + local).joinToString(","), lid))
            } else {
                val ph = t.placeholder(col)
                val cond = if (ph == null) "$col IS NULL" else "$col = $ph"
                execSQL("UPDATE $tbl SET $col = ? WHERE id = ? AND $cond", arrayOf(local, lid))
            }
            execSQL("DELETE FROM sync_pending WHERE tbl = ? AND lid = ? AND col = ? AND uid = ?", arrayOf(tbl, lid, col, uid))
        }
    }

    // ---------- settings (one row per user) ----------

    private fun prefsJson(): JSONObject = JSONObject()
        .put("payday", Prefs.payday).put("haulStart", Prefs.haulStart).put("zakatGold", Prefs.zakatGold)
        .put("sedekahTarget", Prefs.sedekahTarget).put("broker", Prefs.broker).put("showInvest", Prefs.showInvest)

    private suspend fun settings(sql: SupportSQLiteDatabase) {
        val mine = withContext(Dispatchers.Main) { prefsJson() }.toString()
        if (mine != sql.meta("prefs_sent") && sql.meta("rev:settings") != null) {
            Cloud.upsert("settings", JSONArray().put(JSONObject().put("user_id", Cloud.userId).put("prefs", JSONObject(mine))))
            sql.setMeta("prefs_sent", mine)
        }
        val rows = Cloud.select("settings", "select=prefs,rev&rev=gt.${sql.meta("rev:settings") ?: 0}")
        if (rows.length() > 0) {
            val r = rows.getJSONObject(0)
            val p = r.getJSONObject("prefs")
            val now = withContext(Dispatchers.Main) {
                Prefs.payday = p.optInt("payday", Prefs.payday)
                Prefs.haulStart = p.optLong("haulStart", Prefs.haulStart)
                Prefs.zakatGold = p.optLong("zakatGold", Prefs.zakatGold)
                Prefs.sedekahTarget = p.optLong("sedekahTarget", Prefs.sedekahTarget)
                Prefs.broker = p.optString("broker", Prefs.broker)
                Prefs.showInvest = p.optBoolean("showInvest", Prefs.showInvest)
                prefsJson().toString()
            }
            sql.setMeta("prefs_sent", now)
            sql.setMeta("rev:settings", r.getLong("rev").toString())
        } else if (sql.meta("rev:settings") == null) {
            // the account has no settings yet: this phone's become the first
            Cloud.upsert("settings", JSONArray().put(JSONObject().put("user_id", Cloud.userId).put("prefs", JSONObject(mine))))
            sql.setMeta("prefs_sent", mine)
            sql.setMeta("rev:settings", "0")
        }
    }

    // ---------- small helpers ----------

    private fun snake(s: String) = s.replace(Regex("([a-z0-9])([A-Z])"), "$1_$2").lowercase()

    private val columnCache = HashMap<String, List<Pair<String, Boolean>>>()
    private fun SupportSQLiteDatabase.columns(t: String) = columnCache.getOrPut(t) {
        query("PRAGMA table_info($t)").use { c -> buildList { while (c.moveToNext()) add(c.getString(1) to c.getString(2).equals("REAL", true)) } }
    }

    private fun SupportSQLiteDatabase.meta(k: String): String? =
        query("SELECT v FROM sync_meta WHERE k = ?", arrayOf(k)).use { if (it.moveToFirst()) it.getString(0) else null }

    private fun SupportSQLiteDatabase.setMeta(k: String, v: String?) {
        if (v == null) execSQL("DELETE FROM sync_meta WHERE k = ?", arrayOf(k))
        else execSQL("INSERT OR REPLACE INTO sync_meta (k, v) VALUES (?, ?)", arrayOf(k, v))
    }

    private fun SupportSQLiteDatabase.queueCount(): Int = query("SELECT COUNT(*) FROM sync_queue").use { if (it.moveToFirst()) it.getInt(0) else 0 }

    private fun SupportSQLiteDatabase.uidIfAny(tbl: String, lid: Long): String? =
        query("SELECT uid FROM sync_ids WHERE tbl = ? AND lid = ?", arrayOf(tbl, lid)).use { if (it.moveToFirst()) it.getString(0) else null }

    private fun SupportSQLiteDatabase.uidOf(tbl: String, lid: Long): String = uidIfAny(tbl, lid)
        ?: UUID.randomUUID().toString().also { execSQL("INSERT INTO sync_ids (tbl, lid, uid) VALUES (?, ?, ?)", arrayOf(tbl, lid, it)) }

    private fun SupportSQLiteDatabase.lidOf(tbl: String, uid: String): Long? =
        query("SELECT lid FROM sync_ids WHERE tbl = ? AND uid = ?", arrayOf(tbl, uid)).use { if (it.moveToFirst()) it.getLong(0) else null }

    /** Unknown references a row still waits for, by column. */
    private fun SupportSQLiteDatabase.pendingOf(tbl: String, lid: Long): Map<String, List<String>> =
        query("SELECT col, uid FROM sync_pending WHERE tbl = ? AND lid = ?", arrayOf(tbl, lid)).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) }
        }.groupBy({ it.first }, { it.second })

    private fun SupportSQLiteDatabase.forget(tbl: String, lid: Long) {
        execSQL("DELETE FROM sync_ids WHERE tbl = ? AND lid = ?", arrayOf(tbl, lid))
        execSQL("DELETE FROM sync_pending WHERE tbl = ? AND lid = ?", arrayOf(tbl, lid))
    }

    /** No row, mapping or queued change uses this id here. */
    private fun SupportSQLiteDatabase.free(tbl: String, id: Long): Boolean = query(
        "SELECT (SELECT COUNT(*) FROM $tbl WHERE id = ?1) + (SELECT COUNT(*) FROM sync_ids WHERE tbl = ?2 AND lid = ?1) + (SELECT COUNT(*) FROM sync_queue WHERE tbl = ?2 AND lid = ?1)",
        arrayOf(id, tbl),
    ).use { it.moveToFirst() && it.getLong(0) == 0L }
}
