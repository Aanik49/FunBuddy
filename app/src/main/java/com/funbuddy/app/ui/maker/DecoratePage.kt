package com.funbuddy.app.ui.maker

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.funbuddy.app.R
import com.funbuddy.app.data.StarterArt
import com.funbuddy.app.maker.Kind
import com.funbuddy.app.maker.MAX_BORDER
import com.funbuddy.app.maker.MakerModel
import com.funbuddy.app.maker.TEXT_MAX
import com.funbuddy.app.maker.drawSticker
import com.funbuddy.app.ui.Baloo
import com.funbuddy.app.ui.DialogButton
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.PageTitle
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.buzzing
import kotlin.math.max

internal val TextColors = listOf(
    Color(0xFFFFCB12), Color(0xFFF03A3A), Color(0xFF8A4BFF), Color(0xFFFF4D94), Color(0xFF2F93F0), Color(0xFF3DB55A),
)

// Ready words, so Bangla works even when the phone's keyboard has none.
private val QuickWords = listOf("হাহা", "LOL", "ভালোবাসি", "WOW", "ধন্যবাদ", "OMG", "কি খবর?", "YES!")

private val Emojis = listOf(
    "😂", "🤣", "😊", "😍", "🥰", "😘", "😎", "🤩", "🥳", "😜", "🤪", "🤔",
    "🙄", "😴", "😭", "😡", "🤯", "😱", "🥺", "😇", "🤗", "🤫", "👍", "👏",
    "🙏", "💪", "👋", "✌️", "👌", "🤙", "❤️", "💔", "💖", "🔥", "✨", "⭐",
    "🎉", "🎂", "🌹", "🌙", "☕", "🍕", "🐱", "🐶", "👑", "💯", "💤", "💥",
)

private enum class Panel { None, Text, Emoji, Art }

