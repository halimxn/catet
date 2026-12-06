package id.catet.app.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * catet line icons (Biru Cerah): a blue line, one teal detail and a flat pale-yellow patch set off the
 * outline, drawn on a 24 grid. The shapes live in [IconPaths], generated from
 * desain/redesain-biru/ikon/icons.py so the mockup and the app share the same drawing.
 * The palette stays light in dark mode on purpose, like the PDF. No pig imagery anywhere.
 */
private val IconBlue = Color(0xFF105898)
private val IconTeal = Color(0xFF2FB0AC)
private val IconYellow = Color(0xFFF4E77E)
private const val GRID = 24f
private const val STROKE = 1.65f

/** Drawn once per (key, pixel size, variant) into a bitmap and reused: cheap while scrolling. */
private val bitmapCache = HashMap<String, ImageBitmap>()

internal fun cachedBitmap(id: String, px: Int, grid: Float, draw: DrawScope.() -> Unit): ImageBitmap =
    bitmapCache.getOrPut("$id@$px") {
        val bmp = ImageBitmap(px, px)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(bmp), Size(px.toFloat(), px.toFloat())) {
            val k = px / grid
            scale(k, k, pivot = Offset.Zero) { draw() }
        }
        bmp
    }

private val pathCache = HashMap<String, List<Pair<Int, Path>>>()

private fun layersOf(key: String): List<Pair<Int, Path>> = pathCache.getOrPut(key) {
    val src = IconPaths[key] ?: IconPaths.getValue("coin")
    src.map { (kind, d) -> kind to PathParser().parsePathString(d).toPath() }
}

/** [onBlue] draws the lines white, for an icon sitting on a solid blue circle. */
private fun DrawScope.drawIcon(key: String, onBlue: Boolean) {
    val stroke = Stroke(STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round)
    for ((kind, path) in layersOf(key)) when (kind) {
        0 -> drawPath(path, IconYellow)
        1 -> drawPath(path, if (onBlue) Color.White else IconBlue, style = stroke)
        else -> drawPath(path, if (onBlue) Color.White else IconTeal, style = stroke)
    }
}

@Composable
fun CatIcon(key: String, size: Dp = 40.dp, modifier: Modifier = Modifier, onBlue: Boolean = false) {
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(1)
    val bmp = remember(key, px, onBlue) { cachedBitmap("icon:$key:$onBlue", px, GRID) { drawIcon(key, onBlue) } }
    Spacer(modifier.size(size).drawBehind { drawImage(bmp) })
}

/** Line icon as an Android bitmap (home-screen widgets). */
fun illusBitmap(key: String, px: Int): android.graphics.Bitmap =
    cachedBitmap("icon:$key:false", px, GRID) { drawIcon(key, false) }.asAndroidBitmap()
