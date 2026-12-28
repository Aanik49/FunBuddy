package com.funbuddy.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.Badge
import com.funbuddy.app.data.BuddyLook
import com.funbuddy.app.data.Creation
import com.funbuddy.app.data.Item
import com.funbuddy.app.data.Made
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.data.Store
import com.funbuddy.app.data.latest

/** As many photos as fit on the ribbon. */
private const val LATEST = 3

/** Who the user is and what they made. [onTab] opens the page of one kind of work. */
@Composable
fun ProfilePage(
    store: Store, stickers: List<MySticker>, memes: List<Creation>, gifs: List<Creation>,
    onTab: (Tab) -> Unit, onSettings: () -> Unit, onTool: (Tool) -> Unit,
) {
    val made = Made(stickers.size, memes.size, gifs.size)
    val newest = rememberLatest(stickers, memes + gifs, LATEST)
    var editing by rememberSaveable { mutableStateOf(false) }
    var badge by rememberSaveable { mutableStateOf<Badge?>(null) }
    var making by rememberSaveable { mutableStateOf(false) }
    val route = remember { RibbonRoute() }
    val scroll = rememberScrollState()
    val titleTop = with(LocalDensity.current) { 44.dp.toPx() }
    val titleAtClock by remember { derivedStateOf { scroll.value > titleTop } }
    val name = store.name ?: stringResource(R.string.default_name)

    BoxWithConstraints(Modifier.fillMaxSize().background(FunColors.Cream)) {
        Column(
            Modifier.verticalScroll(scroll).heightIn(min = maxHeight), Arrangement.SpaceBetween, Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.BottomCenter) {
                    SunHeader(PageTitle.Profile, onSettings, Modifier.padding(bottom = 48.dp)) {}
                    Avatar(store.buddy) { editing = true }
                }
                Column(
                    Modifier.widthIn(max = 560.dp).ribbon(route).padding(horizontal = 30.dp).padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NameBanner(name, Modifier.ribbonStop(route, Stop.Banner, x = 0.92f, y = 0.55f))
                    Counters(made, onTab, Modifier.ribbonStop(route, Stop.Counters, y = 0.6f))
                    Title(R.string.latest, Modifier.padding(top = 14.dp, bottom = 12.dp))
                    Photos(newest, onTab, { making = true }, Modifier.ribbonStop(route, Stop.Latest))
                    Title(R.string.badges, Modifier.ribbonStop(route, Stop.Badges, y = 0.2f).padding(top = 34.dp, bottom = 10.dp))
                    Medals(made, store.favorites.size, route) { badge = it }
                    NextBadge(made, store.favorites.size, route, onTab, onTool)
                }
            }
            PlayHills(Modifier.padding(top = 12.dp)) // the bottom bar stands on them
        }
    }
    StatusStrip(titleAtClock, FunColors.Sun)

    if (editing) BuddySheet(store.buddy, name, { editing = false }) { buddy, input ->
        store.pick(buddy)
        if (input != name) store.rename(input)
        editing = false
    }
    if (making) MakeDialog({ making = false }) {
        making = false
        onTool(it)
    }
    badge?.let {
        val earned = it.earned(made, store.favorites.size)
        AlertDialog(
            onDismissRequest = { badge = null },
            confirmButton = { DialogButton(R.string.close) { badge = null } },
            icon = { Image(painterResource(if (earned) it.art else R.drawable.badge_locked), null, Modifier.size(100.dp)) },
            title = { Text(stringResource(it.label)) },
            text = { Text(stringResource(if (earned) R.string.earned else it.how), style = MaterialTheme.typography.bodyLarge) },
            containerColor = FunColors.Cream,
        )
    }
}

@Composable
private fun Avatar(buddy: BuddyLook, onEdit: () -> Unit) = Box(Modifier.size(132.dp).bouncyClick(onEdit)) {
    Box(
        Modifier.size(124.dp).align(Alignment.Center).clip(CircleShape).background(FunColors.SunLight),
        contentAlignment = Alignment.Center,
    ) { Image(painterResource(buddy.art), stringResource(buddy.label), Modifier.size(98.dp)) }
    Box(Modifier.matchParentSize().border(6.dp, Color.White, CircleShape))
    val label = stringResource(R.string.edit_profile)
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

/** One card for each kind of work, with a Buddy on top and the number of things made. */
@Composable
private fun Counters(made: Made, onTab: (Tab) -> Unit, modifier: Modifier) = Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    Counter(made.stickers, R.string.stat_stickers, R.drawable.buddy_peels, FunColors.Purple, 0f, Modifier.weight(1f).popIn(0)) { onTab(Tab.Stickers) }
    Counter(made.memes, R.string.tab_memes, R.drawable.buddy_phone, FunColors.Crimson, 0.33f, Modifier.weight(1f).popIn(1)) { onTab(Tab.Memes) }
    Counter(made.gifs, R.string.tab_gifs, R.drawable.buddy_film, FunColors.Blue, 0.66f, Modifier.weight(1f).popIn(2)) { onTab(Tab.Gifs) }
}

