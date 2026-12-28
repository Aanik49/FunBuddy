package com.funbuddy.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
            Box(Modifier.animateItem().popIn(i)) {
                when (meme) {
                    is MyMeme -> FileImage(
                        meme.file, meme.words ?: stringResource(R.string.my_meme),
                        Modifier.bouncyClick { open = meme.id }.fillMaxWidth().aspectRatio(1 / meme.shape).clip(RoundedCornerShape(22.dp)), side = 512,
                    )
                    is Meme -> MemeCard(meme, Modifier.bouncyClick { open = meme.id })
                    else -> Unit
                }
                HeartButton(meme.id in store.favorites, { store.toggleFavorite(meme.id) }, Modifier.align(Alignment.TopEnd))
            }
        }
    }
    StarterMemes.find { it.id == open }?.let { meme ->
        Viewer(meme.id in store.favorites, { store.toggleFavorite(meme.id) }, { open = null }) { MemeCard(meme) }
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

@Composable
private fun MemeCard(meme: Meme, modifier: Modifier = Modifier) = Column(
    modifier
        .fillMaxWidth()
        .aspectRatio(if (meme.tall) 0.78f else 0.95f)
        .background(Brush.verticalGradient(listOf(lerp(Color(meme.color), Color.White, 0.35f), Color(meme.color))), RoundedCornerShape(22.dp))
        .padding(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    // Starts below the heart, which sits in the top corner.
    Image(painterResource(meme.art), null, Modifier.weight(1f).padding(top = if (meme.tall) 26.dp else 14.dp))
    OutlinedText(meme.caption, MaterialTheme.typography.titleLarge.copy(lineHeight = 26.sp))
}
