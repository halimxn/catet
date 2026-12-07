package id.catet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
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
import id.catet.app.ui.components.RecordDetailCard
import id.catet.app.ui.components.RecordTimeline
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.theme.K

/**
 * Bookmark: blue hero summary (how many records, their Keluar | Masuk totals), then the starred records as a
 * timeline. Opening a record shows the detail sheet where the star can be removed.
 */
@Composable
fun BookmarksScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    var open by remember { mutableStateOf<Txn?>(null) }
    val list = d.starred
    val out = list.filter { it.kind == "out" }.sumOf { it.amount }
    val inn = list.filter { it.kind == "in" }.sumOf { it.amount }

    Column(Modifier.fillMaxSize().screenBg(K.Sheet)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CRoundButton(Icons.Rounded.ChevronLeft, "Kembali", { nav.back() }, size = 46.dp)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            CTitle("Bookmark", Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp), subtitle = "Catatan yang kamu tandai")
            Spacer(Modifier.height(14.dp))

            CHero(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tersimpan", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            buildAnnotatedString {
                                append("${list.size}")
                                withStyle(SpanStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold)) { append(" catatan") }
                            },
                            fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(52.dp).clip(CircleShape).background(K.HeroBox), contentAlignment = Alignment.Center) {
                        CatIcon("bookmark", 34.dp, onBlue = true)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroBox("Keluar", "Rp" + out.grouped(), Modifier.weight(1f))
                    HeroBox("Masuk", "Rp" + inn.grouped(), Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(14.dp))

            if (list.isEmpty()) {
                Column(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(K.Card)
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CatIcon("bookmark", 52.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("Belum ada bookmark", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Ketuk ikon bintang di detail catatan untuk menyimpannya di sini.", fontSize = 13.sp, lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium, color = K.Muted, textAlign = TextAlign.Center,
                    )
                }
            } else {
                Text(
                    "Ketuk catatan lalu bintang untuk melepas bookmark.", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = K.Muted,
                    modifier = Modifier.padding(start = 24.dp, end = 20.dp, bottom = 10.dp),
                )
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
