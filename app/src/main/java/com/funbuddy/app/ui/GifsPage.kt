package com.funbuddy.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.Filter
import com.funbuddy.app.data.Gif
import com.funbuddy.app.data.MyGif
import com.funbuddy.app.data.StarterGifs
import com.funbuddy.app.data.Store
import com.funbuddy.app.data.visible
import com.funbuddy.app.maker.GifModel
import com.funbuddy.app.maker.Motion
import com.funbuddy.app.maker.at
import com.funbuddy.app.maker.beats
import com.funbuddy.app.maker.drawBeat
import com.funbuddy.app.maker.fileOf
import com.funbuddy.app.maker.loop
import com.funbuddy.app.maker.picture
import kotlin.math.roundToInt

@Composable
fun GifsPage(store: Store, model: GifModel, onSettings: () -> Unit, onAdd: () -> Unit) {
    var filter by rememberSaveable { mutableStateOf(Filter.All) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val mine = model.shelf.finished
    val shown = visible(StarterGifs, mine, filter, store.favorites)

    LibraryPage(R.string.tab_gifs, R.string.gif_maker, 150.dp, onSettings, onAdd) {
        wide("filters") { FilterRow(filter) { filter = it } }
        if (filter == Filter.All) wide("tv") { Television(StarterGifs) }
        if (shown.isEmpty()) wide("empty") { EmptyNote(filter) }
        itemsIndexed(shown, key = { _, gif -> gif.id }) { i, gif ->
            Box(Modifier.animateItem().popIn(i).filmStrip()) {
                when (gif) {
                    is MyGif -> GifImage(
                        gif.file, gif.words ?: stringResource(R.string.my_gif),
                        Modifier.bouncyClick { open = gif.id }.fillMaxWidth().aspectRatio(1 / gif.shape).clip(RoundedCornerShape(10.dp)),
                    )
                    is Gif -> MovingArt(gif, Modifier.bouncyClick { open = gif.id }.fillMaxWidth().aspectRatio(1f), 14.dp, corner = 10.dp)
                    else -> Unit
                }
                HeartButton(gif.id in store.favorites, { store.toggleFavorite(gif.id) }, Modifier.align(Alignment.BottomEnd))
            }
        }
    }
    StarterGifs.find { it.id == open }?.let { gif ->
        val context = LocalContext.current
        val save = rememberSaver(model)
        val share = rememberSharer(model)
        Viewer(
            gif.id in store.favorites, { store.toggleFavorite(gif.id) }, { open = null },
            actions = {
                IconTap(R.drawable.ic_share, R.string.share) { share { context.fileOf(gif) } }
                IconTap(R.drawable.ic_download, R.string.save_to_phone) { save { context.fileOf(gif) } }
            },
        ) { GifCard(gif) }
    }
    mine.find { it.id == open }?.let { gif ->
        CreationViewer(gif, model, store, R.string.delete_gif, R.string.delete_gif_ask, { open = null }) {
            GifImage(
                gif.file, gif.words ?: stringResource(R.string.my_gif),
                Modifier.heightIn(max = 460.dp).aspectRatio(1 / gif.shape).clip(RoundedCornerShape(16.dp)),
            )
        }
    }
}

@Composable
private fun GifCard(gif: Gif) = Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
    MovingArt(gif, Modifier.fillMaxSize(), 22.dp, big = true)
    if (!gif.posed) GifBadge() // it would hide the words
}

/**
 * Piece of a film strip with holes along both sides, around one picture. It also paints the [GridGap] below itself, so that
 * the pieces of a column join into one strip.
 */
private fun Modifier.filmStrip() = drawBehind {
    val high = size.height + GridGap.toPx()
    // A little too long, so that rounding leaves no line between two pieces.
    drawRect(Color(0xFF3A2466), size = Size(size.width, high + 1.dp.toPx()))
    val hole = Size(7.dp.toPx(), 8.dp.toPx())
    val count = (high / 15.dp.toPx()).roundToInt()
    val side = 4.dp.toPx()
    repeat(count) { i ->
        val y = high * (i + 0.5f) / count - hole.height / 2
        for (x in listOf(side, size.width - side - hole.width)) drawRoundRect(FunColors.Cream, Offset(x, y), hole, CornerRadius(2.dp.toPx()))
    }
}.padding(start = 15.dp, end = 15.dp, top = 6.dp)

