package com.funbuddy.app.ui.maker

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.funbuddy.app.R
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.maker.CAPTION_MAX
import com.funbuddy.app.maker.GIF_PHOTOS
import com.funbuddy.app.maker.GifModel
import com.funbuddy.app.maker.Kind
import com.funbuddy.app.maker.Motion
import com.funbuddy.app.maker.drawGif
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.PageTitle
import com.funbuddy.app.ui.PlayButton
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.buzzing
import com.funbuddy.app.ui.moving

private enum class GifPanel { None, Text, Sticker, Emoji }

@Composable
internal fun GifPage(model: GifModel, stickers: List<MySticker>, onBack: () -> Unit) {
    val gif = model.gif
    var panel by rememberSaveable { mutableStateOf(GifPanel.None) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var pacing by rememberSaveable { mutableStateOf(false) }
    var playing by rememberSaveable { mutableStateOf(true) }
    var time by rememberSaveable { mutableFloatStateOf(0f) } // in milliseconds, within one round
    LaunchedEffect(playing) {
        var last = withFrameNanos { it }
        while (playing) withFrameNanos { now ->
            time = (time + (now - last) / 1_000_000f).mod(model.gif.loop)
            last = now
        }
    }
    val picker = rememberLauncherForActivityResult(PickMultipleVisualMedia(GIF_PHOTOS)) { if (it.isNotEmpty()) model.addPhotos(it) }
    val addPhotos = { if (gif.shots.size < GIF_PHOTOS) picker.launch(PhotosOnly) else model.problem = R.string.gif_full }
    val picked = gif.design.layers.find { it.id == model.selected }
    val shot = model.shot

    /** Stops on one photo, so it can be moved. */
    fun show(index: Int) {
        playing = false
        pacing = false
        model.pickShot(index)
        time = model.gif.start(index)
    }

    val ground = object : Ground {
        override fun tap(at: Offset) = Unit
        override fun pull(start: Offset, by: Offset, zoom: Float) {
            model.shot?.let { model.pull(it, by.x, by.y, zoom) }
        }
    }

    MakerFrame(PageTitle.MakeGif, onBack, onNext = model::finish) {
        EditorLayout(
            room = 288.dp,
            canvas = { modifier ->
                Box(modifier, contentAlignment = Alignment.Center) {
                    val label = stringResource(R.string.gif_canvas) + (gif.words?.let { ": $it" } ?: "")
                    LayerCanvas(
                        model, label, { editing = it.id; panel = GifPanel.Text },
                        Modifier.fitted(gif.height).clip(RoundedCornerShape(16.dp)), ground = ground,
                    ) {
                        val now = model.gif
                        drawIntoCanvas { it.nativeCanvas.drawGif(now, now.at(time), model::photo, model.parts(), size.width, still = model.dragging) }
                    }
                    PlayButton(playing, LocalAccent.current, Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                        playing = !playing
                        if (playing) model.pickShot(null)
                    }
                }
            },
            controls = {
                when {
                    picked != null -> MoveRow(picked.motion) {
                        playing = true
                        model.move(picked, it)
                    }
                    pacing -> Row(Modifier.fillMaxWidth().height(TILE), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        // The slider says what it is, so the animals stay quiet for screen readers.
                        SpeedAnimal("\uD83D\uDC22")
                        FunSlider(R.string.speed, gif.speed, 0f..1f, Modifier.weight(1f), model::drop, model::speed)
                        SpeedAnimal("\uD83D\uDC07")
                    }
                    else -> PhotoStrip(model, ::show, addPhotos)
                }
                ControlRow(model.canUndo, model.canRedo, model::undo, model::redo) {
                    when {
                        picked?.kind == Kind.Text ->
                            ColorDots(PictureColors, picked.color) { model.change(gif.design.replace(picked.copy(color = it))) }
                        picked != null -> Hint(R.string.move_how)
                        // With one or two photos the way back is the same as the way there.
                        pacing -> SwitchRow(R.string.back_and_forth, gif.backAndForth, gif.shots.size > 2, model::backAndForth)
                        shot != null && gif.shots.size > 1 -> {
                            RoundButton(R.drawable.ic_back, R.string.photo_earlier, shot > 0) { model.movePhoto(shot, shot - 1); show(shot - 1) }
                            Text(stringResource(R.string.photo_order), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium)
                            RoundButton(R.drawable.ic_next, R.string.photo_later, shot < gif.shots.lastIndex) { model.movePhoto(shot, shot + 1); show(shot + 1) }
                        }
                        else -> Hint(if (gif.shots.isEmpty()) R.string.gif_add_how else R.string.gif_how)
                    }
                }
                ToolTray {
                    ToolButton(R.drawable.ic_image, R.string.photos, picked == null && !pacing) { pacing = false; model.selected = null }
                    ToolButton(R.drawable.ic_text, R.string.text, picked?.kind == Kind.Text) { editing = null; panel = GifPanel.Text }
                    ToolButton(R.drawable.ic_sticker, R.string.sticker, picked?.kind == Kind.Art || picked?.kind == Kind.Own) { panel = GifPanel.Sticker }
                    ToolButton(R.drawable.ic_emoji, R.string.emoji, picked?.kind == Kind.Emoji) { panel = GifPanel.Emoji }
                    ToolButton(R.drawable.ic_speed, R.string.speed, picked == null && pacing) {
                        model.pickShot(null)
                        pacing = true
                        playing = true
                    }
                }
            },
        )
    }

    val close = { panel = GifPanel.None; editing = null }
    val added = { close(); playing = true }
    when (panel) {
        GifPanel.None -> Unit
        GifPanel.Text -> {
            val old = gif.design.layers.find { it.id == editing }
            TextDialog(old?.value, close, CAPTION_MAX) { words ->
                if (old != null) model.rewrite(old, words) else model.add(Kind.Text, words, Color.White.toArgb())
                added()
            }
        }
        GifPanel.Emoji -> EmojiDialog(close) { model.add(Kind.Emoji, it); added() }
        GifPanel.Sticker -> StickerDialog(stickers, close, { model.add(it); added() }) { model.add(Kind.Art, it); added() }
    }
}

private val TILE = 68.dp

/** Every photo in order. The picked one can be removed; the last tile adds more. */
@Composable
private fun PhotoStrip(model: GifModel, onShow: (Int) -> Unit, onAdd: () -> Unit) = Row(
    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(4.dp),
) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(14.dp)
    val shots = model.gif.shots
    shots.forEachIndexed { i, shot ->
        val on = i == model.shot
        val label = stringResource(R.string.show_photo, i + 1)
        Box(Modifier.size(TILE)) {
            Box(
                Modifier.align(Alignment.BottomStart).size(60.dp)
                    .selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = buzzing { onShow(i) })
                    .semantics { contentDescription = label }
                    .clip(shape).background(Color.White).border(if (on) 3.dp else 1.5.dp, if (on) accent else Color(0xFFF6E3BC), shape),
            ) {
                model.photo(shot.photo)?.let {
                    Image(
                        remember(it) { it.asImageBitmap() }, null, Modifier.size(60.dp).padding(3.dp).clip(RoundedCornerShape(11.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            if (on && shots.size > 1) Box(
                Modifier.align(Alignment.TopEnd).size(34.dp).bouncyClick {
                    model.removePhoto(i)
                    onShow(i.coerceAtMost(model.gif.shots.lastIndex))
                },
                contentAlignment = Alignment.TopEnd,
            ) {
                Icon(
                    painterResource(R.drawable.ic_close), stringResource(R.string.remove_photo, i + 1),
                    Modifier.size(24.dp).background(FunColors.Red, CircleShape).padding(6.dp), tint = Color.White,
                )
            }
        }
    }
    Box(Modifier.size(TILE)) {
        Icon(
            painterResource(R.drawable.ic_plus), stringResource(R.string.add_photos),
            Modifier.align(Alignment.BottomStart).bouncyClick(onAdd).size(60.dp).drawBehind {
                val edge = 1.dp.toPx()
                drawRoundRect(
                    accent, Offset(edge, edge), Size(size.width - edge * 2, size.height - edge * 2), CornerRadius(14.dp.toPx()),
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
                )
            }.padding(18.dp),
            tint = accent,
        )
    }
}

@StringRes
private fun Motion?.label() = when (this) {
    null -> R.string.move_still
    Motion.Bounce -> R.string.move_bounce
    Motion.Wiggle -> R.string.move_wiggle
    Motion.Pulse -> R.string.move_pulse
    Motion.Sway -> R.string.move_sway
}

@Composable
private fun MoveRow(current: Motion?, onPick: (Motion?) -> Unit) = Row(
    Modifier.fillMaxWidth().height(TILE), Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
) {
    (listOf(null) + Motion.entries).forEach { MoveButton(it, it == current) { onPick(it) } }
}

/** The chosen one shows its own move. */
@Composable
private fun RowScope.MoveButton(motion: Motion?, on: Boolean, onClick: () -> Unit) = Box(
    Modifier.weight(1f).height(54.dp)
        .selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = buzzing(onClick))
        .background(if (on) LocalAccent.current else Color.White, RoundedCornerShape(16.dp))
        .border(1.5.dp, if (on) LocalAccent.current else Color(0xFFF6E3BC), RoundedCornerShape(16.dp)),
    contentAlignment = Alignment.Center,
) {
    Text(
        stringResource(motion.label()), if (on && motion != null) Modifier.moving(motion) else Modifier,
        style = MaterialTheme.typography.titleMedium, color = if (on) Color.White else FunColors.Navy, maxLines = 1,
        autoSize = TextAutoSize.StepBased(10.sp, 16.sp), // big system letters must still fit the button
    )
}

@Composable
private fun SpeedAnimal(emoji: String) = Text(emoji, Modifier.semantics { hideFromAccessibility() }, style = MaterialTheme.typography.headlineMedium)
