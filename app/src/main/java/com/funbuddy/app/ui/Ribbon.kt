package com.funbuddy.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.funbuddy.app.R

/** What the ribbon on Profile runs through, from top to bottom. It goes left through one row and right through the next. */
internal enum class Stop { Banner, Counters, Latest, Badges, FarMedals, NearMedals, Bow }

/** Where the ribbon goes. The parts of the page tell their place with [ribbonStop], so it follows any screen and text size. */
internal class RibbonRoute {
    var page: LayoutCoordinates? = null
    val stops = mutableStateMapOf<Stop, Offset>()
}

/** The ribbon passes the point [x], [y] of this part, both in parts of its size. */
internal fun Modifier.ribbonStop(route: RibbonRoute, stop: Stop, x: Float = 0.5f, y: Float = 0.5f) = onPlaced { part ->
    val size = part.size.toSize()
    route.page?.let { route.stops[stop] = it.localPositionOf(part, Offset(size.width * x, size.height * y)) }
}

private val Edge = Color(0xFF9E1430)
private val Lit = listOf(Color(0xFFD3203F), Color(0xFFFF4D66), Color(0xFFF93A55), Color(0xFFD3203F))
private val Shaded = listOf(Color(0xFFB81733), Color(0xFFEB3550), Color(0xFFEB3550), Color(0xFFB81733))
private const val PIECES = 20

/** Half the height of the ribbon, how far it leans, and how close it comes to the sides. */
private val Half = 7.5.dp
private val Lean = 2.5.dp
private val Side = 10.dp

/** Draws the ribbon behind the page. */
internal fun Modifier.ribbon(route: RibbonRoute) = onPlaced { route.page = it }.drawWithCache {
    val at = Stop.entries.mapNotNull { route.stops[it] }
    val runs = if (at.size == Stop.entries.size) runs(at, size, Side.toPx()) else emptyList()
    val up = Offset(Lean.toPx(), -Half.toPx())
    val sides = runs.map { run -> run.map { it + up } to run.map { it - up } }
    val faces = sides.map { (top, bottom) -> line(top + bottom.reversed()).apply { close() } }
    val edges = sides.map { (top, bottom) -> line(top).apply { addPath(line(bottom)) } }
    val stroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)
    val lit = Brush.horizontalGradient(Lit)
    val shaded = Brush.horizontalGradient(Shaded)
    onDrawBehind {
        // Every second run is the back of the ribbon, so it lies under its neighbours.
        for (back in listOf(true, false)) faces.forEachIndexed { i, face ->
            if ((i % 2 == 1) == back) {
                drawPath(face, if (back) shaded else lit)
                drawPath(edges[i], Edge, style = stroke)
            }
        }
    }
}

private fun line(points: List<Offset>) = Path().apply {
    points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
}

/** The middle line of the ribbon, cut where it turns at a side. [at] is one point for each [Stop]. */
private fun runs(at: List<Offset>, size: Size, side: Float): List<List<Offset>> {
    val middle = size.width / 2
    fun turn(i: Int) = Offset(if (i % 2 == 0) size.width - side else side, (at[i].y + at[i + 1].y) / 2)
    val first = turn(0).let { curve(at[0], Offset(it.x, at[0].y), it, it) }
    val rows = (1 until at.lastIndex).map { i ->
        val from = turn(i - 1)
        val to = turn(i)
        val y = at[i].y
        val pull = (from.x - middle) * 0.4f
        val rise = size.width * if (from.x < to.x) -0.008f else 0.008f // a little slope looks more like cloth
        curve(from, Offset(from.x, y), Offset(middle + pull, y - rise), Offset(middle, y)) +
            curve(Offset(middle, y), Offset(middle - pull, y + rise), Offset(to.x, y), to).drop(1)
    }
    val end = at.last()
    val last = turn(at.lastIndex - 1).let { curve(it, Offset(it.x, end.y), Offset((it.x + end.x) / 2, end.y), end) }
    return listOf(first) + rows + listOf(last)
}

private fun curve(a: Offset, b: Offset, c: Offset, d: Offset) = List(PIECES + 1) {
    val t = it / PIECES.toFloat()
    val s = 1 - t
    a * (s * s * s) + b * (3 * s * s * t) + c * (3 * s * t * t) + d * (t * t * t)
}

private val BannerWidth = 296.dp

/** The [name] on the start of the ribbon. A long one gets smaller letters. */
@Composable
internal fun NameBanner(name: String, modifier: Modifier = Modifier) = Box(modifier.width(BannerWidth).aspectRatio(1000f / 267f), Alignment.TopCenter) {
    Image(painterResource(R.drawable.ribbon_banner), null, Modifier.fillMaxSize())
    val density = LocalDensity.current
    // The banner does not grow with the text size setting, so the name does not either.
    val style = with(density) { MaterialTheme.typography.headlineLarge.copy(fontSize = 34.dp.toSp(), lineHeight = 40.dp.toSp()) }
    val wide = rememberTextMeasurer().measure(name, style, maxLines = 1, softWrap = false).size.width
    val fit = (with(density) { NameWidth.toPx() } / wide).coerceAtMost(1f)
    Box(Modifier.offset(y = 3.dp).width(BannerWidth).aspectRatio(BannerWidth / 48.dp), Alignment.Center) {
        OutlinedText(name, style.copy(fontSize = style.fontSize * fit), edge = Edge, width = 5.dp)
    }
}

private val NameWidth: Dp = 216.dp
