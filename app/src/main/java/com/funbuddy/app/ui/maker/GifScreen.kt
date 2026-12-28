package com.funbuddy.app.ui.maker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.data.StarterGifs
import com.funbuddy.app.maker.GIF_PHOTOS
import com.funbuddy.app.maker.GifModel
import com.funbuddy.app.maker.ProjectStep
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.GifBadge
import com.funbuddy.app.ui.GifImage
import com.funbuddy.app.ui.MovingArt
import com.funbuddy.app.ui.PageTitle
import com.funbuddy.app.ui.Pose
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.popIn

/** GIF Maker: Start, Make GIF, GIF Ready. [stickers] are the user's own. [onGifs] opens the GIFs page. */
@Composable
fun GifScreen(model: GifModel, stickers: List<MySticker>, onClose: () -> Unit, onGifs: () -> Unit) =
    MakerSteps(model, FunColors.Blue, onClose) { step, back ->
        when (step) {
            ProjectStep.Start -> StartPage(
                model, PageTitle.GifMaker, R.string.pick_gif_photos_body, R.string.make_it_move, R.string.unfinished_gif,
                R.string.delete_gif_draft_ask, GIF_PHOTOS, Pose.Film, Pose.Run, back, model::pick,
            ) {
                StarterGifs.chunked(2).forEachIndexed { i, pair ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { gif ->
                            val label = stringResource(R.string.start_with, stringResource(gif.label))
                            val start = { model.startWith(gif) }
                            MovingArt(
                                gif,
                                Modifier.popIn(i).bouncyClick(start).clearAndSetSemantics {
                                    contentDescription = label
                                    onClick { start(); true }
                                }.size(150.dp, 112.dp),
                                12.dp,
                            )
                        }
                    }
                }
            }
            ProjectStep.Edit -> GifPage(model, stickers, back)
            ProjectStep.Ready -> ReadyPage(model, PageTitle.GifReady, R.string.my_gifs, R.drawable.sticker_jump, back, onGifs) { gif, modifier ->
                Box {
                    GifImage(gif.file, gif.words ?: stringResource(R.string.my_gif), modifier)
                    GifBadge(Modifier.offset((-16).dp, (-18).dp))
                }
            }
        }
    }
