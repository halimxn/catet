package id.catet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.Goal
import id.catet.app.data.fmt
import id.catet.app.data.rupiah
import id.catet.app.ui.Nav
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CField
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CSection
import id.catet.app.ui.components.CRoundButton
import id.catet.app.ui.components.CTitle
import id.catet.app.ui.components.CalendarCard
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetSheet
import id.catet.app.ui.components.COutlineButton
import id.catet.app.ui.components.HeroBox
import id.catet.app.ui.components.Money
import id.catet.app.ui.components.Overlay
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.SheetHeader
import id.catet.app.ui.components.SmallChip
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.theme.K
import id.catet.app.ui.theme.Tone

private val GOAL_ICONS = listOf("jar", "coinbag", "motor", "car", "travel", "home", "shield", "edu", "gift", "gadget")
private val QUICK = listOf(50_000L to "+50 rb", 100_000L to "+100 rb", 250_000L to "+250 rb", 500_000L to "+500 rb")
private const val MAX_AMOUNT = 9_999_999_999_999L

private fun Goal.frac(): Float = if (target > 0) (saved.toFloat() / target).coerceIn(0f, 1f) else 0f
private fun Goal.pct(): Long = if (target > 0) (saved * 100 / target).coerceIn(0L, 999L) else 0L
private fun Goal.reached(): Boolean = target > 0 && saved >= target

/**
 * Savings goals (r7): back + round "+", big title, the blue hero with the total saved vs all targets,
 * then one white card per goal with its progress and quick deposit / withdraw. Jar, coin and target icons only.
 */
@Composable
fun GoalsScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Goal?>(null) }
    var moving by remember { mutableStateOf<Pair<Goal, Boolean>?>(null) }

    val saved = d.savedInGoals
    val target = d.goals.sumOf { it.target }
    val allPct = if (target > 0) (saved * 100 / target).coerceIn(0L, 999L) else 0L

    Column(Modifier.fillMaxSize().screenBg(K.Sheet)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CRoundButton(Icons.Rounded.ChevronLeft, "Kembali", { nav.back() }, size = 44.dp)
            Spacer(Modifier.weight(1f))
            CRoundButton(Icons.Rounded.Add, "Tambah target", { adding = true }, size = 44.dp, outlined = true)
        }

        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp),
        ) {
            CTitle("Target tabungan", subtitle = "Rencana tabungan dan impianmu")
            Spacer(Modifier.height(16.dp))

            CHero {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Total terkumpul", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f))
                        Spacer(Modifier.height(4.dp))
                        Money(saved, 38.sp, color = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    CatIcon("jar", 50.dp, onBlue = true)
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = .3f))) {
                    val f = if (target > 0) (saved.toFloat() / target).coerceIn(0f, 1f) else 0f
                    if (f > 0f) Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(K.Sun))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroBox("Total target", target.rupiah(), Modifier.weight(1f))
                    HeroBox("Tercapai", "$allPct%", Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(24.dp))

            if (d.goals.isEmpty()) {
                CCard(K.Card, padding = PaddingValues(horizontal = 20.dp, vertical = 28.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(64.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) {
                            CatIcon("jar", 40.dp)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Belum ada target tabungan", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Mulai menabung untuk dana darurat, liburan, atau barang impian.",
                            fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, color = K.Muted, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        CButton("Buat target pertama", onClick = { adding = true })
                    }
                }
            } else {
                CSection("Daftar target (${d.goals.size})")
                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    d.goals.forEach { g ->
                        GoalCard(
                            g = g,
                            onEdit = { editing = g },
                            onDeposit = { moving = g to true },
                            onWithdraw = { moving = g to false },
                        )
                    }
                }
            }
            Spacer(Modifier.height(110.dp))
        }
    }

    if (adding || editing != null) {
        GoalSheet(editing, onDismiss = { adding = false; editing = null }) { g ->
            vm.saveGoal(g); adding = false; editing = null
        }
    }

    moving?.let { (g, deposit) ->
        val cur = d.goals.firstOrNull { it.id == g.id } ?: g
        AmountSheet(cur, deposit, onDismiss = { moving = null }) { amount ->
            vm.deposit(cur, if (deposit) amount else -amount); moving = null
        }
    }
}

/** One goal: white card with icon, deadline, progress bar, amounts, "Tercapai" chip and deposit / withdraw buttons. */
@Composable
private fun GoalCard(g: Goal, onEdit: () -> Unit, onDeposit: () -> Unit, onWithdraw: () -> Unit) {
    val frac = g.frac()
    val reached = g.reached()

    CCard(K.Card, padding = PaddingValues(16.dp)) {
        Row(Modifier.fillMaxWidth().pressable(onEdit), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) {
                CatIcon(g.icon.ifBlank { "jar" }, 28.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(g.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    g.deadline?.let { "Tenggat: ${fmt(it, "d MMM yyyy")}" } ?: "Tanpa tenggat",
                    fontSize = 13.sp, fontWeight = FontWeight.Normal, color = K.Muted, maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text("${g.pct()}%", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = if (reached) K.Income else K.Navy)
        }

        Spacer(Modifier.height(14.dp))

        // Progress track
        Box(
            Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(K.Field),
        ) {
            if (frac > 0f) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(if (reached) K.Primary else K.Sun))
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(g.saved.rupiah(), fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = K.Navy)
            Spacer(Modifier.width(6.dp))
            Text("dari ${g.target.rupiah()}", fontSize = 13.sp, fontWeight = FontWeight.Normal, color = K.Muted, modifier = Modifier.weight(1f))
            if (reached) {
                SmallChip("Tercapai", K.IncomeSoft, K.Income)
            }
        }

        Spacer(Modifier.height(14.dp))
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
        Spacer(Modifier.height(10.dp))

        // Actions
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).background(K.Primary).pressable(onDeposit)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("+ Setor", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = K.OnPrimary)
            }
            if (g.saved > 0) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).background(K.Card)
                        .border(1.6.dp, K.Navy, RoundedCornerShape(12.dp)).pressable(onWithdraw)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("− Tarik", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = K.Navy)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                "Ubah ›", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = K.Navy,
                modifier = Modifier.pressable(onEdit).padding(vertical = 4.dp, horizontal = 6.dp),
            )
        }
    }
}

