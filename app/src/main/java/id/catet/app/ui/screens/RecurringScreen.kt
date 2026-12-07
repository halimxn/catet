package id.catet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.Bill
import id.catet.app.data.dayOfMonth
import id.catet.app.data.grouped
import id.catet.app.data.monthKey
import id.catet.app.data.rupiah
import id.catet.app.ui.Nav
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CField
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CPicker
import id.catet.app.ui.components.CSection
import id.catet.app.ui.components.CRoundButton
import id.catet.app.ui.components.CTitle
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetSheet
import id.catet.app.ui.components.COutlineButton
import id.catet.app.ui.components.CDangerButton
import id.catet.app.ui.components.HeroBox
import id.catet.app.ui.components.Money
import id.catet.app.ui.components.Overlay
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.SelOpt
import id.catet.app.ui.components.SheetHeader
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.theme.K

/**
 * Monthly recurring bills (r7): back + round "+", big title, the blue hero with the monthly total,
 * white bill cards (status chip, due date, quick pay), plus an add/edit bottom sheet.
 */
@Composable
fun RecurringScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    var formOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Bill?>(null) }
    val payAccount = d.accounts.firstOrNull()

    val totalAmount = d.bills.sumOf { it.amount }
    val curMonth = monthKey()
    val paidBills = d.bills.filter { it.paidMonthKey == curMonth }
    val unpaidBills = d.bills.filter { it.paidMonthKey != curMonth }
    val paidAmount = paidBills.sumOf { it.amount }
    val unpaidAmount = unpaidBills.sumOf { it.amount }

    Column(Modifier.fillMaxSize().screenBg(K.Sheet)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CRoundButton(Icons.Rounded.ChevronLeft, "Kembali", { nav.back() }, size = 44.dp)
            Spacer(Modifier.weight(1f))
            CRoundButton(Icons.Rounded.Add, "Tambah tagihan", { editing = null; formOpen = true }, size = 44.dp, outlined = true)
        }

        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp),
        ) {
            CTitle("Berulang", subtitle = "Tagihan dan pengeluaran rutin bulanan")
            Spacer(Modifier.height(16.dp))

            CHero {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Total tagihan bulanan", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f))
                        Spacer(Modifier.height(4.dp))
                        Money(totalAmount, 38.sp, color = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    CatIcon("bill", 50.dp, onBlue = true)
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroBox("Menunggu (${unpaidBills.size})", unpaidAmount.rupiah(), Modifier.weight(1f))
                    HeroBox("Sudah dibayar (${paidBills.size})", paidAmount.rupiah(), Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(24.dp))

            if (d.bills.isEmpty()) {
                CCard(K.Card, padding = PaddingValues(horizontal = 20.dp, vertical = 28.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(64.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) {
                            CatIcon("bill", 40.dp)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Belum ada tagihan rutin", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Catat tagihan rutin seperti listrik, sewa, atau internet supaya tidak terlewat.",
                            fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, color = K.Muted, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        CButton("Tambah tagihan", onClick = { editing = null; formOpen = true })
                    }
                }
            } else {
                CSection("Daftar tagihan")
                Spacer(Modifier.height(12.dp))

                val sortedBills = d.bills.sortedWith(
                    compareBy<Bill> { it.paidMonthKey == curMonth }
                        .thenBy { it.dueDay },
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    sortedBills.forEach { b ->
                        RecurringCard(
                            d = d,
                            b = b,
                            onPay = if (payAccount != null) { { vm.payBill(b, payAccount.id); Unit } } else null,
                            onClick = { editing = b; formOpen = true },
                        )
                    }
                }
            }
            Spacer(Modifier.height(110.dp))
        }
    }

    if (formOpen) {
        RecurringSheet(d, vm, editing) { formOpen = false }
    }
}

/** One bill: white card with status chip (late = red chip and amount), due day and a quick pay action. */
@Composable
private fun RecurringCard(d: AppData, b: Bill, onPay: (() -> Unit)?, onClick: () -> Unit) {
    val paid = b.paidMonthKey == monthKey()
    val diff = b.dueDay - dayOfMonth()
    val (statusLabel, statusBg, statusColor) = when {
        paid -> Triple("Lunas bulan ini", K.IncomeSoft, K.Income)
        diff > 0 -> Triple("$diff hari lagi", K.SunSoft, K.OnSun)
        diff == 0 -> Triple("Jatuh tempo hari ini", K.SunSoft, K.OnSun)
        else -> Triple("Terlambat ${-diff} hari", K.DangerSoft, K.Danger)
    }

    CCard(K.Card, padding = PaddingValues(16.dp), modifier = Modifier.pressable(onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(K.Wash),
                contentAlignment = Alignment.Center,
            ) {
                CatIcon(b.icon.ifBlank { "bill" }, 28.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(b.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        statusLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = statusColor,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(statusBg).padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Tgl ${b.dueDay}", fontSize = 13.sp, fontWeight = FontWeight.Normal, color = K.Muted)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(b.amount.grouped(), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = if (!paid && diff < 0) K.Danger else K.Ink, maxLines = 1)
        }

        if (!paid && onPay != null) {
            Spacer(Modifier.height(12.dp))
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    d.category(b.categoryId)?.name ?: "Kategori",
                    fontSize = 13.sp, fontWeight = FontWeight.Normal, color = K.Muted, modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).background(K.Primary).pressable(onPay)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Catat lunas", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = K.OnPrimary)
                }
            }
        }
    }
}

