package com.funbuddy.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.Item
import com.funbuddy.app.data.StarterGifs
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

private val Place = 118.dp
private val StringY = 12.dp

/** Starter art, for the places the user has not filled yet: picture, name, background. Stickers first, then GIFs. */
private val StickerArt = listOf(
    Triple(R.drawable.sticker_cool_kitten, R.string.art_kitten, Color(0xFF3FD0E0)),
    Triple(R.drawable.sticker_happy_puppy, R.string.art_puppy, Color(0xFFB98A5E)),
    Triple(R.drawable.sticker_good_vibes, R.string.art_good_vibes, Color(0xFFFFD766)),
)
private val Starters = (StickerArt + StarterGifs.filter { !it.posed }.map { Triple(it.art, it.label, Color(it.color)) }).distinctBy { it.first }

private val Pegs = listOf(FunColors.Red, FunColors.Purple, FunColors.Green, FunColors.Blue)

/**
 * Photos of [newest] that swing on a string, then starter art up to the edge of the screen. The string is empty while
 * [newest] is null. A tap opens the page where the thing lives.
 */
@Composable
internal fun PhotoLine(newest: List<Item>?, modifier: Modifier, onTab: (Tab) -> Unit) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val places = ceil(maxWidth / Place).toInt()
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        if (newest == null) repeat(places) { Hanger(it) {} }
        else {
            newest.forEachIndexed { i, item ->
                key(item.id) { Hanger(i) { Photo(i, item.tint, { onTab(item.tab) }) { ItemPicture(item) } } }
            }
            Starters.take((places - newest.size).coerceAtLeast(0)).forEachIndexed { n, (art, label, color) ->
                val i = newest.size + n
                val tab = if (n < StickerArt.size) Tab.Stickers else Tab.Gifs
                key(art) { Hanger(i) { Photo(i, color, { onTab(tab) }) { Image(painterResource(art), stringResource(label)) } } }
            }
        }
    }
}

/** One stretch of the string, pulled down a little in the middle, where something hangs. */
@Composable
private fun Hanger(index: Int, photo: @Composable () -> Unit) = Box(
    Modifier.width(Place).padding(bottom = 10.dp).drawBehind {
        val high = StringY.toPx() - 7.dp.toPx()
        val string = Path().apply {
            moveTo(0f, high)
            quadraticTo(size.width * 0.3f, StringY.toPx(), size.width / 2, StringY.toPx())
            quadraticTo(size.width * 0.7f, StringY.toPx(), size.width, high)
        }
        drawPath(string, Color(0xFFC79A5B), style = Stroke(2.5.dp.toPx()))
    },
    contentAlignment = Alignment.TopCenter,
) { Box(Modifier.popIn(index + 3)) { photo() } }

@Composable
private fun Photo(index: Int, color: Color, onClick: () -> Unit, picture: @Composable () -> Unit) {
    val time by rememberInfiniteTransition(label = "swing").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "time",
    )
    Box(
        Modifier.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, StringY.toPx() / size.height)
            rotationZ = sin((time + index * 0.29f) * 2 * PI).toFloat() * 3.5f
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            Modifier.padding(top = StringY + 4.dp).bouncyClick(onClick).shadow(4.dp, RoundedCornerShape(8.dp)).background(Color.White)
                .padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 18.dp).size(90.dp).background(color, RoundedCornerShape(4.dp)).padding(6.dp),
            contentAlignment = Alignment.Center,
        ) { picture() }
        val peg = Pegs[index % Pegs.size]
        Canvas(Modifier.offset(y = StringY - 9.dp).size(10.dp, 24.dp)) {
            val round = CornerRadius(3.dp.toPx())
            drawRoundRect(peg, cornerRadius = round)
            drawRoundRect(lerp(peg, Color.White, 0.35f), size = Size(size.width * 0.4f, size.height), cornerRadius = round)
            drawLine(lerp(peg, Color.Black, 0.35f), Offset(0f, 9.dp.toPx()), Offset(size.width, 9.dp.toPx()), 2.dp.toPx())
        }
    }
}
