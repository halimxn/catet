package id.catet.app.ui.screens

import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.Budget
import id.catet.app.data.Prefs
import id.catet.app.data.grouped
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CChip
import id.catet.app.ui.components.CField
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetLogo
import id.catet.app.ui.components.COutlineButton
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.accountIcon
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.theme.K

/**
 * First-run introduction (r7: one blue hero per step, white cards, CField inputs): welcome, first ledger name, current balances, monthly budget.
 * Every step can be skipped; nothing is overwritten unless the user changes it.
 */
@Composable
fun OnboardingScreen(d: AppData, vm: AppViewModel) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val ledger = d.activeLedgers.firstOrNull()
    var ledgerName by rememberSaveable { mutableStateOf(ledger?.name ?: "Harian") }
    val accounts = remember(d.accounts) {
        listOfNotNull(
            d.accounts.firstOrNull { it.type == "cash" },
            d.accounts.firstOrNull { it.type == "bank" },
            d.accounts.firstOrNull { it.type == "ewallet" },
        ).ifEmpty { d.accounts.take(3) }
    }
    val balances = remember { mutableStateMapOf<Long, String>().apply { accounts.forEach { put(it.id, d.balanceOf(it).coerceAtLeast(0).toString()) } } }
    val monthBudgets = d.budgets.filter { it.period == "month" }
    var budget by rememberSaveable { mutableStateOf(if (monthBudgets.isEmpty()) "" else monthBudgets.sumOf { it.amount }.toString()) }

    var payday by rememberSaveable { mutableIntStateOf(Prefs.payday) }
    fun finish() {
        Prefs.payday = payday
        // ledger name
        if (ledger != null && ledgerName.isNotBlank() && ledgerName.trim() != ledger.name) vm.saveLedger(ledger.copy(name = ledgerName.trim()))
        // balances: keep history, shift the opening balance so today's balance matches what the user typed
        accounts.forEach { a ->
            val typed = balances[a.id]?.toLongOrNull() ?: return@forEach
            val now = d.balanceOf(a)
            if (typed != now.coerceAtLeast(0)) vm.saveAccount(a.copy(openingBalance = a.openingBalance + (typed - now)))
        }
        // monthly budget: only created when there is none yet
        val amount = budget.toLongOrNull() ?: 0L
        if (monthBudgets.isEmpty() && amount > 0) {
            val ids = d.topCategories("out").joinToString(",") { it.id.toString() }
            vm.saveBudget(Budget(name = "Bulanan", period = "month", categoryIds = ids, amount = amount))
        }
        Prefs.onboarded = true
    }

    BackHandler(enabled = step > 0) { step-- }
    Column(Modifier.fillMaxSize().screenBg(K.Bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        // progress + skip
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp).height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(4) { i ->
                    Box(Modifier.width(if (i == step) 26.dp else 10.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(if (i <= step) K.Primary else K.Notch))
                }
            }
            if (step < 3) Text("Lewati", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Muted, modifier = Modifier.pressable { Prefs.onboarded = true }.padding(8.dp))
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp)) {
            when (step) {
                0 -> Welcome()
                1 -> StepHead("Buku kas pertama", "Satu buku kas untuk catatan harian. Nanti bisa ditambah, misalnya untuk rumah tangga atau usaha.")
                2 -> StepHead("Saldo saat ini", "Isi uang yang ada sekarang supaya sisa uang dan aset langsung benar. Boleh dilewati.")
                else -> StepHead("Anggaran bulanan", "Batas belanja sebulan. catet membaginya jadi jatah harian sampai akhir periode.")
            }
            Spacer(Modifier.height(14.dp))
            when (step) {
                1 -> CCard(K.Card, padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) { CatIcon(ledger?.icon ?: "ledger", 30.dp) }
                        Spacer(Modifier.width(12.dp))
                        Text("Nama buku kas", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = K.Ink2)
                    }
                    Spacer(Modifier.height(12.dp))
                    CField(ledgerName, { ledgerName = it.take(24) }, hint = "Contoh: Harian", sentences = true)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Harian", "Pribadi", "Keluarga").forEach { s -> CChip(s, bg = K.Field, selected = ledgerName == s) { ledgerName = s } }
                    }
                }
                2 -> CCard(K.Card, padding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    if (accounts.isEmpty()) Text("Belum ada akun. Tambahkan nanti dari tab Aset.", fontSize = 15.sp, color = K.Muted, modifier = Modifier.padding(vertical = 14.dp))
                    accounts.forEachIndexed { i, a ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) { CatIcon(accountIcon(a), 28.dp) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                                Text(when (a.type) { "cash" -> "Uang tunai"; "bank" -> "Rekening bank"; else -> "Dompet digital" }, fontSize = 13.sp, color = K.Muted)
                            }
                            MoneyField(balances[a.id] ?: "", { balances[a.id] = it }, Modifier.width(150.dp))
                        }
                    }
                }
                3 -> CCard(K.Card, padding = PaddingValues(16.dp)) {
                    // payday: the money month runs from gajian to the day before the next one
                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tanggal gajian", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = K.Ink2)
                            Text(if (payday == 1) "Bulan kalender biasa" else "Bulan dihitung dari tanggal $payday", fontSize = 13.sp, color = K.Muted)
                        }
                        id.catet.app.ui.components.CRoundButton(androidx.compose.material.icons.Icons.Rounded.Remove, "Tanggal sebelumnya", { payday = if (payday <= 1) 28 else payday - 1 }, size = 38.dp)
                        Text("$payday", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy, textAlign = TextAlign.Center, modifier = Modifier.width(44.dp))
                        id.catet.app.ui.components.CRoundButton(androidx.compose.material.icons.Icons.Rounded.Add, "Tanggal berikutnya", { payday = if (payday >= 28) 1 else payday + 1 }, size = 38.dp)
                    }
                    if (monthBudgets.isNotEmpty()) {
                        Text("Anggaran bulanan sudah ada", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                        Text("${monthBudgets.size} anggaran, total Rp${monthBudgets.sumOf { it.amount }.grouped()}. Ubah kapan saja lewat Saya › Anggaran.", fontSize = 14.sp, color = K.Muted, modifier = Modifier.padding(top = 4.dp))
                    } else {
                        MoneyField(budget, { budget = it }, Modifier.fillMaxWidth(), big = true, label = "Batas belanja per bulan")
                        val amt = budget.toLongOrNull() ?: 0L
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(K.Field).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            CatIcon("history", 30.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Jatah harian", fontSize = 13.sp, color = K.Muted)
                                Text(if (amt > 0) "± Rp${(amt / id.catet.app.data.cycleDays(payday = payday)).grouped()} per hari" else "Isi anggaran untuk melihat jatah", fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3_000_000L, 5_000_000L, 8_000_000L).forEach { v -> CChip("${v / 1_000_000}jt", bg = K.Field, selected = amt == v) { budget = v.toString() } }
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (step > 0) COutlineButton("Kembali", Modifier.weight(1f)) { step-- }
            CButton(when (step) { 0 -> "Mulai"; 3 -> "Selesai"; else -> "Lanjut" }, Modifier.weight(if (step > 0) 1.4f else 1f)) {
                if (step < 3) step++ else finish()
            }
        }
    }
}