/** The number counts up to [count]. [phase] keeps neighbours out of step. */
@Composable
private fun Counter(count: Int, @StringRes label: Int, @DrawableRes buddy: Int, color: Color, phase: Float, modifier: Modifier, onClick: () -> Unit) {
    var target by remember { mutableIntStateOf(0) }
    LaunchedEffect(count) { target = count }
    val shown by animateIntAsState(target, tween(900), label = "count")
    Box(modifier.bouncyClick(onClick).semantics(mergeDescendants = true) {}, Alignment.TopCenter) {
        Column(
            Modifier.padding(top = 26.dp).fillMaxWidth().background(color, RoundedCornerShape(22.dp))
                .border(4.dp, Color.White, RoundedCornerShape(22.dp)).padding(top = 56.dp, bottom = 6.dp),
            Arrangement.spacedBy((-8).dp), Alignment.CenterHorizontally, // the font leaves much air around its lines
        ) {
            Text(stringResource(R.string.number, shown), style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 1)
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
        }
        Image(painterResource(buddy), null, Modifier.size(84.dp).floating(phase, rise = 2.dp, tilt = 2f))
    }
}

@Composable
private fun Title(@StringRes text: Int, modifier: Modifier) =
    Text(stringResource(text), modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge)

/** The [newest] things as taped photos; null while they load. A tap opens the page where they live, on a blank one it calls [onMake]. */
@Composable
private fun Photos(newest: List<Item>?, onTab: (Tab) -> Unit, onMake: () -> Unit, modifier: Modifier) =
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        repeat(LATEST) { i ->
            val item = newest?.getOrNull(i)
            Photo(i, if (newest == null) null else ({ if (item != null) onTab(item.tab) else onMake() }), Modifier.weight(1f)) {
                if (item != null) Box(Modifier.fillMaxSize().background(item.tint).padding(5.dp), Alignment.Center) { ItemPicture(item) }
                else if (newest != null) Blank()
            }
        }
    }

private val Tilts = listOf(-3f, 2f, -2f)

@Composable
private fun Photo(index: Int, onClick: (() -> Unit)?, modifier: Modifier, content: @Composable () -> Unit) =
    Box(modifier.graphicsLayer { rotationZ = Tilts[index] }.then(if (onClick == null) Modifier else Modifier.bouncyClick(onClick)), Alignment.TopCenter) {
        Box(
            Modifier.padding(top = 6.dp).fillMaxWidth().aspectRatio(1.12f).shadow(3.dp, RoundedCornerShape(6.dp))
                .background(Color.White, RoundedCornerShape(6.dp)).padding(5.dp),
        ) { content() }
        Box(Modifier.size(42.dp, 13.dp).graphicsLayer { rotationZ = -3f * Tilts[index] }.background(Color(0xE6F3DDB8)))
    }

/** A photo that is still to be made. */
@Composable
private fun Blank() {
    val label = stringResource(R.string.make_something)
    Canvas(Modifier.fillMaxSize().background(FunColors.Cream).semantics { contentDescription = label }) {
        val gap = 4.dp.toPx()
        drawRoundRect(
            Color(0xFFE5C48E), Offset(gap, gap), Size(size.width - 2 * gap, size.height - 2 * gap), CornerRadius(gap),
            Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
        )
        drawCircle(FunColors.Orange, 14.dp.toPx())
        val arm = 6.dp.toPx()
        for (end in listOf(Offset(arm, 0f), Offset(0f, arm))) drawLine(Color.White, center - end, center + end, 3.dp.toPx(), StrokeCap.Round)
    }
}

/** Asks what to put on a blank photo. */
@Composable
private fun MakeDialog(onClose: () -> Unit, onTool: (Tool) -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    confirmButton = { DialogButton(R.string.cancel, onClick = onClose) },
    title = { Text(stringResource(R.string.make_something)) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (tool in listOf(Tool.StickerMaker, Tool.MemeCreator, Tool.GifMaker)) Text(
                stringResource(tool.label),
                Modifier.fillMaxWidth().bouncyClick { onTool(tool) }.background(tool.color, CircleShape).padding(horizontal = 20.dp, vertical = 12.dp),
                style = MaterialTheme.typography.labelLarge, color = Color.White, textAlign = TextAlign.Center,
            )
        }
    },
    containerColor = FunColors.Cream,
)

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
                Text(stringResource(R.string.sound_credit), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.font_credit), style = MaterialTheme.typography.bodyLarge)
                Text(license, style = MaterialTheme.typography.bodySmall)
            }
        },
        containerColor = FunColors.Cream,
    )
}