/** Setor / Tarik bottom sheet. */
@Composable
private fun AmountSheet(g: Goal, deposit: Boolean, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    var digits by remember { mutableStateOf("") }
    val amount = digits.toLongOrNull() ?: 0L
    val focus = remember { FocusRequester() }

    Overlay(onDismiss) {
        CatetSheet {
            LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            SheetHeader(if (deposit) "Setor tabungan" else "Tarik tabungan", onDismiss)
            Spacer(Modifier.height(8.dp))

            Column(Modifier.fillMaxWidth()) {
                CCard(K.Card, padding = PaddingValues(14.dp)) {
                    Text(
                        "Target \"${g.name}\" · terkumpul ${g.saved.rupiah()} dari ${g.target.rupiah()}",
                        fontSize = 13.sp, fontWeight = FontWeight.Normal, color = K.Muted,
                    )
                    Spacer(Modifier.height(12.dp))
                    CField(
                        digits, { v -> digits = v.filter { it.isDigit() }.trimStart('0').take(12) },
                        Modifier.focusRequester(focus), hint = "0", keyboard = KeyboardType.Number, prefix = "Rp", big = true,
                        visual = MoneyDigits,
                    )
                    Spacer(Modifier.height(12.dp))

                    // Quick add chips
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QUICK.forEach { (value, label) ->
                            Box(
                                Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(12.dp)).background(K.Field)
                                    .pressable { digits = (amount + value).coerceAtMost(MAX_AMOUNT).toString() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = K.Navy, maxLines = 1)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                    CButton("Simpan", Modifier.weight(1f), enabled = amount > 0) { onConfirm(amount) }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** Add or edit goal sheet. */
@Composable
private fun GoalSheet(goal: Goal?, onDismiss: () -> Unit, onSave: (Goal) -> Unit) {
    var name by remember { mutableStateOf(goal?.name ?: "") }
    var targetDigits by remember { mutableStateOf(goal?.target?.takeIf { it > 0 }?.toString() ?: "") }
    var icon by remember { mutableStateOf(goal?.icon ?: "jar") }
    var toneName by remember { mutableStateOf(goal?.tone ?: Tone.MINT.name) }
    var deadline by remember { mutableStateOf(goal?.deadline) }
    var picking by remember { mutableStateOf(false) }
    val targetValue = targetDigits.toLongOrNull() ?: 0L

    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader(if (goal == null) "Target baru" else "Ubah target", onDismiss)
            Spacer(Modifier.height(12.dp))

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CCard(K.Card, padding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CField(name, { name = it.take(40) }, label = "Nama target", hint = "Contoh: Dana darurat, laptop", sentences = true)
                        CField(
                            targetDigits, { v -> targetDigits = v.filter { it.isDigit() }.trimStart('0').take(12) },
                            label = "Jumlah target", hint = "0", keyboard = KeyboardType.Number, prefix = "Rp", big = true, visual = MoneyDigits,
                        )

                        // Deadline row (same look as CPicker, plus "Hapus")
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(K.Field)
                                .border(1.dp, K.FieldLine, RoundedCornerShape(15.dp))
                                .pressable { picking = true }.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Tenggat waktu", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted)
                                Text(deadline?.let { fmt(it, "d MMMM yyyy") } ?: "Tanpa tenggat", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink)
                            }
                            if (deadline != null) {
                                Text(
                                    "Hapus", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = K.Danger,
                                    modifier = Modifier.pressable { deadline = null }.padding(end = 10.dp),
                                )
                            }
                            Text("Pilih ›", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
                        }

                        // Icon picker
                        Column {
                            Text("Pilih ikon", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = K.Ink2, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp))
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GOAL_ICONS.forEach { key ->
                                    val on = key == icon
                                    Box(
                                        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) K.Sun else K.Field)
                                            .border(if (on) 2.dp else 0.dp, if (on) K.Primary else Color.Transparent, RoundedCornerShape(14.dp))
                                            .pressable { icon = key },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CatIcon(key, 30.dp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Actions
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    COutlineButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                    CButton("Simpan", Modifier.weight(1f), enabled = name.isNotBlank() && targetValue > 0) {
                        onSave(
                            Goal(
                                id = goal?.id ?: 0,
                                name = name.trim(),
                                icon = icon,
                                tone = toneName,
                                target = targetValue,
                                saved = goal?.saved ?: 0,
                                deadline = deadline,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (picking) {
        CalendarCard(deadline ?: System.currentTimeMillis(), onDismiss = { picking = false }, withTime = false) {
            deadline = it; picking = false
        }
    }
}
