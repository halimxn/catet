package id.catet.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import id.catet.app.R
import androidx.compose.ui.unit.sp

/** catet palette: UI tokens, then the category color families ([Tone]) with a matching ink; each has a light and a dark value. */
object K {
    /** Set by [CatetTheme]; every token below reads it, so the whole UI recomposes on a theme change. */
    var dark by mutableStateOf(false)

    // "Biru Cerah": light blue-grey canvas, white cards, bright blue hero and buttons,
    // navy text/icons, yellow accent. Dark: deep night blue with the same accents.
    val Ink: Color get() = if (dark) Color(0xFFEAF1F8) else Color(0xFF1E2B3A) // titles and body text
    val Ink2: Color get() = if (dark) Color(0xFFC9D5E2) else Color(0xFF3E4C5E)
    val Label: Color get() = if (dark) Color(0xFFAEBBCB) else Color(0xFF505E70) // menu grid labels (slate)
    val Muted: Color get() = if (dark) Color(0xFF93A3B5) else Color(0xFF5E6977)
    val OnPrimarySoft: Color get() = if (dark) Color(0xFFA9CBE6) else Color(0xFF3F5D78) // soft labels on a PrimarySoft (summary) card
    val OnDangerSoft: Color get() = if (dark) Color(0xFFF2B8AE) else Color(0xFF8C3A33) // soft labels on a DangerSoft card
    val OnIncomeSoft: Color get() = if (dark) Color(0xFFA6DCC2) else Color(0xFF2F6B50) // soft labels on an IncomeSoft card
    val Bg: Color get() = if (dark) Color(0xFF0F1A28) else Color(0xFFF1F8FD) // canvas
    val Sheet: Color get() = if (dark) Color(0xFF132033) else Color(0xFFF1F8FD) // full screens and sheets
    val Card: Color get() = if (dark) Color(0xFF18273A) else Color(0xFFFFFFFF) // white cards that group rows
    val Field: Color get() = if (dark) Color(0xFF1E3047) else Color(0xFFE6F5FC) // inputs, keys, menu panel, neutral tiles
    val Notch: Color get() = if (dark) Color(0xFF2A3D55) else Color(0xFFD3E5F0) // sheet handle, hairline borders
    val Line: Color get() = if (dark) Color(0xFF22344A) else Color(0xFFE3EFF6) // dividers
    val Primary: Color get() = if (dark) Color(0xFF3BB0EC) else Color(0xFF1FA3E6) // main buttons, selection, active tab, bars
    val OnPrimary: Color get() = if (dark) Color(0xFF06223A) else Color(0xFFFFFFFF) // text and icons on Primary
    val PrimaryTrack: Color get() = if (dark) Color(0xFF26415C) else Color(0xFFBCE3F7) // disabled main button, period strip track
    val PrimaryMid: Color get() = if (dark) Color(0xFF2F4E6B) else Color(0xFFA5DAF5) // ring and bar tracks, "Lainnya" in charts
    val PrimarySoft: Color get() = if (dark) Color(0xFF17324A) else Color(0xFFD6EFFB) // summary cards on secondary screens
    val Navy: Color get() = if (dark) Color(0xFF8FD0F7) else Color(0xFF0B4F8A) // links, amounts and icons on white
    val Hero: Color get() = if (dark) Color(0xFF1D8BC7) else Color(0xFF1FA3E6) // bright blue top card (always white text)
    val HeroBox: Color get() = Color(0x290B4F8A) // translucent navy boxes and chips on the hero card
    // r7 depth: soft light in the hero's top-left, a deeper corner, the thin card peeking under it and its blue shadow
    val HeroLight: Color get() = if (dark) Color(0xFF2A9AD3) else Color(0xFF3AB2EE)
    val HeroDeep: Color get() = if (dark) Color(0xFF1879B0) else Color(0xFF1792D4)
    val HeroPeek: Color get() = if (dark) Color(0xFF1B4F75) else Color(0xFFA9DCF5)
    val HeroShadow: Color get() = if (dark) Color(0xFF000000) else Color(0xFF0E76BA)
    /** Light blue band behind the top of every screen (fades into [Bg]). */
    val Band: Color get() = if (dark) Color(0xFF14263B) else Color(0xFFD9EFFB)
    /** Icon tiles in menu grids: light blue, a shade lighter at the top, with a faint blue ring. */
    val TileTop: Color get() = if (dark) Color(0xFF223650) else Color(0xFFEEF8FE)
    val TileBottom: Color get() = if (dark) Color(0xFF1B2D44) else Color(0xFFDBF0FC)
    val TileRing: Color get() = if (dark) Color(0x22FFFFFF) else Color(0x1F1FA3E6)
    /** Input outline (resting) and the active tab pill. */
    val FieldLine: Color get() = if (dark) Color(0xFF2E4561) else Color(0xFFCDE7F6)
    val NavPill: Color get() = if (dark) Color(0xFF1E3550) else Color(0xFFDCF0FC)
    /** "All good" dot on the blue hero (synced, earned). */
    val Ok: Color get() = Color(0xFF9BF2C4)
    val Sun: Color get() = Color(0xFFFFD43B) // yellow accent: selection, ring, hero blob
    /** Rim that turns the yellow circle on the Beranda hero into a coin. Sun is the same at night, so this is too. */
    val SunRim: Color get() = Color(0x3D7A5800)
    val SunSoft: Color get() = if (dark) Color(0xFF4A3F18) else Color(0xFFFFF0B8) // soft yellow chips
    val OnSun: Color get() = if (dark) Color(0xFFFFE58A) else Color(0xFF7A5800)
    val OnSunButton: Color get() = Color(0xFF0B4F8A) // navy text on a yellow button; Sun stays the same at night, so this does too
    val Wash: Color get() = if (dark) Color(0xFF17324A) else Color(0xFFD2EDFA) // light blue icon circles
    val Income: Color get() = if (dark) Color(0xFF5ED39A) else Color(0xFF178A5A) // income amounts
    val IncomeSoft: Color get() = if (dark) Color(0xFF183A30) else Color(0xFFE4F5EC) // positive cards and chips
    val Danger: Color get() = if (dark) Color(0xFFF08A7C) else Color(0xFFD2453B) // over budget, debt, delete
    val DangerSoft: Color get() = if (dark) Color(0xFF3A2428) else Color(0xFFFDE9E6) // attention cards and chips
    val Scrim: Color get() = if (dark) Color(0x99000000) else Color(0x6B0F1A28)
    val Tile: Color get() = if (dark) Color(0x38000000) else Color(0xFFFFFFFF) // boxes and chips on cards
    val ChartIn: Color get() = if (dark) Color(0xFF5CC2F2) else Color(0xFF1F9AD9)
    val ChartOut: Color get() = if (dark) Color(0xFFF6A85E) else Color(0xFFF29D38)
    val Mint: Color get() = if (dark) Color(0xFF17324A) else Color(0xFFD6EFFB)
    val MintStrong: Color get() = if (dark) Color(0xFF5CC2F2) else Color(0xFF1F9AD9)
    val MintInk: Color get() = if (dark) Color(0xFF8FD0F7) else Color(0xFF0B4F8A)
    val MintTint: Color get() = if (dark) Color(0xFF132A3E) else Color(0xFFE9F6FD)
    val Sky: Color get() = if (dark) Color(0xFF17324A) else Color(0xFFD6EFFB)
    val SkyStrong: Color get() = if (dark) Color(0xFF8FB2E6) else Color(0xFF5B86C5)
    val SkyInk: Color get() = if (dark) Color(0xFFB9CCE6) else Color(0xFF34557F)
    val SkyTint: Color get() = if (dark) Color(0xFF132A3E) else Color(0xFFE9F6FD)
    val Lav: Color get() = if (dark) Color(0xFF2E2A45) else Color(0xFFECE7FA)
    val LavStrong: Color get() = if (dark) Color(0xFFC2A6E6) else Color(0xFF8B6FD6)
    val LavInk: Color get() = if (dark) Color(0xFFD6C6EE) else Color(0xFF5D4B80)
    val LavTint: Color get() = if (dark) Color(0xFF25223A) else Color(0xFFF4F1FC)
    val Peach: Color get() = if (dark) Color(0xFF4A3A22) else Color(0xFFFDEBD6)
    val PeachStrong: Color get() = if (dark) Color(0xFFF6A85E) else Color(0xFFF29D38)
    val PeachInk: Color get() = if (dark) Color(0xFFF6DFA0) else Color(0xFF7A5420)
    val Butter: Color get() = if (dark) Color(0xFF4A3F18) else Color(0xFFFFF0B8)
    val ButterStrong: Color get() = if (dark) Color(0xFFF0C46A) else Color(0xFFE0B000)
    val ButterInk: Color get() = if (dark) Color(0xFFFFE58A) else Color(0xFF7A5800)
    val PinkT: Color get() = if (dark) Color(0xFF3A2428) else Color(0xFFFDE9E6)
    val PinkStrong: Color get() = if (dark) Color(0xFFF0907F) else Color(0xFFEE7B6B)
    val PinkInk: Color get() = if (dark) Color(0xFFF4C9C0) else Color(0xFF8E3F35)
    val Coral: Color get() = if (dark) Color(0xFF3A2428) else Color(0xFFFDE9E6)
    val CoralStrong: Color get() = if (dark) Color(0xFFF0907F) else Color(0xFFEE7B6B)
    val CoralInk: Color get() = if (dark) Color(0xFFF4C9C0) else Color(0xFF8E3F35)
    val Sage: Color get() = if (dark) Color(0xFF183A30) else Color(0xFFE4F5EC)
    val SageStrong: Color get() = if (dark) Color(0xFF5ED3B9) else Color(0xFF2BB3A3)
    val SageInk: Color get() = if (dark) Color(0xFFA6DCC2) else Color(0xFF2F6B50)
    /** A one-off colour with its night twin. */
    fun c(light: Long, night: Long): Color = Color(if (dark) night else light)
    /** Soft inset on a coloured card: translucent white by day, a light shade of black at night. */
    fun veil(alpha: Float): Color = if (dark) Color(0x2E000000) else Color.White.copy(alpha = alpha)

