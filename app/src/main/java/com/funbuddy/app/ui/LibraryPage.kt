package com.funbuddy.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.data.Filter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Margin = 18.dp
private val AddSize = 60.dp
internal val GridGap = 12.dp

/** Frame of My Stickers, Memes and GIFs: sunny header, grid that scrolls under it, "+" button. */
@Composable
fun LibraryPage(
    title: PageTitle,
    @StringRes addLabel: Int,
    minCell: Dp,
    onSettings: () -> Unit,
    onAdd: () -> Unit,
    content: LazyStaggeredGridScope.() -> Unit,
) = Box(Modifier.fillMaxSize().background(FunColors.Cream)) {
    val grid = rememberLazyStaggeredGridState()
    val pastHeader by remember { derivedStateOf { grid.firstVisibleItemIndex > 0 } }
    LazyVerticalStaggeredGrid(
        StaggeredGridCells.Adaptive(minCell),
        state = grid,
        // The end gap lets the last card scroll clear of both the bar and the "+" button.
        contentPadding = PaddingValues(start = Margin, end = Margin, bottom = bottomBarSpace() + AddSize),
        horizontalArrangement = Arrangement.spacedBy(GridGap),
        verticalItemSpacing = GridGap,
    ) {
        wide("header") {
            SunHeader(title, onSettings, Modifier.bleed(Margin)) {
                Mascot(
                    Modifier.align(Alignment.TopEnd).offset(x = (-22).dp, y = 34.dp).width(150.dp).graphicsLayer { rotationZ = 5f }
                        .bouncyClick(sounding(Sound.Buddy)),
                )
            }
        }
        content()
    }
    StatusStrip(pastHeader)
    val label = stringResource(addLabel)
    Box(
        Modifier
            .align(Alignment.BottomEnd)
            .padding(end = Margin, bottom = bottomBarSpace() - 14.dp)
            .bouncyClick(onAdd)
            .semantics { contentDescription = label }
            .size(AddSize)
            .shadow(6.dp, CircleShape)
            .background(FunColors.Red, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp)) {
            drawLine(Color.White, Offset(0f, center.y), Offset(size.width, center.y), 4.dp.toPx())
            drawLine(Color.White, Offset(center.x, 0f), Offset(center.x, size.height), 4.dp.toPx())
        }
    }
}

fun LazyStaggeredGridScope.wide(key: String, content: @Composable () -> Unit) =
    item(key, contentType = key, span = StaggeredGridItemSpan.FullLine) { content() }

/** Lets a grid item run past the page margin, edge to edge. */
fun Modifier.bleed(margin: Dp) = layout { measurable, constraints ->
    val extra = margin.roundToPx() * 2
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

/** Yellow header that ends in the round top of the cream page. */
@Composable
fun SunHeader(title: PageTitle, onSettings: () -> Unit, modifier: Modifier = Modifier, art: @Composable BoxScope.() -> Unit) =
    Box(modifier.fillMaxWidth().clipToBounds()) {
        SunRays(Modifier.matchParentSize())
        Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)).height(168.dp)) {
            art()
            TitleArt(title, Modifier.align(Alignment.CenterStart).padding(start = 12.dp))
            SettingsButton(onSettings, Modifier.align(Alignment.TopEnd))
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(24.dp)
                    .background(FunColors.Cream, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            )
        }
    }

@Composable
fun SettingsButton(onClick: () -> Unit, modifier: Modifier) = Box(
    modifier.padding(6.dp).size(48.dp).bouncyClick(onClick),
    contentAlignment = Alignment.Center,
) { Image(painterResource(R.drawable.ic_settings), stringResource(R.string.settings), Modifier.size(28.dp)) }

/** Small icon in a white circle with a full size touch area. */
@Composable
fun IconTap(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) = Box(
    Modifier.size(48.dp).bouncyClick(onClick), contentAlignment = Alignment.Center,
) { Image(painterResource(icon), stringResource(label), Modifier.size(38.dp).background(Color.White, CircleShape).padding(8.dp)) }

@Composable
fun FilterRow(selected: Filter, onSelect: (Filter) -> Unit) =
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Filter.entries.forEach { filter ->
            val on = filter == selected
            Row(
                Modifier
                    .selectable(on, remember { MutableInteractionSource() }, null, role = Role.Tab, onClick = buzzing { onSelect(filter) })
                    .padding(vertical = 4.dp)
                    .background(if (on) FunColors.Red else TicketColors[filter.ordinal], Ticket)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val ink = if (on) Color.White else FunColors.Navy
                if (filter == Filter.Favorites) Canvas(Modifier.size(16.dp)) { heart(if (on) Color.White else FunColors.Red, filled = on) }
                Text(stringResource(filter.label), style = MaterialTheme.typography.titleMedium, color = ink, maxLines = 1)
            }
        }
    }

