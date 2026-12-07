package id.catet.app.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import id.catet.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Supabase account: email login (GoTrue) and table access (PostgREST) over plain HTTP, no extra library.
 * Off when the build has no `supabase.url` / `supabase.anonKey` in local.properties: the app then works
 * offline as before. The anon key is public by design; row level security keeps each user's rows apart.
 * The session lives in its own prefs file (catet_cloud), left out of Android's cloud backup.
 */
object Cloud {
    private val base = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    private val anon = BuildConfig.SUPABASE_ANON_KEY.trim()
    val enabled: Boolean get() = base.startsWith("https://") && anon.isNotEmpty()

    private var sp: SharedPreferences? = null
    private var access = ""
    private var refresh = ""
    private var expiresAt = 0L
    private val refreshing = Mutex()

    /** Signed-in user, as Compose state so the login gate follows it. Empty = signed out. */
    var userId by mutableStateOf("")
        private set
    var email by mutableStateOf("")
        private set
    val signedIn: Boolean get() = userId.isNotEmpty()

    /** Where links in Supabase emails (confirm, reset password) send the user: back into catet. Must be in the project's Redirect URLs. */
    const val REDIRECT = "catet://auth"
    private val redirectParam = "redirect_to=" + URLEncoder.encode(REDIRECT, "UTF-8")

    /** True after a reset-password link opened the app: the gate asks for a new password first. */
    var recovering by mutableStateOf(false)
        private set
    /** Problem with the last email link (expired, used), shown once on the login screen. */
    var linkError by mutableStateOf("")

    fun init(ctx: Context) {
        val p = ctx.getSharedPreferences("catet_cloud", Context.MODE_PRIVATE).also { sp = it }
        access = p.getString("access", "") ?: ""
        refresh = p.getString("refresh", "") ?: ""
        expiresAt = p.getLong("expires_at", 0L)
        userId = if (refresh.isNotEmpty()) p.getString("user_id", "") ?: "" else ""
        email = p.getString("email", "") ?: ""
    }

    /** An error with a message ready to show (Indonesian). [auth] = the session is gone; [code] = HTTP status, 0 = no connection; [key] = Supabase error code. */
    class CloudError(message: String, val auth: Boolean = false, val code: Int = 0, val key: String = "") : Exception(message)

    // ---------- account ----------

    suspend fun signIn(email: String, password: String) = withContext(Dispatchers.IO) {
        val r = call("POST", "/auth/v1/token?grant_type=password", JSONObject().put("email", email.trim()).put("password", password).toString(), null)
        saveSession(JSONObject(r))
    }

    /** Creates the account. Returns true when signed in right away, false when Supabase sent a confirmation email. */
    suspend fun signUp(email: String, password: String): Boolean = withContext(Dispatchers.IO) {
        val r = JSONObject(call("POST", "/auth/v1/signup?$redirectParam", JSONObject().put("email", email.trim()).put("password", password).toString(), null))
        if (r.has("access_token")) { saveSession(r); true } else false
    }

    /** Sends the sign-up confirmation email again (the first link expires after an hour). */
    suspend fun resendConfirm(email: String) = withContext(Dispatchers.IO) {
        call("POST", "/auth/v1/resend?$redirectParam", JSONObject().put("type", "signup").put("email", email.trim()).toString(), null); Unit
    }

    suspend fun sendReset(email: String) = withContext(Dispatchers.IO) {
        call("POST", "/auth/v1/recover?$redirectParam", JSONObject().put("email", email.trim()).toString(), null); Unit
    }

    fun isAuthLink(uri: Uri?): Boolean = uri != null && uri.scheme == "catet" && uri.host == "auth"

