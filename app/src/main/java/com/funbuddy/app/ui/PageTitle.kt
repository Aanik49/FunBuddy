package com.funbuddy.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.funbuddy.app.R

/** Page titles are pictures in the style of the logo, so they look the same on every phone. [words] is what TalkBack reads. */
enum class PageTitle(@StringRes val words: Int, @DrawableRes val art: Int) {
    MyStickers(R.string.tab_stickers, R.drawable.title_my_stickers),
    Memes(R.string.tab_memes, R.drawable.title_memes),
    Gifs(R.string.tab_gifs, R.drawable.title_gifs),
    Profile(R.string.tab_profile, R.drawable.title_profile),
    StickerKeyboard(R.string.sticker_keyboard, R.drawable.title_sticker_keyboard),
    StickerMaker(R.string.sticker_maker, R.drawable.title_sticker_maker),
    MemeCreator(R.string.meme_creator, R.drawable.title_meme_creator),
    GifMaker(R.string.gif_maker, R.drawable.title_gif_maker),
    Settings(R.string.settings, R.drawable.title_settings),
    Storage(R.string.storage, R.drawable.title_storage),
    CutOut(R.string.cut_out, R.drawable.title_cut_out),
    Decorate(R.string.decorate, R.drawable.title_decorate),
    SaveSticker(R.string.save_sticker, R.drawable.title_save_sticker),
    MakeMeme(R.string.make_meme, R.drawable.title_make_meme),
    MakeGif(R.string.make_gif, R.drawable.title_make_gif),
    MemeReady(R.string.meme_ready, R.drawable.title_meme_ready),
    GifReady(R.string.gif_ready, R.drawable.title_gif_ready),
    AllSet(R.string.all_set, R.drawable.title_all_set),
}

/** [title] at its own size, or smaller where there is less room. */
@Composable
fun TitleArt(title: PageTitle, modifier: Modifier = Modifier) =
    Image(painterResource(title.art), stringResource(title.words), modifier, contentScale = ContentScale.Inside)
