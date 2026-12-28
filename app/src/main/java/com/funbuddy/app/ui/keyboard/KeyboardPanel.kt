package com.funbuddy.app.ui.keyboard

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.Pack
import com.funbuddy.app.data.StarterPacks
import com.funbuddy.app.data.StarterStickers
import com.funbuddy.app.data.Sticker
import com.funbuddy.app.data.Store
import com.funbuddy.app.data.Works
import com.funbuddy.app.keyboard.Refusal
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.StickerImage
import com.funbuddy.app.ui.bouncyClick
import com.funbuddy.app.ui.buzz
import com.funbuddy.app.ui.buzzing
import com.funbuddy.app.ui.packName
import com.funbuddy.app.ui.popIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Tab ids beside the pack ids.
private const val RECENT = "recent"
private const val HEARTS = "hearts"

/** The whole keyboard: tabs, stickers, keys, and the card for a sticker that could not be sent. */
@Composable
fun KeyboardPanel(
    store: Store, works: Works, refused: Pair<Sticker, Refusal>?,
    onSticker: (Sticker) -> Unit, onShare: (Sticker) -> Unit, onDismiss: () -> Unit,
    onSwitch: () -> Unit, onMake: () -> Unit, onSpace: () -> Unit, onDelete: () -> Unit,
) {
    val packs = works.packs + StarterPacks
    val all = works.stickers + StarterStickers
    // A starter pack keeps its own face when the user adds to it.
    val covers = StarterStickers + works.stickers
    var tab by rememberSaveable { mutableStateOf(if (store.recent.isEmpty()) packs.first().id else RECENT) }
    // The open pack may have been deleted in the app.
    val open = if (tab == RECENT || tab == HEARTS || packs.any { it.id == tab }) tab else packs.first().id
    val shown = when (open) {
        RECENT -> store.recent.mapNotNull { id -> all.find { it.id == id } }
        HEARTS -> all.filter { it.id in store.favorites }
        else -> all.filter { it.packId == open }
    }
    // Leaves room to see the chat, also on a short screen held sideways.
    val height = (LocalConfiguration.current.screenHeightDp * 0.55f).dp.coerceAtMost(320.dp)

    // With gestures Android reports a thin bar, yet draws its own 48dp row of keyboard buttons there.
    val bar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottom = if (bar > 0.dp) bar.coerceAtLeast(48.dp) else 0.dp

    Box(
        Modifier.fillMaxWidth().background(FunColors.Cream, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)).padding(bottom = bottom),
    ) {
        Column(Modifier.fillMaxWidth().height(height).padding(top = 6.dp, bottom = 6.dp)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                PanelTab(stringResource(R.string.recent), Color.White, open == RECENT, { tab = RECENT }) {
                    Icon(painterResource(R.drawable.ic_recent), null, Modifier.size(24.dp), tint = FunColors.Navy)
                }
                PanelTab(stringResource(R.string.filter_favorites), Color.White, open == HEARTS, { tab = HEARTS }) {
                    Icon(painterResource(R.drawable.ic_heart), null, Modifier.size(24.dp), tint = FunColors.Red)
                }
                packs.forEach { pack ->
                    key(pack.id) { PackTab(pack, covers.firstOrNull { it.packId == pack.id }, open == pack.id) { tab = pack.id } }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (shown.isEmpty()) EmptyPanel(open)
                // A new list for each tab, so every tab starts at its top.
                else key(open) {
                    LazyVerticalGrid(
                        GridCells.Adaptive(76.dp),
                        state = rememberLazyGridState(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(shown, key = { it.id }) { sticker ->
                            StickerImage(
                                sticker,
                                Modifier.animateItem().bouncyClick { onSticker(sticker) }.aspectRatio(1f)
                                    .background(Color.White, RoundedCornerShape(16.dp))
                                    .border(1.dp, Color(0xFFF6E3BC), RoundedCornerShape(16.dp)).padding(6.dp),
                            )
                        }
                    }
                }
            }
            Keys(onSwitch, onMake, onSpace, onDelete)
        }
        if (refused != null) RefusedCard(refused, onShare, onDismiss, Modifier.matchParentSize())
    }
}

