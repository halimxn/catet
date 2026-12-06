package id.catet.app.ui.screens

import id.catet.app.ui.components.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DriveFolderUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.catet.app.data.AppData
import id.catet.app.data.AppViewModel
import id.catet.app.data.AutoBackup
import id.catet.app.data.Cloud
import id.catet.app.data.Sync
import id.catet.app.data.Prefs
import id.catet.app.data.Reminder
import id.catet.app.data.Txn
import id.catet.app.data.dayOfMonth
import id.catet.app.data.fmt
import id.catet.app.data.monthKey
import id.catet.app.data.rupiah
import id.catet.app.ui.Nav
import id.catet.app.ui.R
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CGroupLabel
import id.catet.app.ui.components.CList
import id.catet.app.ui.components.CListRow
import id.catet.app.ui.components.CSection
import id.catet.app.ui.components.CTitle
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetLogo
import id.catet.app.ui.components.CreamButton
import id.catet.app.ui.components.FloatingCard
import id.catet.app.ui.components.MeowToggle
import id.catet.app.ui.components.Overlay
import id.catet.app.ui.components.RecordTile
import id.catet.app.ui.components.RedButton
import id.catet.app.ui.components.RedFirst
import id.catet.app.ui.components.SheetCard
import id.catet.app.ui.components.TimePickerCard
import id.catet.app.ui.components.pressable
import id.catet.app.ui.theme.K
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class BackupStatus(val ok: Boolean, val title: String, val message: String)

/**
 * "Saya" tab: catet logo, title, the yellow backup card (Pulihkan / Cadangkan), the "Kelola" list
 * (buku kas, kategori, berulang, reimburse, bookmark, tabungan, anggaran) and every setting grouped
 * under "Pengaturan".
 */