    val Expense: Color get() = Ink

    /** Soft elevation for white cards (navy-tinted, low). */
    // Android multiplies this alpha by its own shadow alpha (about 19% spot, 4% ambient), so near-opaque reads soft
    val ShadowTint: Color get() = if (dark) Color(0xFF000000) else Color(0xB30B4F8A)

    // validated chart colors (dataviz validator): fixed categorical order, brighter at night
    val ChartCats: List<Color> get() = if (dark) listOf(Color(0xFF5CC2F2), Color(0xFFF0C46A), Color(0xFF5ED3B9), Color(0xFFC2A6E6), Color(0xFFF0907F))
        else listOf(Color(0xFF1F9AD9), Color(0xFFE5B400), Color(0xFF2BB3A3), Color(0xFF8B6FD6), Color(0xFFEE7B6B))
    val Heat: List<Color> get() = if (dark) listOf(Color(0xFF1A2B3E), Color(0xFF1F4A6B), Color(0xFF2770A0), Color(0xFF3B9BD6), Color(0xFF8FD0F7))
        else listOf(Color(0xFFE6F5FC), Color(0xFFBCE3F7), Color(0xFF7CC8F0), Color(0xFF1FA3E6), Color(0xFF0B4F8A))

}

/** A pastel family used for icon wells, chips and chart segments. */
/** tint = pill background (neutral on purpose: colors never clash), base = icon tile, strong = charts, ink = text. */
enum class Tone {
    MINT, SKY, LAV, PEACH, BUTTER, PINK, CORAL, SAGE;

