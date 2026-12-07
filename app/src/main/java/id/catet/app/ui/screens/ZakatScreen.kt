package id.catet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.Prefs
import id.catet.app.data.Prices
import id.catet.app.data.Txn
import id.catet.app.data.fmt
import id.catet.app.data.grouped
import id.catet.app.data.short
import id.catet.app.data.startOfMonth
import id.catet.app.ui.Nav
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CEmpty
import id.catet.app.ui.components.CField
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CList
import id.catet.app.ui.components.CListRow
import id.catet.app.ui.components.CPicker
import id.catet.app.ui.components.CRoundButton
import id.catet.app.ui.components.CSection
import id.catet.app.ui.components.CTitle
import id.catet.app.ui.components.CalendarCard
import id.catet.app.ui.components.CatetSheet
import id.catet.app.ui.components.COutlineButton
import id.catet.app.ui.components.CSegmented
import id.catet.app.ui.components.HeroBox
import id.catet.app.ui.components.Money
import id.catet.app.ui.components.Overlay
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.SelOpt
import id.catet.app.ui.components.SheetHeader
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.theme.K
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val NISAB_GRAM = 85
private const val YEAR_MS = 365L * 86_400_000L

/** Spending records that are zakat (by category or note). */
internal fun isZakat(d: AppData, t: Txn) = t.kind == "out" && (d.rootOf(t.categoryId)?.name?.contains("zakat", true) == true || d.category(t.categoryId)?.name?.contains("zakat", true) == true)

/** Spending records that are sedekah / infak / donations (charity icon or name), excluding zakat. */
internal fun isSedekah(d: AppData, t: Txn): Boolean {
    if (t.kind != "out" || isZakat(d, t)) return false
    val c = d.category(t.categoryId); val r = d.rootOf(t.categoryId)
    return listOfNotNull(c, r).any { it.icon == "charity" || it.name.contains("sedekah", true) || it.name.contains("infak", true) || it.name.contains("donasi", true) || it.name.contains("wakaf", true) }
}

/**
 * Zakat & sedekah: zakat maal against the 85 g gold nisab (2.5% once reached), monthly zakat on income,
 * a sedekah target, the asset breakdown, settings (haul start, gold price, target), history and two actions.
 */
