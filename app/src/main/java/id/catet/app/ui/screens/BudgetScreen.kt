package id.catet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.Budget
import id.catet.app.data.fmt
import id.catet.app.data.periodName
import id.catet.app.data.rupiah
import id.catet.app.data.short
import id.catet.app.data.startOfDay
import id.catet.app.ui.components.BudgetRing
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CField
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CPicker
import id.catet.app.ui.components.CSection
import id.catet.app.ui.components.CalendarCard
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetSheet
import id.catet.app.ui.components.COutlineButton
import id.catet.app.ui.components.CDangerButton
import id.catet.app.ui.components.Money
import id.catet.app.ui.components.Overlay
import id.catet.app.ui.components.CDropdown
import id.catet.app.ui.components.DropdownItem
import id.catet.app.ui.components.ProgressBar
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.CToggle
import id.catet.app.ui.components.SelOpt
import id.catet.app.ui.components.SheetHeader
import id.catet.app.ui.components.SmallChip
import id.catet.app.ui.components.anchor
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.rememberAnchor
import id.catet.app.ui.theme.K
import id.catet.app.ui.theme.Tone
import kotlin.math.roundToInt

private val BUDGET_PERIODS = listOf("day", "week", "month", "year", "custom")

/**
 * Shows a digits-only amount with dots every three digits ("1250000" → "1.250.000"); the value stays plain digits.
 * A leading minus (opening balance of a debt) is kept in front.
 */
internal object MoneyDigits : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val s = text.text
        val n = s.length
        val lead = if (s.startsWith("-")) 1 else 0
        val out = StringBuilder()
        val map = IntArray(n + 1) // original offset → transformed offset (right after that digit, before a dot)
        for (i in 0 until n) {
            out.append(s[i])
            map[i + 1] = out.length
            if (i >= lead && i < n - 1 && (n - 1 - i) % 3 == 0) out.append('.')
        }
        return TransformedText(AnnotatedString(out.toString()), object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = map[offset.coerceIn(0, n)]
            override fun transformedToOriginal(offset: Int): Int = (0..n).last { map[it] <= offset }
        })
    }
}

/**
 * Budget sheet opened from Beranda: a blue summary (ring, spent, total, what is left), then one card per
 * budget with its progress ("Hampir habis" from 75%, "Lebih RpX" when over). Tapping a card edits it,
 * "Atur anggaran" adds one. The add/edit form replaces the list inside the same overlay; back or the scrim
 * closes the form first.
 */
@Composable
fun BudgetSheet(d: AppData, vm: AppViewModel, onDismiss: () -> Unit) {
    var formOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Budget?>(null) }
    Overlay(onDismiss = { if (formOpen) formOpen = false else onDismiss() }) {
        if (formOpen) {
            key(editing?.id ?: 0L) {
                BudgetForm(d, vm, editing, onClose = { formOpen = false })
            }
        } else {
            CatetSheet {
                SheetHeader("Anggaran ${fmt(id.catet.app.data.cycleNameMonth(id.catet.app.data.cycleStart()), "MMMM")}", onDismiss)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    if (d.budgets.isEmpty()) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Belum ada anggaran", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Batasi belanja per kategori supaya lebih terkendali.", fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                color = K.Muted, textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        val total = d.budgets.sumOf { d.limitOf(it) }
                        val spent = d.budgets.sumOf { d.spentFor(it) }
                        Spacer(Modifier.height(16.dp))
                        BudgetSummary(total, spent)
                        Spacer(Modifier.height(24.dp))
                        CSection("Per kategori", Modifier.padding(bottom = 3.dp))
                        d.budgets.forEach { b ->
                            key(b.id) { BudgetBlock(d, b) { editing = b; formOpen = true } }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                CButton("Atur anggaran", Modifier.fillMaxWidth()) { editing = null; formOpen = true }
            }
        }
    }
}

/** Rounded share in percent of [part] over [whole] (0 when there is no whole). */
private fun budPct(part: Long, whole: Long): Int = if (whole > 0) (part * 100.0 / whole).roundToInt() else 0

