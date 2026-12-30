package com.funbuddy.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.data.Creation
import com.funbuddy.app.data.MySticker

private const val LATEST = 8

enum class Tool(@StringRes val label: Int, val color: Color) {
    StickerMaker(R.string.sticker_maker, FunColors.Purple),
    MemeCreator(R.string.meme_creator, FunColors.Crimson),
    GifMaker(R.string.gif_maker, FunColors.Blue),
    StickerKeyboard(R.string.sticker_keyboard, FunColors.Green),
}

@Composable
fun HomeScreen(
    stickers: List<MySticker>, creations: List<Creation>, onTool: (Tool) -> Unit, onSettings: () -> Unit, onTab: (Tab) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(FunColors.Cream)) {
        val scroll = rememberScrollState()
        val headerPx = with(LocalDensity.current) { 200.dp.toPx() }
        val pastHeader by remember { derivedStateOf { scroll.value > headerPx } }
        val wide = maxWidth >= 600.dp
        val newest = rememberLatest(stickers, creations, LATEST)
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Header(onSettings)
            Column(
                Modifier
                    .offset(y = (-22).dp)
                    .background(FunColors.Cream, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (wide) CardRow {
                    StickerCard(Modifier.weight(2f).fillMaxHeight(), onTool)
                    HalfCards(onTool)
                } else {
                    StickerCard(Modifier.fillMaxWidth(), onTool)
                    CardRow { HalfCards(onTool) }
                }
                KeyboardCard(onTool)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.my_creations), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.see_all) + "  ›",
                        style = MaterialTheme.typography.titleMedium,
                        // Profile leads to all three kinds; with nothing made yet there is more to see on My Stickers.
                        modifier = Modifier.bouncyClick { onTab(if (newest.isNullOrEmpty()) Tab.Stickers else Tab.Profile) }
                            .padding(start = 16.dp, top = 13.dp, bottom = 13.dp),
                    )
                }
                PhotoLine(newest, Modifier.offset(y = (-16).dp).bleed(18.dp), onTab)
            }
            Spacer(Modifier.height(bottomBarSpace() - 22.dp))
        }
        StatusStrip(pastHeader)
    }
}

/** What all tool cards share: they pop in one by one, squash under the finger and shine in turn. */
private fun Modifier.toolCard(tool: Tool, shade: Float = 0.15f, light: Float = 0.25f, onTool: (Tool) -> Unit) =
    popIn(tool.ordinal).bouncyClick { onTool(tool) }.glossy(tool.color, shade, light).shine(tool.ordinal * 0.2f)

/** Exact size for a Buddy in [pose]: an aspect ratio alone would make [CardRow] too high. */
private fun Modifier.buddy(width: Dp, pose: Pose) = size(width, width * (pose.height / 256f))

/** Cards side by side, all as high as the highest. */
@Composable
private fun CardRow(cards: @Composable RowScope.() -> Unit) = Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp), content = cards)

@Composable
private fun RowScope.HalfCards(onTool: (Tool) -> Unit) {
    HalfCard(Tool.MemeCreator, Pose.Laugh, Modifier.weight(1f).fillMaxHeight(), onTool)
    HalfCard(Tool.GifMaker, Pose.FilmRun, Modifier.weight(1f).fillMaxHeight(), onTool)
}

@Composable
private fun StickerCard(modifier: Modifier, onTool: (Tool) -> Unit) {
    val tool = Tool.StickerMaker
    Box(modifier.toolCard(tool, onTool = onTool).heightIn(min = 126.dp)) {
        Mascot(Modifier.align(Alignment.BottomEnd).offset((-14).dp, 26.dp).buddy(128.dp, Pose.Cut).clearAndSetSemantics { }, Pose.Cut)
        Column(Modifier.align(Alignment.CenterStart).padding(start = 20.dp, end = 146.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(10.dp)) {
            Text(stringResource(tool.label), style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Icon(
                painterResource(R.drawable.ic_plus), null,
                Modifier.size(38.dp).background(Color.White, CircleShape).padding(8.dp), tint = tool.color,
            )
        }
    }
}

@Composable
private fun HalfCard(tool: Tool, buddy: Pose, modifier: Modifier, onTool: (Tool) -> Unit) = Column(
    modifier.toolCard(tool, light = 0f, onTool = onTool).heightIn(min = 126.dp).padding(8.dp),
    Arrangement.SpaceBetween, Alignment.CenterHorizontally,
) {
    Mascot(
        Modifier.buddy(80.dp, buddy).floating(tool.ordinal * 0.3f, rise = 2.dp, tilt = 3f).clearAndSetSemantics { }, buddy,
    )
    Text(stringResource(tool.label), style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
}

@Composable
private fun KeyboardCard(onTool: (Tool) -> Unit) {
    val tool = Tool.StickerKeyboard
    Row(
        Modifier.fillMaxWidth().toolCard(tool, 0.25f, 0f, onTool).heightIn(min = 60.dp).padding(horizontal = 18.dp, vertical = 6.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.ic_keyboard), null, Modifier.size(44.dp).floating(0.5f, rise = 2.dp, tilt = 4f))
        Text(stringResource(tool.label), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text("›", style = MaterialTheme.typography.headlineSmall, color = Color.White)
    }
}

@Composable
private fun Header(onSettings: () -> Unit) = Box(Modifier.fillMaxWidth().clipToBounds()) {
    SunRays(Modifier.matchParentSize())
    Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)).height(224.dp)) {
        Mascot(Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = 34.dp).width(178.dp).bouncyClick(sounding(Sound.Buddy)))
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
