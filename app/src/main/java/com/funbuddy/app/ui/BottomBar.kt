package com.funbuddy.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import kotlin.math.abs

enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Home(R.string.tab_home, R.drawable.ic_home),
    Stickers(R.string.tab_stickers, R.drawable.ic_stickers),
    Memes(R.string.tab_memes, R.drawable.ic_memes),
    Gifs(R.string.tab_gifs, R.drawable.ic_gifs),
    Profile(R.string.tab_profile, R.drawable.ic_profile),
}

private val Rise = 24.dp
private val BarHeight = 68.dp
private val SidePadding = 10.dp

/** Space a scrolling page must leave free at its end so the bar never hides content. */
@Composable
fun bottomBarSpace() =
    Rise + BarHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** How much of [tab] the ball covers when it sits at [position]: 1 on top of it, 0 half a tab away. */
internal fun coverage(position: Float, tab: Int) = (1f - 2f * abs(position - tab)).coerceIn(0f, 1f)

/**
 * Bar with a notch that slides under a floating ball. One animated number, the ball position in
 * tab units, drives notch, ball and icons, so they cannot drift apart. It is read only while
 * drawing. Nothing is painted behind the bar: the page shows through the notch.
 */
@Composable
fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val position = animateFloatAsState(
        selected.ordinal.toFloat(), spring(dampingRatio = 0.68f, stiffness = 260f), label = "ball",
    )
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    BoxWithConstraints(modifier.fillMaxWidth().height(Rise + BarHeight + inset)) {
        val tabWidth = (maxWidth - SidePadding * 2) / Tab.entries.size
        val tabPx = with(LocalDensity.current) { tabWidth.toPx() }
        val shape = remember { Path() }
        Box(
            Modifier.matchParentSize().drawBehind {
                val cx = SidePadding.toPx() + tabPx * (position.value + 0.5f)
                barPath(shape, size, cx, this)
                drawPath(shape, FunColors.Navy.copy(alpha = 0.05f), style = Stroke(6.dp.toPx()))
                drawPath(shape, FunColors.Navy.copy(alpha = 0.06f), style = Stroke(2.dp.toPx()))
                drawPath(shape, FunColors.Card)
            },
        )
        Row(Modifier.padding(horizontal = SidePadding).padding(top = Rise).height(BarHeight).selectableGroup()) {
            Tab.entries.forEach { tab ->
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = tab == selected,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = buzzing { onSelect(tab) },
                        )
                        .padding(top = 11.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Image(
                        painterResource(tab.icon),
                        contentDescription = null,
                        modifier = Modifier.size(25.dp).graphicsLayer {
                            val free = 1f - coverage(position.value, tab.ordinal)
                            alpha = free
                            translationY = (1f - free) * -14.dp.toPx()
                        },
                    )
                    Text(
                        stringResource(tab.label),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tab == selected) FunColors.Red else FunColors.Navy,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        // Drawn after the row, so a bar icon never shows over the ball.
        Box(
            Modifier
                .padding(start = SidePadding + (tabWidth - 50.dp) / 2, top = 1.dp)
                .size(50.dp)
                .graphicsLayer { translationX = tabPx * position.value }
                .drawBehind {
                    drawCircle(FunColors.SunDeep.copy(alpha = 0.3f), size.width / 2, center + Offset(0f, 3.dp.toPx()))
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFA62B), FunColors.Orange)))
                    drawCircle(FunColors.SunLight, size.width / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                },
            contentAlignment = Alignment.Center,
        ) {
            Tab.entries.forEach { tab ->
                Image(
                    painterResource(tab.icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(26.dp).graphicsLayer {
                        val c = coverage(position.value, tab.ordinal)
                        alpha = c
                        scaleX = 0.5f + 0.5f * c
                        scaleY = scaleX
                        rotationZ = (1f - c) * -60f
                    },
                )
            }
        }
    }
}

private fun barPath(path: Path, size: Size, cx: Float, density: Density) = with(density) {
    val top = Rise.toPx()
    val half = 42.dp.toPx()
    val depth = 32.dp.toPx()
    // Next to the edge the notch shoulder takes over the corner, so the corner shrinks to fit.
    val left = minOf(24.dp.toPx(), cx - half).coerceAtLeast(0f)
    val right = minOf(24.dp.toPx(), size.width - cx - half).coerceAtLeast(0f)
    path.reset()
    path.moveTo(0f, size.height)
    path.lineTo(0f, top + left)
    path.quadraticTo(0f, top, left, top)
    path.lineTo(cx - half, top)
    path.cubicTo(cx - half * 0.62f, top, cx - half * 0.78f, top + depth, cx, top + depth)
    path.cubicTo(cx + half * 0.78f, top + depth, cx + half * 0.62f, top, cx + half, top)
    path.lineTo(size.width - right, top)
    path.quadraticTo(size.width, top, size.width, top + right)
    path.lineTo(size.width, size.height)
    path.close()
}