@Composable
internal fun DecoratePage(model: MakerModel, onBack: () -> Unit) {
    val design = model.design
    // A text only sticker starts with the words.
    var panel by rememberSaveable { mutableStateOf(if (design.layers.isEmpty()) Panel.Text else Panel.None) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var bordering by rememberSaveable { mutableStateOf(false) }
    val picked = design.layers.find { it.id == model.selected }

    MakerFrame(PageTitle.Decorate, onBack, onNext = model::next, nextOn = design.layers.isNotEmpty()) {
        EditorLayout(
            canvas = {
                LayerCanvas(
                    model, stringResource(R.string.decorate_canvas) + (design.words?.let { words -> ": $words" } ?: ""),
                    { layer -> editing = layer.id; panel = Panel.Text }, it.clip(RoundedCornerShape(24.dp)), { bordering = false },
                ) {
                    checkerboard(12.dp.toPx())
                    drawIntoCanvas { canvas -> canvas.nativeCanvas.drawSticker(model.parts(), model.design.border, size.width) }
                }
            },
            controls = {
                ControlRow(model.canUndo, model.canRedo, model::undo, model::redo) {
                    when {
                        bordering -> LabelledSlider(R.string.border_size, design.border, 0f..MAX_BORDER, onDone = model::drop) {
                            model.drag(design.copy(border = it))
                        }
                        picked?.kind == Kind.Text -> ColorDots(TextColors, picked.color) { model.change(design.replace(picked.copy(color = it))) }
                        design.layers.isEmpty() -> Hint(R.string.decorate_empty)
                        else -> Hint(R.string.decorate_how)
                    }
                }
                ToolTray {
                    ToolButton(R.drawable.ic_text, R.string.text, picked?.kind == Kind.Text && !bordering) {
                        bordering = false
                        editing = null
                        panel = Panel.Text
                    }
                    ToolButton(R.drawable.ic_border, R.string.border, bordering) { bordering = !bordering }
                    ToolButton(R.drawable.ic_emoji, R.string.emoji, panel == Panel.Emoji) { bordering = false; panel = Panel.Emoji }
                    ToolButton(R.drawable.ic_art, R.string.art, panel == Panel.Art) { bordering = false; panel = Panel.Art }
                }
            },
        )
    }

    val close = { panel = Panel.None; editing = null }
    when (panel) {
        Panel.None -> Unit
        Panel.Text -> {
            val old = design.layers.find { it.id == editing }
            TextDialog(old?.value, close) { words ->
                if (old != null) model.rewrite(old, words)
                else model.add(Kind.Text, words, TextColors.first().toArgb())
                close()
            }
        }
        Panel.Emoji -> EmojiDialog(close) { model.add(Kind.Emoji, it); close() }
        Panel.Art -> PickDialog(R.string.art, close) {
            starterArt { model.add(Kind.Art, it); close() }
        }
    }
}

@Composable
internal fun EmojiDialog(onClose: () -> Unit, onPick: (String) -> Unit) = PickDialog(R.string.emoji, onClose) {
    items(Emojis) { emoji ->
        Text(
            emoji, Modifier.bouncyClick { onPick(emoji) }.heightIn(min = 52.dp).padding(vertical = 6.dp),
            fontSize = 32.sp, lineHeight = 40.sp, textAlign = TextAlign.Center,
        )
    }
}

internal fun LazyGridScope.starterArt(onPick: (String) -> Unit) = items(StarterArt.toList()) { (id, art) ->
    Image(painterResource(art), stringResource(artLabel(id)), Modifier.bouncyClick { onPick(id) }.padding(4.dp))
}

@StringRes
private fun artLabel(id: String) = when (id) {
    "art_star" -> R.string.art_star
    "art_flower" -> R.string.art_flower
    else -> com.funbuddy.app.data.StarterStickers.first { it.id == id }.label
}

@Composable
internal fun ColorDots(colors: List<Color>, current: Int, onPick: (Int) -> Unit) = Row {
    colors.forEachIndexed { i, color ->
        val on = color.toArgb() == current
        val label = stringResource(R.string.text_color, i + 1)
        Box(
            Modifier
                .weight(1f, fill = false).size(42.dp, 48.dp)
                .selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = buzzing { onPick(color.toArgb()) })
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.widthIn(max = 36.dp).aspectRatio(1f).border(if (on) 3.dp else 0.dp, if (on) LocalAccent.current else Color.Transparent, CircleShape)
                    .padding(5.dp).background(color, CircleShape),
            )
        }
    }
}

@Composable
internal fun TextDialog(
    old: String?, onCancel: () -> Unit, longest: Int = TEXT_MAX, @StringRes title: Int = if (old == null) R.string.add_text else R.string.edit_text,
    onDone: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(old.orEmpty()) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onCancel,
        confirmButton = { DialogButton(R.string.done, enabled = text.isNotBlank()) { onDone(text.trim()) } },
        dismissButton = { DialogButton(R.string.cancel, onClick = onCancel) },
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    text, { text = it.take(longest) }, Modifier.fillMaxWidth().focusRequester(focus),
                    textStyle = MaterialTheme.typography.titleLarge, maxLines = 3, label = { Text(stringResource(R.string.your_words)) },
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                    QuickWords.forEach { word ->
                        Text(
                            word,
                            Modifier.bouncyClick { text = word }.padding(vertical = 4.dp).background(Color(0xFFFFE4B3), CircleShape)
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = Baloo),
                        )
                    }
                }
            }
        },
        containerColor = FunColors.Cream,
    )
}

@Composable
internal fun PickDialog(@StringRes title: Int, onClose: () -> Unit, content: LazyGridScope.() -> Unit) = Dialog(onClose) {
    Column(
        Modifier.background(FunColors.Cream, RoundedCornerShape(28.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(stringResource(title), style = MaterialTheme.typography.headlineSmall)
            RoundButton(R.drawable.ic_close, R.string.close, onClick = onClose)
        }
        LazyVerticalGrid(GridCells.Adaptive(56.dp), Modifier.heightIn(max = 380.dp), content = content)
    }
}
