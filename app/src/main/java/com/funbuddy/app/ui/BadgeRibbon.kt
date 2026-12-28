package com.funbuddy.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.funbuddy.app.R
import com.funbuddy.app.data.Badge
import com.funbuddy.app.data.Made
import com.funbuddy.app.data.badgeRoad

private val TrophyRed = Color(0xFFF4511E) // of the last medal

/** The medals on the ribbon. The hardest hang first, so the earned ones are near the end, where Buddy holds the next one. */
@Composable
internal fun Medals(made: Made, favorites: Int, route: RibbonRoute, onBadge: (Badge) -> Unit) =
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        badgeRoad(made, favorites).asReversed().chunked(3).forEachIndexed { row, badges ->
            Box {
                Box(Modifier.fillMaxWidth().height(MedalSize).ribbonStop(route, if (row == 0) Stop.FarMedals else Stop.NearMedals))
                Row(Modifier.fillMaxWidth()) {
                    badges.forEachIndexed { i, badge ->
                        Medal(badge, badge.count(made, favorites), Modifier.weight(1f).popIn(row * 3 + i)) { onBadge(badge) }
                    }
                }
            }
        }
    }

private val MedalSize = 66.dp

@Composable
private fun Medal(badge: Badge, count: Int, modifier: Modifier, onClick: () -> Unit) =
    Column(modifier.bouncyClick(onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        val earned = count >= badge.needed
        Image(painterResource(if (earned) badge.art else R.drawable.badge_locked), null, Modifier.size(MedalSize))
        Text(
            stringResource(badge.label), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 19.sp),
        )
        Text(
            when {
                earned -> stringResource(R.string.earned)
                badge.needed > 1 -> stringResource(R.string.count_of, count, badge.needed)
                else -> stringResource(R.string.locked)
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp), color = FunColors.Navy.copy(alpha = 0.7f),
        )
    }

/** The end of the ribbon: Buddy holds a board that says how to win the next badge, or cheers when there is none left. */
@Composable
internal fun NextBadge(made: Made, favorites: Int, route: RibbonRoute, onTab: (Tab) -> Unit, onTool: (Tool) -> Unit) {
    val next = badgeRoad(made, favorites).firstOrNull { !it.earned(made, favorites) }
    Box(Modifier.fillMaxWidth().padding(top = 34.dp)) {
        val card = Modifier.padding(start = 96.dp).fillMaxWidth()
        Board(
            next, next?.count(made, favorites) ?: 0,
            // All of the board is the button, so it is easy to hit.
            if (next == null) card else card.bouncyClick { next.goal.run { if (tool != null) onTool(tool) else onTab(tab) } },
        )
        Image(painterResource(R.drawable.buddy_holds), null, Modifier.align(Alignment.BottomStart).width(118.dp).height(132.dp))
        Image(
            painterResource(R.drawable.ribbon_bow), null,
            Modifier.align(Alignment.TopEnd).offset((-46).dp, (-25).dp).width(70.dp).height(49.dp).ribbonStop(route, Stop.Bow, y = 0.38f),
        )
    }
}

@Composable
private fun Board(next: Badge?, count: Int, modifier: Modifier) {
    val color = next?.goal?.color ?: TrophyRed
    Column(
        modifier.heightIn(min = 120.dp) // never lower than Buddy's hands
            .border(4.dp, Color.White, RoundedCornerShape(24.dp)).glossy(color, light = 0f).shine(0.5f)
            .padding(start = 26.dp, top = 12.dp, end = 14.dp, bottom = 14.dp),
        Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        if (next != null) Text(
            stringResource(R.string.next_badge),
            Modifier.background(FunColors.Sun, CircleShape).padding(horizontal = 9.dp, vertical = 1.dp),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.sp, lineHeight = 17.sp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            val left = (next?.needed ?: 0) - count
            Text(
                when {
                    next == null -> stringResource(R.string.all_badges)
                    next.toGo != null -> pluralStringResource(next.toGo, left, left)
                    else -> stringResource(next.how)
                },
                Modifier.weight(1f), style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 21.sp), color = Color.White,
            )
            Prize(next?.art ?: R.drawable.badge_trophy)
        }
        if (next == null) return@Column
        if (next.needed > 1) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(9.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f))) {
                Box(Modifier.fillMaxWidth(count / next.needed.toFloat()).fillMaxHeight().background(FunColors.Sun, CircleShape))
            }
            Text(stringResource(R.string.count_of, count, next.needed), style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = Color.White)
        }
        Text(
            stringResource(next.goal.label),
            Modifier.fillMaxWidth().background(Color.White, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, lineHeight = 20.sp), color = lerp(color, Color.Black, 0.25f),
            textAlign = TextAlign.Center,
        )
    }
}

/** The medal to win, floating in front of soft rays. */
@Composable
private fun Prize(@DrawableRes art: Int) = Box(Modifier.size(62.dp), Alignment.Center) {
    Canvas(Modifier.matchParentSize()) {
        val glow = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), center, size.width / 2)
        repeat(12) { drawArc(glow, it * 30f, 15f, useCenter = true) }
    }
    Image(painterResource(art), null, Modifier.size(54.dp).floating(0.5f, rise = 2.dp, tilt = 4f))
}

/** Where to go to win a badge: a [tool], or a [tab] when no single tool does it. */
private class Goal(@StringRes val label: Int, val color: Color, val tool: Tool? = null, val tab: Tab = Tab.Home)

private fun making(tool: Tool) = Goal(tool.label, tool.color, tool)

private val Badge.goal
    get() = when (this) {
        Badge.Sticker, Badge.StickerKing -> making(Tool.StickerMaker)
        Badge.Meme -> making(Tool.MemeCreator)
        Badge.Gif -> making(Tool.GifMaker)
        Badge.BigHeart -> Goal(R.string.pick_favorites, FunColors.Pink, tab = Tab.Stickers)
        Badge.Legend -> Goal(R.string.keep_making, TrophyRed)
    }