@Composable
fun SettingsScreen(d: AppData, vm: AppViewModel, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var about by remember { mutableStateOf(false) }
    var style by remember { mutableStateOf(false) }
    var widgets by remember { mutableStateOf(false) }
    var payday by remember { mutableStateOf(false) }
    var budget by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<BackupStatus?>(null) }
    var pinMode by remember { mutableStateOf<PinMode?>(null) }
    var notifDenied by remember { mutableStateOf(false) }
    var confirmWipe by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    fun syncNow(showResult: Boolean) {
        if (syncing) return
        syncing = true
        scope.launch {
            val error = AutoBackup.writeNow(ctx)
            syncing = false
            if (showResult) status = if (error == null) {
                BackupStatus(true, "Cadangan otomatis aktif", "Data tersimpan di file pilihanmu dan diperbarui otomatis setiap kali catet ditutup.")
            } else {
                BackupStatus(false, "Cadangan gagal", "Gagal: $error")
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch {
            status = try {
                vm.exportTo(uri)
                BackupStatus(true, "Cadangan tersimpan", "Semua data sudah tersimpan di file. Simpan juga salinannya di Google Drive agar aman.")
            } catch (e: Exception) {
                BackupStatus(false, "Cadangan gagal", e.message ?: "File tidak bisa ditulis.")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            status = try {
                vm.importFrom(uri)
                BackupStatus(true, "Data dipulihkan", "Semua data sekarang berasal dari file cadangan.")
            } catch (e: Exception) {
                BackupStatus(false, "Gagal memulihkan", e.message ?: "File cadangan tidak valid.")
            }
        }
    }
    val syncLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            try {
                AutoBackup.choose(ctx, uri)
                syncNow(showResult = true)
            } catch (e: Exception) {
                status = BackupStatus(false, "File tidak bisa dipakai", "Lokasi ini tidak mengizinkan akses tetap. Pilih Google Drive atau folder lain.")
            }
        }
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) scope.launch {
            status = try {
                AutoBackup.exportCsv(ctx, uri)
                BackupStatus(true, "CSV tersimpan", "Buka file ini di Excel atau Google Sheets.")
            } catch (e: Exception) {
                BackupStatus(false, "Ekspor gagal", e.message ?: "File tidak bisa ditulis.")
            }
        }
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) Reminder.schedule(ctx, Prefs.reminderHour, Prefs.reminderMinute) else { Reminder.cancel(ctx); notifDenied = true }
    }

    fun pickSyncFile() { AppLock.allowLeave(); syncLauncher.launch("catet-cadangan-otomatis.json") }
    fun backupToFile() { AppLock.allowLeave(); exportLauncher.launch("catet-backup-${fmt(System.currentTimeMillis(), "yyyyMMdd")}.json") }
    fun setAutoBackup(on: Boolean) {
        when {
            !on -> Prefs.autoBackup = false
            Prefs.autoBackupUri.isEmpty() -> pickSyncFile()
            else -> { Prefs.autoBackup = true; syncNow(showResult = false) }
        }
    }
    fun setReminder(on: Boolean) {
        when {
            !on -> Reminder.cancel(ctx)
            Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            !NotificationManagerCompat.from(ctx).areNotificationsEnabled() -> notifDenied = true
            else -> Reminder.schedule(ctx, Prefs.reminderHour, Prefs.reminderMinute)
        }
    }
    fun pickTime() {
        showTimePicker = true
    }

    val time = "%02d.%02d".format(Prefs.reminderHour, Prefs.reminderMinute)
    val syncUri = Prefs.autoBackupUri
    val fileName by produceState<String?>(null, syncUri) { value = if (syncUri.isEmpty()) null else displayName(ctx, syncUri) }
    val syncFailed = Prefs.backupError.isNotEmpty() && !syncing
    val syncStatus = when {
        syncing -> "Memperbarui…"
        Prefs.backupError.isNotEmpty() -> "Gagal: ${Prefs.backupError}"
        Prefs.lastBackupAt > 0 -> "Diperbarui ${fmt(Prefs.lastBackupAt, "d MMM, HH.mm")}"
        else -> "Belum pernah diperbarui"
    }
    val autoOn = Prefs.autoBackup && syncUri.isNotEmpty()

    // live counts for the "Kelola" list
    val thisMonth = monthKey()
    val today = dayOfMonth()
    val waitingBills = d.bills.count { it.paidMonthKey != thisMonth && it.dueDay <= today }
    val reimburseLeft = d.toReimburse.sumOf { it.amount }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(Modifier.clip(RoundedCornerShape(12.dp)).pressable { about = true }, verticalAlignment = Alignment.CenterVertically) {
            CatetLogo(34.dp)
            Spacer(Modifier.width(8.dp))
            Text("catet", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = K.Navy)
        }
        Spacer(Modifier.height(18.dp))
        CTitle("Saya", subtitle = "Kelola buku kas, kategori, dan cadangan")
        Spacer(Modifier.height(16.dp))

        // backup card
        CHero(blob = false, dot = true, padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(K.HeroBox), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) { CatIcon("ledger", 24.dp) }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    val title = when {
                        !autoOn -> "Cadangan otomatis mati"
                        syncFailed -> "Cadangan otomatis gagal"
                        else -> "Cadangan otomatis aktif"
                    }
                    val sub = when {
                        !autoOn -> "Cadangkan ke file agar data aman"
                        syncing -> "Memperbarui…"
                        syncFailed -> "Gagal: ${Prefs.backupError}"
                        Prefs.lastBackupAt > 0 -> "Terakhir ${fmt(Prefs.lastBackupAt, "EEEE, d MMM · HH.mm")}"
                        else -> "Belum pernah dicadangkan"
                    }
                    Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        sub, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = if (syncFailed && autoOn) K.Sun else Color.White,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(15.dp)).border(1.6.dp, Color.White, RoundedCornerShape(15.dp)).pressable { confirmRestore = true },
                    contentAlignment = Alignment.Center,
                ) { Text("Pulihkan", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
                Box(
                    Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(15.dp)).background(K.Sun).pressable { if (autoOn) syncNow(showResult = true) else backupToFile() },
                    contentAlignment = Alignment.Center,
                ) { Text("Cadangkan", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0B4F8A)) }
            }
        }

        // manage
        Spacer(Modifier.height(24.dp))
        CSection("Kelola")
        Spacer(Modifier.height(10.dp))
        // Kelola as a menu grid (reference: 4 per row); live counts moved into each screen
        CMenuGrid(
            listOf(
                GridItem("ledger", "Buku kas") { nav.go(R.LEDGERS) },
                GridItem("category", "Kategori") { nav.go(R.CATEGORIES) },
                GridItem("recurring", "Berulang") { nav.go(R.RECURRING) },
                GridItem("budget", "Anggaran") { budget = true },
                GridItem("reimburse", "Reimburse") { nav.go(R.REIMBURSE) },
                GridItem("bookmark", "Bookmark") { nav.go(R.BOOKMARKS) },
                GridItem("jar", "Target") { nav.go(R.GOALS) },
                GridItem("card", "Utang") { nav.go(R.DEBTS) },
                GridItem("charity", "Zakat") { nav.go(R.ZAKAT) },
                GridItem("phone", "Deteksi") { nav.go(R.DETECT) },
                GridItem("salary", "Pencapaian") { nav.go(R.ACHIEVE) },
                GridItem("report", "Widget") { widgets = true },
            ),
        )
        if (waitingBills > 0 || reimburseLeft > 0) Text(
            listOfNotNull(
                "$waitingBills tagihan menunggu".takeIf { waitingBills > 0 },
                "${reimburseLeft.rupiah()} reimburse belum kembali".takeIf { reimburseLeft > 0 },
            ).joinToString(" · "),
            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = K.Muted, modifier = Modifier.padding(top = 8.dp, start = 4.dp),
        )

        // settings
        Spacer(Modifier.height(24.dp))
        CSection("Pengaturan")

        if (Cloud.enabled && Cloud.signedIn) SetGroup("Akun") {
            SetRow(
                Icons.Rounded.AccountCircle, Cloud.email, syncStatus(), divider = false,
                subtitleColor = if (Sync.error.isNotEmpty()) K.Danger else K.Muted,
            )
            SetRow(Icons.Rounded.Sync, "Sinkron sekarang", "Kirim perubahan dan ambil data dari perangkat lain", onClick = { scope.launch { Sync.now(ctx) } })
            SetRow(Icons.AutoMirrored.Rounded.Logout, "Keluar", "Data tetap di akun, HP ini dikosongkan", onClick = { confirmLogout = true })
        }

        SetGroup("Keamanan & pengingat") {
            SetRow(
                Icons.Rounded.Lock, "Kunci PIN",
                if (AppLock.enabled) "PIN diminta saat membuka catet" else "Minta PIN saat membuka catet",
                divider = false, onClick = { pinMode = if (AppLock.enabled) PinMode.DISABLE else PinMode.SET },
                trailing = { MeowToggle(AppLock.enabled) { pinMode = if (it) PinMode.SET else PinMode.DISABLE } },
            )
            if (AppLock.enabled) {
                SetRow(Icons.Rounded.Key, "Ganti PIN", "Masukkan PIN saat ini, lalu PIN baru", onClick = { pinMode = PinMode.CHANGE })
            }
            SetRow(
                Icons.Rounded.NotificationsActive, "Pengingat harian",
                if (Prefs.reminder) "Setiap hari pukul $time" else "Ingatkan mencatat tiap hari",
                onClick = { setReminder(!Prefs.reminder) },
                trailing = { MeowToggle(Prefs.reminder) { setReminder(it) } },
            )
            SetRow(Icons.Rounded.Schedule, "Jam pengingat", "Pukul $time", onClick = { pickTime() })
        }

        SetGroup("Bulan & gajian") {
            SetRow(
                Icons.Rounded.Event, "Tanggal gajian",
                if (id.catet.app.data.Cycle.day == 1) "Tanggal 1 · bulan kalender biasa"
                else "Tanggal ${id.catet.app.data.Cycle.day} · bulan ini ${id.catet.app.data.cycleRange(id.catet.app.data.cycleStart())}",
                divider = false, onClick = { payday = true },
            )
        }

        SetGroup("Tampilan") {
            // theme: light, dark ("senja redup") or follow the phone, plus dark at night
            Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                Text("Tema", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                Text(
                    when (Prefs.theme) { "dark" -> "Gelap, nyaman untuk malam"; "light" -> "Terang"; else -> "Mengikuti pengaturan HP" },
                    fontSize = 13.sp, fontWeight = FontWeight.Medium, color = K.Muted,
                )
                val modes = listOf("light", "dark", "system")
                id.catet.app.ui.components.MeowSegmented(
                    listOf("Terang", "Gelap", "Sistem"), modes.indexOf(Prefs.theme).coerceAtLeast(0), { Prefs.theme = modes[it] },
                    Modifier.padding(top = 10.dp).fillMaxWidth(), fill = true, fontSize = 14.sp,
                )
            }
            SetRow(
                Icons.Rounded.DarkMode, "Gelap otomatis malam", "Pukul 18.00 – 06.00",
                onClick = { Prefs.autoNight = !Prefs.autoNight },
                trailing = { MeowToggle(Prefs.autoNight) { Prefs.autoNight = it } },
            )
            SetRow(Icons.Rounded.Palette, "Gaya tampilan catatan", "Atur tampilan daftar catatan", onClick = { style = true })
            SetRow(
                Icons.Rounded.VisibilityOff, "Sembunyikan nominal", "Ganti angka dengan titik-titik",
                onClick = { Prefs.hideAmounts = !Prefs.hideAmounts },
                trailing = { MeowToggle(Prefs.hideAmounts) { Prefs.hideAmounts = it } },
            )
            SetRow(
                Icons.Rounded.Vibration, "Getar keyboard", "Getar saat mengetik angka",
                onClick = { Prefs.haptics = !Prefs.haptics },
                trailing = { MeowToggle(Prefs.haptics) { Prefs.haptics = it } },
            )
        }

        SetGroup("Cadangan") {
            SetRow(
                Icons.Rounded.CloudSync, "Cadangan otomatis",
                "File cadangan diperbarui tiap catet ditutup", onClick = { setAutoBackup(!Prefs.autoBackup) },
                trailing = { MeowToggle(Prefs.autoBackup) { setAutoBackup(it) } },
            )
            if (syncUri.isEmpty()) {
                SetRow(
                    Icons.Rounded.DriveFolderUpload, "Pilih file cadangan",
                    "Pilih Google Drive atau folder", onClick = { pickSyncFile() },
                )
            } else {
                SetRow(
                    Icons.Rounded.Sync, "Perbarui cadangan sekarang", syncStatus,
                    subtitleColor = if (syncFailed) K.Danger else K.Muted,
                    onClick = { syncNow(showResult = false) },
                )
                SetRow(
                    Icons.Rounded.FolderOpen, "Ganti file",
                    fileName?.let { "Sekarang: $it" } ?: "Pilih lokasi atau akun Google lain", onClick = { pickSyncFile() },
                )
                SetRow(
                    Icons.Rounded.CloudOff, "Matikan", "Hentikan, file tidak dihapus",
                    onClick = { AutoBackup.forget(ctx) },
                )
            }
            SetRow(
                Icons.Rounded.CloudUpload, "Buat cadangan", "Simpan semua data ke satu file",
                onClick = { backupToFile() },
            )
            SetRow(
                Icons.Rounded.CloudDownload, "Pulihkan cadangan", "Ganti data dengan isi cadangan",
                onClick = { confirmRestore = true },
            )
            SetRow(
                Icons.Rounded.PhoneAndroid, "Cadangan Android (Google)",
                "Ikut Cadangan Google di HP",
            )
        }

        SetGroup("Data") {
            SetRow(
                Icons.Rounded.TableChart, "Ekspor ke CSV (Excel)", "Untuk Excel atau Google Sheets",
                divider = false,
                onClick = { AppLock.allowLeave(); csvLauncher.launch("catet-catatan-${fmt(System.currentTimeMillis(), "yyyyMMdd")}.csv") },
            )
            SetRow(
                Icons.Rounded.DeleteForever, "Hapus semua data", if (Cloud.signedIn) "Hapus semua data di HP ini dan di akun" else "Hapus semua data di HP ini",
                titleColor = K.Danger, iconTint = K.Danger, onClick = { confirmWipe = true },
            )
        }

        SetGroup("Tentang") {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 62.dp).pressable { about = true }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                CatetLogo(32.dp)
                Column(Modifier.weight(1f)) {
                    // version straight from the installed package, so it never goes stale
                    val vctx = androidx.compose.ui.platform.LocalContext.current
                    val version = remember { runCatching { vctx.packageManager.getPackageInfo(vctx.packageName, 0).versionName }.getOrNull() ?: "" }
                    Text("catet $version".trim(), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                    Text("Gratis, tanpa iklan. Data tersimpan di HP.", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = K.Muted)
                }
            }
        }
        // room for the bottom tab bar
        Spacer(Modifier.height(100.dp))
    }

    if (about) {
        Overlay({ about = false }) {
            FloatingCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CatetLogo(30.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Tentang catet", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink)
                }
                Spacer(Modifier.height(8.dp))
                DialogText(
                    if (Cloud.enabled) "catet mencatat keuanganmu tanpa iklan. Data tersimpan di HP ini dan di akunmu, jadi sama di HP, tablet, dan web."
                    else "catet mencatat keuanganmu tanpa perlu mendaftar dan tanpa iklan. Semua data tersimpan di HP ini; aktifkan cadangan otomatis atau buat cadangan agar aman.",
                )
                Spacer(Modifier.height(16.dp))
                RedButton("Oke", Modifier.fillMaxWidth()) { about = false }
            }
        }
    }

    if (style) RecordStyleSheet(d) { style = false }
    if (payday) PaydaySheet { payday = false }
    if (widgets) WidgetSheet { widgets = false }

    if (budget) BudgetSheet(d, vm) { budget = false }

    pinMode?.let { mode -> PinSheet(mode, onDismiss = { pinMode = null }, onDone = { pinMode = null }) }

    if (confirmRestore) {
        Overlay({ confirmRestore = false }) {
            FloatingCard {
                RedFirst("Pulihkan cadangan", 20.sp)
                Spacer(Modifier.height(8.dp))
                DialogText(if (Cloud.signedIn) "Semua data sekarang akan diganti isi cadangan, di HP ini dan di akun ${Cloud.email} (ikut berubah di perangkat lain). Lanjutkan?" else "Semua data sekarang akan diganti. Lanjutkan?")
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CreamButton("Batal", Modifier.weight(1f)) { confirmRestore = false }
                    RedButton("Pulihkan", Modifier.weight(1f)) {
                        confirmRestore = false
                        AppLock.allowLeave()
                        importLauncher.launch(arrayOf("application/json", "*/*"))
                    }
                }
            }
        }
    }

    if (notifDenied) {
        Overlay({ notifDenied = false }) {
            FloatingCard {
                RedFirst("Notifikasi mati", 20.sp)
                Spacer(Modifier.height(8.dp))
                DialogText("Pengingat harian butuh izin notifikasi. Izinkan notifikasi catet di pengaturan HP, lalu nyalakan lagi pengingatnya.")
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CreamButton("Nanti", Modifier.weight(1f)) { notifDenied = false }
                    RedButton("Buka pengaturan", Modifier.weight(1f)) {
                        notifDenied = false
                        AppLock.allowLeave()
                        try {
                            ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
    }

    if (confirmWipe) {
        var typed by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        Overlay({ if (!busy) confirmWipe = false }) {
            FloatingCard {
                RedFirst("Hapus semua data", 20.sp)
                Spacer(Modifier.height(8.dp))
                DialogText("Semua catatan, akun, anggaran, target tabungan, tagihan, investasi, utang, dan buku kas akan dihapus" + (if (Cloud.signedIn) ", di HP ini dan di akun ${Cloud.email}" else "") + ". Ini tidak bisa dibatalkan, jadi buat cadangan dulu bila perlu.")
                Spacer(Modifier.height(12.dp))
                Text("Ketik HAPUS untuk melanjutkan", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = K.Ink)
                Spacer(Modifier.height(8.dp))
                BasicTextField(
                    value = typed,
                    onValueChange = { typed = it.take(10) },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = K.Ink),
                    cursorBrush = SolidColor(K.Green),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(K.Field).padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            if (typed.isEmpty()) Text("HAPUS", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = K.Muted.copy(alpha = .5f))
                            inner()
                        }
                    },
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CreamButton("Batal", Modifier.weight(1f)) { if (!busy) confirmWipe = false }
                    RedButton("Hapus semua", Modifier.weight(1f), enabled = typed.trim() == "HAPUS" && !busy) {
                        busy = true
                        val wasSyncing = Prefs.autoBackup
                        scope.launch {
                            status = try {
                                AutoBackup.wipeAll(ctx)
                                BackupStatus(
                                    true, "Semua data dihapus",
                                    "catet sekarang kosong. Kategori bawaan, buku kas Harian, dan akun Dompet sudah disiapkan." +
                                        if (wasSyncing) " Cadangan otomatis dimatikan agar file cadanganmu tidak tertimpa." else "",
                                )
                            } catch (e: Exception) {
                                BackupStatus(false, "Gagal menghapus", e.message ?: "Coba lagi.")
                            }
                            busy = false
                            confirmWipe = false
                        }
                    }
                }
            }
        }
    }

    if (confirmLogout) {
        var busy by remember { mutableStateOf(false) }
        var unsent by remember { mutableStateOf(false) }
        fun logout(force: Boolean) {
            busy = true
            scope.launch {
                val done = Sync.signOut(ctx, force)
                busy = false
                if (done) confirmLogout = false else unsent = true
            }
        }
        Overlay({ if (!busy) confirmLogout = false }) {
            FloatingCard {
                RedFirst(if (unsent) "Ada perubahan belum terkirim" else "Keluar dari akun?", 20.sp)
                Spacer(Modifier.height(8.dp))
                DialogText(
                    if (unsent) "${Sync.pending} perubahan belum terkirim karena tidak ada internet. Kalau keluar sekarang, perubahan itu hilang."
                    else "Data tetap tersimpan di akun ${Cloud.email}. Setelah semua perubahan terkirim, data di HP ini dihapus.",
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CreamButton("Batal", Modifier.weight(1f)) { if (!busy) confirmLogout = false }
                    RedButton(if (busy) "Mengirim…" else if (unsent) "Keluar saja" else "Keluar", Modifier.weight(1f), enabled = !busy) { logout(force = unsent) }
                }
            }
        }
    }

    if (showTimePicker) {
        TimePickerCard(
            initialHour = Prefs.reminderHour,
            initialMinute = Prefs.reminderMinute,
            onDismiss = { showTimePicker = false },
        ) { h, m ->
            if (Prefs.reminder) Reminder.schedule(ctx, h, m) else { Prefs.reminderHour = h; Prefs.reminderMinute = m }
            showTimePicker = false
        }
    }

    status?.let { s ->
        Overlay({ status = null }) {
            FloatingCard {
                Text(s.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (s.ok) K.Ink else K.Danger)
                Spacer(Modifier.height(8.dp))
                DialogText(s.message)
                Spacer(Modifier.height(16.dp))
                RedButton("Oke", Modifier.fillMaxWidth()) { status = null }
            }
        }
    }
}

