package id.catet.app.ui

import id.catet.app.ui.screens.HoldingScreen
import id.catet.app.ui.screens.DebtsScreen
import id.catet.app.ui.screens.ZakatScreen
import id.catet.app.ui.screens.DetectScreen
import id.catet.app.ui.screens.AchieveScreen
import id.catet.app.ui.screens.DebtDetailScreen
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.catet.app.data.AppViewModel
import id.catet.app.ui.components.CatIcon
import androidx.compose.runtime.CompositionLocalProvider
import id.catet.app.ui.components.LocalOverlayHost
import id.catet.app.ui.components.OverlayHost
import id.catet.app.ui.components.OverlayHostView
import id.catet.app.ui.components.pressable
import id.catet.app.ui.screens.AccountDetailScreen
import id.catet.app.ui.screens.AccountEditScreen
import id.catet.app.ui.screens.AddTransactionScreen
import id.catet.app.ui.screens.AllTypesScreen
import id.catet.app.ui.screens.AssetsScreen
import id.catet.app.ui.screens.BookmarksScreen
import id.catet.app.ui.screens.CategoriesScreen
import id.catet.app.ui.screens.CategoryAddScreen
import id.catet.app.ui.screens.GoalsScreen
import id.catet.app.ui.screens.HomeScreen
import id.catet.app.ui.screens.LedgerDetailScreen
import id.catet.app.ui.screens.LedgersScreen
import id.catet.app.ui.screens.RecurringScreen
import id.catet.app.ui.screens.ReimburseScreen
import id.catet.app.ui.screens.ReportsScreen
import id.catet.app.ui.screens.SearchScreen
import id.catet.app.ui.screens.SettingsScreen
import id.catet.app.ui.theme.K
import id.catet.app.ui.components.screenBg
import id.catet.app.ui.components.WIDE_FROM
import id.catet.app.ui.components.LocalWide
import id.catet.app.ui.components.Centered
import id.catet.app.ui.components.CatetLogo
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding

/**
 * Routes. The four tabs (Catatan, Laporan, Aset, Saya) live on the base layer; everything else is pushed on top.
 * Use the helper functions for routes with arguments, e.g. nav.go(R.add()) or nav.go(R.account(id)).
 */
object R {
    // tabs
    const val HOME = "home"; const val REPORTS = "reports"; const val ASSETS = "assets"; const val ME = "me"
    // pushed screens
    const val SEARCH = "search"; const val CATEGORIES = "categories"; const val LEDGERS = "ledgers"
    const val RECURRING = "recurring"; const val REIMBURSE = "reimburse"; const val BOOKMARKS = "bookmarks"; const val GOALS = "goals"
    fun add(editId: Long = 0) = "add/$editId"
    fun categoryAdd(kind: String, editId: Long = 0, parentId: Long = 0) = "category_add/$kind/$editId/$parentId"
    fun ledger(id: Long) = "ledger/$id"
    fun account(id: Long) = "account/$id"
    fun holding(id: Long) = "holding/$id"
    fun debt(id: Long) = "debt/$id"
    const val DEBTS = "debts"
    const val DETECT = "detect"
    const val ACHIEVE = "achieve"
    const val ZAKAT = "zakat"
    fun accountEdit(id: Long = 0) = "account_edit/$id"
    fun types(kind: String) = "types/$kind"
}

/** Route of the NavHost's base layer: the tabs live there, sub-screens are pushed on top of it. */
private const val MAIN = "main"

class Nav(private val c: NavHostController, private val selectTab: (String) -> Unit) {
    fun go(route: String) = c.navigate(route) { launchSingleTop = true }
    fun tab(route: String) {
        selectTab(route)
        if (c.currentDestination?.route != MAIN) c.popBackStack(MAIN, inclusive = false)
    }
    fun back() { c.popBackStack() }
}

private val tabs = listOf(R.HOME, R.REPORTS, R.ASSETS, R.ME)

