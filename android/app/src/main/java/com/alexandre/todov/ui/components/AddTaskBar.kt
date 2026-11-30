package com.alexandre.todov.ui.components

import androidx.compose.foundation.layout.Column
import com.alexandre.todov.model.tr
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.alexandre.todov.ui.theme.ColorEditBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun todayIso() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

/** Insere [insert] na posição do cursor, mantendo o cursor logo após o texto inserido. */
private fun insertAtCursor(value: TextFieldValue, insert: String): TextFieldValue {
    val start = value.selection.start
    val end = value.selection.end
    val newText = value.text.replaceRange(start, end, insert)
    val newCursor = start + insert.length
    return TextFieldValue(newText, TextRange(newCursor))
}

@Composable
fun AddTaskBar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit,
    suggestions: List<String>,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val currentWord = run {
        val textBeforeCursor = value.text.take(value.selection.end)
        textBeforeCursor.substringAfterLast(' ')
    }

    val filteredSuggestions = if (currentWord.startsWith("@") || currentWord.startsWith("+")) {
        suggestions.filter { it.startsWith(currentWord, ignoreCase = true) && it != currentWord }
    } else emptyList()

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = { Text(tr("Nova tarefa...")) },
            trailingIcon = {
                Row(modifier = Modifier.padding(end = 4.dp)) {
                    IconButton(onClick = { onValueChange(insertAtCursor(value, " until:${todayIso()} ")) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.EventBusy, contentDescription = tr("Inserir data limite (until:)"))
                    }
                    IconButton(onClick = { onValueChange(insertAtCursor(value, " due:${todayIso()} ")) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Event, contentDescription = tr("Inserir data de vencimento"))
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = ColorEditBg,
                focusedContainerColor = ColorEditBg
            ),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() })
        )

        if (filteredSuggestions.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(filteredSuggestions.take(10)) { suggestion ->
                    AssistChip(
                        onClick = {
                            val textBefore = value.text.take(value.selection.end).substringBeforeLast(currentWord)
                            val textAfter = value.text.drop(value.selection.end)
                            val newText = textBefore + suggestion + " " + textAfter
                            val newCursor = (textBefore + suggestion + " ").length
                            onValueChange(TextFieldValue(newText, TextRange(newCursor)))
                        },
                        label = { Text(suggestion, style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
        }
    }
}

fun defaultNewTaskValue(): TextFieldValue {
    val today = todayIso()
    val prefix = "(A) $today "
    val text = "$prefix due:$today  "
    return TextFieldValue(text, TextRange(prefix.length))
}
