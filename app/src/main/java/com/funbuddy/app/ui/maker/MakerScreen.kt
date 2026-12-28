package com.funbuddy.app.ui.maker

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.funbuddy.app.R
import com.funbuddy.app.data.Pack
import com.funbuddy.app.data.StarterPacks
import com.funbuddy.app.data.StarterStickers
import com.funbuddy.app.maker.MakerBase
import com.funbuddy.app.maker.MakerModel
import com.funbuddy.app.maker.Step
import com.funbuddy.app.maker.drawSticker
import com.funbuddy.app.ui.DeleteDialog
import com.funbuddy.app.ui.FileImage
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.Mascot
import com.funbuddy.app.ui.NameDialog
import com.funbuddy.app.ui.Pose
import com.funbuddy.app.ui.StickerImage
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.buzzing
import com.funbuddy.app.ui.packName
import com.funbuddy.app.ui.popIn
import java.io.File

/** Sticker Maker: Start, Cut Out, Decorate, Save. [packId] is the pack offered first. [onSaved] gets the id of the pack that now holds the sticker. */
@Composable
fun MakerScreen(model: MakerModel, packId: String?, onClose: () -> Unit, onSaved: (String) -> Unit) {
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
        ) { step ->
            when (step) {
                Step.Start -> StartPage(model, back)
                Step.Cut -> CutPage(model, back)
                Step.Decorate -> DecoratePage(model, back)
                Step.Save -> SavePage(model, packId, back, onSaved)
            }
        }
        if (model.busy) Working()
    }
}

/** Shows a problem from the maker or from saved work once, whatever page is open. */
@Composable
fun ProblemToast(model: MakerBase) {
    val context = LocalContext.current
    LaunchedEffect(model.problem) {
        model.problem?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
        model.problem = null
    }
}

/** Covers the page while work runs, so nothing is pressed twice. */
@Composable
internal fun Working() {
    val label = stringResource(R.string.working)
    Box(
        Modifier.fillMaxSize().background(FunColors.Cream.copy(alpha = 0.6f)).semantics { contentDescription = label }
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.Center,
    ) { CircularProgressIndicator(Modifier.size(56.dp), color = LocalAccent.current, strokeWidth = 6.dp) }
}

@Composable
private fun StartPage(model: MakerModel, onBack: () -> Unit) {
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> uri?.let(model::pick) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    MakerFrame(
        R.string.sticker_maker, onBack, headerRoom = 58.dp,
        headerArt = { Mascot(Modifier.align(Alignment.TopEnd).padding(end = 26.dp).offset(y = 40.dp).width(116.dp), Pose.Scissors) },
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(horizontal = Margin, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StartCard(R.string.pick_photo, R.string.pick_photo_body, R.drawable.ic_camera, FunColors.Purple, 0) {
                picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            }
            StartCard(R.string.text_only, R.string.text_only_body, R.drawable.ic_text, FunColors.Pink, 1, model::textOnly)
            if (model.works.drafts.isNotEmpty()) {
                Text(stringResource(R.string.keep_going), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                    model.works.drafts.forEach {
                        DraftCard(it.thumb, it.edited, it.design.words ?: stringResource(R.string.unfinished), true, { model.open(it) }) { deleting = it.id }
                    }
                }
            }
        }
    }
    model.works.drafts.find { it.id == deleting }?.let { draft ->
        DeleteDialog(R.string.delete_unfinished, stringResource(R.string.delete_draft_ask), { deleting = null }) {
            deleting = null
            model.deleteDraft(draft)
        }
    }
}