private val TicketColors = listOf(Color(0xFFFFC9C4), Color(0xFFFFE08A), Color(0xFFFFCBA4))

/** Paper ticket: small round bites along both ends. */
private val Ticket = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val bites = 5
        val r = size.height / (bites * 4)
        val holes = Path().apply {
            repeat(bites) { i ->
                val y = size.height * (i + 0.5f) / bites
                addOval(Rect(Offset(0f, y), r))
                addOval(Rect(Offset(size.width, y), r))
            }
        }
        val paper = Path().apply { addRoundRect(RoundRect(size.toRect(), CornerRadius(with(density) { 4.dp.toPx() }))) }
        return Outline.Generic(Path().apply { op(paper, holes, PathOperation.Difference) })
    }
}

@Composable
fun EmptyNote(filter: Filter) = Column(
    Modifier.fillMaxWidth().padding(vertical = 28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(16.dp),
) {
    Mascot(Modifier.width(120.dp))
    Text(
        stringResource(if (filter == Filter.Mine) R.string.empty_mine else R.string.empty_favorites),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 260.dp),
    )
}

/** Cards pop in one after another the first time a page shows them. */
fun Modifier.popIn(order: Int) = composed {
    var shown by rememberSaveable { mutableStateOf(false) }
    val scale = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!shown) {
            delay(order.coerceAtMost(8) * 45L)
            shown = true
            scale.animateTo(1f, spring(0.6f, Spring.StiffnessMediumLow))
        }
    }
    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        alpha = scale.value.coerceIn(0f, 1f)
    }
}

/** Heart that swells and throws small dots when it is switched on. */
@Composable
fun HeartButton(on: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val burst = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.favorite)
    val view = LocalView.current
    Canvas(
        modifier
            .size(48.dp)
            .toggleable(on, remember { MutableInteractionSource() }, null, role = Role.Checkbox) {
                view.buzz()
                onToggle()
                if (!on) scope.launch {
                    burst.snapTo(0f)
                    burst.animateTo(1f, tween(550))
                }
            }
            .semantics { contentDescription = label },
    ) {
        val t = burst.value
        val swell = 1f + 0.35f * sin(t * PI).toFloat()
        drawCircle(FunColors.Navy.copy(alpha = 0.12f), 16.dp.toPx(), center + Offset(0f, 1.dp.toPx()))
        drawCircle(Color.White, 16.dp.toPx())
        if (t < 1f) repeat(8) { i ->
            val a = i * PI / 4
            val reach = (14 + 12 * t).dp.toPx()
            drawCircle(
                if (i % 2 == 0) FunColors.Pink else FunColors.Sun, 3.dp.toPx() * (1f - t),
                center + Offset(cos(a).toFloat() * reach, sin(a).toFloat() * reach),
            )
        }
        heart(FunColors.Red, filled = on, half = 8.dp.toPx() * swell)
    }
}

private fun DrawScope.heart(color: Color, filled: Boolean, half: Float = size.width / 2) {
    val c = center
    val shape = Path().apply {
        moveTo(c.x, c.y + half * 0.95f)
        cubicTo(c.x - half * 1.7f, c.y - half * 0.2f, c.x - half * 0.8f, c.y - half * 1.4f, c.x, c.y - half * 0.4f)
        cubicTo(c.x + half * 0.8f, c.y - half * 1.4f, c.x + half * 1.7f, c.y - half * 0.2f, c.x, c.y + half * 0.95f)
        close()
    }
    if (filled) drawPath(shape, color)
    drawPath(shape, color, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
}

/** Big view of one item. [actions] are for things the user made. */
@Composable
fun Viewer(
    favorite: Boolean, onToggle: () -> Unit, onClose: () -> Unit, actions: @Composable () -> Unit = {}, content: @Composable () -> Unit,
) = Dialog(onClose) {
    Column(
        Modifier.background(FunColors.Cream, RoundedCornerShape(28.dp)).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.widthIn(max = 300.dp).popIn(0)) { content() }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            HeartButton(favorite, onToggle)
            actions()
            Text(
                stringResource(R.string.close),
                Modifier.bouncyClick(onClose).padding(12.dp),
                style = MaterialTheme.typography.labelLarge,
                color = FunColors.Red,
            )
        }
    }
}