@Composable
fun CatetApp() {
    val vm: AppViewModel = viewModel()
    val data by vm.data.collectAsStateWithLifecycle()
    val controller = rememberNavController()
    var tab by rememberSaveable { mutableStateOf(R.HOME) }
    val nav = remember(controller) { Nav(controller) { tab = it } }
    val entry by controller.currentBackStackEntryAsState()
    val onMain = (entry?.destination?.route ?: MAIN) == MAIN
    val overlays = remember { OverlayHost() }

    // The system splash stays up until data is loaded (MainActivity), so there is no second splash here.
    if (!data.loaded) { Box(Modifier.fillMaxSize().background(K.Bg)); return }
    if (!id.catet.app.data.Prefs.onboarded) { id.catet.app.ui.screens.OnboardingScreen(data, vm); return }
    // Widget taps: open Catat (with the chosen category) or the budget sheet on Beranda.
    androidx.compose.runtime.LaunchedEffect(id.catet.app.data.LaunchAction.add) {
        if (id.catet.app.data.LaunchAction.add) {
            id.catet.app.data.LaunchAction.add = false
            vm.startAdd("out"); vm.startAddCategory(id.catet.app.data.LaunchAction.category)
            nav.go(R.add())
        }
    }
    androidx.compose.runtime.LaunchedEffect(id.catet.app.data.LaunchAction.budget) {
        if (id.catet.app.data.LaunchAction.budget) { tab = R.HOME; while (controller.previousBackStackEntry != null) controller.popBackStack() }
    }
    androidx.compose.runtime.LaunchedEffect(id.catet.app.data.LaunchAction.achieve) {
        if (id.catet.app.data.LaunchAction.achieve) { id.catet.app.data.LaunchAction.achieve = false; nav.go(R.ACHIEVE) }
    }
    androidx.compose.runtime.LaunchedEffect(id.catet.app.data.LaunchAction.review) {
        if (id.catet.app.data.LaunchAction.review) { tab = R.HOME; while (controller.previousBackStackEntry != null) controller.popBackStack() }
    }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val wide = maxWidth >= WIDE_FROM
    CompositionLocalProvider(LocalOverlayHost provides overlays, LocalWide provides wide) { Box(Modifier.fillMaxSize().screenBg()) {
        // Tabs stay composed once visited, so switching tabs only shows what is already built.
        // Tablets: side rail on the left, Beranda in two columns, the other tabs centred.
        ShowIf(onMain) {
            androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
                if (wide) SideRail(tab, nav)
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    TabsHost(tabs.indexOf(tab)) { i ->
                        when (i) {
                            0 -> HomeScreen(data, vm, nav)
                            1 -> Centered { ReportsScreen(data, vm, nav) }
                            2 -> Centered { AssetsScreen(data, vm, nav) }
                            else -> Centered { SettingsScreen(data, vm, nav) }
                        }
                    }
                }
            }
        }
        NavHost(controller, startDestination = MAIN,
            enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None }, popExitTransition = { ExitTransition.None }) {
            composable(MAIN) { /* transparent: the tabs above show through */ }
            composable("add/{edit}", listOf(navArgument("edit") { type = NavType.LongType })) { e ->
                Screen { AddTransactionScreen(data, vm, nav, e.arguments?.getLong("edit") ?: 0L) }
            }
            composable(R.SEARCH) { Screen { SearchScreen(data, vm, nav) } }
            composable(R.CATEGORIES) { Screen { CategoriesScreen(data, vm, nav) } }
            composable("category_add/{kind}/{edit}/{parent}", listOf(
                navArgument("kind") { type = NavType.StringType },
                navArgument("edit") { type = NavType.LongType },
                navArgument("parent") { type = NavType.LongType },
            )) { e ->
                Screen { CategoryAddScreen(data, vm, nav, e.arguments?.getString("kind") ?: "out", e.arguments?.getLong("edit") ?: 0L, e.arguments?.getLong("parent") ?: 0L) }
            }
            composable(R.LEDGERS) { Screen { LedgersScreen(data, vm, nav) } }
            composable("ledger/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
                Screen { LedgerDetailScreen(data, vm, nav, e.arguments?.getLong("id") ?: 0L) }
            }
            composable(R.DEBTS) { Screen { DebtsScreen(data, vm, nav) } }
            composable(R.DETECT) { Screen { DetectScreen(data, vm, nav) } }
            composable(R.ACHIEVE) { Screen { AchieveScreen(data, nav) { vm.startAdd("out"); nav.go(R.add()) } } }
            composable(R.ZAKAT) { Screen { ZakatScreen(data, vm, nav) } }
            composable("debt/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
                Screen { DebtDetailScreen(data, vm, nav, e.arguments?.getLong("id") ?: 0L) }
            }
            composable("holding/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
                Screen { HoldingScreen(data, vm, nav, e.arguments?.getLong("id") ?: 0L) }
            }
            composable("account/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
                Screen { AccountDetailScreen(data, vm, nav, e.arguments?.getLong("id") ?: 0L) }
            }
            composable("account_edit/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
                Screen { AccountEditScreen(data, vm, nav, e.arguments?.getLong("id") ?: 0L) }
            }
            composable("types/{kind}", listOf(navArgument("kind") { type = NavType.StringType })) { e ->
                Screen { AllTypesScreen(data, vm, nav, e.arguments?.getString("kind") ?: "out") }
            }
            composable(R.RECURRING) { Screen { RecurringScreen(data, vm, nav) } }
            composable(R.REIMBURSE) { Screen { ReimburseScreen(data, vm, nav) } }
            composable(R.BOOKMARKS) { Screen { BookmarksScreen(data, vm, nav) } }
            composable(R.GOALS) { Screen { GoalsScreen(data, vm, nav) } }
        }
        if (onMain && !wide) BottomBar(tab, nav, Modifier.align(Alignment.BottomCenter))
        // Back from another tab returns to Beranda first.
        BackHandler(enabled = onMain && tab != R.HOME) { tab = R.HOME }
        // Opaque strip behind the status bar: scrolled content no longer runs under the clock and icons.
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(K.Band))
        OverlayHostView(overlays)
        UndoBar(vm, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = if (onMain && !wide) 92.dp else 18.dp).let { if (wide) it.widthIn(max = 480.dp) else it })
    } }
    }
}