    val tint: Color get() = K.Field
    val base: Color get() = when (this) { MINT -> K.Mint; SKY -> K.Sky; LAV -> K.Lav; PEACH -> K.Peach; BUTTER -> K.Butter; PINK -> K.PinkT; CORAL -> K.Coral; SAGE -> K.Sage }
    val strong: Color get() = when (this) { MINT -> K.MintStrong; SKY -> K.SkyStrong; LAV -> K.LavStrong; PEACH -> K.PeachStrong; BUTTER -> K.ButterStrong; PINK -> K.PinkStrong; CORAL -> K.CoralStrong; SAGE -> K.SageStrong }
    val ink: Color get() = when (this) { MINT -> K.MintInk; SKY -> K.SkyInk; LAV -> K.LavInk; PEACH -> K.PeachInk; BUTTER -> K.ButterInk; PINK -> K.PinkInk; CORAL -> K.CoralInk; SAGE -> K.SageInk }

    companion object {
        fun of(name: String): Tone = entries.firstOrNull { it.name.equals(name, true) } ?: MINT
    }
}

/**
 * Nunito (rounded variable font, OFL): friendly, cozy, very readable numbers.
 * Every requested weight is drawn heavier (Normal -> 600, SemiBold -> 800 ...) so the whole app reads
 * a little chunkier and friendlier, without touching each screen.
 */
