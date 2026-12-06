package id.catet.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tablet support. A window at least [WIDE_FROM] wide (tablets, both orientations) gets a side rail instead
 * of the bottom bar, Beranda in two columns, and every other screen centred at a readable width.
 * Phones are unchanged.
 */
val WIDE_FROM: Dp = 600.dp
val LocalWide = compositionLocalOf { false }

/** Max width of a single-column screen on a tablet: about one and a half phones. */
val READABLE_WIDTH: Dp = 720.dp

/** Centres [content] at [max] width; a no-op on phones, which are narrower than [max]. */
@Composable
fun Centered(max: Dp = READABLE_WIDTH, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = max).fillMaxHeight()) { content() }
    }
}

/**
 * A tab screen in one scrolling column on phones, or two independently scrolling columns on tablets
 * ([first] left, [second] right). Phones keep the 120dp tail that clears the bottom bar.
 */
@Composable
fun AdaptiveTwoColumn(first: @Composable ColumnScope.() -> Unit, second: @Composable ColumnScope.() -> Unit) {
    if (LocalWide.current) {
        Row(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 28.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { first(); Spacer(Modifier.height(28.dp)) }
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = 64.dp)) { second(); Spacer(Modifier.height(28.dp)) }
        }
    } else {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
            first(); second(); Spacer(Modifier.height(120.dp))
        }
    }
}
