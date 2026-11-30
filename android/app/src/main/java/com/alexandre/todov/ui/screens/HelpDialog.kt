package com.alexandre.todov.ui.screens

import androidx.compose.material3.AlertDialog
import com.alexandre.todov.model.helpText
import com.alexandre.todov.model.tr
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.alexandre.todov.ui.theme.ColorDialogBg

const val APP_VERSION = "1.5.0"

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ColorDialogBg,
        title = { Text(tr("Ajuda")) },
        text = {
            Text(helpText(APP_VERSION))
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Fechar")) }
        }
    )
}