/** Blue summary card at the top of the sheet: ring with the used share, spent amount, total and a "Sisa … · N hari" chip. */
@Composable
private fun BudgetSummary(total: Long, spent: Long) {
    val left = total - spent
    val now = System.currentTimeMillis()
    val daysLeft = id.catet.app.data.cycleDaysLeft(now)
    CHero {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BudgetRing(if (total > 0) spent.toFloat() / total else 0f, 92.dp, 12.dp, track = Color.White.copy(alpha = .3f), fill = K.Sun) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${budPct(spent, total)}%", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
                    Text("terpakai", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), maxLines = 1)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text("Terpakai", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f))
                Money(spent, 30.sp, color = Color.White)
                Text("dari ${total.rupiah()}", fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), maxLines = 1)
                Spacer(Modifier.height(8.dp))
                Text(
                    (if (left >= 0) "Sisa Rp${left.short()}" else "Lebih Rp${(-left).short()}") + " · $daysLeft hari",
                    fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(13.dp)).background(K.HeroBox).padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** One budget: icon, name (+ warning chip), "RpX dari RpY", share in percent and a progress bar. */
@Composable
private fun BudgetBlock(d: AppData, b: Budget, onClick: () -> Unit) {
    val cats = b.categoryIdList.mapNotNull { d.category(it) }
    val spent = d.spentFor(b)
    val carry = d.carryFor(b)
    val limit = b.amount + carry
    val pct = budPct(spent, limit)
    val over = spent > limit
    val warn = !over && pct >= 75
    val barColor = when { over -> K.CoralStrong; warn -> K.Sun; else -> K.Primary }
    CCard(
        K.Card, Modifier.padding(top = 12.dp).pressable(onClick),
        padding = PaddingValues(start = 15.dp, end = 15.dp, top = 13.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) {
                CatIcon(cats.firstOrNull()?.icon ?: "other", 27.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        b.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (over || warn) {
                        Spacer(Modifier.width(8.dp))
                        SmallChip(
                            if (over) "Lebih Rp${(spent - limit).short()}" else "Hampir habis",
                            if (over) K.DangerSoft else K.SunSoft, if (over) K.Danger else K.OnSun,
                        )
                    }
                }
                Text(
                    "Rp${spent.short()} dari Rp${limit.short()}" + if (b.period != "month") " · ${periodName(b.period)}" else "",
                    fontSize = 13.sp, fontWeight = FontWeight.Medium, color = K.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
                if (carry != 0L) Text(
                    (if (carry > 0) "↻ Sisa lalu +Rp" else "↻ Kelebihan lalu −Rp") + kotlin.math.abs(carry).short(),
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (carry > 0) K.ChartIn else K.Danger, maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text("$pct%", fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = if (over) K.Danger else K.Ink, maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))
        ProgressBar(if (limit > 0) spent.toFloat() / limit else 0f, barColor, track = K.Field, height = 8.dp)
    }
}

/** Add / edit form: period, categories, amount, then the name with the save check. */
@Composable
private fun BudgetForm(d: AppData, vm: AppViewModel, editing: Budget?, onClose: () -> Unit) {
    var period by remember { mutableStateOf(editing?.period) }
    var start by remember { mutableLongStateOf(editing?.start ?: 0L) }
    var end by remember { mutableLongStateOf(editing?.end ?: 0L) }
    var ids by remember { mutableStateOf(editing?.categoryIdList ?: emptyList()) }
    var digits by remember { mutableStateOf(editing?.amount?.takeIf { it > 0 }?.toString() ?: "") }
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var rollover by remember { mutableStateOf(editing?.rollover == 1) }
    var rolloverOver by remember { mutableStateOf(editing?.rolloverOver == 1) }
    var catMenu by remember { mutableStateOf(false) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    var pendingStart by remember { mutableLongStateOf(0L) }
    var confirmDelete by remember { mutableStateOf(false) }
    val catAnchor = rememberAnchor()

    val outCats = d.topCategories("out")
    val chosen = ids.mapNotNull { d.category(it) }
    val firstName = chosen.firstOrNull()?.name
    val amount = digits.toLongOrNull() ?: 0L
    val canSave = period != null && chosen.isNotEmpty() && amount > 0
    val customLabel = "${fmt(start, "d MMM")} – ${fmt(end, "d MMM yyyy")}"

    CatetSheet {
        SheetHeader(if (editing != null) "Ubah anggaran" else "Atur anggaran", onClose)
        Spacer(Modifier.height(12.dp))

        if (confirmDelete && editing != null) {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text("Hapus anggaran \"${editing.name}\"?", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                Spacer(Modifier.height(6.dp))
                Text("Anggaran ini akan dihapus dari daftar.", fontSize = 13.5.sp, color = K.Muted)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    COutlineButton("Batal", Modifier.weight(1f)) { confirmDelete = false }
                    CButton("Hapus", Modifier.weight(1f)) { vm.deleteBudget(editing); onClose() }
                }
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CCard(K.Card, padding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CPicker(
                            "Periode anggaran",
                            BUDGET_PERIODS.map { p -> SelOpt(p, periodName(p), sub = if (p == "custom" && period == "custom") customLabel else null) },
                            period ?: "", title = "Periode anggaran",
                        ) { p ->
                            if (p == "custom") {
                                pendingStart = if (start > 0) start else startOfDay()
                                pickStart = true
                            } else period = p
                        }

                        // Kategori: several can be chosen, so the menu stays open until "Selesai"
                        Row(
                            Modifier.fillMaxWidth().anchor(catAnchor).clip(RoundedCornerShape(15.dp)).background(K.Field)
                                .border(1.dp, K.FieldLine, RoundedCornerShape(15.dp))
                                .pressable { catMenu = true }.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Kategori", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, maxLines = 1)
                                Text(
                                    if (chosen.isEmpty()) "Pilih kategori" else chosen.joinToString(", ") { it.name },
                                    fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = if (chosen.isEmpty()) K.Muted else K.Ink,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text("Pilih ›", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
                        }

                        CField(
                            digits, { v -> digits = v.filter { it.isDigit() }.trimStart('0').take(12) },
                            label = "Batas anggaran", hint = "0", keyboard = KeyboardType.Number, prefix = "Rp", big = true, visual = MoneyDigits,
                        )

                        // Rollover
                        if (period != "custom") Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(K.Field).padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Bawa sisa ke periode berikutnya", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                                    Text("Sisa yang tidak terpakai ditambahkan ke periode berikutnya.", fontSize = 12.5.sp, color = K.Muted)
                                }
                                Spacer(Modifier.width(10.dp))
                                CToggle(rollover) { rollover = it; if (!it) rolloverOver = false }
                            }
                            if (rollover) Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Bawa juga kelebihan", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                                    Text("Kalau lewat, batas periode berikutnya berkurang.", fontSize = 12.5.sp, color = K.Muted)
                                }
                                Spacer(Modifier.width(10.dp))
                                CToggle(rolloverOver) { rolloverOver = it }
                            }
                        }

                        CField(
                            name, { name = it.take(40) }, label = "Nama anggaran (opsional)",
                            hint = firstName ?: "Contoh: Makan bulanan", sentences = true,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Actions
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    COutlineButton("Batal", Modifier.weight(1f), onClick = onClose)
                    CButton("Simpan", Modifier.weight(1f), enabled = canSave) {
                        val p = period ?: return@CButton
                        vm.saveBudget(
                            Budget(
                                id = editing?.id ?: 0L,
                                name = name.trim().ifBlank { firstName ?: "Anggaran" },
                                period = p,
                                categoryIds = ids.joinToString(","),
                                amount = amount,
                                start = if (p == "custom") start else 0L,
                                end = if (p == "custom") end else 0L,
                                rollover = if (rollover && p != "custom") 1 else 0,
                                rolloverOver = if (rollover && rolloverOver && p != "custom") 1 else 0,
                            ),
                        )
                        onClose()
                    }
                }

                if (editing != null) {
                    CDangerButton("Hapus anggaran", Modifier.fillMaxWidth()) { confirmDelete = true }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (catMenu) {
        CDropdown(catAnchor.rect, { catMenu = false }, title = "Kategori") {
            outCats.forEach { c ->
                val on = c.id in ids
                DropdownItem(c.name, Tone.of(c.tone), on, { ids = if (on) ids - c.id else ids + c.id }, icon = c.icon)
            }
            DropdownItem("Selesai", Tone.PEACH, false, { catMenu = false }, glyph = Icons.Rounded.Check)
        }
    }
    if (pickStart) {
        CalendarCard(pendingStart, onDismiss = { pickStart = false }, withTime = false) {
            pendingStart = startOfDay(it)
            pickStart = false
            pickEnd = true
        }
    }
    if (pickEnd) {
        CalendarCard(if (end >= pendingStart) end else pendingStart, onDismiss = { pickEnd = false }, withTime = false) {
            val e = startOfDay(it)
            start = minOf(pendingStart, e)
            end = maxOf(pendingStart, e)
            period = "custom"
            pickEnd = false
        }
    }
}
