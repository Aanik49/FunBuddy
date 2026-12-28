package com.funbuddy.app.ui.maker

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.Meme
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.data.StarterMemes
import com.funbuddy.app.maker.Grid
import com.funbuddy.app.maker.MemeModel
import com.funbuddy.app.maker.ProjectStep
import com.funbuddy.app.ui.FileImage
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.PageTitle
import com.funbuddy.app.ui.Pose
import com.funbuddy.app.ui.SceneImage
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.popIn

/** Meme Creator: Start, Make Meme, Meme Ready. [stickers] are the user's own. [onMemes] opens the Memes page. */
@Composable
fun MemeScreen(model: MemeModel, stickers: List<MySticker>, onClose: () -> Unit, onMemes: () -> Unit) =
    MakerSteps(model, FunColors.Crimson, onClose) { step, back ->
        when (step) {
            ProjectStep.Start -> StartPage(
                model, PageTitle.MemeCreator, R.string.pick_photos_body, R.string.start_with_picture, R.string.unfinished_meme,
                R.string.delete_meme_draft_ask, Grid.Four.slots, Pose.Picture, Pose.Laugh, back, model::pick,
            ) {
                StarterMemes.chunked(2).forEachIndexed { i, pair ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { meme -> StarterPicture(meme, i) { model.startWith(meme) } }
                    }
                }
            }
            ProjectStep.Edit -> MemePage(model, stickers, back)
            ProjectStep.Ready -> ReadyPage(model, PageTitle.MemeReady, R.string.my_memes, R.drawable.sticker_laugh, back, onMemes) { meme, modifier ->
                FileImage(meme.file, meme.words ?: stringResource(R.string.my_meme), modifier, side = 1024)
            }
        }
    }

@Composable
private fun StarterPicture(meme: Meme, order: Int, onClick: () -> Unit) {
    val label = stringResource(R.string.start_with, meme.caption)
    val card = Modifier.popIn(order).bouncyClick(onClick).semantics { contentDescription = label }
    val color = Color(meme.color)
    if (meme.scene) SceneImage(meme, null, card.size(124.dp).clip(RoundedCornerShape(20.dp)), worded = false)
    else Box(
        card.size(150.dp, 102.dp)
            .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.35f), color)), RoundedCornerShape(20.dp)).padding(8.dp),
        contentAlignment = Alignment.Center,
    ) { Image(painterResource(meme.art), null) }
}