@Composable
fun ZakatScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    val hidden = Prefs.hideAmounts
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var paying by remember { mutableStateOf(false) }
    var giving by remember { mutableStateOf(false) }
    var pickHaul by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf(false) }

    val gold = Prefs.zakatGold
    fun refreshGold() {
        if (busy) return
        busy = true
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { Prices.gold() }.getOrNull() }?.let { t ->
                (t["ANTAM"] ?: t.values.firstOrNull())?.let { Prefs.zakatGold = it.buyback }
            }
            busy = false
        }
    }
    LaunchedEffect(Unit) { if (Prefs.zakatGold <= 0L) refreshGold() }

    val cash = d.assetsTotal
    val invest = d.investValue
    val receivable = d.receivable
    val debt = kotlin.math.abs(d.liabilitiesTotal) + d.payable
    val total = (cash + invest + receivable - debt).coerceAtLeast(0)
    val nisab = gold * NISAB_GRAM
    val haulFrom = Prefs.haulStart.takeIf { it > 0 }?.let { s -> var x = s; val now = System.currentTimeMillis(); while (x + YEAR_MS <= now) x += YEAR_MS; x } ?: (System.currentTimeMillis() - YEAR_MS)
    val zakatPaidYear = d.allTxns.filter { isZakat(d, it) && it.time >= haulFrom }.sumOf { it.amount }
    val maalDue = zakatDue(total, nisab, zakatPaidYear)
    val monthStart = id.catet.app.data.cycleStart()
    val income = d.allTxns.filter { it.kind == "in" && it.time >= monthStart }.sumOf { it.amount }
    val incomeNisab = nisab / 12
    val zakatPaidMonth = d.allTxns.filter { isZakat(d, it) && it.time >= monthStart }.sumOf { it.amount }
    val incomeDue = zakatDue(income, incomeNisab, zakatPaidMonth)
    val sedekahMonth = d.allTxns.filter { isSedekah(d, it) && it.time >= monthStart }.sumOf { it.amount }
    val target = Prefs.sedekahTarget
    val allHistory = d.allTxns.filter { isZakat(d, it) || isSedekah(d, it) }.sortedByDescending { it.time }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val history = if (showAll) allHistory else allHistory.take(5)

    Column(Modifier.fillMaxSize().screenBg(K.Sheet).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { CRoundButton(Icons.Rounded.ChevronLeft, "Kembali", { nav.back() }, size = 44.dp) }
        CTitle("Zakat & sedekah", Modifier.padding(top = 8.dp), subtitle = "Hitung zakat, pantau sedekah")

        // zakat maal
        CHero(Modifier.padding(top = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Zakat maal", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), modifier = Modifier.weight(1f))
                StatusChip(
                    when { nisab <= 0 -> "Menunggu harga emas"; total < nisab -> "Belum wajib"; maalDue == 0L -> "Sudah dibayar"; else -> "Wajib" },
                    strong = maalDue > 0,
                )
            }
            Money(maalDue, 38.sp, color = Color.White, hidden = hidden)
            val pct = if (nisab > 0) (total.toFloat() / nisab).coerceIn(0f, 1f) else 0f
            Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = .3f))) {
                Box(Modifier.fillMaxWidth(pct).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(K.Sun))
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroBox("Harta", if (hidden) "•••" else "Rp" + total.short().replace(" ", ""), Modifier.weight(1f))
                HeroBox("Nisab", if (nisab > 0) "Rp" + nisab.short().replace(" ", "") else "…", Modifier.weight(1f))
            }
        }

        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CCard(K.Card, Modifier.weight(1f), padding = PaddingValues(14.dp)) {
                Text("Zakat penghasilan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, maxLines = 1)
                Text(if (hidden) "•••" else "Rp" + incomeDue.short().replace(" ", ""), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
                Text(if (incomeNisab > 0 && income >= incomeNisab) (if (incomeDue == 0L) "sudah dibayar" else "2,5% bulan ini") else "belum wajib", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
            }
            CCard(K.Card, Modifier.weight(1f), padding = PaddingValues(14.dp)) {
                Text("Sedekah bulan ini", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, maxLines = 1)
                Text(if (hidden) "•••" else "Rp" + sedekahMonth.short().replace(" ", ""), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
                val sp = if (target > 0) (sedekahMonth.toFloat() / target).coerceIn(0f, 1f) else 0f
                Box(Modifier.padding(top = 7.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(K.Field)) {
                    Box(Modifier.fillMaxWidth(sp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(K.Primary))
                }
            }
        }

        CSection("Rincian harta", Modifier.padding(top = 24.dp, bottom = 10.dp))
        CList {
            LineRow("Uang", cash, hidden, divider = false)
            LineRow("Investasi", invest, hidden)
            LineRow("Piutang lancar", receivable, hidden)
            LineRow("Utang & kewajiban", -debt, hidden)
            LineRow("Total", total, hidden, strong = true)
        }
        CList(Modifier.padding(top = 12.dp)) {
            SetRow("Awal haul", if (Prefs.haulStart > 0) fmt(Prefs.haulStart, "d MMM yyyy") else "Atur ›", divider = false) { pickHaul = true }
            SetRow("Harga emas · Antam buyback", if (busy) "…" else if (gold > 0) "${gold.grouped()}/g ↻" else "Ambil ↻") { refreshGold() }
            SetRow("Target sedekah bulanan", if (target > 0) target.grouped() + " ›" else "Atur ›") { editTarget = true }
        }

        CSection("Riwayat", Modifier.padding(top = 24.dp, bottom = 10.dp), action = when { allHistory.size <= 5 -> null; showAll -> "Ringkas"; else -> "Lihat semua" }) { showAll = !showAll }
        if (history.isEmpty()) CCard(K.Card, padding = PaddingValues(0.dp)) { CEmpty("Belum ada catatan zakat atau sedekah.", "charity", bg = K.Wash) }
        else CList {
            history.forEachIndexed { i, t ->
                CListRow(
                    d.category(t.categoryId)?.icon ?: "charity",
                    t.merchant.ifBlank { t.note }.ifBlank { d.category(t.categoryId)?.name ?: "Sedekah" },
                    "${d.category(t.categoryId)?.name ?: ""} · ${fmt(t.time, "d MMM")}",
                    divider = i > 0,
                ) {
                    Text(if (hidden) "•••" else "−" + t.amount.grouped(), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink)
                }
            }
        }

        Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            COutlineButton("Bayar zakat", Modifier.weight(1f)) { paying = true }
            CButton("Catat sedekah", Modifier.weight(1.3f)) { giving = true }
        }
        Text(
            "Perkiraan sesuai pedoman BAZNAS (2,5%, nisab 85 g emas).", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 100.dp),
        )
    }

    if (paying) CharitySheet(d, vm, zakat = true, suggestMaal = maalDue, suggestIncome = incomeDue) { paying = false }
    if (giving) CharitySheet(d, vm, zakat = false, suggestMaal = 0, suggestIncome = 0) { giving = false }
    if (pickHaul) CalendarCard(if (Prefs.haulStart > 0) Prefs.haulStart else System.currentTimeMillis(), onDismiss = { pickHaul = false }, withTime = false) { Prefs.haulStart = it; pickHaul = false }
    if (editTarget) TargetSheet(Prefs.sedekahTarget, { editTarget = false }) { Prefs.sedekahTarget = it; editTarget = false }
}

/** Chip on the blue hero: yellow with navy text when zakat is due ([strong]), translucent navy with white text otherwise. */
@Composable
private fun StatusChip(text: String, strong: Boolean) {
    Text(
        text, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (strong) K.OnSunButton else Color.White,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (strong) K.Sun else K.HeroBox).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun LineRow(label: String, value: Long, hidden: Boolean, divider: Boolean = true, strong: Boolean = false) {
    if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, fontWeight = if (strong) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (strong) K.Ink else K.Muted, modifier = Modifier.weight(1f))
        Text(
            if (hidden) "•••••" else (if (value < 0) "−" else "") + kotlin.math.abs(value).grouped(),
            fontSize = if (strong) 16.sp else 15.sp, fontWeight = FontWeight.ExtraBold, color = if (strong) K.Primary else K.Ink,
        )
    }
}

