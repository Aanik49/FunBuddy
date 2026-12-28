package com.funbuddy.app.ui.keyboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.readPhoto
import com.funbuddy.app.ui.Confetti
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.Mascot
import com.funbuddy.app.ui.OutlinedText
import com.funbuddy.app.ui.Pose
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.maker.MakerFrame
import com.funbuddy.app.ui.popIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException

private enum class Setup { TurnOn, Choose, Ready }

/** What Android says about our keyboard right now. */
private fun Context.setup(): Setup {
    val enabled = getSystemService(InputMethodManager::class.java).enabledInputMethodList.any { it.packageName == packageName }
    val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
    return when {
        !enabled -> Setup.TurnOn
        current.substringBefore('/') != packageName -> Setup.Choose
        else -> Setup.Ready
    }
}

/** Walks the user through switching the keyboard on, then lets them try it. */
@Composable
fun KeyboardSetupScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    var setup by remember { mutableStateOf(context.setup()) }
    // Once ready it stays so for this visit: trying the globe key must not throw the user back a step.
    var ready by rememberSaveable { mutableStateOf(setup == Setup.Ready) }
    val focused = LocalWindowInfo.current.isWindowFocused
    // Android tells nobody when the user changes keyboards, so look while this page is in front.
    LaunchedEffect(focused) {
        while (focused) {
            setup = context.setup()
            if (setup == Setup.Ready) ready = true
            delay(400)
        }
    }
    BackHandler(onBack = onClose)
    AnimatedContent(
        ready, transitionSpec = { fadeIn(tween(400)) + scaleIn(tween(400), 0.9f) togetherWith fadeOut(tween(250)) }, label = "setup",
    ) { done -> if (done) AllSet(onClose) else Steps(setup, onClose) }
}

@Composable
private fun Steps(setup: Setup, onClose: () -> Unit) {
    val context = LocalContext.current
    MakerFrame(
        null, onClose, headerRoom = 104.dp,
        headerArt = {
            Mascot(Modifier.align(Alignment.TopEnd).padding(end = 18.dp).offset(y = 44.dp).width(146.dp))
            OutlinedText(
                stringResource(R.string.sticker_keyboard).replace(' ', '\n'), MaterialTheme.typography.headlineLarge,
                Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 28.dp), edge = FunColors.Navy, width = 9.dp,
            )
        },
    ) {
        Column(
            Modifier.widthIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StepCard(1, R.string.step_on, R.string.step_on_how, R.string.step_on_button, setup.ordinal) {
                context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
            StepCard(2, R.string.step_choose, R.string.step_choose_how, R.string.step_choose_button, setup.ordinal) {
                context.getSystemService(InputMethodManager::class.java).showInputMethodPicker()
            }
            StepCard(3, R.string.step_try, R.string.step_try_how, null, setup.ordinal) {}
            Row(Modifier.padding(4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_shield), null, Modifier.size(26.dp), tint = FunColors.Navy)
                Text(stringResource(R.string.keyboard_private), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** [finished] is how many steps are done, so step [number] is next when it is one more than that. */
@Composable
private fun StepCard(
    number: Int, @StringRes title: Int, @StringRes how: Int, @StringRes button: Int?, finished: Int, onClick: () -> Unit,
) {
    val done = number <= finished
    val next = number == finished + 1
    val shape = RoundedCornerShape(24.dp)
    val step = stringResource(R.string.step_number, number)
    Row(
        Modifier.popIn(number).animateContentSize().fillMaxWidth().alpha(if (done || next) 1f else 0.5f).background(Color.White, shape)
            .border(3.dp, if (next) FunColors.Green else Color.Transparent, shape).padding(18.dp),
        Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(46.dp).background(DeepGreen, CircleShape).semantics { contentDescription = step },
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(28.dp), tint = Color.White)
            else Text("$number", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(if (done) R.string.step_done else how),
                style = MaterialTheme.typography.bodyLarge, color = if (done) DeepGreen else FunColors.Navy,
            )
            if (next && button != null) GreenButton(button, Modifier.padding(top = 12.dp), onClick)
        }
    }
}

// Darker than the tile green, so white and cream text beside it stays readable.
private val DeepGreen = Color(0xFF0B8F3A)

@Composable
private fun GreenButton(@StringRes label: Int, modifier: Modifier = Modifier, onClick: () -> Unit) = Text(
    stringResource(label),
    modifier.bouncyClick(onClick).background(DeepGreen, CircleShape).padding(horizontal = 26.dp, vertical = 13.dp),
    style = MaterialTheme.typography.labelLarge, color = Color.White, textAlign = TextAlign.Center,
)

@Composable
private fun AllSet(onClose: () -> Unit) = MakerFrame(R.string.all_set, onClose) {
    Column(
        Modifier.widthIn(max = 560.dp).imePadding().verticalScroll(rememberScrollState(), reverseScrolling = true)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Confetti(Modifier.matchParentSize())
            Mascot(Modifier.padding(horizontal = 60.dp).width(190.dp), Pose.Jump, glow = false)
        }
        Text(
            stringResource(R.string.keyboard_ready), Modifier.widthIn(max = 300.dp),
            style = MaterialTheme.typography.headlineLarge.copy(lineBreak = LineBreak.Heading), textAlign = TextAlign.Center,
        )
        TryField()
        GreenButton(R.string.done, Modifier.fillMaxWidth(), onClose)
    }
}

/** A real text field that takes stickers, so the user sees the keyboard work before any chat. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TryField() {
    val context = LocalContext.current
    val text = rememberTextFieldState()
    var sent by remember { mutableStateOf<Uri?>(null) }
    val picture by produceState<ImageBitmap?>(null, sent) {
        value = sent?.let {
            try {
                withContext(Dispatchers.IO) { context.contentResolver.readPhoto(it) }.asImageBitmap()
            } catch (_: IOException) {
                null // some other keyboard sent something that is no picture
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val label = stringResource(R.string.try_here)
        Text(label, style = MaterialTheme.typography.titleMedium)
        Column(
            Modifier.fillMaxWidth().border(2.dp, Color(0xFFE6DCCB), RoundedCornerShape(16.dp)).padding(12.dp),
            Arrangement.spacedBy(8.dp),
        ) {
            picture?.let { Image(it, stringResource(R.string.try_got), Modifier.size(84.dp).popIn(0)) }
            BasicTextField(
                text,
                Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics { contentDescription = label }
                    .contentReceiver { content -> content.consume { item -> item.uri?.also { sent = it } != null } },
                textStyle = MaterialTheme.typography.bodyLarge,
                decorator = { field ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (text.text.isEmpty()) {
                            Text(stringResource(R.string.try_hint), style = MaterialTheme.typography.bodyLarge, color = FunColors.Navy.copy(alpha = 0.6f))
                        }
                        field()
                    }
                },
            )
        }
    }
}