/** "Catatan dihapus · Urungkan" for 4.5 seconds after a record is deleted. */
@Composable
private fun UndoBar(vm: AppViewModel, modifier: Modifier) {
    val t = vm.undoTxn ?: return
    androidx.compose.runtime.LaunchedEffect(t) { kotlinx.coroutines.delay(4_500); vm.dismissUndo() }
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth().shadow(10.dp, androidx.compose.foundation.shape.RoundedCornerShape(22.dp), spotColor = K.Ink.copy(alpha = 0.25f))
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)).background(if (K.dark) K.Field.copy(alpha = 0.95f) else K.Tile) // K.Tile is see-through in dark mode
            .border(1.dp, K.Line, androidx.compose.foundation.shape.RoundedCornerShape(22.dp)).padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Text(
            "Catatan dihapus", fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = K.Ink,
            modifier = Modifier.weight(1f).padding(vertical = 14.dp),
        )
        androidx.compose.material3.Text(
            "Urungkan", fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = K.Navy,
            modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).pressable { vm.undoDelete() }.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

/** Opaque full-size surface for pushed sub-screens. */
@Composable
private fun Screen(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize().screenBg(K.Sheet)) { Centered { content() } }

/**
 * Keeps [content] composed, measured and recorded in its own layer; when not [visible] it is parked
 * off-screen (not drawn, no touches), so bringing it back is just a layer move.
 */
@Composable
private fun ShowIf(visible: Boolean, content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEach { it.placeWithLayer(if (visible) 0 else constraints.maxWidth * 2, 0) }
        }
    }
}

/** Composes each tab the first time it is opened and keeps it; the current one is on screen, the rest parked off-screen. */
@Composable
private fun TabsHost(current: Int, content: @Composable (Int) -> Unit) {
    val visited = remember { mutableStateListOf<Int>() }
    if (current !in visited) visited.add(current)
    Layout({ visited.forEach { i -> key(i) { Box(Modifier.layoutId(i)) { content(i) } } } }) { measurables, constraints ->
        val placeables = measurables.map { it.layoutId to it.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEach { (id, p) -> p.placeWithLayer(if (id == current) 0 else constraints.maxWidth * 2, 0) }
        }
    }
}

