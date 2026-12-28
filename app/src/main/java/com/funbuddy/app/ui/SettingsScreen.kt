package com.funbuddy.app.ui

import android.content.Intent
import android.os.Vibrator
import android.text.format.Formatter
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.StorageModel
import com.funbuddy.app.data.Store
import com.funbuddy.app.ui.maker.HillPage
import com.funbuddy.app.ui.maker.MakerFrame

@Composable
fun SettingsScreen(
    store: Store, storage: StorageModel, onBack: () -> Unit, onKeyboard: () -> Unit, onStorage: () -> Unit, onWelcome: () -> Unit,
) {
    var about by rememberSaveable { mutableStateOf(false) }
    val view = LocalView.current
    val context = LocalContext.current
    val shareText = stringResource(R.string.share_text)
    val canBuzz = remember { context.getSystemService(Vibrator::class.java).hasVibrator() } // most tablets cannot
    LaunchedEffect(Unit) { storage.measure() }

    MakerFrame(
        PageTitle.Settings, onBack, headerRoom = 20.dp, edgeToEdge = true,
        headerArt = { Mascot(Modifier.align(Alignment.TopEnd).padding(end = 14.dp).offset(y = 10.dp).width(100.dp)) },
    ) {
        HillPage(16.dp, { BuddyHills() }) {
            WhiteCard(Modifier.popIn(0)) {
                SettingRow(R.drawable.ic_keys, FunColors.Green, R.string.sticker_keyboard, onClick = onKeyboard)
                if (canBuzz) {
                    Line()
                    SettingRow(
                        R.drawable.ic_buzz, FunColors.Purple, R.string.buzz_on_tap,
                        Modifier.toggleable(store.buzz, role = Role.Switch) {
                            store.setBuzzing(it)
                            view.buzz() // felt only when it was just switched on
                        },
                    ) {
                        Switch(
                            store.buzz, null,
                            colors = SwitchDefaults.colors(checkedTrackColor = FunColors.Orange, uncheckedTrackColor = FunColors.Cream),
                        )
                    }
                }
                Line()
                SettingRow(
                    R.drawable.ic_jar, FunColors.Blue, R.string.storage,
                    detail = storage.use?.let { Formatter.formatShortFileSize(context, it.total) }, onClick = onStorage,
                )
            }
            WhiteCard(Modifier.popIn(1)) {
                SettingRow(R.drawable.ic_share, FunColors.Pink, R.string.share_app) {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
                    context.startActivity(Intent.createChooser(send, null))
                }
                Line()
                SettingRow(R.drawable.ic_star, FunColors.Sun, R.string.welcome_again, onClick = onWelcome)
                Line()
                SettingRow(R.drawable.ic_info, FunColors.Navy, R.string.about) { about = true }
            }
        }
    }
    if (about) AboutDialog { about = false }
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

@Composable
private fun SettingRow(
    @DrawableRes icon: Int, color: Color, @StringRes label: Int, modifier: Modifier, detail: String? = null, end: @Composable () -> Unit,
) = Row(
    modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 10.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    Icon(painterResource(icon), null, Modifier.size(44.dp).background(color, CircleShape).padding(10.dp), tint = Color.White)
    Column(Modifier.weight(1f)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = FunColors.Navy.copy(alpha = 0.7f))
    }
    end()
}
