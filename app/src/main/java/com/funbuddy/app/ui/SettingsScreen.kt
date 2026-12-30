package com.funbuddy.app.ui

import android.content.Intent
import android.os.Vibrator
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funbuddy.app.Language
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.data.StorageModel
import com.funbuddy.app.data.Store
import com.funbuddy.app.funBuddy
import com.funbuddy.app.ui.keyboard.DeepGreen
import com.funbuddy.app.ui.keyboard.keyboardOn
import com.funbuddy.app.ui.maker.HillPage
import com.funbuddy.app.ui.maker.MakerFrame

private const val PrivacyPolicy = "https://infinitedotlabs.com/privacy-policy"

@Composable
fun SettingsScreen(
    store: Store, storage: StorageModel, onBack: () -> Unit, onKeyboard: () -> Unit, onStorage: () -> Unit, onWelcome: () -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val view = LocalView.current
    val context = LocalContext.current
    val links = LocalUriHandler.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    val shareText = stringResource(R.string.share_text)
    val canBuzz = remember { context.getSystemService(Vibrator::class.java).hasVibrator() } // most tablets cannot
    // Android tells nobody when a keyboard is switched on or off, so look again when the user comes back.
    val focused = LocalWindowInfo.current.isWindowFocused
    val keyboardOn = remember(focused) { context.keyboardOn() }
    LaunchedEffect(Unit) { storage.measure() }

    MakerFrame(PageTitle.Settings, onBack, edgeToEdge = true) {
        HillPage(12.dp, { GearHills() }) {
            if (keyboardOn) KeyboardOn(onKeyboard) else KeyboardOff(onKeyboard)
            Group(R.string.settings_app, 1) {
                if (canBuzz) {
                    SwitchRow(R.drawable.ic_buzz, FunColors.Purple, R.string.buzz_on_tap, store.buzz) {
                        store.setBuzzing(it)
                        view.buzz() // felt only when it was just switched on
                    }
                    Line()
                }
                SwitchRow(R.drawable.ic_sound, FunColors.Crimson, R.string.sounds, store.sounds) {
                    store.setSounding(it)
                    view.buzz()
                    context.funBuddy.sounds.play(Sound.Drop) // heard only when it was just switched on
                }
                Line()
                SettingRow(R.drawable.ic_globe, FunColors.Orange, R.string.language, stringResource(R.string.language_name)) { choosing = true }
                Line()
                SettingRow(
                    R.drawable.ic_jar, FunColors.Blue, R.string.storage,
                    detail = storage.use?.let { Formatter.formatShortFileSize(context, it.total) }, onClick = onStorage,
                )
            }
            Group(R.string.settings_more, 2) {
                SettingRow(R.drawable.ic_share, FunColors.Pink, R.string.share_app) {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
                    context.startActivity(Intent.createChooser(send, null))
                }
                Line()
                SettingRow(R.drawable.ic_star, FunColors.Sun, R.string.welcome_again, onClick = onWelcome)
                Line()
                SettingRow(R.drawable.ic_shield, FunColors.Navy, R.string.privacy_policy) {
                    try {
                        links.openUri(PrivacyPolicy)
                    } catch (_: IllegalArgumentException) { // no browser on this phone
                        Toast.makeText(context, PrivacyPolicy, Toast.LENGTH_LONG).show()
                    }
                }
            }
            Text(
                stringResource(R.string.version, version), Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium, color = FunColors.Navy.copy(alpha = 0.7f), textAlign = TextAlign.Center,
            )
        }
    }
    val activity = LocalActivity.current
    if (choosing) LanguageDialog({ choosing = false }) {
        choosing = false
        store.speak(it)
        activity?.recreate() // texts and title pictures are chosen when the screen is made
    }
}

