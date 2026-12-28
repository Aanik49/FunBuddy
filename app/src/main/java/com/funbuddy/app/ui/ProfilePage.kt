package com.funbuddy.app.ui

import android.content.Intent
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.Badge
import com.funbuddy.app.data.Creation
import com.funbuddy.app.data.Item
import com.funbuddy.app.data.Made
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.data.Store
import com.funbuddy.app.data.latest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val LATEST = 8

/** Who the user is and what they made. [onTab] opens the page of one kind of work. */
@Composable
fun ProfilePage(
    store: Store, stickers: List<MySticker>, memes: List<Creation>, gifs: List<Creation>,
    onTab: (Tab) -> Unit, onSettings: () -> Unit, onKeyboard: () -> Unit,
) {
    val context = LocalContext.current
    val made = Made(stickers.size, memes.size, gifs.size)
    val newest = rememberLatest(stickers, memes + gifs, LATEST).orEmpty()
    var renaming by rememberSaveable { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    var badge by rememberSaveable { mutableStateOf<Badge?>(null) }
    val scroll = rememberScrollState()
    val titleTop = with(LocalDensity.current) { 44.dp.toPx() }
    val titleAtClock by remember { derivedStateOf { scroll.value > titleTop } }
    val shareText = stringResource(R.string.share_text)
    val name = store.name ?: stringResource(R.string.default_name)

    BoxWithConstraints(Modifier.fillMaxSize().background(FunColors.Cream)) {
        Column(
            Modifier.verticalScroll(scroll).heightIn(min = maxHeight), Arrangement.SpaceBetween, Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                    Counters(made, onTab)
                    if (newest.isNotEmpty()) {
                        Text(stringResource(R.string.latest), Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge)
                        Row(
                            Modifier.bleed(18.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
                            Arrangement.spacedBy(12.dp),
                        ) { newest.forEachIndexed { i, it -> key(it.id) { LatestTile(it, Modifier.popIn(i), onTab) } } }
                    }
                    Text(stringResource(R.string.badges), Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge)
                    WhiteCard {
                        Row(Modifier.padding(horizontal = 6.dp, vertical = 14.dp)) {
                            Badge.entries.forEachIndexed { i, it ->
                                Medal(it, it.progress(made, store.favorites.size), Modifier.weight(1f).popIn(i + 3)) { badge = it }
                            }
                        }
                    }
                    WhiteCard {
                        SettingRow(R.drawable.ic_keys, FunColors.Green, R.string.keyboard_setup, onClick = onKeyboard)
                        Line()
                        SettingRow(R.drawable.ic_settings, FunColors.Purple, R.string.settings, onClick = onSettings)
                        Line()
                        SettingRow(R.drawable.ic_share, FunColors.Pink, R.string.share_app) {
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, shareText)
                            context.startActivity(Intent.createChooser(send, null))
                        }
                        Line()
                        SettingRow(R.drawable.ic_info, FunColors.Navy, R.string.about) { about = true }
                    }
                }
            }
            // The bottom bar stands on these hills.
            Canvas(Modifier.fillMaxWidth().padding(top = 20.dp).height(bottomBarSpace() + 56.dp)) { hills(0f) }
        }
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

/** Three Buddies on a hill, each with the number of things made. */
@Composable
private fun Counters(made: Made, onTab: (Tab) -> Unit) = WhiteCard {
    Row(
        Modifier.drawBehind {
            val hill = Path().apply {
                moveTo(0f, size.height * 0.68f)
                quadraticTo(size.width / 2, size.height * 0.3f, size.width, size.height * 0.68f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(hill, Brush.verticalGradient(listOf(FunColors.SunLight.copy(alpha = 0.6f), FunColors.SunLight.copy(alpha = 0.15f))))
        }.padding(start = 6.dp, end = 6.dp, top = 22.dp, bottom = 10.dp),
    ) {
        Counter(made.stickers, R.string.stat_stickers, Pose.StickerSign, 0f, Modifier.weight(1f).popIn(0)) { onTab(Tab.Stickers) }
        Counter(made.memes, R.string.tab_memes, Pose.MemeSign, 0.33f, Modifier.weight(1f).popIn(1)) { onTab(Tab.Memes) }
        Counter(made.gifs, R.string.tab_gifs, Pose.GifSign, 0.66f, Modifier.weight(1f).popIn(2)) { onTab(Tab.Gifs) }
    }
}

/** A Buddy who holds [count] on his sign and counts up to it. [phase] keeps neighbours out of step. */
@Composable
private fun Counter(count: Int, @StringRes label: Int, pose: Pose, phase: Float, modifier: Modifier, onClick: () -> Unit) {
    var target by remember { mutableIntStateOf(0) }
    LaunchedEffect(count) { target = count }
    val shown by animateIntAsState(target, tween(900), label = "count")
    Column(
        modifier.bouncyClick(onClick).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(Modifier.widthIn(max = 130.dp).floating(phase, rise = 3.dp, tilt = 2f)) {
            Mascot(Modifier.fillMaxWidth().clearAndSetSemantics { }, pose)
            val unit = maxWidth / 256f
            val side = unit * (SIGN_RADIUS * 2)
            // The sign does not grow with the text size setting, so the number does not either.
            val digits = "$count".length.coerceAtLeast(2)
            val font = with(LocalDensity.current) { (side * (1.15f / digits)).coerceAtMost(side * 0.56f).toSp() }
            Box(
                Modifier.offset(unit * (SignCenter.x - SIGN_RADIUS), unit * (SignCenter.y - SIGN_RADIUS)).size(side),
                contentAlignment = Alignment.Center,
            ) { Text("$shown", style = MaterialTheme.typography.titleLarge.copy(fontSize = font, lineHeight = font), color = Color.White, maxLines = 1) }
        }
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium, color = pose.sign ?: FunColors.Navy, maxLines = 1)
    }
}

/** One finished thing on the color of its kind. A tap opens the page where it lives. */
@Composable
private fun LatestTile(item: Item, modifier: Modifier, onTab: (Tab) -> Unit) = Box(
    modifier.bouncyClick { onTab(item.tab) }.size(92.dp).background(item.tint, RoundedCornerShape(18.dp)).padding(8.dp),
    contentAlignment = Alignment.Center,
) { ItemPicture(item) }

@Composable
private fun Medal(badge: Badge, progress: Float, modifier: Modifier, onClick: () -> Unit) {
    val earned = progress >= 1f
    val state = stringResource(if (earned) R.string.earned else R.string.locked)
    val shine by rememberInfiniteTransition(label = "shine").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600)), label = "shine",
    )
    Column(
        modifier.bouncyClick(onClick).semantics { stateDescription = state },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(Modifier.size(62.dp, 70.dp)) {
            if (progress == 0f || earned) medal(Color(badge.color), earned, shine)
            else {
                scale(0.78f, Offset(size.width / 2, size.width / 2)) { medal(Color(badge.color), false, shine) }
                val line = 4.dp.toPx()
                val ring = Size(size.width - line, size.width - line)
                drawArc(Color(0xFFEDE6DA), 0f, 360f, false, Offset(line / 2, line / 2), ring, style = Stroke(line))
                drawArc(Color(badge.color), -90f, 360f * progress, false, Offset(line / 2, line / 2), ring, style = Stroke(line, cap = StrokeCap.Round))
            }
        }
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
