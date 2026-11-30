package com.alexandre.todov.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import com.alexandre.todov.model.tr
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.alexandre.todov.ui.theme.ColorFilterBg

@Composable
fun FilterBar(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    placeholder: String = tr("Filtrar... (use ! para negar, ex: !feito)")
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester),
        placeholder = { Text(placeholder) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = ColorFilterBg,
            focusedContainerColor = ColorFilterBg
        )
    )
}
