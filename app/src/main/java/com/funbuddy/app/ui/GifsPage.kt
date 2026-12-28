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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import com.funbuddy.app.maker.fileOf
import kotlin.math.roundToInt

@Composable
fun GifsPage(store: Store, model: GifModel, onSettings: () -> Unit, onAdd: () -> Unit) {
    var filter by rememberSaveable { mutableStateOf(Filter.All) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val mine = model.shelf.finished
    val shown = visible(StarterGifs, mine, filter, store.favorites)

    LibraryPage(R.string.tab_gifs, R.string.gif_maker, 150.dp, onSettings, onAdd) {
        wide("filters") { FilterRow(filter) { filter = it } }
        if (filter == Filter.All) wide("film") { FilmCard() }
        if (shown.isEmpty()) wide("empty") { EmptyNote(filter) }
        itemsIndexed(shown, key = { _, gif -> gif.id }) { i, gif ->
            Box(Modifier.animateItem().popIn(i)) {
                when (gif) {
                    // No badge here: it would hide the user's own words.
                    is MyGif -> GifImage(
                        gif.file, gif.words ?: stringResource(R.string.my_gif),
                        Modifier.bouncyClick { open = gif.id }.fillMaxWidth().aspectRatio(1 / gif.shape).clip(RoundedCornerShape(22.dp)),
                    )
                    is Gif -> GifCard(gif, Modifier.bouncyClick { open = gif.id })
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
private fun GifCard(gif: Gif, modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().aspectRatio(1f)) {
    MovingArt(gif, Modifier.fillMaxSize(), 22.dp)
    GifBadge()
}

/** A starter GIF drawn by the app, without a file. */
@Composable
internal fun MovingArt(gif: Gif, modifier: Modifier, room: Dp) =
    Box(modifier.background(Color(gif.color), RoundedCornerShape(22.dp)).padding(room), contentAlignment = Alignment.Center) {
        Image(painterResource(gif.art), stringResource(gif.label), Modifier.fillMaxSize().moving(gif.motion))
    }

/** Repeats [motion] for ever, from the lower edge, as finished GIFs do. */
@Composable
internal fun Modifier.moving(motion: Motion): Modifier {
    val phase by rememberInfiniteTransition(label = "gif").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "phase",
    )
    return graphicsLayer {
        val pose = motion.pose(phase)
        transformOrigin = TransformOrigin(0.5f, 1f)
        translationY = -pose.lift(size.width, size.height)
        scaleX = pose.wide
        scaleY = pose.high
        rotationZ = pose.turn
    }
}

@Composable
internal fun GifBadge(modifier: Modifier = Modifier) = Text(
    stringResource(R.string.gif),
    style = MaterialTheme.typography.titleMedium,
    color = Color.White,
    modifier = modifier.padding(8.dp).background(FunColors.Purple, RoundedCornerShape(9.dp)).padding(horizontal = 9.dp),
)

/** Film strip that rolls sideways until it is paused. */
@Composable
private fun FilmCard() {
    var playing by rememberSaveable { mutableStateOf(true) }
    var roll by remember { mutableFloatStateOf(0f) } // in frames
    LaunchedEffect(playing) {
        var last = withFrameNanos { it }
        while (playing) withFrameNanos { now ->
            roll += (now - last) / 1_800_000_000f
            last = now
        }
    }
    val pictures = listOf(R.drawable.sticker_jump, R.drawable.sticker_laugh, R.drawable.sticker_thumbs_up, R.drawable.sticker_love)
        .map { ImageBitmap.imageResource(it) }
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF6B3FC4))) {
            val frame = size.height * 0.92f
            val step = frame + 8.dp.toPx()
            val edge = 20.dp.toPx()
            val first = roll.toInt() - 1
            for (i in first..first + (size.width / step).toInt() + 3) {
                val x = (i - roll) * step
                drawRoundRect(Color(0xFFC4AEF5), Offset(x, edge), Size(frame, size.height - edge * 2), CornerRadius(10.dp.toPx()))
                val side = size.height - edge * 2 - 10.dp.toPx()
                drawImage(
                    pictures[i.mod(pictures.size)],
                    dstOffset = IntOffset((x + (frame - side) / 2).roundToInt(), (edge + 5.dp.toPx()).roundToInt()),
                    dstSize = IntSize(side.roundToInt(), side.roundToInt()),
                )
                repeat(5) { hole ->
                    val at = x + step * (hole + 0.3f) / 5
                    val shape = Size(step * 0.08f, 9.dp.toPx())
                    drawRoundRect(Color(0xFFE3D6FF), Offset(at, 6.dp.toPx()), shape, CornerRadius(3.dp.toPx()))
                    drawRoundRect(Color(0xFFE3D6FF), Offset(at, size.height - 15.dp.toPx()), shape, CornerRadius(3.dp.toPx()))
                }
            }
        }
        PlayButton(playing, FunColors.Purple) { playing = !playing }
    }
}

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