    /**
     * Opens a link from a Supabase email (catet://auth#access_token=…&type=signup|recovery, or #error=…).
     * A valid link signs the user in; a recovery link then asks for a new password.
     */
    suspend fun openLink(uri: Uri) = withContext(Dispatchers.IO) {
        val p = params(uri.encodedFragment) + params(uri.encodedQuery)
        val err = p["error_code"] ?: p["error"]
        if (err != null) {
            linkError = if (err == "otp_expired" || p["error_description"].orEmpty().contains("expired", true))
                "Link di email sudah kedaluwarsa atau sudah dipakai. Minta link baru kalau perlu."
            else BAD_LINK
            return@withContext
        }
        val at = p["access_token"] ?: return@withContext
        val rt = p["refresh_token"] ?: return@withContext
        try {
            val user = JSONObject(call("GET", "/auth/v1/user", null, at))
            saveSession(JSONObject().put("access_token", at).put("refresh_token", rt)
                .put("expires_in", p["expires_in"]?.toLongOrNull() ?: 3600).put("user", user))
            if (p["type"] == "recovery") recovering = true
        } catch (e: CloudError) {
            linkError = if (e.code == 0) e.message.orEmpty() else BAD_LINK // a bad token in the link leaves the current session alone
        }
    }

    private const val BAD_LINK = "Link di email tidak bisa dipakai. Minta link baru kalau perlu."

    /** Sets a new password for the signed-in user (after a reset link). */
    suspend fun setPassword(password: String) = withContext(Dispatchers.IO) {
        authed { call("PUT", "/auth/v1/user", JSONObject().put("password", password).toString(), it) }
        recovering = false
    }

    fun skipNewPassword() { recovering = false }