/** A starter GIF drawn by the app, without a file. A [big] one has twice the pixels each way. */
@Composable
internal fun MovingArt(gif: Gif, modifier: Modifier, room: Dp, corner: Dp = 22.dp, big: Boolean = false) =
    if (gif.posed) {
        val loop = gif.beats.loop
        val time = rememberInfiniteTransition(label = "poses").animateFloat(
            0f, loop.toFloat(), infiniteRepeatable(tween(loop * 10, easing = LinearEasing)), label = "time",
        )
        PoseArt(gif, modifier.clip(RoundedCornerShape(corner)), big) { time.value }
    } else Box(modifier.background(Color(gif.color), RoundedCornerShape(corner)).padding(room), contentAlignment = Alignment.Center) {
        Image(painterResource(gif.art), stringResource(gif.label), Modifier.fillMaxSize().moving(gif.motion))
    }

/** A pose GIF as it is at [time], in hundredths of a second. */
@Composable
internal fun PoseArt(gif: Gif, modifier: Modifier, big: Boolean = false, time: () -> Float) {
    val resources = LocalContext.current.resources
    val shrink = if (big) 1 else 2
    val row = loaded("${gif.id}:$shrink") { resources.picture(gif.art, shrink) }
    val words = loaded("${gif.id}:words:$shrink") { resources.picture(gif.words, shrink) }
    val label = stringResource(gif.label)
    // Changes a few times a second, so the picture is not drawn again for every step of the clock.
    val beat by remember(gif) { derivedStateOf { gif.beats.at(time()) } }
    Canvas(modifier.background(Color(gif.color)).semantics { contentDescription = label }) {
        if (row != null && words != null) drawIntoCanvas {
            it.nativeCanvas.drawBeat(row.asAndroidBitmap(), words.asAndroidBitmap(), beat, size.width, size.height)
        }
    }
}

/** Repeats [motion] for ever, from the lower edge, as finished GIFs do. */
@Composable
internal fun Modifier.moving(motion: Motion): Modifier {
    val phase by rememberInfiniteTransition(label = "gif").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "phase",
    )
    return moving(motion) { phase }
}

/** The same at a [phase] (0..1) the caller controls. */
internal fun Modifier.moving(motion: Motion, phase: () -> Float) = graphicsLayer {
    val pose = motion.pose(phase())
    transformOrigin = TransformOrigin(0.5f, 1f)
    translationY = -pose.lift(size.width, size.height)
    scaleX = pose.wide
    scaleY = pose.high
    rotationZ = pose.turn
}

@Composable
internal fun GifBadge(modifier: Modifier = Modifier) = Text(
    stringResource(R.string.gif),
    style = MaterialTheme.typography.titleMedium,
    color = Color.White,
    modifier = modifier.padding(8.dp).background(FunColors.Purple, RoundedCornerShape(9.dp)).padding(horizontal = 9.dp),
)

@Composable
internal fun PlayButton(playing: Boolean, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val label = stringResource(if (playing) R.string.pause else R.string.play)
    Canvas(
        modifier.bouncyClick(onClick).semantics { contentDescription = label }.size(54.dp).background(Color(0xE6FFFFFF), CircleShape),
    ) {
        val u = size.width / 10
        if (playing) {
            drawRoundRect(color, Offset(u * 3.2f, u * 3), Size(u * 1.3f, u * 4), CornerRadius(u / 2))
            drawRoundRect(color, Offset(u * 5.5f, u * 3), Size(u * 1.3f, u * 4), CornerRadius(u / 2))
        } else drawPath(
            Path().apply {
                moveTo(u * 3.8f, u * 2.8f)
                lineTo(u * 7.4f, u * 5)
                lineTo(u * 3.8f, u * 7.2f)
                close()
            },
            color,
        )
    }
}