@Composable
private fun Welcome() {
    CHero(padding = PaddingValues(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CatetLogo(56.dp, dark = true)
            Spacer(Modifier.width(10.dp))
            Text("catet", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, letterSpacing = (-1).sp)
        }
        Text("Catet dulu, aman kemudian.", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(top = 10.dp))
        Text("Catat uang harian dengan santai dan tahu jatahmu sampai gajian.", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), modifier = Modifier.padding(top = 4.dp))
    }
    Spacer(Modifier.height(14.dp))
    CCard(K.Card, padding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        listOf(
            Triple("bill", "Catat dalam hitungan detik", "Pilih kategori, ketik nominal, simpan."),
            Triple("jar", "Jatah harian otomatis", "Anggaran bulanan dibagi rata per hari sampai gajian berikutnya."),
            Triple("report", "Laporan yang mudah dibaca", "Lihat ke mana uang pergi tiap bulan."),
        ).forEachIndexed { i, (icon, title, sub) ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) { CatIcon(icon, 28.dp) }
                Spacer(Modifier.width(13.dp))
                Column {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                    Text(sub, fontSize = 13.sp, color = K.Muted)
                }
            }
        }
    }
}

/** Blue hero at the top of steps 1-3: step title and a short explanation in white. */
@Composable
private fun StepHead(title: String, sub: String) {
    CHero {
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, letterSpacing = (-0.3).sp)
        Text(sub, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), lineHeight = 21.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Digits-only money input shown with thousand separators. */
@Composable
private fun MoneyField(digits: String, onChange: (String) -> Unit, modifier: Modifier, big: Boolean = false, label: String? = null) {
    // the field holds plain digits and only draws the dots, so the cursor never jumps when a dot appears
    CField(
        digits, { t -> onChange(t.filter { it.isDigit() }.take(13).trimStart('0')) }, modifier,
        label = label, hint = "0", keyboard = KeyboardType.Number, prefix = "Rp", big = big, visual = MoneyDigits,
    )
}