    private fun params(raw: String?): Map<String, String> =
        raw.orEmpty().split('&').mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else part.substring(0, i) to URLDecoder.decode(part.substring(i + 1), "UTF-8")
        }.toMap()

    /** Forgets the session here at once (the login gate follows) and returns a token for [logoutServer], if one is still valid. */
    suspend fun endSession(): String? = withContext(Dispatchers.IO) {
        val tok = runCatching { token() }.getOrNull()
        clearSession()
        tok
    }

    /** Revokes the session on the server too (best effort: offline it simply expires). */
    suspend fun logoutServer(token: String?) = withContext(Dispatchers.IO) {
        if (token != null) runCatching { call("POST", "/auth/v1/logout", null, token) }
        Unit
    }

    suspend fun signOut() = logoutServer(endSession())

    private fun saveSession(r: JSONObject) {
        val user = r.optJSONObject("user")
        access = r.getString("access_token")
        refresh = r.getString("refresh_token")
        expiresAt = System.currentTimeMillis() + r.optLong("expires_in", 3600) * 1000
        val id = user?.optString("id").orEmpty()
        sp?.edit()?.putString("access", access)?.putString("refresh", refresh)?.putLong("expires_at", expiresAt)
            ?.putString("user_id", id)?.putString("email", user?.optString("email").orEmpty())?.apply()
        email = user?.optString("email").orEmpty()
        userId = id
    }

    private fun clearSession() {
        access = ""; refresh = ""; expiresAt = 0L; recovering = false
        sp?.edit()?.remove("access")?.remove("refresh")?.remove("expires_at")?.remove("user_id")?.apply()
        userId = ""
    }

    /** A valid access token, refreshed when it is about to expire. */
    private suspend fun token(): String = refreshing.withLock {
        if (refresh.isEmpty()) throw CloudError("Sesi berakhir. Silakan masuk lagi.", auth = true)
        if (System.currentTimeMillis() > expiresAt - 60_000) {
            try {
                saveSession(JSONObject(call("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh).toString(), null)))
            } catch (e: CloudError) {
                if (e.auth) clearSession()
                throw e
            }
        }
        access
    }

    // ---------- tables ----------

    /** GET /rest/v1/[table]?[query] as a JSON array. */
    suspend fun select(table: String, query: String): JSONArray = withContext(Dispatchers.IO) {
        JSONArray(authed { call("GET", "/rest/v1/$table?$query", null, it) })
    }

    /** Inserts or updates [rows] by primary key. */
    suspend fun upsert(table: String, rows: JSONArray) = withContext(Dispatchers.IO) {
        if (rows.length() > 0) authed { call("POST", "/rest/v1/$table", rows.toString(), it, prefer = "resolution=merge-duplicates,return=minimal") }
        Unit
    }

    /** Calls a database function (POST /rest/v1/rpc/[fn]). */
    suspend fun rpc(fn: String, args: JSONObject) = withContext(Dispatchers.IO) {
        authed { call("POST", "/rest/v1/rpc/$fn", args.toString(), it) }; Unit
    }

    /** Runs [block] with a token; on a 401 (token expired early, clock skew) refreshes once and retries. */
    private suspend fun <T> authed(block: (String) -> T): T = try {
        block(token())
    } catch (e: CloudError) {
        if (!e.auth) throw e
        expiresAt = 0L
        block(token())
    }

    // ---------- http ----------

    /** [bearer] = the user's access token; null for the sign-in endpoints, which need only the apikey (works with anon and publishable keys). */
    private fun call(method: String, path: String, body: String?, bearer: String?, prefer: String? = null): String {
        val c = try { URL(base + path).openConnection() as HttpURLConnection } catch (e: IOException) { throw offline() }
        try {
            c.requestMethod = method
            c.connectTimeout = 15_000; c.readTimeout = 30_000
            c.setRequestProperty("apikey", anon)
            if (bearer != null) c.setRequestProperty("Authorization", "Bearer $bearer")
            c.setRequestProperty("Accept", "application/json")
            if (prefer != null) c.setRequestProperty("Prefer", prefer)
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = c.responseCode
            val text = (if (code >= 400) c.errorStream else c.inputStream)?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
            if (code >= 400) throw errorFor(code, text)
            return text.ifEmpty { "{}" }
        } catch (e: CloudError) {
            throw e
        } catch (e: IOException) {
            throw offline()
        } finally {
            c.disconnect()
        }
    }

    private fun offline() = CloudError("Tidak bisa terhubung ke server. Cek internet, lalu coba lagi.")

    /** Supabase error body -> a short Indonesian message. */
    private fun errorFor(code: Int, text: String): CloudError {
        val j = runCatching { JSONObject(text) }.getOrNull()
        val raw = j?.optString("msg")?.ifEmpty { null } ?: j?.optString("error_description")?.ifEmpty { null } ?: j?.optString("message").orEmpty()
        val key = (j?.optString("error_code")?.ifEmpty { null } ?: j?.optString("error")?.ifEmpty { null } ?: j?.optString("code").orEmpty())
            .let { if (raw.contains("not confirmed", true)) "email_not_confirmed" else it }
        val msg = when {
            key == "invalid_credentials" || raw.contains("Invalid login credentials", true) -> "Email atau kata sandi salah."
            key == "email_not_confirmed" || raw.contains("not confirmed", true) -> "Email belum dikonfirmasi. Buka link di email dari catet dulu."
            key == "user_already_exists" || raw.contains("already registered", true) -> "Email ini sudah terdaftar. Silakan masuk."
            key == "weak_password" || raw.contains("Password should be", true) -> "Kata sandi minimal 6 karakter."
            key == "validation_failed" && raw.contains("email", true) -> "Format email belum benar."
            key.startsWith("over_") || code == 429 -> "Terlalu sering mencoba. Tunggu beberapa menit."
            key == "refresh_token_not_found" || key == "session_not_found" || raw.contains("Refresh Token", true) -> "Sesi berakhir. Silakan masuk lagi."
            code == 401 || code == 403 -> "Sesi berakhir. Silakan masuk lagi."
            code == 540 || raw.contains("paused", true) -> "Server catet sedang dijeda. Aktifkan lagi proyeknya di dashboard Supabase."
            key == "same_password" -> "Kata sandi baru harus beda dari yang lama."
            code >= 500 -> "Server sedang bermasalah. Coba lagi nanti."
            else -> raw.ifEmpty { "Gagal ($code)." }
        }
        val auth = code == 401 || code == 403 || key == "refresh_token_not_found" || key == "session_not_found" || raw.contains("Refresh Token", true)
        return CloudError(msg, auth, code, key)
    }
}
