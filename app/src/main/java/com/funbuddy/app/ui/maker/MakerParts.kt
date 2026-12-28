package com.funbuddy.app.ui.maker

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.SunRays
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.buzzing
import kotlin.math.ceil

internal val Margin = 18.dp

/** Color of the open tool, on its buttons and handles. */
internal val LocalAccent = staticCompositionLocalOf { FunColors.Purple }
private val ToolGrey = Color(0xFFF5F3F0)

/**
 * Frame of every full screen page: yellow bar with back and an optional "Next", then the round cream page.
 * A null [title] leaves its place to [headerArt]. With [edgeToEdge] the page itself keeps clear of the system bars.
 */
@Composable
internal fun MakerFrame(
    @StringRes title: Int?,
    onBack: () -> Unit,
    onNext: (() -> Unit)? = null,
    nextOn: Boolean = true,
    headerRoom: Dp = 0.dp,
    edgeToEdge: Boolean = false,
    headerArt: @Composable BoxScope.() -> Unit = {},
    content: @Composable () -> Unit,
) = Column(Modifier.fillMaxSize().background(FunColors.Cream)) {
    Box(Modifier.fillMaxWidth().clipToBounds()) {
        SunRays(Modifier.matchParentSize())
        Box(Modifier.fillMaxWidth().statusBarsPadding().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            headerArt()
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 4.dp, bottom = 26.dp + headerRoom).heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.widthIn(min = 88.dp)) { RoundButton(R.drawable.ic_back, R.string.back, onClick = onBack) }
                Text(
                    title?.let { stringResource(it) }.orEmpty(), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, maxLines = 1,
                )
                Box(Modifier.widthIn(min = 88.dp), contentAlignment = Alignment.CenterEnd) {
                    if (onNext != null) Text(
                        stringResource(R.string.next),
                        Modifier
                            .alpha(if (nextOn) 1f else 0.45f)
                            .bouncyClick { if (nextOn) onNext() }
                            .semantics { if (!nextOn) disabled() }
                            .padding(vertical = 4.dp)
                            .background(LocalAccent.current, CircleShape)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(min = 20.dp)
                .background(FunColors.Cream, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
        )
    }
    Box(
        Modifier.weight(1f).fillMaxWidth().then(
            if (edgeToEdge) Modifier
            else Modifier.navigationBarsPadding().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ),
        contentAlignment = Alignment.TopCenter,
    ) { content() }
}

/** The page of an edge to edge [MakerFrame] that ends in [hills]: at the bottom of the screen, or below the content when that needs the room. */
@Composable
internal fun HillPage(gap: Dp, hills: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit) = BoxWithConstraints {
    Column(
        Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight), Arrangement.SpaceBetween, Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .widthIn(max = 560.dp).padding(horizontal = Margin, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(gap), content = content,
        )
        hills()
    }
}

/** Square canvas with its controls: below it on a tall screen, where they need [room], beside it on a wide one. */
@Composable
internal fun EditorLayout(room: Dp = 210.dp, canvas: @Composable (Modifier) -> Unit, controls: @Composable () -> Unit) = BoxWithConstraints {
    val wide = maxWidth > maxHeight
    val tallCanvas = minOf(maxWidth - Margin * 2, maxHeight - room)
    if (wide) Row(
        Modifier.fillMaxSize().padding(horizontal = Margin).padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(Margin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        canvas(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) { controls() }
    } else Column(
        Modifier.fillMaxSize().padding(horizontal = Margin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        canvas(Modifier.size(tallCanvas))
        controls()
    }
}

@Composable
internal fun RoundButton(@DrawableRes icon: Int, @StringRes label: Int, enabled: Boolean = true, onClick: () -> Unit) = Box(
    Modifier
        .size(48.dp)
        .alpha(if (enabled) 1f else 0.35f)
        .bouncyClick { if (enabled) onClick() }
        .semantics { if (!enabled) disabled() },
    contentAlignment = Alignment.Center,
) {
    Icon(
        painterResource(icon), stringResource(label),
        Modifier.size(42.dp).background(Color.White, CircleShape).padding(10.dp), tint = FunColors.Navy,
    )
}

/** What the picked tool can set, with undo and redo at the end. */
@Composable
internal fun ControlRow(canUndo: Boolean, canRedo: Boolean, onUndo: () -> Unit, onRedo: () -> Unit, content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = content)
        RoundButton(R.drawable.ic_undo, R.string.undo, canUndo, onUndo)
        RoundButton(R.drawable.ic_redo, R.string.redo, canRedo, onRedo)
    }

@Composable
internal fun LabelledSlider(
    @StringRes label: Int, value: Float, range: ClosedFloatingPointRange<Float>, onDone: () -> Unit = {}, onChange: (Float) -> Unit,
) = Column(Modifier.padding(end = 10.dp)) {
    Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
    FunSlider(label, value, range, Modifier, onDone, onChange)
}

@Composable
internal fun FunSlider(
    @StringRes label: Int, value: Float, range: ClosedFloatingPointRange<Float>, modifier: Modifier, onDone: () -> Unit, onChange: (Float) -> Unit,
) {
    val text = stringResource(label)
    Slider(
        value, onChange,
        modifier.semantics { contentDescription = text },
        valueRange = range,
        onValueChangeFinished = onDone,
        colors = SliderDefaults.colors(
            thumbColor = LocalAccent.current, activeTrackColor = LocalAccent.current, inactiveTrackColor = Color(0xFFE6DCCB),
        ),
    )
}

/** A white row with a switch at its end. */
@Composable
internal fun RowScope.SwitchRow(@StringRes label: Int, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val flip = buzzing { onChange(!on) }
    Row(
        Modifier.weight(1f).padding(end = 6.dp).alpha(if (enabled) 1f else 0.45f).background(Color.White, RoundedCornerShape(16.dp))
            .toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = { flip() }).padding(horizontal = 14.dp, vertical = 4.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Switch(
            on, null, Modifier.padding(vertical = 6.dp),
            colors = SwitchDefaults.colors(checkedTrackColor = LocalAccent.current, uncheckedTrackColor = FunColors.Cream),
        )
    }
}

@Composable
internal fun Hint(@StringRes text: Int) =
    Text(stringResource(text), Modifier.padding(end = 10.dp), style = MaterialTheme.typography.bodyLarge)

@Composable
internal fun ToolTray(content: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(12.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    content = content,
)

@Composable
internal fun RowScope.ToolButton(@DrawableRes icon: Int, @StringRes label: Int, selected: Boolean, onClick: () -> Unit) {
    val ink = if (selected) LocalAccent.current else FunColors.Navy
    Column(
        Modifier
            .weight(1f)
            .selectable(selected, remember { MutableInteractionSource() }, null, role = Role.Tab, onClick = buzzing(onClick))
            .background(if (selected) lerp(Color.White, LocalAccent.current, 0.13f) else ToolGrey, RoundedCornerShape(16.dp))
            .heightIn(min = 72.dp)
            .padding(horizontal = 2.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(painterResource(icon), null, Modifier.size(28.dp), tint = ink)
        Text(
            stringResource(label), style = MaterialTheme.typography.labelSmall.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
            color = ink, textAlign = TextAlign.Center,
        )
    }
}

/** Grey and white squares that mean "see-through". */
internal fun DrawScope.checkerboard(cell: Float) {
    drawRect(Color.White)
    repeat(ceil(size.height / cell).toInt()) { y ->
        repeat(ceil(size.width / cell).toInt()) { x ->
            if ((x + y) % 2 == 1) drawRect(Color(0xFFECEAE6), Offset(x * cell, y * cell), Size(cell, cell))
        }
    }
}
