package id.catet.app.ui.screens

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.DetectApp
import id.catet.app.data.DetectApps
import id.catet.app.data.Detected
import id.catet.app.data.Detector
import id.catet.app.data.Prefs
import id.catet.app.data.TxnListener
import id.catet.app.data.fmt
import id.catet.app.data.grouped
import id.catet.app.ui.Nav
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CList
import id.catet.app.ui.components.CListRow
import id.catet.app.ui.components.CNote
import id.catet.app.ui.components.CPicker
import id.catet.app.ui.components.CRoundButton
import id.catet.app.ui.components.CSection
import id.catet.app.ui.components.CTitle
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetSheet
import id.catet.app.ui.components.COutlineButton
import id.catet.app.ui.components.HeroBox
import id.catet.app.ui.components.CToggle
import id.catet.app.ui.components.NoteTone
import id.catet.app.ui.components.Overlay
import id.catet.app.ui.components.CDropdown
import id.catet.app.ui.components.DropdownItem
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.SelOpt
import id.catet.app.ui.components.SheetHeader
import id.catet.app.ui.components.accountIcon
import id.catet.app.ui.components.anchor
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.rememberAnchor
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.components.soft
import id.catet.app.ui.theme.K
import id.catet.app.ui.theme.Tone

/** Pastel badge colours for app initials, picked by position so neighbours differ. */
private val badgeTones get() = listOf(K.IncomeSoft to K.OnIncomeSoft, K.DangerSoft to K.OnDangerSoft, K.PrimarySoft to K.OnPrimarySoft)

@Composable
internal fun AppBadge(app: DetectApp?, label: String, size: Int = 38) {
    val i = DetectApps.all.indexOf(app).coerceAtLeast(0) % badgeTones.size
    val (bg, fg) = badgeTones[i]
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.34f).dp)).background(bg), contentAlignment = Alignment.Center) {
        Text(app?.short ?: label.take(2).uppercase(), fontSize = (size * 0.3f).sp, fontWeight = FontWeight.Black, color = fg, maxLines = 1)
    }
}

/** "Deteksi otomatis": switch on, grant notification access, pick which apps and accounts. */
@Composable
fun DetectScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    val ctx = LocalContext.current
    var access by remember { mutableStateOf(Detector.hasAccess(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) access = Detector.hasAccess(ctx) }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    fun openAccess() {
        val detail = if (Build.VERSION.SDK_INT >= 30) Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(ctx, TxnListener::class.java).flattenToString()) else null
        runCatching { ctx.startActivity(detail ?: Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            .onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }
    }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (!access) openAccess() }
    fun turnOn() {
        Prefs.detectOn = true
        val needPost = Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needPost) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS) else if (!access) openAccess()
    }

    val pm = ctx.packageManager
    val installed = remember { DetectApps.all.filter { runCatching { pm.getPackageInfo(it.pkg, 0) }.isSuccess } }
    val others = remember(installed) { DetectApps.all.filter { it !in installed }.map { it.name }.distinct() }
    val on = Prefs.detectOn
    val active = on && access
    val monthStart = id.catet.app.data.cycleStart()
    val month = d.detected.filter { it.time >= monthStart }

    Column(Modifier.fillMaxSize().screenBg(K.Sheet).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { CRoundButton(Icons.Rounded.ChevronLeft, "Kembali", { nav.back() }, size = 44.dp) }
        CTitle("Deteksi otomatis", Modifier.padding(top = 8.dp), subtitle = "Dari notifikasi bank & e-wallet")

        // status and this month's numbers
        CHero(Modifier.padding(top = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(K.HeroBox), contentAlignment = Alignment.Center) {
                    CatIcon("bell", 28.dp, onBlue = true)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Status", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f))
                    Text(
                        when { active -> "Aktif"; on -> "Butuh izin akses"; else -> "Belum dinyalakan" },
                        fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroBox("Terdeteksi bulan ini", "${month.size}", Modifier.weight(1f))
                HeroBox("Disimpan", "${month.count { it.status == 1 }}", Modifier.weight(1f))
            }
        }

        // switch
        CList(Modifier.padding(top = 14.dp)) {
            CListRow(
                "bell", "Baca notifikasi",
                if (active) "Aktif · jadi draf catatan" else "Bank & e-wallet jadi draf catatan",
                divider = false,
                trailing = { CToggle(on) { if (it) turnOn() else Prefs.detectOn = false } },
            )
        }
        if (on && !access) {
            CNote(
                "Kalau tombolnya terkunci: Info aplikasi › ⋮ › Izinkan setelan terbatas.",
                Modifier.padding(top = 14.dp), title = "Nyalakan catet di halaman Akses notifikasi Android", icon = "bell", tone = NoteTone.WARN,
            ) {
                CButton("Buka pengaturan", Modifier.fillMaxWidth()) { openAccess() }
            }
        }

        CSection("Aplikasi dipantau", Modifier.padding(top = 26.dp, bottom = 10.dp))
        if (installed.isEmpty()) {
            CNote("Belum ada aplikasi bank atau e-wallet yang didukung di HP ini.", icon = "bank")
        } else {
            CList {
                installed.forEachIndexed { i, app -> DetectAppRow(d, app, divider = i > 0) }
            }
        }
        if (others.isNotEmpty()) Text(
            "Juga didukung: " + others.joinToString(", "), fontSize = 13.sp, fontWeight = FontWeight.Normal, color = K.Muted,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
        )

        // privacy
        CNote(
            "Diproses di HP saja, tanpa internet. Kode OTP dan promo dilewati, teks notifikasi tidak disimpan.",
            Modifier.padding(top = 14.dp), title = "Data tetap di HP", icon = "shield", tone = NoteTone.GOOD,
        )
        Spacer(Modifier.height(120.dp))
    }
}

