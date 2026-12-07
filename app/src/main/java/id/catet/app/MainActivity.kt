package id.catet.app

import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import id.catet.app.data.AppViewModel
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import id.catet.app.data.AutoBackup
import id.catet.app.data.Reminder
import id.catet.app.ui.CatetApp
import id.catet.app.ui.screens.CloudGate
import id.catet.app.ui.screens.LockGate
import id.catet.app.ui.theme.CatetTheme

/** Width the design was drawn at (dp). Narrower phones are scaled down so layouts match the canvas exactly. */
private const val DESIGN_WIDTH_DP = 390f

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        id.catet.app.data.Prefs.init(this)
        id.catet.app.data.Cloud.init(this)
        id.catet.app.data.Sync.init(this)
        id.catet.app.data.LaunchAction.handle(intent)
        if (savedInstanceState == null) openAuthLink(intent)
        Reminder.restore(this) // re-arms the daily reminder if it is on
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) { AutoBackup.onAppBackground(this@MainActivity) }
            // back in the app: fetch what other devices changed (unless it was just done)
            override fun onStart(owner: LifecycleOwner) { id.catet.app.data.Sync.request(this@MainActivity, delayMs = 0, freshFor = 30_000) }
        })
        // Phones stay in portrait (owner decision); tablets may rotate and get the wide layout.
        requestedOrientation = if (resources.configuration.smallestScreenWidthDp >= 600) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        enableEdgeToEdge()
        // Keep the system splash on screen until the first data arrives: one splash only, no "Rp 0" flash.
        val root = findViewById<View>(android.R.id.content)
        root.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!vm.data.value.loaded) return false
                root.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
        setContent {
            val base = LocalDensity.current
            val w = LocalConfiguration.current.screenWidthDp.toFloat()
            val scale = (w / DESIGN_WIDTH_DP).coerceIn(0.8f, 1f)
            CompositionLocalProvider(LocalDensity provides Density(base.density * scale, base.fontScale)) {
                CatetTheme { CloudGate { LockGate { CatetApp() } } }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        id.catet.app.data.LaunchAction.handle(intent)
        openAuthLink(intent)
    }

    /** A confirm / reset-password link from an account email (catet://auth#...). */
    private fun openAuthLink(intent: android.content.Intent?) {
        val uri = intent?.data
        if (!id.catet.app.data.Cloud.enabled || !id.catet.app.data.Cloud.isAuthLink(uri)) return
        intent?.data = null // handled once
        lifecycleScope.launch {
            val cloud = id.catet.app.data.Cloud
            cloud.openLink(uri!!)
            // already signed in (e.g. an old link tapped again): the login screen that shows link problems is not on screen
            if (cloud.signedIn && cloud.linkError.isNotEmpty()) {
                android.widget.Toast.makeText(this@MainActivity, cloud.linkError, android.widget.Toast.LENGTH_LONG).show()
                cloud.linkError = ""
            }
        }
    }
}
