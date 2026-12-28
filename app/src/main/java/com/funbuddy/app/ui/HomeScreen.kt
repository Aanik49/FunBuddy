package com.funbuddy.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.MySticker

enum class Tool(@StringRes val label: Int, @DrawableRes val icon: Int, val color: Color) {
    StickerMaker(R.string.sticker_maker, R.drawable.ic_sticker_maker, FunColors.Purple),
    StickerKeyboard(R.string.sticker_keyboard, R.drawable.ic_keyboard, FunColors.Green),
    MemeCreator(R.string.meme_creator, R.drawable.ic_meme, FunColors.Crimson),
    GifMaker(R.string.gif_maker, R.drawable.ic_play, FunColors.Blue),
}

// Starter art fills the places the user has not filled yet.
private val Starters = listOf(
    Triple(R.drawable.sticker_cool_kitten, R.string.art_kitten, Color(0xFF3FD0E0)),
    Triple(R.drawable.sticker_happy_puppy, R.string.art_puppy, Color(0xFFB98A5E)),
    Triple(R.drawable.sticker_good_vibes, R.string.art_good_vibes, Color(0xFFFFD766)),
)

@Composable
fun HomeScreen(mine: List<MySticker>, onTool: (Tool) -> Unit, onSettings: () -> Unit, onSeeAll: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(FunColors.Cream)) {
        val scroll = rememberScrollState()
        val headerPx = with(LocalDensity.current) { 200.dp.toPx() }
        val pastHeader by remember { derivedStateOf { scroll.value > headerPx } }
        val columns = if (maxWidth >= 600.dp) 4 else 2
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Header(onSettings)
            Column(
                Modifier
                    .offset(y = (-22).dp)
                    .background(FunColors.Cream, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Tool.entries.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { tool -> ToolTile(tool, Modifier.weight(1f)) { onTool(tool) } }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.my_creations), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.see_all) + "  ›",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.bouncyClick(onSeeAll).padding(start = 16.dp, top = 13.dp, bottom = 13.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val newest = mine.take(Starters.size)
                    newest.forEach { StickerImage(it, Modifier.weight(1f).creation(FunColors.SunLight, onSeeAll)) }
                    Starters.drop(newest.size).forEach { (art, label, color) ->
                        Image(
                            painterResource(art),
                            contentDescription = stringResource(label),
                            modifier = Modifier.weight(1f).creation(color, onSeeAll),
                        )
                    }
                }
            }
            Spacer(Modifier.height(bottomBarSpace() - 22.dp))
        }
        StatusStrip(pastHeader)
    }
}

private fun Modifier.creation(color: Color, onClick: () -> Unit) =
    aspectRatio(1f).bouncyClick(onClick).background(color, RoundedCornerShape(20.dp)).padding(8.dp)

@Composable
private fun Header(onSettings: () -> Unit) = Box(Modifier.fillMaxWidth().clipToBounds()) {
    SunRays(Modifier.matchParentSize())
    Box(Modifier.fillMaxWidth().statusBarsPadding().height(224.dp)) {
        Mascot(Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = 34.dp).width(178.dp))
        Canvas(Modifier.matchParentSize()) {
            val hill = Path().apply {
                moveTo(size.width * 0.5f, size.height)
                quadraticTo(size.width * 0.74f, size.height * 0.68f, size.width, size.height * 0.66f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(hill, Brush.verticalGradient(listOf(FunColors.SunLight, FunColors.Sun), size.height * 0.66f, size.height))
        }
        StickerStar(FunColors.SunDeep, 34.dp, Modifier.align(Alignment.BottomEnd).padding(end = 12.dp).offset(y = (-34).dp).floating(0.3f))
        Image(
            painterResource(R.drawable.logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.padding(start = 16.dp, top = 12.dp).width(136.dp).floating(0f, rise = 2.dp, tilt = 1.5f),
        )
        SpeechBubble(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 34.dp))
        Box(
            Modifier.align(Alignment.TopEnd).padding(6.dp).size(48.dp).bouncyClick(onSettings),
            contentAlignment = Alignment.Center,
        ) { Image(painterResource(R.drawable.ic_settings), stringResource(R.string.settings), Modifier.size(28.dp)) }
    }
}

@Composable
private fun SpeechBubble(modifier: Modifier) = Box(modifier) {
    Canvas(Modifier.matchParentSize()) {
        val tail = Path().apply {
            moveTo(size.width - 20.dp.toPx(), size.height * 0.3f)
            lineTo(size.width + 16.dp.toPx(), size.height * 0.42f)
            lineTo(size.width - 16.dp.toPx(), size.height * 0.75f)
            close()
        }
        drawPath(tail, FunColors.Cream)
    }
    Column(Modifier.background(FunColors.Cream, RoundedCornerShape(24.dp)).padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(stringResource(R.string.hello_bold), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.hello_rest), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ToolTile(tool: Tool, modifier: Modifier, onClick: () -> Unit) = Column(
    modifier
        .bouncyClick(onClick)
        .background(Brush.linearGradient(listOf(lerp(tool.color, Color.White, 0.14f), tool.color)), RoundedCornerShape(24.dp))
        .heightIn(min = 148.dp)
        .padding(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
) {
    Image(painterResource(tool.icon), null, Modifier.size(62.dp).floating(tool.ordinal * 0.25f, rise = 3.dp, tilt = 4f))
    Text(
        // Two words, two lines, as in the mock.
        stringResource(tool.label).replace(' ', '\n'),
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
        textAlign = TextAlign.Center,
    )
}
