package com.funbuddy.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.data.Pack
import com.funbuddy.app.data.StarterPacks
import com.funbuddy.app.data.StarterStickers
import com.funbuddy.app.data.Sticker
import com.funbuddy.app.data.Store
import com.funbuddy.app.maker.MakerModel

@Composable
fun packName(pack: Pack) = pack.name ?: stringResource(pack.label)

/** [packId] is the open pack, or null for all stickers. */
@Composable
fun StickersPage(
    store: Store, model: MakerModel, packId: String?, onPack: (String?) -> Unit, onSettings: () -> Unit, onAdd: () -> Unit,
) {
    val works = model.works
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deletingPack by rememberSaveable { mutableStateOf(false) }
    var deletingSticker by rememberSaveable { mutableStateOf(false) }
    val packs = works.packs + StarterPacks
    val pack = packs.find { it.id == packId }
    val all = works.stickers + StarterStickers
    val shown = all.filter { pack == null || it.packId == pack.id }

    LibraryPage(R.string.tab_stickers, R.string.sticker_maker, 96.dp, onSettings, onAdd) {
        wide("packs") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.packs), style = MaterialTheme.typography.titleLarge)
                Row(
                    Modifier.bleed(18.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Tapping the open pack again goes back to all stickers.
                    packs.forEach { each ->
                        PackCard(each, all.filter { it.packId == each.id }, each == pack) { onPack(if (pack == each) null else each.id) }
                    }
                }
                Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (pack == null) stringResource(R.string.all_stickers) else packName(pack), Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (pack?.name != null) {
                        IconTap(R.drawable.ic_edit, R.string.rename_pack) { renaming = true }
                        IconTap(R.drawable.ic_delete, R.string.delete_pack) { deletingPack = true }
                    }
                }
                if (shown.isEmpty()) Text(stringResource(R.string.empty_pack), style = MaterialTheme.typography.bodyLarge)
            }
        }
        itemsIndexed(shown, key = { _, sticker -> sticker.id }) { i, sticker ->
            Box(Modifier.animateItem().popIn(i)) {
                StickerImage(
                    sticker,
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .bouncyClick { open = sticker.id }
                        .background(Color.White, RoundedCornerShape(18.dp))
                        .border(1.5.dp, Color(0xFFF6E3BC), RoundedCornerShape(18.dp))
                        .padding(9.dp),
                )
                if (sticker.id in store.favorites) {
                    HeartButton(true, { store.toggleFavorite(sticker.id) }, Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp))
                }
            }
        }
    }

    val viewed = all.find { it.id == open }
    if (viewed != null) {
        Viewer(
            viewed.id in store.favorites, { store.toggleFavorite(viewed.id) }, { open = null },
            actions = { if (viewed is MySticker) IconTap(R.drawable.ic_delete, R.string.delete_sticker) { deletingSticker = true } },
        ) { StickerImage(viewed, Modifier.fillMaxWidth().aspectRatio(1f), small = false) }
    }
    if (deletingSticker && viewed is MySticker) {
        DeleteDialog(R.string.delete_sticker, stringResource(R.string.delete_sticker_ask), { deletingSticker = false }) {
            deletingSticker = false
            open = null
            model.work(R.string.save_failed) {
                works.deleteSticker(viewed)
                store.forget(listOf(viewed.id))
            }
        }
    }
    if (pack?.name != null) {
        if (renaming) NameDialog(R.string.rename_pack, R.string.pack_name, pack.name, { renaming = false }) { name ->
            renaming = false
            model.work(R.string.save_failed) { works.renamePack(pack.id, name) }
        }
        if (deletingPack) {
            val question = if (shown.isEmpty()) stringResource(R.string.delete_empty_pack_ask)
            else pluralStringResource(R.plurals.delete_pack_ask, shown.size, shown.size)
            DeleteDialog(R.string.delete_pack, question, { deletingPack = false }) {
                deletingPack = false
                model.work(R.string.save_failed) {
                    store.forget(works.deletePack(pack.id))
                    onPack(null)
                }
            }
        }
    }
}

@Composable
private fun PackCard(pack: Pack, stickers: List<Sticker>, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .width(156.dp)
            .selectable(selected, remember { MutableInteractionSource() }, null, role = Role.Tab, onClick = buzzing(onClick))
            .background(if (selected) FunColors.Navy else Color.Transparent, RoundedCornerShape(24.dp))
            .padding(4.dp)
            .background(Color(pack.color), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            packName(pack), style = MaterialTheme.typography.titleLarge, color = Color.White,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            pluralStringResource(R.plurals.stickers, stickers.size, stickers.size),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
        )
        Row(Modifier.padding(top = 6.dp).heightIn(min = 37.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            stickers.take(3).forEachIndexed { i, sticker ->
                StickerImage(sticker, Modifier.size(37.dp).floating(i * 0.3f, rise = 2.dp, tilt = 4f), silent = true)
            }
        }
    }
}
