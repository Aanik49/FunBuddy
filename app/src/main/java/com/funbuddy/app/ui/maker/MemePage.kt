package com.funbuddy.app.ui.maker

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.maker.BAR
import com.funbuddy.app.maker.Box as Slot
import com.funbuddy.app.maker.CAPTION_MAX
import com.funbuddy.app.maker.Grid
import com.funbuddy.app.maker.Kind
import com.funbuddy.app.maker.MAX_ZOOM
import com.funbuddy.app.maker.MemeModel
import com.funbuddy.app.maker.drawMeme
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.PageTitle
import com.funbuddy.app.ui.StickerImage
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.buzzing

internal val PictureColors = listOf(Color.White) + TextColors

private enum class MemePanel { None, Text, Caption, Sticker, Emoji }

@Composable
internal fun MemePage(model: MemeModel, stickers: List<MySticker>, onBack: () -> Unit) {
    val context = LocalContext.current
    val meme = model.meme
    var panel by rememberSaveable { mutableStateOf(MemePanel.None) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var arranging by rememberSaveable { mutableStateOf(false) }
    // The slot the photo picker was opened for.
    var filling by rememberSaveable { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri: Uri? -> uri?.let { model.place(it, filling) } }
    val fill = { index: Int ->
        filling = index
        picker.launch(PhotosOnly)
    }
    val picked = meme.design.layers.find { it.id == model.selected }
    val shot = model.shot?.let { meme.shots.getOrNull(it) }

    val ground = object : Ground {
        private fun slot(at: Offset) = model.meme.slots.indexOfFirst { it.holds(at.x, at.y) }.takeIf { it >= 0 }

        override fun tap(at: Offset) {
            val index = slot(at)
            when {
                model.meme.bar && at.y < BAR -> panel = MemePanel.Caption
                index != null && index >= model.meme.shots.size -> fill(index)
                else -> {
                    arranging = false
                    model.pickShot(index.takeIf { it != model.shot })
                }
            }
        }

        override fun pull(start: Offset, by: Offset, zoom: Float) {
            slot(start)?.let { model.pull(it, by.x, by.y, zoom) }
        }
    }

    MakerFrame(PageTitle.MakeMeme, onBack, onNext = model::finish, nextOn = meme.full) {
        EditorLayout(
            room = 276.dp,
            canvas = { MemeCanvas(model, ground, { panel = MemePanel.Caption }, { editing = it; panel = MemePanel.Text }, it) },
            controls = {
                if (arranging) GridRow(meme.grid) { model.pickShot(null); model.use(it) }
                ControlRow(model.canUndo, model.canRedo, model::undo, model::redo) {
                    when {
                        arranging -> SwitchRow(R.string.caption_bar, meme.bar) { on -> if (on && meme.caption.isEmpty()) panel = MemePanel.Caption else model.showBar(on) }
                        picked?.kind == Kind.Text -> ColorDots(PictureColors, picked.color) { model.change(meme.design.replace(picked.copy(color = it))) }
                        shot != null -> model.shot?.let { index ->
                            Box(Modifier.weight(1f)) {
                                LabelledSlider(R.string.zoom, shot.zoom, 1f..MAX_ZOOM, onDone = model::drop) { model.pull(index, 0f, 0f, it / shot.zoom) }
                            }
                            RoundButton(R.drawable.ic_swap, R.string.swap_photo) { fill(index) }
                        }
                        !meme.full -> Hint(R.string.fill_slots)
                        else -> Hint(R.string.meme_how)
                    }
                }
                ToolTray {
                    ToolButton(R.drawable.ic_text, R.string.text, picked?.kind == Kind.Text && !arranging) {
                        arranging = false
                        editing = null
                        panel = MemePanel.Text
                    }
                    ToolButton(R.drawable.ic_layout, R.string.layout, arranging) { arranging = !arranging }
                    ToolButton(R.drawable.ic_image, R.string.photo, shot != null && !arranging) {
                        val visible = minOf(meme.shots.size, meme.grid.slots)
                        if (visible < Grid.Four.slots) fill(visible)
                        else Toast.makeText(context, R.string.photos_full, Toast.LENGTH_LONG).show()
                    }
                    ToolButton(R.drawable.ic_sticker, R.string.sticker, panel == MemePanel.Sticker) { arranging = false; panel = MemePanel.Sticker }
                    ToolButton(R.drawable.ic_emoji, R.string.emoji, panel == MemePanel.Emoji) { arranging = false; panel = MemePanel.Emoji }
                }
            },
        )
    }

    val close = { panel = MemePanel.None; editing = null }
    when (panel) {
        MemePanel.None -> Unit
        MemePanel.Text -> {
            val old = meme.design.layers.find { it.id == editing }
            TextDialog(old?.value, close, CAPTION_MAX) { words ->
                if (old != null) model.rewrite(old, words)
                else model.add(Kind.Text, words, Color.White.toArgb())
                close()
            }
        }
        MemePanel.Caption -> TextDialog(meme.caption.ifEmpty { null }, close, CAPTION_MAX, R.string.caption_bar) { model.caption(it); close() }
        MemePanel.Emoji -> EmojiDialog(close) { model.add(Kind.Emoji, it); close() }
        MemePanel.Sticker -> StickerDialog(stickers, close, { model.add(it); close() }) { model.add(Kind.Art, it); close() }
    }
}

/** The user's own stickers first, then starter art by its id. */
@Composable
internal fun StickerDialog(stickers: List<MySticker>, onClose: () -> Unit, onOwn: (MySticker) -> Unit, onArt: (String) -> Unit) =
    PickDialog(R.string.sticker, onClose) {
        items(stickers, key = { it.id }) { StickerImage(it, Modifier.bouncyClick { onOwn(it) }.padding(4.dp)) }
        starterArt(onArt)
    }

@Composable
private fun MemeCanvas(model: MemeModel, ground: Ground, onEditCaption: () -> Unit, onEditText: (Int) -> Unit, modifier: Modifier) {
    val meme = model.meme
    val accent = LocalAccent.current
    val label = stringResource(R.string.meme_canvas) + (meme.words?.let { ": $it" } ?: "")
    val editCaption = stringResource(R.string.edit_caption)
    val actions = buildList {
        if (meme.bar) add(CustomAccessibilityAction(editCaption) { onEditCaption(); true })
        repeat(minOf(meme.shots.size, meme.grid.slots)) { i ->
            add(CustomAccessibilityAction(stringResource(R.string.choose_photo, i + 1)) { model.pickShot(i); true })
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        LayerCanvas(
            model, label, { onEditText(it.id) }, Modifier.fitted(meme.height).clip(RoundedCornerShape(16.dp)), ground = ground, extraActions = actions,
        ) {
            val now = model.meme
            drawIntoCanvas { it.nativeCanvas.drawMeme(now, model::photo, model.bar(), model.parts(), size.width) }
            now.slots.forEachIndexed { i, slot ->
                if (i >= now.shots.size) plus(slot, accent)
                else if (i == model.shot) drawRoundRect(
                    accent, Offset(slot.left, slot.top) * size.width + Offset(2.dp.toPx(), 2.dp.toPx()),
                    Size(slot.width * size.width - 4.dp.toPx(), slot.height * size.width - 4.dp.toPx()),
                    CornerRadius(14.dp.toPx()), Stroke(4.dp.toPx()),
                )
            }
        }
    }
}

/** Marks an empty slot, which a tap fills. */
private fun DrawScope.plus(slot: Slot, color: Color) {
    val middle = Offset(slot.left + slot.width / 2, slot.top + slot.height / 2) * size.width
    val arm = 11.dp.toPx()
    drawCircle(Color.White, 26.dp.toPx(), middle)
    drawLine(color, middle - Offset(arm, 0f), middle + Offset(arm, 0f), 4.dp.toPx(), StrokeCap.Round)
    drawLine(color, middle - Offset(0f, arm), middle + Offset(0f, arm), 4.dp.toPx(), StrokeCap.Round)
}

@StringRes
private fun Grid.label() = when (this) {
    Grid.One -> R.string.grid_one
    Grid.Side -> R.string.grid_side
    Grid.Stack -> R.string.grid_stack
    Grid.Three -> R.string.grid_three
    Grid.Four -> R.string.grid_four
}

@Composable
private fun GridRow(current: Grid, onPick: (Grid) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    Grid.entries.forEach { GridButton(it, it == current) { onPick(it) } }
}

@Composable
private fun RowScope.GridButton(grid: Grid, on: Boolean, onClick: () -> Unit) {
    val label = stringResource(grid.label())
    val ink = if (on) LocalAccent.current else FunColors.Navy
    Box(
        Modifier.weight(1f).height(54.dp)
            .selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = buzzing(onClick))
            .semantics { contentDescription = label }
            .background(Color.White, RoundedCornerShape(14.dp))
            .border(if (on) 3.dp else 1.5.dp, if (on) ink else Color(0xFFF6E3BC), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(30.dp)) {
            grid.boxes(Slot(0f, 0f, 1f, 1f), 0.16f).forEach {
                drawRoundRect(
                    ink, Offset(it.left, it.top) * size.width, Size(it.width, it.height) * size.width,
                    CornerRadius(3.dp.toPx()), Stroke(2.2.dp.toPx()),
                )
            }
        }
    }
}
