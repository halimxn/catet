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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.catet.app.data.Cloud
import id.catet.app.data.Sync
import id.catet.app.data.fmt
import id.catet.app.ui.components.CCard
import id.catet.app.ui.components.CField
import id.catet.app.ui.components.CHero
import id.catet.app.ui.components.CatIcon
import id.catet.app.ui.components.CatetLogo
import id.catet.app.ui.components.COutlineButton
import id.catet.app.ui.components.CButton
import id.catet.app.ui.components.pressable
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.theme.K
import kotlinx.coroutines.launch

/**
 * Account gate (only in builds with a Supabase address): sign in, then join this phone's data with the account,
 * then the app. Builds without an address open the app straight away, as before.
 */
@Composable
fun CloudGate(content: @Composable () -> Unit) {
    when {
        !Cloud.enabled -> content()
        Sync.signingOut || !Sync.loaded -> Box(Modifier.fillMaxSize().background(K.Bg))
        Cloud.signedIn && Cloud.recovering -> NewPasswordScreen() // opened from a reset-password email
        Cloud.signedIn && !Sync.ready -> JoinScreen()
        Cloud.signedIn -> content()
        Sync.expired -> Expired(content) // session ended: data stays usable, sync waits
        else -> LoginScreen()
    }
}

/** The app as usual with a bar asking to sign in again; changes wait in the queue meanwhile. */
@Composable
private fun Expired(content: @Composable () -> Unit) {
    var login by rememberSaveable { mutableStateOf(false) }
    if (login) { LoginScreen(onBack = { login = false }); return }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val bottom = if (maxWidth >= id.catet.app.ui.components.WIDE_FROM) 18.dp else 92.dp // above the bottom bar on phones
        content()
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = bottom)
                .widthIn(max = 480.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(K.Navy).pressable { login = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Sesi akun berakhir. Masuk lagi supaya data tersinkron.", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Text("Masuk", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = K.Sun)
        }
    }
}

private enum class Mode { SIGN_IN, SIGN_UP, RESET }

