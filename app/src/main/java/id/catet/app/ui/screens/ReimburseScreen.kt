package id.catet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import id.catet.app.data.Txn
import id.catet.app.data.grouped
import id.catet.app.ui.Nav
import id.catet.app.ui.R
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CRoundButton
import id.catet.app.ui.components.CTitle
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.HeroBox
import id.catet.app.ui.components.CSegmented
import id.catet.app.ui.components.Money
import id.catet.app.ui.components.RecordDetailCard
import id.catet.app.ui.components.RecordTimeline
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.theme.K

/**
 * Reimburse: blue hero summary (still waiting vs already paid back), a Menunggu / Sudah diganti segment,
 * then the records as a timeline. Opening a record shows the detail sheet where it can be marked as paid back.
 */
@Composable
fun ReimburseScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<Txn?>(null) }
    val waiting = d.toReimburse
    val done = d.reimbursed
    val list = if (tab == 0) waiting else done

    Column(Modifier.fillMaxSize().screenBg(K.Sheet)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CRoundButton(Icons.Rounded.ChevronLeft, "Kembali", { nav.back() }, size = 46.dp)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            CTitle("Reimburse", Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp), subtitle = "Pengeluaran yang akan diganti")
            Spacer(Modifier.height(14.dp))

            CHero(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Belum diganti", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f))
                        Spacer(Modifier.height(2.dp))
                        Money(waiting.sumOf { it.amount }, 38.sp, color = Color.White)
                        Text("${waiting.size} catatan menunggu", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), maxLines = 1)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(52.dp).clip(CircleShape).background(K.HeroBox), contentAlignment = Alignment.Center) {
                        CatIcon("reimburse", 34.dp, onBlue = true)
                    }
                }
                Spacer(Modifier.height(14.dp))
                HeroBox("Sudah diganti · ${done.size} catatan", "Rp" + done.sumOf { it.amount }.grouped(), Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(14.dp))
            CSegmented(listOf("Menunggu", "Sudah diganti"), tab, { tab = it }, Modifier.padding(horizontal = 20.dp).fillMaxWidth(), fill = true)
            Spacer(Modifier.height(16.dp))

            if (list.isEmpty()) {
                if (tab == 0) ReimburseEmpty("Belum ada reimburse", "Pilih Reimburse di menu ⋯ saat mencatat pengeluaran yang akan diganti kantor atau teman.")
                else ReimburseEmpty("Belum ada yang diganti", "Catatan yang sudah diganti akan pindah ke sini.")
            } else {
                if (tab == 0) {
                    Text(
                        "Ketuk catatan untuk menandainya sudah diganti.", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = K.Muted,
                        modifier = Modifier.padding(start = 24.dp, end = 20.dp, bottom = 10.dp),
                    )
                }
                Column(Modifier.padding(horizontal = 20.dp)) {
                    RecordTimeline(d, list, onOpen = { open = it }, withYear = true)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(100.dp))
        }
    }

    open?.let { t ->
        val cur = d.allTxns.firstOrNull { it.id == t.id } ?: t
        RecordDetailCard(
            d, cur, onDismiss = { open = null }, onEdit = { open = null; nav.go(R.add(cur.id)) },
            onDelete = { vm.deleteTxn(cur); open = null }, onStar = { vm.toggleStar(cur) }, onReimburse = { vm.setReimburse(cur, it) },
        )
    }
}

/** Empty state on a white card: two-tone sticker, bold title, muted hint (no mascot). */
@Composable
private fun ReimburseEmpty(title: String, text: String) {
    Column(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(K.Card).padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CatIcon("reimburse", 52.dp)
        Spacer(Modifier.height(10.dp))
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = K.Ink)
        Spacer(Modifier.height(4.dp))
        Text(text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = K.Muted, textAlign = TextAlign.Center)
    }
}
