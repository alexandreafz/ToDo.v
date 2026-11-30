package com.alexandre.todov.ui.screens

import androidx.compose.foundation.layout.Row
import com.alexandre.todov.model.tr
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.alexandre.todov.ui.theme.ColorDialogBg

@Composable
fun EditTaskDialog(
    initialRawLine: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var value by remember {
        mutableStateOf(TextFieldValue(initialRawLine, TextRange(initialRawLine.length)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ColorDialogBg,
        title = { Text(tr("Editar tarefa")) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth().height(140.dp),
                trailingIcon = {
                    fun insertDate(key: String) {
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        val insert = " $key:$today "
                        val start = value.selection.start
                        val end = value.selection.end
                        val newText = value.text.replaceRange(start, end, insert)
                        value = TextFieldValue(newText, TextRange(start + insert.length))
                    }
                    Row(modifier = Modifier.padding(end = 4.dp)) {
                        IconButton(onClick = { insertDate("until") }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.EventBusy, contentDescription = tr("Inserir data limite (until:)"))
                        }
                        IconButton(onClick = { insertDate("due") }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Event, contentDescription = tr("Inserir data de vencimento"))
                        }
                    }
                }
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val newRaw = value.text.trim().replace("\n", " ")
                if (newRaw.isNotEmpty() && newRaw != initialRawLine) {
                    onSave(newRaw)
                } else {
                    onDismiss()
                }
            }) { Text(tr("Salvar")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancelar")) }
        }
    )
}
