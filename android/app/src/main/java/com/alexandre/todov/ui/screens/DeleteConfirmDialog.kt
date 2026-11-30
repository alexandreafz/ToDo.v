package com.alexandre.todov.ui.screens

import androidx.compose.material3.AlertDialog
import com.alexandre.todov.model.tr
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.alexandre.todov.ui.theme.ColorDialogBg

@Composable
fun DeleteConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ColorDialogBg,
        title = { Text(tr("Confirmar")) },
        text = { Text(tr("Excluir esta tarefa?")) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(tr("Sim")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Não")) }
        }
    )
}
