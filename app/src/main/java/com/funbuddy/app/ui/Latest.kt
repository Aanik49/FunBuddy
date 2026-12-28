package com.funbuddy.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.Creation
import com.funbuddy.app.data.Item
import com.funbuddy.app.data.MyGif
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.data.latest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the user finished last, newest first; null until that is known. */
@Composable
internal fun rememberLatest(stickers: List<MySticker>, creations: List<Creation>, most: Int): List<Item>? {
    val newest by produceState<List<Item>?>(null, stickers, creations) {
        value = withContext(Dispatchers.IO) { latest(stickers, creations, most) }
    }
    return newest
}

/** The page where a thing the user made lives. */
internal val Item.tab get() = when (this) {
    is MySticker -> Tab.Stickers
    is MyGif -> Tab.Gifs
    else -> Tab.Memes
}

/** Light background in the color of its kind. */
internal val Item.tint get() = lerp(
    when (tab) {
        Tab.Stickers -> FunColors.Purple
        Tab.Gifs -> FunColors.Blue
        else -> FunColors.Crimson
    },
    Color.White, 0.72f,
)

/** Picture of a thing the user made. */
@Composable
internal fun ItemPicture(item: Item) {
    if (item is MySticker) StickerImage(item, Modifier.fillMaxSize())
    else if (item is Creation) FileImage(
        item.file, item.words ?: stringResource(if (item is MyGif) R.string.my_gif else R.string.my_meme), Modifier.clip(RoundedCornerShape(10.dp)),
    )
}
