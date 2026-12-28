package com.funbuddy.app.ui.maker

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.Creation
import com.funbuddy.app.maker.Project
import com.funbuddy.app.maker.ProjectModel
import com.funbuddy.app.maker.ProjectStep
import com.funbuddy.app.ui.Confetti
import com.funbuddy.app.ui.DeleteDialog
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.Mascot
import com.funbuddy.app.ui.bleed
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.floating
import com.funbuddy.app.ui.popIn
import com.funbuddy.app.ui.rememberSaver
import com.funbuddy.app.ui.rememberSharer

internal val PhotosOnly = PickVisualMediaRequest(PickVisualMedia.ImageOnly)

/** The steps of a maker for memes or GIFs, one sliding in after the other. */
@Composable
internal fun MakerSteps(model: ProjectModel<*, *>, accent: Color, onClose: () -> Unit, page: @Composable (ProjectStep, back: () -> Unit) -> Unit) =
    CompositionLocalProvider(LocalAccent provides accent) {
        val back = { if (!model.busy && !model.back()) onClose() }
        BackHandler(onBack = back)
        Box(Modifier.fillMaxSize().background(FunColors.Cream)) {
            AnimatedContent(
                model.step,
                transitionSpec = {
                    val side = if (targetState > initialState) 1 else -1
                    slideInHorizontally(tween(380)) { it * side / 3 } + fadeIn(tween(380)) togetherWith
                        slideOutHorizontally(tween(380)) { -it * side / 3 } + fadeOut(tween(220))
                },
                label = "step",
            ) { page(it, back) }
            if (model.busy) Working()
        }
    }

/** Pick up to [most] photos, start with one of [starters], or go on with a draft. */
@Composable
internal fun <P : Project<P>, C : Creation> StartPage(
    model: ProjectModel<P, C>,
    @StringRes title: Int,
    @StringRes pickHow: Int,
    @StringRes startersTitle: Int,
    @StringRes unfinished: Int,
    @StringRes deleteAsk: Int,
    most: Int,
    onBack: () -> Unit,
    onPick: (List<Uri>) -> Unit,
    starters: @Composable RowScope.() -> Unit,
) {
    val picker = rememberLauncherForActivityResult(PickMultipleVisualMedia(most)) { if (it.isNotEmpty()) onPick(it) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val drafts = model.shelf.drafts
    MakerFrame(
        title, onBack, headerRoom = 34.dp,
        headerArt = { Mascot(Modifier.align(Alignment.TopEnd).padding(end = 8.dp).offset(y = 22.dp).width(108.dp)) },
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(horizontal = Margin, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                Modifier.popIn(0).bouncyClick { picker.launch(PhotosOnly) }.fillMaxWidth()
                    .background(LocalAccent.current, RoundedCornerShape(24.dp)).padding(vertical = 18.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(painterResource(R.drawable.ic_image), null, Modifier.size(52.dp), tint = Color.White)
                Text(stringResource(R.string.pick_photos), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(stringResource(pickHow), style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
            }
            Text(stringResource(startersTitle), style = MaterialTheme.typography.titleLarge)
            // Scrolls sideways, so unfinished work stays in sight below.
            Row(
                Modifier.bleed(Margin).horizontalScroll(rememberScrollState()).padding(horizontal = Margin), Arrangement.spacedBy(12.dp),
                content = starters,
            )
            if (drafts.isNotEmpty()) {
                Text(stringResource(R.string.keep_going), style = MaterialTheme.typography.titleLarge)
                Row(Modifier.bleed(Margin).horizontalScroll(rememberScrollState()).padding(horizontal = Margin), Arrangement.spacedBy(10.dp)) {
                    drafts.forEach {
                        DraftCard(it.thumb, it.edited, it.project.words ?: stringResource(unfinished), false, { model.open(it) }) { deleting = it.id }
                    }
                }
            }
        }
    }
    drafts.find { it.id == deleting }?.let { draft ->
        DeleteDialog(unfinished, stringResource(deleteAsk), { deleting = null }) {
            deleting = null
            model.deleteDraft(draft)
        }
    }
}

/** The finished work, to save, share or leave. [buddy] cheers beside the [picture]. */
@Composable
internal fun <P : Project<P>, C : Creation> ReadyPage(
    model: ProjectModel<P, C>,
    @StringRes title: Int,
    @StringRes all: Int,
    @DrawableRes buddy: Int,
    onBack: () -> Unit,
    onAll: () -> Unit,
    picture: @Composable (C, Modifier) -> Unit,
) {
    // Null only while the page slides away.
    val made = model.finished
    var saved by rememberSaveable { mutableStateOf(false) }
    val save = rememberSaver(model) { saved = true }
    val share = rememberSharer(model)
    MakerFrame(title, onBack, headerArt = { Confetti(Modifier.matchParentSize()) }) {
        EditorLayout(
            room = 236.dp,
            canvas = {
                Box(it.padding(14.dp), contentAlignment = Alignment.Center) {
                    if (made != null) Box(Modifier.popIn(0).rotate(-3f)) {
                        picture(made, Modifier.fitted(made.shape).shadow(8.dp, RoundedCornerShape(14.dp), clip = true).background(Color.White))
                    }
                    Image(
                        painterResource(buddy), null,
                        Modifier.align(Alignment.BottomEnd).offset(10.dp, 18.dp).size(104.dp).floating(0f, rise = 4.dp),
                    )
                }
            },
            controls = {
                WideButton(if (saved) R.string.saved_to_phone else R.string.save_to_phone, if (saved) R.drawable.ic_check else R.drawable.ic_download, true, !saved) {
                    if (made != null) save { made }
                }
                WideButton(R.string.share, R.drawable.ic_share, false) { if (made != null) share { made } }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                    TextLink(R.string.make_another, model::startOver)
                    TextLink(all) {
                        model.startOver()
                        onAll()
                    }
                }
            },
        )
    }
}

/** The biggest size inside its square for something [shape] high for its width. */
internal fun Modifier.fitted(shape: Float) =
    if (shape <= 1f) fillMaxWidth().aspectRatio(1 / shape) else this.aspectRatio(1 / shape, matchHeightConstraintsFirst = true)

@Composable
private fun TextLink(@StringRes label: Int, onClick: () -> Unit) =
    Text(stringResource(label), Modifier.bouncyClick(onClick).padding(12.dp), style = MaterialTheme.typography.labelLarge)

@Composable
private fun WideButton(@StringRes label: Int, @DrawableRes icon: Int, filled: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val ink = if (filled) Color.White else LocalAccent.current
    Row(
        Modifier.alpha(if (enabled) 1f else 0.6f).bouncyClick { if (enabled) onClick() }.semantics { if (!enabled) disabled() }
            .fillMaxWidth().background(if (filled) LocalAccent.current else Color.White, CircleShape)
            .border(2.dp, LocalAccent.current, CircleShape).padding(vertical = 13.dp),
        Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, Modifier.size(26.dp), tint = ink)
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge, color = ink)
    }
}
