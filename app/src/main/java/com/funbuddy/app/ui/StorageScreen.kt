package com.funbuddy.app.ui

import android.text.format.Formatter
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBounce
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.data.StorageModel
import com.funbuddy.app.data.Use
import com.funbuddy.app.data.balls
import com.funbuddy.app.maker.MakerBase
import com.funbuddy.app.ui.maker.LocalAccent
import com.funbuddy.app.ui.maker.MakerFrame
import com.funbuddy.app.ui.maker.Margin
import com.funbuddy.app.ui.maker.Working

/** Name and ball color of each of [Use.parts]. */
private val Parts = listOf(
    R.string.stat_stickers to FunColors.Purple,
    R.string.tab_memes to FunColors.Crimson,
    R.string.tab_gifs to FunColors.Blue,
    R.string.unfinished_work to FunColors.Orange,
    R.string.temporary_files to FunColors.Sun,
)

/** What the app keeps on this phone, and Clean Up. [makers] own the unfinished work. */
@Composable
fun StorageScreen(model: StorageModel, makers: List<MakerBase>, onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var cleaning by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { model.measure() }
    LaunchedEffect(model.freed, model.failed) {
        val text = if (model.failed) resources.getString(R.string.clean_failed)
        else model.freed?.let { resources.getString(R.string.cleaned, Formatter.formatShortFileSize(context, it)) }
        if (text != null) Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        model.failed = false
        model.freed = null
    }

    CompositionLocalProvider(LocalAccent provides FunColors.Orange) {
        Box(Modifier.fillMaxSize()) {
            MakerFrame(PageTitle.Storage, onBack) {
                BoxWithConstraints {
                    if (maxWidth > maxHeight) Row(
                        Modifier.fillMaxSize().padding(horizontal = Margin), Arrangement.spacedBy(Margin), Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { JarAndTotal(model.use) }
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) { Sizes(model.use) { cleaning = true } }
                    } else Column(
                        Modifier.widthIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(horizontal = Margin).padding(bottom = 16.dp),
                    ) {
                        JarAndTotal(model.use)
                        Sizes(model.use) { cleaning = true }
                    }
                }
            }
            if (model.busy) Working()
        }
        model.use?.let { use ->
            if (cleaning) CleanUpDialog(use, { cleaning = false }) { unfinished, temporary ->
                cleaning = false
                model.clean(if (unfinished) makers else emptyList(), temporary)
            }
        }
    }
}

@Composable
private fun JarAndTotal(use: Use?) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.size(246.dp, 186.dp)) {
        Jar(use?.let { balls(it.parts) }.orEmpty(), Modifier.size(140.dp, 180.dp).align(Alignment.BottomStart))
        Mascot(Modifier.width(122.dp).align(Alignment.BottomEnd), Pose.Hug)
    }
    Text(
        use?.let { size(it.total) }.orEmpty(), Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center,
    )
}

@Composable
private fun Sizes(use: Use?, onCleanUp: () -> Unit) {
    WhiteCard {
        Parts.forEachIndexed { i, (label, color) ->
            if (i > 0) Line()
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.heightIn(min = 50.dp).padding(horizontal = 18.dp, vertical = 8.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                Box(Modifier.size(14.dp).background(color, CircleShape))
                Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(use?.let { size(it.parts[i]) }.orEmpty(), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    val dirty = use != null && use.unfinished + use.temporary > 0
    OrangeButton(stringResource(if (dirty || use == null) R.string.clean_up else R.string.all_clean), dirty, Modifier.padding(top = 14.dp), onCleanUp)
}

@Composable
private fun size(bytes: Long) = Formatter.formatShortFileSize(LocalContext.current, bytes)

@Composable
private fun OrangeButton(text: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) = Row(
    modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.5f).bouncyClick { if (enabled) onClick() }.semantics { if (!enabled) disabled() }
        .background(FunColors.Orange, CircleShape).heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 10.dp),
    Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
) {
    Icon(painterResource(R.drawable.ic_broom), null, Modifier.size(26.dp), tint = Color.White)
    Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White, textAlign = TextAlign.Center)
}

/** Lets the user tick what goes. Unfinished work starts unticked, because it cannot be made again. */
@Composable
private fun CleanUpDialog(use: Use, onCancel: () -> Unit, onClean: (unfinished: Boolean, temporary: Boolean) -> Unit) {
    var unfinished by rememberSaveable { mutableStateOf(false) }
    var temporary by rememberSaveable { mutableStateOf(use.temporary > 0) }
    val chosen = (if (unfinished) use.unfinished else 0) + (if (temporary) use.temporary else 0)
    Dialog(onCancel) {
        Box(Modifier.widthIn(max = 420.dp).verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Mascot(Modifier.width(120.dp), Pose.Broom)
            Column(
                Modifier.padding(top = 86.dp).fillMaxWidth().background(FunColors.Card, RoundedCornerShape(26.dp)).padding(20.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.clean_up), style = MaterialTheme.typography.headlineSmall)
                TickRow(R.string.unfinished_work, use.unfinished, unfinished) { unfinished = it }
                TickRow(R.string.temporary_files, use.temporary, temporary) { temporary = it }
                Text(
                    stringResource(if (unfinished) R.string.clean_unfinished_warning else R.string.clean_keeps),
                    style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                )
                OrangeButton(stringResource(R.string.clean_up_size, size(chosen)), chosen > 0, onClick = sounding(Sound.Delete) { onClean(unfinished, temporary) })
                DialogButton(R.string.cancel, onClick = onCancel)
            }
        }
    }
}