private val heavier = mapOf(300 to 480, 400 to 600, 500 to 680, 600 to 720, 700 to 800, 800 to 850, 900 to 920)

@OptIn(ExperimentalTextApi::class)
val Nunito = FontFamily(
    heavier.map { (w, drawn) ->
        Font(R.font.nunito, weight = FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(drawn)))
    }
)

private fun s(size: Int, weight: FontWeight = FontWeight.Normal, color: Color = Color.Unspecified, spacing: Float = 0f, line: Int = 0) =
    TextStyle(fontFamily = Nunito, fontSize = size.sp, fontWeight = weight, color = color, letterSpacing = spacing.sp,
        lineHeight = if (line > 0) line.sp else androidx.compose.ui.unit.TextUnit.Unspecified)

private fun typography() = Typography(
    headlineLarge = s(40, FontWeight.SemiBold, spacing = -1.4f),
    headlineSmall = s(24, FontWeight.SemiBold, spacing = -0.5f),
    titleLarge = s(20, FontWeight.SemiBold),
    titleMedium = s(18, FontWeight.SemiBold),
    titleSmall = s(15, FontWeight.Medium),
    bodyLarge = s(15),
    bodyMedium = s(14, line = 20),
    bodySmall = s(13),
    labelLarge = s(14, FontWeight.Medium),
    labelMedium = s(12, FontWeight.Medium),
    labelSmall = s(11, FontWeight.Medium),
)

/** Start of today, refreshed every minute by [isDarkTheme]; key anything that must roll over at midnight on it. */
object AppClock { var day by androidx.compose.runtime.mutableLongStateOf(id.catet.app.data.startOfDay()) }

/** Light, dark or follow the phone; "gelap otomatis malam" turns dark between 18.00 and 06.00. */
@Composable
fun isDarkTheme(): Boolean {
    val system = androidx.compose.foundation.isSystemInDarkTheme()
    var hour by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) }
    // re-check the clock every minute so the scheduled switch happens while the app is open
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            AppClock.day = id.catet.app.data.startOfDay()
        }
    }
    val night = hour >= 18 || hour < 6
    return when {
        id.catet.app.data.Prefs.autoNight && night -> true
        id.catet.app.data.Prefs.theme == "dark" -> true
        id.catet.app.data.Prefs.theme == "light" -> false
        else -> system
    }
}

@Composable
fun CatetTheme(content: @Composable () -> Unit) {
    val dark = isDarkTheme()
    K.dark = dark
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        (view.context as? android.app.Activity)?.window?.let { w ->
            androidx.core.view.WindowCompat.getInsetsController(w, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val scheme = if (dark) androidx.compose.material3.darkColorScheme(
        primary = K.Primary, onPrimary = K.OnPrimary, primaryContainer = K.PrimarySoft, onPrimaryContainer = K.Ink,
        secondary = K.SkyInk, background = K.Bg, surface = K.Sheet, onSurface = K.Ink, onBackground = K.Ink,
        surfaceContainerLow = K.Sheet, surfaceContainer = K.Sheet, surfaceContainerHigh = K.Sheet,
        outline = K.Line, error = K.Danger,
    ) else lightColorScheme(
        primary = K.Primary, onPrimary = Color.White, primaryContainer = K.PrimarySoft, onPrimaryContainer = K.Ink,
        secondary = K.SkyInk, background = K.Bg, surface = K.Sheet, onSurface = K.Ink, onBackground = K.Ink,
        surfaceContainerLow = K.Sheet, surfaceContainer = K.Sheet, surfaceContainerHigh = K.Sheet,
        outline = K.Line, error = K.Primary,
    )
    val type = androidx.compose.runtime.remember { typography() }
    MaterialTheme(colorScheme = scheme, typography = type) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides K.Ink, content = content)
    }
}