@Composable
private fun SetRow(label: String, value: String, divider: Boolean = true, onClick: () -> Unit) {
    if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
    Row(Modifier.fillMaxWidth().pressable(onClick).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, modifier = Modifier.weight(1f))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink)
    }
}

/** Pay zakat (maal / penghasilan) or record sedekah (sedekah / infak / wakaf): a spending record in that category. */
@Composable
private fun CharitySheet(d: AppData, vm: AppViewModel, zakat: Boolean, suggestMaal: Long, suggestIncome: Long, onDismiss: () -> Unit) {
    var type by remember { mutableStateOf(if (zakat) (if (suggestMaal > 0 || suggestIncome == 0L) 0 else 1) else 0) }
    var amount by remember { mutableStateOf(if (zakat) (if (suggestMaal > 0) suggestMaal else suggestIncome).takeIf { it > 0 }?.toString() ?: "" else "") }
    var note by remember { mutableStateOf("") }
    var time by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var accountId by remember { mutableLongStateOf(d.accounts.firstOrNull()?.id ?: 0L) }
    var pick by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val types = if (zakat) listOf("Maal", "Penghasilan") else listOf("Sedekah", "Infak", "Wakaf")
    val amt = amount.num().toLong()

    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader(if (zakat) "Bayar zakat" else "Catat sedekah", onDismiss, size = 20)
            Text("Tercatat sebagai pengeluaran", fontSize = 13.sp, color = K.Muted)
            CSegmented(types, type, {
                type = it
                if (zakat) amount = (if (it == 0) suggestMaal else suggestIncome).takeIf { v -> v > 0 }?.toString() ?: amount
            }, Modifier.padding(top = 12.dp).fillMaxWidth(), fill = true, fontSize = 14.sp)
            CCard(K.Card, Modifier.padding(top = 12.dp), padding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumField("Jumlah", amount, { amount = it }, Modifier.fillMaxWidth())
                    if (!zakat) CField(note, { note = it.take(40) }, label = "Keterangan (opsional)", sentences = true)
                    // date row (same look as CPicker)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(K.Field)
                            .border(1.dp, K.FieldLine, RoundedCornerShape(15.dp))
                            .pressable { pick = true }.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Tanggal", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
                            Text(fmt(time, "d MMM yyyy"), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink)
                        }
                        Text("Pilih ›", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
                    }
                    CPicker(
                        "Dibayar dari", d.accounts.map { a -> SelOpt(a.id.toString(), a.name, "Saldo Rp" + d.balanceOf(a).grouped()) },
                        accountId.toString(), title = "Pilih akun",
                    ) { accountId = it.toLongOrNull() ?: accountId }
                }
            }
            err?.let { Text(it, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.Danger, modifier = Modifier.padding(top = 8.dp)) }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                CButton("Simpan", Modifier.weight(1.4f)) {
                    err = when { amt <= 0 -> "Isi jumlah dulu"; accountId <= 0 -> "Pilih akun dulu"; else -> null }
                    if (err != null) return@CButton
                    val label = (if (zakat) "Zakat " else "") + types[type]
                    vm.recordCharity(if (zakat) "Zakat" else "Sedekah", amt, accountId, note.ifBlank { label }, time)
                    onDismiss()
                }
            }
        }
    }
    if (pick) CalendarCard(time, onDismiss = { pick = false }, withTime = false) { time = it; pick = false }
}

@Composable
private fun TargetSheet(initial: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var v by remember { mutableStateOf(if (initial > 0) initial.toString() else "") }
    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader("Target sedekah bulanan", onDismiss, size = 20)
            CCard(K.Card, Modifier.padding(top = 12.dp), padding = PaddingValues(14.dp)) {
                NumField("Jumlah per bulan", v, { v = it }, Modifier.fillMaxWidth())
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                CButton("Simpan", Modifier.weight(1f)) { onSave(v.num().toLong()) }
            }
        }
    }
}

/** Zakat still due: 2.5% of [amount] once it reaches [nisab] (0 = unknown gold price), minus what was already [paid]. */
internal fun zakatDue(amount: Long, nisab: Long, paid: Long): Long =
    if (nisab > 0 && amount >= nisab) (amount * 25 / 1000 - paid).coerceAtLeast(0) else 0L
