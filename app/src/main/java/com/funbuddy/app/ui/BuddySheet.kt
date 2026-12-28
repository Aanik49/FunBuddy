package com.funbuddy.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.data.BuddyLook
import com.funbuddy.app.data.NAME_MAX
import com.funbuddy.app.data.cleanName

/** Picks the profile picture and the name. [onSave] gets the name tidied and never blank. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuddySheet(current: BuddyLook, name: String, onCancel: () -> Unit, onSave: (BuddyLook, String) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(current) }
    var text by rememberSaveable { mutableStateOf(name) }
    ModalBottomSheet(onCancel, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = FunColors.Cream) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 18.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.pick_buddy), style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.selectableGroup(), Arrangement.spacedBy(12.dp)) {
                BuddyLook.entries.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { Choice(it, it == chosen, Modifier.weight(1f)) { chosen = it } }
                    }
                }
            }
            OutlinedTextField(
                text, { text = it.take(NAME_MAX) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.your_name)) },
            )
            Button(
                buzzing { cleanName(text)?.let { onSave(chosen, it) } }, Modifier.fillMaxWidth(), enabled = cleanName(text) != null,
                colors = ButtonDefaults.buttonColors(containerColor = FunColors.Red),
            ) { Text(stringResource(R.string.save), Modifier.padding(4.dp), style = MaterialTheme.typography.labelLarge, color = Color.White) }
        }
    }
}

@Composable
private fun Choice(buddy: BuddyLook, on: Boolean, modifier: Modifier, onClick: () -> Unit) = Box(
    modifier.aspectRatio(1f)
        .selectable(on, remember { MutableInteractionSource() }, null, role = Role.RadioButton, onClick = buzzing(onClick))
        .background(FunColors.SunLight, CircleShape)
        .border(4.dp, if (on) FunColors.Red else Color.White, CircleShape),
    Alignment.Center,
) { Image(painterResource(buddy.art), stringResource(buddy.label), Modifier.fillMaxSize().padding(13.dp)) }