@Composable
private fun LanguageDialog(onClose: () -> Unit, onPick: (Language) -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    confirmButton = { DialogButton(R.string.cancel, onClick = onClose) },
    title = { Text(stringResource(R.string.language)) },
    text = {
        val current = stringResource(R.string.language_name)
        Column(Modifier.selectableGroup(), Arrangement.spacedBy(10.dp)) {
            for (language in Language.entries) {
                val on = language.title == current
                Text(
                    language.title,
                    Modifier.fillMaxWidth().clip(CircleShape).background(if (on) FunColors.Navy else Color.White)
                        .selectable(on, role = Role.RadioButton, onClick = buzzing { onPick(language) }).padding(horizontal = 20.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.labelLarge, color = if (on) Color.White else FunColors.Navy, textAlign = TextAlign.Center,
                )
            }
        }
    },
    containerColor = FunColors.Cream,
)

/** Asks to switch the sticker keyboard on. */
@Composable
private fun KeyboardOff(onClick: () -> Unit) = Box(
    Modifier.popIn(0).bouncyClick(onClick).fillMaxWidth().heightIn(min = 128.dp).glossy(FunColors.Green, KeyboardShade),
) {
    Image(painterResource(R.drawable.buddy_keyboard), null, Modifier.align(Alignment.BottomEnd).padding(end = 8.dp).height(122.dp))
    Column(Modifier.align(Alignment.CenterStart).padding(start = 18.dp, end = 138.dp).padding(vertical = 14.dp), Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.keyboard_pitch), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(
            stringResource(R.string.keyboard_turn_on),
            Modifier.background(Color.White, CircleShape).padding(horizontal = 16.dp, vertical = 6.dp),
            style = MaterialTheme.typography.titleMedium, color = DeepGreen,
        )
    }
}

/** Says that the sticker keyboard is on. Still opens its page, where it can be tried. */
@Composable
private fun KeyboardOn(onClick: () -> Unit) = Row(
    Modifier.popIn(0).bouncyClick(onClick).fillMaxWidth().heightIn(min = 72.dp).glossy(FunColors.Green, KeyboardShade, light = 0f, stars = false)
        .padding(horizontal = 16.dp, vertical = 10.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    Icon(painterResource(R.drawable.ic_keys), null, Modifier.size(44.dp).background(Color.White.copy(alpha = 0.2f), CircleShape).padding(10.dp), tint = Color.White)
    Column(Modifier.weight(1f)) {
        Text(stringResource(R.string.sticker_keyboard), style = MaterialTheme.typography.titleMedium, color = Color.White)
        Text(stringResource(R.string.keyboard_is_on), style = MaterialTheme.typography.bodyMedium, color = Color.White)
    }
    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(32.dp).background(Color.White, CircleShape).padding(6.dp), tint = DeepGreen)
}

/** Dark enough for small white text on green. */
private const val KeyboardShade = 0.3f

/** A titled card. */
@Composable
private fun Group(@StringRes title: Int, order: Int, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.popIn(order)) {
    Text(
        stringResource(title), Modifier.padding(start = 4.dp, bottom = 4.dp).semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
    WhiteCard(content = content)
}

@Composable
internal fun WhiteCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White), content = content)

@Composable
internal fun Line() = HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = FunColors.Cream)

/** A row that opens something. */
@Composable
internal fun SettingRow(@DrawableRes icon: Int, color: Color, @StringRes label: Int, detail: String? = null, onClick: () -> Unit) =
    SettingRow(icon, color, label, Modifier.clickable(role = Role.Button, onClick = buzzing(onClick)), detail) {
        Text("›", style = MaterialTheme.typography.titleLarge)
    }

/** A row that switches something on or off. */
@Composable
private fun SwitchRow(@DrawableRes icon: Int, color: Color, @StringRes label: Int, on: Boolean, onChange: (Boolean) -> Unit) =
    SettingRow(icon, color, label, Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange)) {
        Switch(on, null, colors = SwitchDefaults.colors(checkedTrackColor = FunColors.Orange, uncheckedTrackColor = FunColors.Cream))
    }

@Composable
private fun SettingRow(
    @DrawableRes icon: Int, color: Color, @StringRes label: Int, modifier: Modifier, detail: String? = null, end: @Composable () -> Unit,
) = Row(
    modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    Icon(painterResource(icon), null, Modifier.size(44.dp).background(color, CircleShape).padding(10.dp), tint = Color.White)
    Column(Modifier.weight(1f)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = FunColors.Navy.copy(alpha = 0.7f))
    }
    end()
}