@Composable
private fun StartCard(@StringRes title: Int, @StringRes body: Int, @DrawableRes icon: Int, color: Color, order: Int, onClick: () -> Unit) = Row(
    Modifier.popIn(order).bouncyClick(onClick).fillMaxWidth().background(color, RoundedCornerShape(24.dp))
        .heightIn(min = 124.dp).padding(horizontal = 24.dp, vertical = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(stringResource(title), style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Text(stringResource(body), style = MaterialTheme.typography.bodyLarge, color = Color.White)
    }
    Icon(painterResource(icon), null, Modifier.size(64.dp), tint = Color.White)
}

@Composable
internal fun DraftCard(
    thumb: File, edited: Long, description: String, seeThrough: Boolean, onOpen: () -> Unit, onDelete: () -> Unit,
) = Box {
    Box(
        Modifier.padding(top = 10.dp, end = 10.dp).size(112.dp).bouncyClick(onOpen)
            .clip(RoundedCornerShape(18.dp)).border(1.5.dp, Color(0xFFF6E3BC), RoundedCornerShape(18.dp)),
    ) {
        if (seeThrough) Canvas(Modifier.fillMaxSize()) { checkerboard(8.dp.toPx()) }
        else Box(Modifier.fillMaxSize().background(Color.White))
        FileImage(thumb, description, Modifier.fillMaxSize().padding(8.dp), version = edited)
    }
    Box(Modifier.align(Alignment.TopEnd)) { DeleteDot(R.string.delete_unfinished, onDelete) }
}

@Composable
private fun DeleteDot(@StringRes label: Int, onClick: () -> Unit) = Box(
    Modifier.size(48.dp).bouncyClick(onClick), contentAlignment = Alignment.TopEnd,
) {
    Icon(
        painterResource(R.drawable.ic_close), stringResource(label),
        Modifier.size(30.dp).background(Color.White, CircleShape).padding(2.dp).background(FunColors.Red, CircleShape).padding(5.dp),
        tint = Color.White,
    )
}

@Composable
private fun SavePage(model: MakerModel, packId: String?, onBack: () -> Unit, onSaved: (String) -> Unit) {
    val context = LocalContext.current
    val packs = model.works.packs + StarterPacks
    var chosen by rememberSaveable { mutableStateOf(packId ?: packs.first().id) }
    var naming by rememberSaveable { mutableStateOf(false) }
    val pack = packs.find { it.id == chosen } ?: packs.first()
    val savedText = stringResource(R.string.saved_to, packName(pack))
    val description = model.design.words ?: stringResource(R.string.my_sticker)
    val parts = model.parts()
    MakerFrame(R.string.save_sticker, onBack) {
        EditorLayout(
            // The pack's color behind the sticker lets its white edge show.
            canvas = {
                Canvas(it.popIn(0).clip(RoundedCornerShape(24.dp)).background(Color(pack.color)).padding(14.dp).semantics { contentDescription = description }) {
                    drawIntoCanvas { canvas -> canvas.nativeCanvas.drawSticker(parts, model.design.border, size.width) }
                }
            },
            controls = {
                Text(stringResource(R.string.choose_pack), Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                    Column(
                        Modifier.size(108.dp).bouncyClick { naming = true }.border(2.dp, FunColors.Purple, RoundedCornerShape(18.dp)),
                        Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
                    ) {
                        Icon(painterResource(R.drawable.ic_plus), null, Modifier.size(30.dp), tint = FunColors.Purple)
                        Text(stringResource(R.string.new_pack), style = MaterialTheme.typography.titleMedium)
                    }
                    packs.forEach { PackChoice(it, model, it == pack) { chosen = it.id } }
                }
                Text(
                    stringResource(R.string.save_sticker),
                    Modifier
                        .bouncyClick {
                            model.save(pack.id) {
                                Toast.makeText(context, savedText, Toast.LENGTH_SHORT).show()
                                onSaved(pack.id)
                            }
                        }
                        .fillMaxWidth().background(FunColors.Purple, CircleShape).padding(vertical = 16.dp),
                    style = MaterialTheme.typography.labelLarge, color = Color.White, textAlign = TextAlign.Center,
                )
            },
        )
    }
    if (naming) NameDialog(R.string.new_pack, R.string.pack_name, "", { naming = false }) { name ->
        naming = false
        model.addPack(name) { chosen = it.id }
    }
}

@Composable
private fun PackChoice(pack: Pack, model: MakerModel, selected: Boolean, onClick: () -> Unit) = Box(
    Modifier.size(108.dp)
        .selectable(selected, remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = buzzing(onClick))
        .background(if (selected) FunColors.Navy else Color.Transparent, RoundedCornerShape(21.dp)).padding(4.dp)
        .background(Color(pack.color), RoundedCornerShape(18.dp)).padding(8.dp),
) {
    Row(Modifier.align(Alignment.TopCenter).padding(top = 8.dp), Arrangement.spacedBy(2.dp)) {
        (model.works.stickers + StarterStickers).filter { it.packId == pack.id }.take(2)
            .forEach { StickerImage(it, Modifier.size(38.dp), silent = true) }
    }
    Text(
        packName(pack), Modifier.align(Alignment.BottomCenter),
        style = MaterialTheme.typography.titleMedium, fontSize = 15.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}
