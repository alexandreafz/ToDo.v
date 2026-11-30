package com.alexandre.todov.ui.screens

import androidx.compose.foundation.background
import com.alexandre.todov.model.tr
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.alexandre.todov.model.MESES_NOMES
import com.alexandre.todov.model.TimelineDay
import com.alexandre.todov.model.TimelineMonth
import com.alexandre.todov.model.buildTimelineGroups
import com.alexandre.todov.ui.theme.ColorAppBg
import com.alexandre.todov.ui.theme.ColorEditBg
import com.alexandre.todov.ui.theme.ColorFilterBg
import com.alexandre.todov.ui.theme.ColorTextTags
import com.alexandre.todov.ui.theme.ColorTimelineHeaderBg
import com.alexandre.todov.ui.theme.ColorVencimento

@Composable
fun TimelineScreen(allTasks: List<String>, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = ColorAppBg) {
            TimelineContent(allTasks = allTasks, onDismiss = onDismiss)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimelineContent(allTasks: List<String>, onDismiss: () -> Unit) {
    var filterText by remember { mutableStateOf("!check") }
    val groups = remember(allTasks, filterText) { buildTimelineGroups(allTasks, filterText) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Timeline de Tarefas")) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Fechar"))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
            OutlinedTextField(
                value = filterText,
                onValueChange = { filterText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(tr("Filtrar... (\"check\" p/ feitas, \"!check\" p/ pendentes)")) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = ColorFilterBg,
                    focusedContainerColor = ColorFilterBg
                )
            )

            if (groups.isEmpty()) {
                Text(
                    tr("Nenhuma tarefa correspondente encontrada."),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ColorEditBg)
                        .padding(top = 8.dp)
                ) {
                    groups.forEach { month -> monthSection(month) }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.monthSection(month: TimelineMonth) {
    item {
        Text(
            "${MESES_NOMES[month.month]} ${month.year}",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .fillMaxWidth()
                .background(ColorTimelineHeaderBg)
                .padding(6.dp)
        )
    }
    month.days.forEach { day -> daySection(day) }
}

private fun androidx.compose.foundation.lazy.LazyListScope.daySection(day: TimelineDay) {
    item {
        Text(
            "● ${day.displayDate}",
            color = ColorVencimento,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 10.dp, top = 6.dp)
        )
    }
    items(day.tasks) { task ->
        Text(
            task.text,
            color = if (task.completed) ColorTextTags else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (task.completed) TextDecoration.LineThrough else null,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 30.dp, top = 1.dp)
        )
    }
}