@Composable
private fun DetectAppRow(d: AppData, app: DetectApp, divider: Boolean) {
    var enabled by remember { mutableStateOf(Prefs.detectEnabled(app.pkg)) }
    var accId by remember { mutableLongStateOf(Prefs.detectAccount(app.pkg)) }
    var menu by remember { mutableStateOf(false) }
    val anchor = rememberAnchor()
    val acc = d.account(accId)
    Column {
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            AppBadge(app, app.name, 36)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).anchor(anchor).let { if (enabled) it.pressable { menu = true } else it }) {
                Text(app.name, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = K.Ink, maxLines = 1)
                Text(
                    if (!enabled) "Tidak dipantau" else "→ " + (acc?.name ?: "Tebak otomatis") + "  ›",
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (enabled) K.Navy else K.Muted, maxLines = 1,
                )
            }
            CToggle(enabled) { enabled = it; Prefs.setDetectEnabled(app.pkg, it) }
        }
    }
    if (menu) {
        CDropdown(anchor.rect, onDismiss = { menu = false }, title = "Masuk ke akun") {
            DropdownItem("Tebak otomatis", Tone.PEACH, accId == 0L, { accId = 0L; Prefs.setDetectAccount(app.pkg, 0L); menu = false }, icon = "wallet")
            d.accounts.forEach { a ->
                DropdownItem(a.name, Tone.of(a.tone), accId == a.id, { accId = a.id; Prefs.setDetectAccount(app.pkg, a.id); menu = false }, icon = accountIcon(a))
            }
        }
    }
}

/** Waiting detections: check category and account, then save or skip. The first one is open for editing. */
@Composable
fun DetectReviewSheet(d: AppData, vm: AppViewModel, onDismiss: () -> Unit) {
    val items = d.pendingDetected
    var open by remember { mutableLongStateOf(items.firstOrNull()?.id ?: 0L) }
    val cat = remember { mutableStateMapOf<Long, Long?>() }
    val acc = remember { mutableStateMapOf<Long, Long>() }
    fun catOf(x: Detected) = if (cat.containsKey(x.id)) cat[x.id] else x.categoryId
    fun accOf(x: Detected) = acc[x.id] ?: x.accountId
    if (items.isEmpty()) { androidx.compose.runtime.LaunchedEffect(Unit) { onDismiss() }; return }
    if (items.none { it.id == open }) open = items.first().id

    Overlay(onDismiss) {
        CatetSheet {
            SheetHeader("Tinjau deteksi", onDismiss, size = 21)
            Text("Periksa kategori dan akun, lalu simpan.", fontSize = 13.sp, color = K.Muted)
            Column(
                Modifier.padding(top = 12.dp).heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items.forEach { x ->
                    val expanded = x.id == open
                    val app = DetectApps.of(x.pkg)
                    val twin = d.allTxns.firstOrNull { it.amount == x.amount && it.kind == x.kind && kotlin.math.abs(it.time - x.time) < 2 * 86_400_000L }
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        Modifier.fillMaxWidth().soft(shape).clip(shape).background(K.Card)
                            .border(if (expanded) 1.6.dp else 0.dp, if (expanded) K.Primary else Color.Transparent, shape)
                            .pressable { open = x.id }.padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppBadge(app, x.app, 34)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(x.merchant, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${x.app} · ${whenText(x.time)}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = K.Muted, maxLines = 1)
                            }
                            Text(
                                (if (x.kind == "in") "+" else "−") + x.amount.grouped(), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                                color = if (x.kind == "in") K.Income else K.Ink, maxLines = 1,
                            )
                        }
                        if (twin != null) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = K.Danger, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "Mirip catatan \"${twin.merchant.ifBlank { d.category(twin.categoryId)?.name ?: "tanpa nama" }}\" ${fmt(twin.time, "d MMM")}",
                                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = K.Danger, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (expanded) {
                            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CPicker(
                                    "Kategori", d.categories.filter { it.kind == x.kind }.map { SelOpt(it.id.toString(), it.name, icon = it.icon) },
                                    catOf(x)?.toString() ?: "", title = "Pilih kategori",
                                ) { cat[x.id] = it.toLongOrNull() }
                                CPicker(
                                    "Akun", d.accounts.map { SelOpt(it.id.toString(), it.name, icon = accountIcon(it)) },
                                    accOf(x).toString(), title = "Pilih akun",
                                ) { acc[x.id] = it.toLong() }
                            }
                            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SmallButton("Lewati", K.Field, K.Navy, Modifier.weight(1f)) { vm.skipDetected(listOf(x.id)) }
                                SmallButton("Simpan", K.Primary, K.OnPrimary, Modifier.weight(1.4f)) { vm.saveDetected(x, catOf(x), accOf(x)) }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                COutlineButton("Lewati semua", Modifier.weight(1f)) { vm.skipDetected(items.map { it.id }); onDismiss() }
                CButton(if (items.size > 1) "Simpan semua (${items.size})" else "Simpan", Modifier.weight(1.3f)) {
                    items.forEach { vm.saveDetected(it, catOf(it), accOf(it)) }; onDismiss()
                }
            }
        }
    }
}

@Composable
private fun SmallButton(label: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(42.dp).clip(RoundedCornerShape(14.dp)).background(bg).pressable(onClick), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

/** "hari ini 08.12", "kemarin 19.40", or "21 Nov 10.05". */
internal fun whenText(t: Long): String {
    val day = 86_400_000L
    val today = id.catet.app.data.startOfDay()
    return when {
        t >= today -> "hari ini " + fmt(t, "HH.mm")
        t >= today - day -> "kemarin " + fmt(t, "HH.mm")
        else -> fmt(t, "d MMM HH.mm")
    }
}