/** Name of the picked sync file as the storage app reports it (e.g. "catet-sinkron.json"). */
private suspend fun displayName(ctx: Context, uri: String): String? = withContext(Dispatchers.IO) {
    try {
        ctx.contentResolver.query(Uri.parse(uri), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun DialogText(text: String) {
    Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = K.Ink2, lineHeight = 22.sp)
}

/** Small grey label + a cream list of setting rows. */
@Composable
private fun SetGroup(label: String, content: @Composable () -> Unit) {
    Spacer(Modifier.height(16.dp))
    CGroupLabel(label)
    Spacer(Modifier.height(8.dp))
    CList { content() }
}

/** Setting row in a CList (same look as CListRow, with a glyph icon and a subtitle that may wrap). */
@Composable
private fun SetRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    divider: Boolean = true,
    onClick: (() -> Unit)? = null,
    titleColor: Color = K.Ink,
    subtitleColor: Color = K.Muted,
    iconTint: Color = K.Ink,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column {
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(K.Line))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 62.dp).let { if (onClick != null) it.pressable(onClick) else it }.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(if (iconTint == K.Danger) K.Pink else K.Wash), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = if (iconTint == K.Ink) K.Navy else iconTint, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = subtitleColor)
            }
            when {
                trailing != null -> trailing()
                onClick != null -> Text("›", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = K.Muted)
            }
        }
    }
}