@Composable
private fun LoginScreen(onBack: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    var mode by rememberSaveable { mutableStateOf(Mode.SIGN_IN) }
    var email by rememberSaveable { mutableStateOf(Cloud.email) }
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    var unconfirmed by remember { mutableStateOf(false) } // sign-in refused: email not confirmed yet -> offer a new link
    LaunchedEffect(Cloud.linkError) { // an email link that could not be used (expired, already used)
        if (Cloud.linkError.isNotEmpty()) { error = Cloud.linkError; info = ""; Cloud.linkError = "" }
    }

    fun resend() {
        val e = email.trim()
        busy = true
        scope.launch {
            try {
                Cloud.resendConfirm(e)
                error = ""; unconfirmed = false
                info = "Link konfirmasi baru sudah dikirim ke $e. Buka dari HP ini, catet langsung masuk."
            } catch (x: Cloud.CloudError) {
                error = x.message.orEmpty()
            } finally {
                busy = false
            }
        }
    }

    fun submit() {
        error = ""; info = ""; unconfirmed = false
        val e = email.trim()
        when {
            !e.contains('@') || !e.contains('.') -> { error = "Isi email yang benar dulu."; return }
            mode != Mode.RESET && password.length < 6 -> { error = "Kata sandi minimal 6 karakter."; return }
            mode == Mode.SIGN_UP && password != again -> { error = "Kedua kata sandi belum sama."; return }
        }
        busy = true
        scope.launch {
            try {
                when (mode) {
                    Mode.SIGN_IN -> Cloud.signIn(e, password)
                    Mode.SIGN_UP -> if (!Cloud.signUp(e, password)) {
                        info = "Akun dibuat. Buka link konfirmasi di email $e dari HP ini, catet langsung masuk."
                        mode = Mode.SIGN_IN; password = ""; again = ""
                    }
                    Mode.RESET -> {
                        Cloud.sendReset(e)
                        info = "Link sudah dikirim ke $e. Buka dari HP ini, lalu buat kata sandi baru di catet."
                        mode = Mode.SIGN_IN
                    }
                }
            } catch (x: Cloud.CloudError) {
                error = x.message.orEmpty()
                unconfirmed = mode == Mode.SIGN_IN && x.key == "email_not_confirmed"
            } finally {
                busy = false
            }
        }
    }

    GateColumn {
        CHero(dot = true) {
            Text(
                when (mode) { Mode.SIGN_IN -> "Masuk ke akunmu"; Mode.SIGN_UP -> "Buat akun catet"; Mode.RESET -> "Lupa kata sandi" },
                fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
            )
            Text(
                when (mode) {
                    Mode.RESET -> "Kami kirim link ke emailmu untuk membuat kata sandi baru."
                    else -> "Catatanmu tersimpan di akun, jadi sama di semua perangkatmu. Tetap bisa mencatat tanpa internet."
                },
                fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), modifier = Modifier.padding(top = 6.dp, end = 40.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        CCard(K.Card) {
            Field("Email", email, { email = it }, KeyboardType.Email, hint = "nama@email.com")
            if (mode != Mode.RESET) {
                Spacer(Modifier.height(12.dp))
                Field("Kata sandi", password, { password = it }, KeyboardType.Password, secret = true, hint = "Minimal 6 karakter")
            }
            if (mode == Mode.SIGN_UP) {
                Spacer(Modifier.height(12.dp))
                Field("Ulangi kata sandi", again, { again = it }, KeyboardType.Password, secret = true)
            }
            if (error.isNotEmpty()) Text(error, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = K.Danger, modifier = Modifier.padding(top = 12.dp))
            if (unconfirmed && !busy) Text(
                "Kirim ulang link konfirmasi", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = K.Navy,
                modifier = Modifier.padding(top = 6.dp).pressable { resend() }.padding(vertical = 6.dp),
            )
            if (info.isNotEmpty()) Note(info, Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(16.dp))
            if (busy) Box(Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = K.Primary, strokeWidth = 3.dp, modifier = Modifier.size(28.dp)) }
            else CButton(when (mode) { Mode.SIGN_IN -> "Masuk"; Mode.SIGN_UP -> "Buat akun"; Mode.RESET -> "Kirim link" }, Modifier.fillMaxWidth()) { submit() }
            if (mode == Mode.SIGN_IN) {
                Text(
                    "Lupa kata sandi?", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = K.Navy,
                    modifier = Modifier.align(Alignment.End).padding(top = 14.dp).pressable { mode = Mode.RESET; error = ""; info = ""; unconfirmed = false },
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            if (mode == Mode.SIGN_IN) "Belum punya akun?" else "Sudah punya akun?",
            fontSize = 13.sp, color = K.Muted, modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(8.dp))
        COutlineButton(if (mode == Mode.SIGN_IN) "Daftar akun baru" else "Masuk", Modifier.fillMaxWidth()) {
            mode = if (mode == Mode.SIGN_IN) Mode.SIGN_UP else Mode.SIGN_IN
            error = ""; info = ""; unconfirmed = false
        }
        if (onBack != null) Text(
            "Nanti saja", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = K.Navy,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp).pressable { onBack() }.padding(8.dp),
        )
    }
}

/** After a reset-password link: the user is signed in already and sets a new password (or keeps the old one). */
@Composable
private fun NewPasswordScreen() {
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun save() {
        error = ""
        when {
            password.length < 6 -> { error = "Kata sandi minimal 6 karakter."; return }
            password != again -> { error = "Kedua kata sandi belum sama."; return }
        }
        busy = true
        scope.launch {
            try { Cloud.setPassword(password) } catch (x: Cloud.CloudError) { error = x.message.orEmpty() } finally { busy = false }
        }
    }

    GateColumn {
        CHero(dot = true) {
            Text("Buat kata sandi baru", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(
                "Untuk akun ${Cloud.email}. Setelah disimpan, pakai kata sandi ini untuk masuk di perangkat lain.",
                fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), modifier = Modifier.padding(top = 6.dp, end = 40.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        CCard(K.Card) {
            Field("Kata sandi baru", password, { password = it }, KeyboardType.Password, secret = true, hint = "Minimal 6 karakter")
            Spacer(Modifier.height(12.dp))
            Field("Ulangi kata sandi", again, { again = it }, KeyboardType.Password, secret = true)
            if (error.isNotEmpty()) Text(error, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = K.Danger, modifier = Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(16.dp))
            if (busy) Box(Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = K.Primary, strokeWidth = 3.dp, modifier = Modifier.size(28.dp)) }
            else CButton("Simpan kata sandi", Modifier.fillMaxWidth()) { save() }
        }
        Text(
            "Nanti saja", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = K.Navy,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp).pressable { Cloud.skipNewPassword() }.padding(8.dp),
        )
    }
}

/** First sign-in on this phone: joins the phone's data with the account (asks when both hold data). */
@Composable
private fun JoinScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf("work") } // work | ask | other | error
    var error by remember { mutableStateOf("") }
    var attempt by remember { mutableIntStateOf(0) }

    fun run(block: suspend () -> Unit) {
        step = "work"
        scope.launch {
            try { block() } catch (x: Exception) {
                error = (x as? Cloud.CloudError)?.message ?: "Gagal menyiapkan data: ${x.message}"
                step = if (Sync.ready) "work" else "error" // owner already set: the queue goes out later
            }
        }
    }
    LaunchedEffect(attempt) {
        run {
            when (Sync.begin(ctx)) {
                Sync.Start.ASK -> step = "ask"
                Sync.Start.OTHER -> step = "other"
                Sync.Start.DONE -> Unit
            }
        }
    }

    GateColumn {
        CHero(dot = true) {
            Text(
                when (step) { "ask" -> "Ada data di dua tempat"; "other" -> "Data akun lain di HP ini"; else -> "Menyiapkan datamu" },
                fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
            )
            Text(
                when (step) {
                    "ask" -> "HP ini dan akun ${Cloud.email} sama-sama sudah berisi catatan. Pilih cara menyatukannya."
                    "other" -> "HP ini masih menyimpan data akun ${Sync.ownerEmail.ifEmpty { "lain" }}."
                    else -> "Menyamakan data di HP ini dengan akun ${Cloud.email}."
                },
                fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .92f), modifier = Modifier.padding(top = 6.dp, end = 40.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        when (step) {
            "work" -> CCard(K.Card) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = K.Primary, strokeWidth = 3.dp, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Sebentar, sedang mengirim dan mengambil data…", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                }
            }
            "ask" -> {
                Choice("cloud", "Gabungkan (disarankan)", "Catatan di HP ini dikirim ke akun, lalu catatan dari akun ikut masuk. Buku kas, akun, dan kategori yang namanya sama disatukan.") {
                    run { Sync.choose(ctx, merge = true) }
                }
                Spacer(Modifier.height(12.dp))
                Choice("transfer", "Pakai data akun saja", "Catatan di HP ini dihapus dan diganti data dari akun. Buat cadangan dulu di Saya kalau masih perlu.") {
                    run { Sync.choose(ctx, merge = false) }
                }
            }
            "other" -> CCard(K.Card) {
                Text(
                    "Kalau lanjut, data akun itu dihapus dari HP ini lalu diganti data ${Cloud.email}. Yang sudah tersinkron tetap aman di akun itu." +
                        if (Sync.pending > 0) " Ada ${Sync.pending} perubahan yang belum terkirim dan akan hilang." else "",
                    fontSize = 14.sp, color = K.Ink2,
                )
                Spacer(Modifier.height(14.dp))
                CButton("Lanjut", Modifier.fillMaxWidth()) { run { if (Sync.begin(ctx, dropOther = true) == Sync.Start.ASK) step = "ask" } }
            }
            else -> CCard(K.Card) {
                Text("Belum berhasil", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                Text(error, fontSize = 13.5.sp, color = K.Danger, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(14.dp))
                CButton("Coba lagi", Modifier.fillMaxWidth()) { attempt++ }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Keluar dan pakai email lain", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = K.Navy,
            modifier = Modifier.align(Alignment.CenterHorizontally).pressable { scope.launch { Cloud.signOut() } }.padding(8.dp),
        )
    }
}

/** Status lines for Saya › Akun & sinkron. */
fun syncStatus(): String = when {
    Sync.running -> "Sedang sinkron…"
    Sync.error.isNotEmpty() -> Sync.error
    Sync.pending > 0 -> "${Sync.pending} perubahan menunggu dikirim"
    Sync.lastSync > 0 -> "Tersinkron · " + fmt(Sync.lastSync, "d MMM, HH.mm")
    else -> "Belum pernah sinkron"
}

// ---------- pieces ----------

@Composable
private fun GateColumn(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().screenBg(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(Modifier.padding(top = 8.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                CatetLogo(36.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("catet", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = K.Ink)
                    Text("Catet dulu, aman kemudian.", fontSize = 13.sp, color = K.Muted)
                }
            }
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, keyboard: KeyboardType, secret: Boolean = false, hint: String = "") =
    CField(value, onChange, label = label, hint = hint, keyboard = keyboard, secret = secret)

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = K.Navy, modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(K.Field).padding(12.dp))
}

@Composable
private fun Choice(icon: String, title: String, body: String, onClick: () -> Unit) {
    CCard(K.Card, Modifier.pressable(onClick)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).background(K.Wash), contentAlignment = Alignment.Center) { CatIcon(icon, 28.dp) }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = K.Ink)
                Text(body, fontSize = 13.sp, color = K.Muted, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}