@Composable
private fun TickRow(@StringRes label: Int, bytes: Long, on: Boolean, onChange: (Boolean) -> Unit) {
    val view = LocalView.current
    val any = bytes > 0
    Row(
        Modifier.fillMaxWidth().alpha(if (any) 1f else 0.5f).border(1.5.dp, Color(0xFFF0DDB8), RoundedCornerShape(16.dp))
            .toggleable(on, enabled = any, role = Role.Checkbox) {
                view.buzz()
                onChange(it)
            }
            .heightIn(min = 54.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Checkbox(on, null, colors = CheckboxDefaults.colors(checkedColor = FunColors.Orange, checkmarkColor = Color.White))
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(size(bytes), style = MaterialTheme.typography.bodyLarge)
    }
}

/** Glass jar with [counts] balls of each part's color. They drop in one after the other whenever the counts change. */
@Composable
private fun Jar(counts: List<Int>, modifier: Modifier) {
    val drop = remember { Animatable(0f) }
    LaunchedEffect(counts) {
        drop.snapTo(0f)
        drop.animateTo(1f, tween(1500, easing = LinearEasing))
    }
    val colors = counts.flatMapIndexed { i, count -> List(count) { Parts[i].second } }
    Canvas(modifier) {
        val edge = 3.5.dp.toPx()
        val neck = size.height * 0.12f
        val corner = CornerRadius(20.dp.toPx())
        val body = Size(size.width - edge * 2, size.height - neck - edge)
        drawRoundRect(Color(0x99FFFFFF), Offset(edge, neck), body, corner)
        drawRoundRect(Color(0x553FA9F5), Offset(edge, neck), body, corner)

        val pad = edge + 7.dp.toPx()
        val r = (size.width - pad * 2) / 12
        colors.forEachIndexed { i, color ->
            val time = (drop.value * 2f - i.toFloat() / colors.size).coerceIn(0f, 1f)
            val rest = place(i, r, Offset(pad, size.height - edge - 4.dp.toPx()))
            if (time > 0f) ball(color, r, Offset(rest.x, neck + (rest.y - neck) * EaseOutBounce.transform(time)))
        }

        val ink = Color(0xFF5C7FA8)
        drawRoundRect(ink, Offset(edge, neck), body, corner, style = Stroke(edge))
        val rim = Size(size.width * 0.8f, neck)
        val rimAt = Offset(size.width * 0.1f, edge)
        drawRoundRect(Color(0xFFCFE6FA), rimAt, rim, CornerRadius(neck / 2))
        drawRoundRect(ink, rimAt, rim, CornerRadius(neck / 2), style = Stroke(edge))
        drawLine(
            Color(0xB3FFFFFF), Offset(size.width * 0.13f, size.height * 0.3f), Offset(size.width * 0.13f, size.height * 0.62f), 6.dp.toPx(), StrokeCap.Round,
        )
    }
}

/** Where ball [i] lies: rows of six and five by turns, each in the dips of the row below. */
private fun place(i: Int, r: Float, corner: Offset): Offset {
    val pair = i / 11
    val inPair = i % 11
    val upper = inPair >= 6
    val row = pair * 2 + if (upper) 1 else 0
    val column = if (upper) inPair - 6 else inPair
    return Offset(corner.x + r * (2 * column + if (upper) 2 else 1), corner.y - r - row * r * 1.732f)
}

private fun DrawScope.ball(color: Color, r: Float, at: Offset) {
    drawCircle(lerp(color, FunColors.Navy, 0.35f), r, at)
    drawCircle(color, r * 0.88f, at)
    drawCircle(Color(0x99FFFFFF), r * 0.24f, at + Offset(-r * 0.35f, -r * 0.38f))
}
