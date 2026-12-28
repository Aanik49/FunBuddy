package com.funbuddy.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.funbuddy.app.R
import com.funbuddy.app.data.Filter
import com.funbuddy.app.data.Meme
import com.funbuddy.app.data.MyMeme
import com.funbuddy.app.data.StarterMemes
import com.funbuddy.app.data.Store
import com.funbuddy.app.data.visible
import com.funbuddy.app.maker.MemeModel
import com.funbuddy.app.maker.fileOf

@Composable
fun MemesPage(store: Store, model: MemeModel, onSettings: () -> Unit, onAdd: () -> Unit) {
    var filter by rememberSaveable { mutableStateOf(Filter.All) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val mine = model.shelf.finished
    val shown = visible(StarterMemes, mine, filter, store.favorites)

    LibraryPage(R.string.tab_memes, R.string.meme_creator, 150.dp, onSettings, onAdd) {
        wide("filters") { FilterRow(filter) { filter = it } }
        if (shown.isEmpty()) wide("empty") { EmptyNote(filter) }
        itemsIndexed(shown, key = { _, meme -> meme.id }) { i, meme ->
            Box(Modifier.animateItem().popIn(i).graphicsLayer { rotationZ = Tilts[i % Tilts.size] }.floating(i * 0.37f, rise = 0.dp, tilt = 0.8f)) {
                // A scene has words up to its top corners, so its heart goes below them.
                val corner = if (meme is Meme && meme.scene) Modifier.align(Alignment.BottomEnd) else Modifier.align(Alignment.TopEnd).padding(top = 9.dp)
                val tap = Modifier.padding(top = 9.dp).bouncyClick { open = meme.id }
                when (meme) {
                    is MyMeme -> Photo(tap) {
                        FileImage(
                            meme.file, meme.words ?: stringResource(R.string.my_meme),
                            Modifier.fillMaxWidth().aspectRatio(1 / meme.shape).clip(RoundedCornerShape(4.dp)), side = 512,
                        )
                    }
                    is Meme -> MemePhoto(meme, tap)
                    else -> Unit
                }
                Tape(i, Modifier.align(if (i % 2 == 0) Alignment.TopStart else Alignment.TopCenter))
                HeartButton(meme.id in store.favorites, { store.toggleFavorite(meme.id) }, corner)
            }
        }
    }
    StarterMemes.find { it.id == open }?.let { meme ->
        val context = LocalContext.current
        val save = rememberSaver(model)
        val share = rememberSharer(model)
        Viewer(
            meme.id in store.favorites, { store.toggleFavorite(meme.id) }, { open = null },
            actions = {
                IconTap(R.drawable.ic_share, R.string.share) { share { context.fileOf(meme) } }
                IconTap(R.drawable.ic_download, R.string.save_to_phone) { save { context.fileOf(meme) } }
            },
        ) { MemePhoto(meme, big = true) }
    }
    mine.find { it.id == open }?.let { meme ->
        CreationViewer(meme, model, store, R.string.delete_meme, R.string.delete_meme_ask, { open = null }) {
            FileImage(
                meme.file, meme.words ?: stringResource(R.string.my_meme),
                Modifier.heightIn(max = 460.dp).aspectRatio(1 / meme.shape).clip(RoundedCornerShape(16.dp)), side = 1024,
            )
        }
    }
}

private val Tilts = listOf(-2f, 1.6f, 1.2f, -1.8f, -1f)

/** White paper frame. The lower edge is wide, as on an instant photo. */
@Composable
private fun Photo(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(6.dp)).background(Color.White).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 18.dp),
    horizontalAlignment = Alignment.CenterHorizontally, content = content,
)

@Composable
private fun MemePhoto(meme: Meme, modifier: Modifier = Modifier, big: Boolean = false) = Photo(modifier) {
    if (meme.scene) {
        SceneImage(meme, meme.caption, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(4.dp)), big = big)
        return@Photo
    }
    Image(
        painterResource(meme.art), null,
        Modifier
            .fillMaxWidth()
            .aspectRatio(if (meme.tall) 0.86f else 1.05f)
            .background(Brush.verticalGradient(listOf(lerp(Color(meme.color), Color.White, 0.35f), Color(meme.color))), RoundedCornerShape(4.dp))
            // Starts below the heart, which sits in the top corner.
            .padding(start = 12.dp, end = 12.dp, top = 26.dp, bottom = 10.dp),
    )
    Text(
        meme.caption, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleLarge.copy(lineHeight = 26.sp), textAlign = TextAlign.Center,
    )
}

private val Tapes = listOf(Color(0xFF7CC4F5), Color(0xFFFF9E8A), Color(0xFF8ED99B), Color(0xFFFFCF5C), Color(0xFFC3A5F7))

/** Strip of striped paper tape that holds photo [index]. */
@Composable
private fun Tape(index: Int, modifier: Modifier) = Canvas(
    modifier.offset(x = if (index % 2 == 0) (-10).dp else 0.dp, y = if (index % 2 == 0) 6.dp else 0.dp).size(54.dp, 18.dp)
        .graphicsLayer { rotationZ = if (index % 2 == 0) -36f else 3f }.clipToBounds(),
) {
    drawRect(Tapes[index % Tapes.size].copy(alpha = 0.85f))
    val step = 9.dp.toPx()
    for (i in 0..8) drawLine(Color.White.copy(alpha = 0.4f), Offset(i * step - size.height, size.height), Offset(i * step, 0f), 3.dp.toPx())
}