@Composable
private fun PackTab(pack: Pack, cover: Sticker?, selected: Boolean, onClick: () -> Unit) =
    PanelTab(packName(pack), Color(pack.color), selected, onClick) {
        if (cover != null) StickerImage(cover, Modifier.size(30.dp), silent = true)
        // An empty pack shows the first letter of its name.
        else Text(packName(pack).take(1), style = MaterialTheme.typography.titleMedium, color = Color.White)
    }

@Composable
private fun PanelTab(label: String, color: Color, selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) = Box(
    Modifier.size(52.dp)
        .selectable(selected, remember { MutableInteractionSource() }, null, role = Role.Tab, onClick = buzzing(onClick))
        .semantics { contentDescription = label }
        .border(3.dp, if (selected) FunColors.Green else Color.Transparent, CircleShape)
        .padding(5.dp).clip(CircleShape).background(color),
    contentAlignment = Alignment.Center,
) { content() }

@Composable
private fun EmptyPanel(tab: String) = Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
    Text(
        stringResource(
            when (tab) {
                RECENT -> R.string.empty_recent
                HEARTS -> R.string.empty_hearts
                else -> R.string.empty_keyboard_pack
            },
        ),
        style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
    )
}

@Composable
private fun Keys(onSwitch: () -> Unit, onMake: () -> Unit, onSpace: () -> Unit, onDelete: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(top = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    IconKey(R.drawable.ic_globe, R.string.other_keyboard, Modifier.bouncyClick(onSwitch))
    Row(
        Modifier.bouncyClick(onMake).height(48.dp).background(FunColors.Green, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_plus), null, Modifier.size(22.dp), tint = Color.White)
        Text(stringResource(R.string.make), style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
    }
    Box(
        Modifier.weight(1f).bouncyClick(onSpace).height(48.dp).background(Color.White, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) { Text(stringResource(R.string.space), style = MaterialTheme.typography.titleMedium, maxLines = 1) }
    IconKey(R.drawable.ic_backspace, R.string.backspace, Modifier.repeating(onDelete))
}

@Composable
private fun IconKey(@DrawableRes icon: Int, @StringRes label: Int, press: Modifier) = Box(
    press.size(52.dp, 48.dp).background(Color.White, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center,
) { Icon(painterResource(icon), stringResource(label), Modifier.size(26.dp), tint = FunColors.Navy) }

/** Acts at once, and again and again while the finger stays down. */
@Composable
private fun Modifier.repeating(action: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    return pointerInput(Unit) {
        detectTapGestures(onPress = {
            view.buzz()
            action()
            val more = scope.launch {
                delay(400)
                while (true) {
                    action()
                    delay(60)
                }
            }
            tryAwaitRelease()
            more.cancel()
        })
    }.semantics {
        role = Role.Button
        onClick { action(); true }
    }
}

@Composable
private fun RefusedCard(refused: Pair<Sticker, Refusal>, onShare: (Sticker) -> Unit, onDismiss: () -> Unit, modifier: Modifier) = Box(
    // Takes every touch, so nothing behind the card is pressed.
    modifier.clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(FunColors.Navy.copy(alpha = 0.35f))
        .pointerInput(Unit) { detectTapGestures { } },
    contentAlignment = Alignment.Center,
) {
    val (sticker, why) = refused
    val noStickers = why == Refusal.NoStickers
    Row(
        Modifier.padding(12.dp).widthIn(max = 420.dp).popIn(0).background(Color.White, RoundedCornerShape(24.dp)).padding(16.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        StickerImage(sticker, Modifier.size(76.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(if (noStickers) R.string.no_stickers_here else R.string.send_failed), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(if (noStickers) R.string.share_instead else R.string.send_failed_how), style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                if (noStickers) Text(
                    stringResource(R.string.share),
                    Modifier.bouncyClick { onShare(sticker) }.background(FunColors.Green, CircleShape).padding(horizontal = 20.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleMedium, color = Color.White,
                )
                Text(
                    stringResource(if (noStickers) R.string.not_now else R.string.close),
                    Modifier.bouncyClick(onDismiss).padding(horizontal = 10.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
