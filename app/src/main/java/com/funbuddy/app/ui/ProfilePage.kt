package com.funbuddy.app.ui

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.Badge
import com.funbuddy.app.data.Made
import com.funbuddy.app.data.Store
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ProfilePage(store: Store, made: Made, onSettings: () -> Unit, onKeyboard: () -> Unit) {
    val context = LocalContext.current
    var renaming by rememberSaveable { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    var badge by rememberSaveable { mutableStateOf<Badge?>(null) }
    val scroll = rememberScrollState()
    val titleTop = with(LocalDensity.current) { 44.dp.toPx() }
    val titleAtClock by remember { derivedStateOf { scroll.value > titleTop } }
    val shareText = stringResource(R.string.share_text)
    val name = store.name ?: stringResource(R.string.default_name)

    Column(
        Modifier.fillMaxSize().background(FunColors.Cream).verticalScroll(scroll),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            SunHeader(R.string.tab_profile, onSettings, Modifier.padding(bottom = 48.dp)) {}
            Avatar { renaming = true }
        }
        Column(
            Modifier.widthIn(max = 560.dp).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(name, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat(made.stickers, R.string.stat_stickers, FunColors.Purple, Modifier.weight(1f).popIn(0))
                Stat(made.memes, R.string.tab_memes, FunColors.Crimson, Modifier.weight(1f).popIn(1))
                Stat(made.gifs, R.string.tab_gifs, FunColors.Blue, Modifier.weight(1f).popIn(2))
            }
            Text(stringResource(R.string.badges), Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge)
            Row {
                Badge.entries.forEachIndexed { i, it ->
                    Medal(it, it.earned(made, store.favorites.size), Modifier.weight(1f).popIn(i + 3)) { badge = it }
                }
            }
            Column(Modifier.background(Color.White, RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 4.dp)) {
                MenuRow(R.drawable.ic_keyboard, R.string.keyboard_setup, onKeyboard)
                HorizontalDivider(color = FunColors.Cream)
                MenuRow(R.drawable.ic_settings, R.string.settings, onSettings)
                HorizontalDivider(color = FunColors.Cream)
                MenuRow(R.drawable.ic_heart, R.string.share_app) {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, shareText)
                    context.startActivity(Intent.createChooser(send, null))
                }
                HorizontalDivider(color = FunColors.Cream)
                MenuRow(R.drawable.ic_memes, R.string.about) { about = true }
            }
        }
        Spacer(Modifier.height(bottomBarSpace() + 12.dp))
    }
    StatusStrip(titleAtClock, FunColors.Sun)

    if (renaming) NameDialog(R.string.edit_name, R.string.your_name, name, { renaming = false }) {
        store.rename(it)
        renaming = false
    }
    if (about) AboutDialog { about = false }
    badge?.let {
        val earned = it.earned(made, store.favorites.size)
        AlertDialog(
            onDismissRequest = { badge = null },
            confirmButton = { DialogButton(R.string.close) { badge = null } },
            icon = { Canvas(Modifier.size(84.dp, 94.dp)) { medal(Color(it.color), earned, 0f) } },
            title = { Text(stringResource(it.label)) },
            text = { Text(stringResource(if (earned) R.string.earned else it.how), style = MaterialTheme.typography.bodyLarge) },
            containerColor = FunColors.Cream,
        )
    }
}

@Composable
private fun Avatar(onEdit: () -> Unit) = Box(Modifier.size(132.dp)) {
    Box(
        Modifier.size(124.dp).align(Alignment.Center).clip(CircleShape).background(FunColors.SunLight),
        contentAlignment = Alignment.BottomCenter,
    ) { Mascot(Modifier.width(124.dp).offset(y = 10.dp)) }
    Box(Modifier.matchParentSize().border(6.dp, Color.White, CircleShape))
    val label = stringResource(R.string.edit_name)
    Box(
        Modifier.align(Alignment.BottomEnd).offset(8.dp, 6.dp).size(48.dp).bouncyClick(onEdit).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(36.dp).background(Color.White, CircleShape).padding(2.dp).background(FunColors.Red, CircleShape)) {
            rotate(45f) {
                val w = size.width * 0.17f
                val left = center.x - w / 2
                drawRoundRect(Color.White, Offset(left, size.height * 0.24f), Size(w, size.height * 0.09f), CornerRadius(w / 4))
                drawRect(Color.White, Offset(left, size.height * 0.37f), Size(w, size.height * 0.26f))
                drawPath(
                    Path().apply {
                        moveTo(left, size.height * 0.66f)
                        lineTo(left + w, size.height * 0.66f)
                        lineTo(center.x, size.height * 0.79f)
                        close()
                    },
                    Color.White,
                )
            }
        }
    }
}