/**
 * "Gaya tampilan catatan": a live preview of a record tile and switches for each part of it.
 */
@Composable
fun RecordStyleSheet(d: AppData, onDismiss: () -> Unit) {
    val now = remember { System.currentTimeMillis() }
    val sample = d.allTxns.filter { it.kind == "out" }.maxByOrNull { it.time } ?: Txn(
        amount = 25_000, kind = "out", categoryId = d.topCategories("out").firstOrNull()?.id,
        accountId = d.accounts.firstOrNull()?.id ?: 0, merchant = "Contoh catatan", time = now,
        ledgerId = d.activeLedgers.firstOrNull()?.id ?: 1, reimburse = 1,
    )
    Overlay(onDismiss) {
        SheetCard {
            RecordTile(d, sample, onClick = {})
            Box(Modifier.padding(vertical = 16.dp).fillMaxWidth().height(1.dp).background(K.Line))
            StyleToggle("Latar berwarna", Prefs.colorBg) { Prefs.colorBg = it }
            StyleToggle("Ikon berwarna", Prefs.colorIcon) { Prefs.colorIcon = it }
            StyleToggle("Tampilkan keterangan", Prefs.showRemark) { Prefs.showRemark = it }
            StyleToggle("Tampilkan jam", Prefs.showTime) { Prefs.showTime = it }
            StyleToggle("Ikon akun", Prefs.showAccountIcon) { Prefs.showAccountIcon = it }
            StyleToggle("Ikon buku kas", Prefs.showLedgerIcon) { Prefs.showLedgerIcon = it }
            StyleToggle("Ikon reimburse", Prefs.showReimburseIcon) { Prefs.showReimburseIcon = it }
        }
    }
}