/** catet bottom bar (Biru Cerah r7): full-width white board lifted by a soft shadow; the active tab gets a yellow mark, a light blue pill and navy label. */
@Composable
private fun BottomBar(tab: String, nav: Nav, modifier: Modifier) {
    Column(modifier.fillMaxWidth().shadow(14.dp, androidx.compose.ui.graphics.RectangleShape, clip = false, ambientColor = K.ShadowTint, spotColor = K.ShadowTint).background(K.Card)) {
        Row(Modifier.fillMaxWidth().height(66.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            NavItem("Beranda", 0, tab == R.HOME) { nav.tab(R.HOME) }
            NavItem("Laporan", 1, tab == R.REPORTS) { nav.tab(R.REPORTS) }
            NavItem("Aset", 2, tab == R.ASSETS) { nav.tab(R.ASSETS) }
            NavItem("Saya", 3, tab == R.ME) { nav.tab(R.ME) }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

/** Tablet navigation: white rail on the left edge with the same four tabs, stacked. */
@Composable
private fun SideRail(tab: String, nav: Nav) {
    androidx.compose.foundation.layout.Row(Modifier.fillMaxHeight()) {
        Column(
            Modifier.fillMaxHeight().width(92.dp).shadow(10.dp, androidx.compose.ui.graphics.RectangleShape, clip = false, ambientColor = K.ShadowTint, spotColor = K.ShadowTint).background(K.Card).statusBarsPadding().navigationBarsPadding().padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CatetLogo(34.dp)
            Spacer(Modifier.height(18.dp))
            listOf(Triple("Beranda", 0, R.HOME), Triple("Laporan", 1, R.REPORTS), Triple("Aset", 2, R.ASSETS), Triple("Saya", 3, R.ME)).forEach { (label, icon, route) ->
                val on = tab == route
                Box(Modifier.size(width = 80.dp, height = 68.dp).clip(RoundedCornerShape(16.dp)).pressable(label) { nav.tab(route) }, contentAlignment = Alignment.Center) {
                    if (on) Box(Modifier.align(Alignment.CenterStart).size(width = 4.dp, height = 28.dp).clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)).background(K.Sun))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(width = 56.dp, height = 32.dp).clip(RoundedCornerShape(16.dp)).background(if (on) K.NavPill else Color.Transparent), contentAlignment = Alignment.Center) { NavGlyph(icon, on) }
                        Spacer(Modifier.height(3.dp))
                        Text(label, fontSize = 12.5.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) K.Navy else K.Muted, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(label: String, icon: Int, on: Boolean, onClick: () -> Unit) {
    // Active tab: short yellow mark on the top edge, light blue pill behind the blue icon (yellow fill), navy bold label.
    Box(Modifier.weight(1f).fillMaxHeight().pressable(label, onClick), contentAlignment = Alignment.Center) {
        if (on) Box(Modifier.align(Alignment.TopCenter).size(width = 28.dp, height = 4.dp).clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)).background(K.Sun))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(width = 58.dp, height = 32.dp).clip(RoundedCornerShape(16.dp)).background(if (on) K.NavPill else Color.Transparent), contentAlignment = Alignment.Center) { NavGlyph(icon, on) }
            Spacer(Modifier.height(3.dp))
            Text(label, fontSize = 12.5.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) K.Navy else K.Muted, maxLines = 1)
        }
    }
}

@Composable
private fun NavGlyph(icon: Int, on: Boolean) {
    androidx.compose.foundation.Canvas(Modifier.size(23.dp)) {
        val u = size.width / 36f
        // outlines a touch heavier and darker so inactive tabs still read clearly
        val line = if (on) K.Primary else K.Muted
        val st = androidx.compose.ui.graphics.drawscope.Stroke(2.7f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        fun p(block: androidx.compose.ui.graphics.Path.() -> Unit) = androidx.compose.ui.graphics.Path().apply(block)
        fun fillStroke(path: androidx.compose.ui.graphics.Path, fill: Color) { if (on) drawPath(path, fill); drawPath(path, line, style = st) }
        when (icon) {
            0 -> {
                fillStroke(p { moveTo(5 * u, 16 * u); lineTo(18 * u, 5 * u); lineTo(31 * u, 16 * u); lineTo(31 * u, 30.5f * u); quadraticTo(31 * u, 33 * u, 28.5f * u, 33 * u); lineTo(7.5f * u, 33 * u); quadraticTo(5 * u, 33 * u, 5 * u, 30.5f * u); close() }, K.Sun)
                fillStroke(p { addRoundRect(androidx.compose.ui.geometry.RoundRect(14.5f * u, 21 * u, 21.5f * u, 33 * u, 1.5f * u, 1.5f * u)) }, K.Card)
            }
            1 -> {
                fillStroke(p { addOval(androidx.compose.ui.geometry.Rect(5 * u, 5 * u, 31 * u, 31 * u)) }, K.Sun)
                drawPath(p { moveTo(18 * u, 5 * u); lineTo(18 * u, 18 * u); lineTo(31 * u, 18 * u) }, line, style = st)
            }
            2 -> {
                fillStroke(p { addRoundRect(androidx.compose.ui.geometry.RoundRect(4 * u, 9 * u, 32 * u, 30 * u, 4 * u, 4 * u)) }, K.Sun)
                fillStroke(p { addRoundRect(androidx.compose.ui.geometry.RoundRect(21 * u, 16 * u, 32 * u, 23 * u, 3.5f * u, 3.5f * u)) }, K.Card)
            }
            else -> {
                fillStroke(p { addOval(androidx.compose.ui.geometry.Rect(12 * u, 7 * u, 24 * u, 19 * u)) }, K.Sun)
                drawPath(p { moveTo(7 * u, 31 * u); cubicTo(8.8f * u, 25.7f * u, 13 * u, 23 * u, 18 * u, 23 * u); cubicTo(23 * u, 23 * u, 27.2f * u, 25.7f * u, 29 * u, 31 * u) }, line, style = st)
            }
        }
    }
}
