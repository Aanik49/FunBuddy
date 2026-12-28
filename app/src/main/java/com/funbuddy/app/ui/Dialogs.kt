package com.funbuddy.app.ui

import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.data.NAME_MAX
import com.funbuddy.app.data.cleanName

@Composable
fun DialogButton(@StringRes label: Int, enabled: Boolean = true, onClick: () -> Unit) =
    TextButton(buzzing(onClick), enabled = enabled) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium.copy(color = Color.Unspecified))
    }

/** Asks for a short name. [onSave] gets it tidied and never blank. */
@Composable
fun NameDialog(@StringRes title: Int, @StringRes label: Int, current: String, onCancel: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onCancel,
        confirmButton = { DialogButton(R.string.save, enabled = cleanName(text) != null) { cleanName(text)?.let(onSave) } },
        dismissButton = { DialogButton(R.string.cancel, onClick = onCancel) },
        title = { Text(stringResource(title)) },
        text = { OutlinedTextField(text, { text = it.take(NAME_MAX) }, singleLine = true, label = { Text(stringResource(label)) }) },
        containerColor = FunColors.Cream,
    )
}

/** Asks before something is deleted for good. */
@Composable
fun DeleteDialog(@StringRes title: Int, question: String, onCancel: () -> Unit, onDelete: () -> Unit) = AlertDialog(
    onDismissRequest = onCancel,
    confirmButton = { DialogButton(R.string.delete, onClick = sounding(Sound.Delete, onDelete)) },
    dismissButton = { DialogButton(R.string.cancel, onClick = onCancel) },
    title = { Text(stringResource(title)) },
    text = { Text(question, style = MaterialTheme.typography.bodyLarge) },
    containerColor = FunColors.Cream,
)