/** Add / edit sheet: form inside CatetSheet with SheetHeader, category selector, due day picker, and clean buttons. */
@Composable
private fun RecurringSheet(d: AppData, vm: AppViewModel, editing: Bill?, onDismiss: () -> Unit) {
    var catId by remember { mutableStateOf(editing?.categoryId) }
    var digits by remember { mutableStateOf(editing?.amount?.takeIf { it > 0 }?.toString() ?: "") }
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var due by remember { mutableIntStateOf(editing?.dueDay ?: dayOfMonth().coerceAtMost(28)) }
    var dayPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val cat = d.category(catId)
    val amount = digits.toLongOrNull() ?: 0L
    val canSave = name.isNotBlank() && cat != null && amount > 0

    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader(if (editing != null) "Ubah tagihan" else "Tambah tagihan", onDismiss)
            Spacer(Modifier.height(12.dp))

            if (confirmDelete && editing != null) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("Hapus tagihan \"${editing.name}\"?", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                    Spacer(Modifier.height(6.dp))
                    Text("Tagihan ini tidak akan muncul lagi di daftar tagihan rutin.", fontSize = 13.5.sp, color = K.Muted)
                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        COutlineButton("Batal", Modifier.weight(1f)) { confirmDelete = false }
                        CButton("Hapus", Modifier.weight(1f)) { vm.deleteBill(editing); onDismiss() }
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CCard(K.Card, padding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CPicker(
                                "Kategori", (d.topCategories("out") + listOfNotNull(cat)).distinctBy { it.id }.map { c -> SelOpt(c.id.toString(), c.name, icon = c.icon) },
                                catId?.toString() ?: "", title = "Pilih kategori",
                            ) { catId = it.toLongOrNull() ?: catId }
                            CField(
                                digits, { v -> digits = v.filter { it.isDigit() }.trimStart('0').take(12) },
                                label = "Nominal", hint = "0", keyboard = KeyboardType.Number, prefix = "Rp", big = true, visual = MoneyDigits,
                            )
                            CField(name, { name = it.take(40) }, label = "Nama tagihan", hint = "Contoh: Wi-Fi rumah, listrik", sentences = true)

                            // Due day row (same look as CPicker)
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(K.Field)
                                    .border(1.dp, K.FieldLine, RoundedCornerShape(15.dp))
                                    .pressable { dayPicker = true }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Jatuh tempo bulanan", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
                                    Text("Setiap tanggal $due", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink)
                                }
                                Text("Pilih ›", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Actions
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                        CButton("Simpan", Modifier.weight(1f), enabled = canSave) {
                            val c = cat ?: return@CButton
                            vm.saveBill(
                                Bill(
                                    id = editing?.id ?: 0L,
                                    name = name.trim(),
                                    amount = amount,
                                    dueDay = due,
                                    categoryId = c.id,
                                    icon = c.icon,
                                    tone = c.tone,
                                    paidMonthKey = editing?.paidMonthKey ?: 0,
                                ),
                            )
                            onDismiss()
                        }
                    }

                    if (editing != null) {
                        CDangerButton("Hapus tagihan", Modifier.fillMaxWidth()) { confirmDelete = true }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (dayPicker) {
        Overlay({ dayPicker = false }) {
            Column(
                Modifier.padding(24.dp).clip(RoundedCornerShape(26.dp)).background(K.Sheet)
                    .padding(20.dp),
            ) {
                Text("Pilih tanggal jatuh tempo", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                Spacer(Modifier.height(14.dp))
                (1..28).chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        week.forEach { n ->
                            val on = n == due
                            Box(
                                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (on) K.Primary else K.Field)
                                    .pressable { due = n; dayPicker = false },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("$n", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (on) K.OnPrimary else K.Ink)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                COutlineButton("Tutup", Modifier.fillMaxWidth()) { dayPicker = false }
            }
        }
    }
}