/**
 * "Tanggal gajian": the day the money month starts (1–28). Sisa uang, jatah harian, anggaran bulanan and
 * Laporan then count from payday to the day before the next one.
 */
@Composable
private fun PaydaySheet(onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var day by remember { mutableIntStateOf(id.catet.app.data.Cycle.day) }
    Overlay(onDismiss) {
        id.catet.app.ui.components.CatetSheet {
            id.catet.app.ui.components.SheetHeader("Tanggal gajian", onDismiss, size = 21)
            Text(
                "Sisa uang, jatah harian, anggaran bulanan, dan laporan dihitung dari tanggal gajian sampai sehari sebelum gajian berikutnya.",
                fontSize = 14.sp, fontWeight = FontWeight.Medium, color = K.Muted,
            )
            Column(
                Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(22.dp)).background(K.Card).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (1..28).chunked(7).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { n ->
                            val on = n == day
                            Box(
                                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(13.dp)).background(if (on) K.Green else K.Tile).pressable { day = n },
                                contentAlignment = Alignment.Center,
                            ) { Text("$n", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = if (on) K.OnGreen else K.Ink2) }
                        }
                    }
                }
            }
            // preview of the month that would be running now
            val start = id.catet.app.data.cycleStart(payday = day)
            val preview = if (day == 1) "Bulan kalender biasa (tanggal 1 sampai akhir bulan)."
            else "Bulan berjalan: ${id.catet.app.data.cycleRange(start, day)}, dinamai ${id.catet.app.data.cycleName(start, day)}. " +
                "Gajian berikutnya ${id.catet.app.data.fmt(id.catet.app.data.cycleEnd(payday = day), "EEEE, d MMM")}."
            Text(preview, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = K.Ink2, modifier = Modifier.padding(top = 12.dp, start = 4.dp))
            Text("Gajian tanggal 29–31? Pilih 28.", fontSize = 13.sp, color = K.Muted, modifier = Modifier.padding(top = 4.dp, start = 4.dp))
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                id.catet.app.ui.components.CreamButton("Batal", Modifier.weight(1f), onClick = onDismiss)
                id.catet.app.ui.components.RedButton("Simpan", Modifier.weight(1.6f)) {
                    Prefs.payday = day
                    id.catet.app.data.ViewPeriod.monthStart = 0L
                    scope.launch { runCatching { id.catet.app.widget.CatetWidgets.refresh(ctx) } }
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun StyleToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = K.Ink, modifier = Modifier.weight(1f))
        MeowToggle(checked, onChange)
    }
}
