package id.catet.app.ui.screens

import id.catet.app.ui.components.*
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.Category
import id.catet.app.ui.Nav
import id.catet.app.ui.R
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CGroupLabel
import id.catet.app.ui.components.CList
import id.catet.app.ui.components.CListRow
import id.catet.app.ui.components.CRoundButton
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetSheet
import id.catet.app.ui.components.CreamButton
import id.catet.app.ui.components.DangerOutlineButton
import id.catet.app.ui.components.MeowSegmented
import id.catet.app.ui.components.Overlay
import id.catet.app.ui.components.RedButton
import id.catet.app.ui.components.pressable
import id.catet.app.ui.theme.K

/**
 * Category management (R89): back + round "+", big title, Pengeluaran / Pemasukan segmented,
 * a yellow count card, then the main categories in a cream list. Tapping one opens a sheet with
 * its subcategories, "Tambah subkategori", Hapus and Ubah.
 */
@Composable
fun CategoriesScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openId by remember { mutableStateOf<Long?>(null) }
    val kind = if (tab == 0) "out" else "in"
    val mains = d.topCategories(kind).sortedBy { it.sortOrder }
    val subCount = mains.sumOf { d.subsOf(it.id).size }
    val kindLabel = if (kind == "out") "pengeluaran" else "pemasukan"

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CRoundButton(Icons.Rounded.ChevronLeft, "Kembali", { nav.back() }, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Text("Kategori", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, modifier = Modifier.weight(1f))
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(K.Green).pressable("Tambah kategori") { nav.go(R.categoryAdd(kind)) },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, null, tint = K.OnGreen, modifier = Modifier.size(24.dp)) }
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        ) {
            // Masuk first, as on every screen; tab 0 is still "out"
            MeowSegmented(listOf("Pemasukan", "Pengeluaran"), if (tab == 0) 1 else 0, { tab = if (it == 0) 1 else 0 }, Modifier.fillMaxWidth(), fill = true)

            // most used main categories (by number of records), as a quick grid
            val used = remember(d.allTxns, kind) {
                d.allTxns.filter { it.kind == kind }.groupingBy { d.rootOf(it.categoryId)?.id }.eachCount()
            }
            val top = mains.filter { (used[it.id] ?: 0) > 0 }.sortedByDescending { used[it.id] ?: 0 }.take(4)
            if (top.isNotEmpty()) {
                CSection("Sering dipakai", Modifier.padding(top = 22.dp, bottom = 10.dp))
                CMenuGrid(top.map { c -> GridItem(c.icon, c.name) { openId = c.id } }, bg = K.Card)
            }

            Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp, start = 2.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("SEMUA KATEGORI", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, letterSpacing = 0.5.sp, modifier = Modifier.weight(1f))
                Text("${mains.size} utama · $subCount sub", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = K.Muted)
            }
            if (mains.isEmpty()) {
                Text(
                    "Belum ada kategori $kindLabel. Ketuk tombol + untuk menambah.",
                    fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = K.Muted,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(K.Card)
                        .pressable { nav.go(R.categoryAdd(kind)) }.padding(16.dp),
                )
            } else {
                CList {
                    mains.forEachIndexed { i, c ->
                        val subs = d.subsOf(c.id)
                        CListRow(
                            c.icon, c.name, if (subs.isNotEmpty()) subs.joinToString(", ") { it.name } else "Belum ada subkategori",
                            divider = i > 0, onClick = { openId = c.id },
                        )
                    }
                }
            }
        }
    }

    openId?.let { id -> d.category(id) }?.let { main ->
        CategorySheet(
            d, main,
            onDismiss = { openId = null },
            onOpenSub = { sub -> openId = null; nav.go(R.categoryAdd(main.kind, sub.id, main.id)) },
            onAddSub = { openId = null; nav.go(R.categoryAdd(main.kind, 0, main.id)) },
            onEdit = { openId = null; nav.go(R.categoryAdd(main.kind, main.id, 0)) },
            onDelete = { vm.deleteCategory(main); openId = null },
        )
    }
}

/** Bottom sheet: the main category, its subcategories, "Tambah subkategori", then Hapus (with confirm) / Ubah. */
@Composable
private fun CategorySheet(
    d: AppData, main: Category, onDismiss: () -> Unit, onOpenSub: (Category) -> Unit, onAddSub: () -> Unit,
    onEdit: () -> Unit, onDelete: () -> Unit,
) {
    var confirm by remember(main.id) { mutableStateOf(false) }
    val subs = d.subsOf(main.id)
    Overlay(onDismiss) {
        CatetSheet {
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(K.Sun), contentAlignment = Alignment.Center) { CatIcon(main.icon, 34.dp) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(main.name, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        (if (main.kind == "in") "Pemasukan" else "Pengeluaran") + " · ${subs.size} subkategori",
                        fontSize = 13.sp, fontWeight = FontWeight.Medium, color = K.Muted, maxLines = 1,
                    )
                }
                Spacer(Modifier.width(10.dp))
                CRoundButton(Icons.Rounded.Close, "Tutup", onDismiss, size = 34.dp)
            }
            Spacer(Modifier.height(18.dp))
            if (confirm) {
                CCard(K.Pink, radius = 22.dp, padding = PaddingValues(16.dp)) {
                    Text(
                        "Hapus \"${main.name}\" beserta subkategorinya? Catatan lama tetap ada sebagai Tanpa kategori.",
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = K.Ink, lineHeight = 21.sp,
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CreamButton("Batal", Modifier.weight(1f)) { confirm = false }
                    DangerOutlineButton("Hapus", Modifier.weight(1f), filled = true, onClick = onDelete)
                }
            } else {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    CGroupLabel("Subkategori")
                    Spacer(Modifier.height(8.dp))
                    CList {
                        subs.forEachIndexed { i, sub ->
                            CListRow(sub.icon, sub.name, divider = i > 0, onClick = { onOpenSub(sub) })
                        }
                        AddSubRow(divider = subs.isNotEmpty(), onClick = onAddSub)
                    }
                    Spacer(Modifier.height(18.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DangerOutlineButton("Hapus", Modifier.weight(1f)) { confirm = true }
                    RedButton("Ubah", Modifier.weight(1f), onClick = onEdit)
                }
            }
        }
    }
}

/** Last row of the subcategory list: round "+" and a green label. */
@Composable
private fun AddSubRow(divider: Boolean, onClick: () -> Unit) {
    Column {
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
        Row(
            Modifier.fillMaxWidth().height(62.dp).pressable(onClick),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(K.Wash), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, null, tint = K.Navy, modifier = Modifier.size(22.dp))
            }
            Text("Tambah subkategori", fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy, maxLines = 1)
        }
    }
}