@Composable
private fun Stat(count: Int, @StringRes label: Int, color: Color, modifier: Modifier) {
    var target by remember { mutableIntStateOf(0) }
    LaunchedEffect(count) { target = count }
    val shown by animateIntAsState(target, tween(900), label = "count")
    Column(
        modifier.background(color, RoundedCornerShape(18.dp)).padding(vertical = 10.dp).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("$shown", style = MaterialTheme.typography.headlineLarge, color = Color.White)
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun Medal(badge: Badge, earned: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val state = stringResource(if (earned) R.string.earned else R.string.locked)
    val shine by rememberInfiniteTransition(label = "shine").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600)), label = "shine",
    )
    Column(
        modifier.bouncyClick(onClick).semantics { stateDescription = state },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(Modifier.size(62.dp, 70.dp)) { medal(Color(badge.color), earned, shine) }
        Text(stringResource(badge.label), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}

/** [shine] 0..1 moves a light band over an earned medal. */
private fun DrawScope.medal(color: Color, earned: Boolean, shine: Float) {
    val main = if (earned) color else Color(0xFFB9B5AD)
    val dark = lerp(main, FunColors.Navy, 0.3f)
    val c = Offset(size.width / 2, size.width / 2)
    val r = size.width * 0.46f
    for (side in listOf(-1f, 1f)) drawPath(
        Path().apply {
            moveTo(c.x + side * r * 0.1f, c.y + r * 0.6f)
            lineTo(c.x + side * r * 0.75f, c.y + r * 0.5f)
            lineTo(c.x + side * r * 0.9f, size.height)
            lineTo(c.x + side * r * 0.5f, size.height * 0.92f)
            lineTo(c.x + side * r * 0.15f, size.height)
            close()
        },
        dark,
    )
    repeat(12) { i ->
        val a = i * PI / 6
        drawCircle(main, r * 0.24f, c + Offset(cos(a).toFloat() * r * 0.8f, sin(a).toFloat() * r * 0.8f))
    }
    drawCircle(main, r * 0.85f, c)
    drawCircle(lerp(main, Color.White, 0.45f), r * 0.66f, c)
    if (earned) {
        val star = Path()
        repeat(10) { i ->
            val a = i * PI / 5 - PI / 2
            val reach = r * if (i % 2 == 0) 0.46f else 0.22f
            val p = c + Offset(cos(a).toFloat() * reach, sin(a).toFloat() * reach)
            if (i == 0) star.moveTo(p.x, p.y) else star.lineTo(p.x, p.y)
        }
        star.close()
        drawPath(star, dark)
        val x = c.x + r * (shine * 5f - 2f)
        if (x in c.x - r * 0.5f..c.x + r * 0.5f) {
            drawLine(Color(0x88FFFFFF), Offset(x + r * 0.2f, c.y - r * 0.45f), Offset(x - r * 0.2f, c.y + r * 0.45f), r * 0.16f, StrokeCap.Round)
        }
    } else {
        val w = r * 0.56f
        drawRoundRect(dark, Offset(c.x - w / 2, c.y - r * 0.06f), Size(w, r * 0.42f), CornerRadius(r * 0.08f))
        drawArc(dark, 180f, 180f, false, Offset(c.x - w * 0.32f, c.y - r * 0.36f), Size(w * 0.64f, r * 0.6f), style = Stroke(r * 0.1f))
    }
}

@Composable
private fun MenuRow(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = buzzing(onClick)).heightIn(min = 54.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
) {
    Image(painterResource(icon), null, Modifier.size(26.dp))
    Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
    Text("›", style = MaterialTheme.typography.titleLarge)
}

@Composable
internal fun AboutDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    val license = remember { context.resources.openRawResource(R.raw.baloo_da_2_license).bufferedReader().use { it.readText() } }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { DialogButton(R.string.close, onClick = onClose) },
        icon = { Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.width(150.dp)) },
        text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.version, version), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.font_credit), style = MaterialTheme.typography.bodyLarge)
                Text(license, style = MaterialTheme.typography.bodySmall)
            }
        },
        containerColor = FunColors.Cream,
    )
}
