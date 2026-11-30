package com.alexandre.todov.ui

import android.content.pm.PackageManager
import com.alexandre.todov.model.tr
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alexandre.todov.data.CalendarSync
import com.alexandre.todov.model.Task
import com.alexandre.todov.ui.components.AddTaskBar
import com.alexandre.todov.ui.components.FilterBar
import com.alexandre.todov.ui.components.TaskItem
import com.alexandre.todov.ui.components.defaultNewTaskValue
import com.alexandre.todov.ui.screens.CalendarScreen
import com.alexandre.todov.ui.screens.DeleteConfirmDialog
import com.alexandre.todov.ui.screens.EditTaskDialog
import com.alexandre.todov.ui.screens.HelpDialog
import com.alexandre.todov.ui.screens.AboutDialog
import com.alexandre.todov.ui.screens.SetupScreen
import com.alexandre.todov.ui.screens.TimelineScreen
import com.alexandre.todov.ui.theme.ColorDialogBg
import com.alexandre.todov.ui.theme.ColorVencimento
import com.alexandre.todov.viewmodel.TodoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoApp(viewModel: TodoViewModel) {
    val context = LocalContext.current
    val treeUri by viewModel.treeUri.collectAsState()
    val settingsLoaded by viewModel.settingsLoaded.collectAsState()
    val allTasks by viewModel.allTasks.collectAsState()
    val filteredTasks by viewModel.filteredTasks.collectAsState()
    val showCompleted by viewModel.showCompleted.collectAsState()
    val filterText by viewModel.filterText.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val tagSuggestions by viewModel.tagSuggestions.collectAsState()
    val calendarSyncEnabled by viewModel.calendarSyncEnabled.collectAsState()

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.all { it }) {
            viewModel.setCalendarSync(true)
        } else {
            viewModel.showMessage(tr("Permissão de agenda negada"))
        }
    }

    // Enquanto a pasta salva ainda não foi lida, mostra só o fundo (sem piscar a tela de setup)
    if (!settingsLoaded) return

    if (treeUri == null) {
        SetupScreen(onFolderChosen = { uri -> viewModel.setTreeUri(context, uri) })
        return
    }

    var showAddBar by remember { mutableStateOf(false) }
    var addTaskValue by remember { mutableStateOf(TextFieldValue("")) }
    var showFilterBar by remember { mutableStateOf(false) }
    var showCalendar by remember { mutableStateOf(false) }
    var showTimeline by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var deletingLine by remember { mutableStateOf<String?>(null) }

    val addFocusRequester = remember { FocusRequester() }
    val filterFocusRequester = remember { FocusRequester() }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(showAddBar) {
        if (showAddBar) addFocusRequester.requestFocus()
    }

    LaunchedEffect(showFilterBar) {
        if (showFilterBar) filterFocusRequester.requestFocus()
    }

    BackHandler(enabled = showAddBar) { showAddBar = false }
    BackHandler(enabled = showFilterBar) {
        showFilterBar = false
        viewModel.setFilterText("")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ToDo.v") },
                actions = {
                    IconButton(onClick = {
                        showFilterBar = !showFilterBar
                        if (!showFilterBar) viewModel.setFilterText("")
                    }) {
                        Icon(Icons.Filled.Search, contentDescription = tr("Buscar"))
                    }
                    IconButton(onClick = { showCalendar = true }) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = tr("Calendário"))
                    }
                    IconButton(onClick = { showTimeline = true }) {
                        Icon(Icons.Filled.Timeline, contentDescription = "Timeline")
                    }
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = tr("Mais opções"))
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = ColorDialogBg
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (showCompleted) tr("Ocultar concluídas") else tr("Mostrar concluídas")) },
                            onClick = { viewModel.toggleShowCompleted(); menuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Recarregar")) },
                            onClick = { viewModel.reload(); menuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Sincronizar com Google Agenda")) },
                            trailingIcon = {
                                if (calendarSyncEnabled) Icon(Icons.Filled.Check, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                when {
                                    calendarSyncEnabled -> viewModel.setCalendarSync(false)
                                    CalendarSync.PERMISSIONS.all {
                                        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                                    } -> viewModel.setCalendarSync(true)
                                    else -> calendarPermissionLauncher.launch(CalendarSync.PERMISSIONS)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Trocar pasta")) },
                            onClick = { viewModel.changeFolder(); menuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Ajuda")) },
                            onClick = { showHelp = true; menuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Sobre")) },
                            onClick = { showAbout = true; menuExpanded = false }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    showAddBar = !showAddBar
                    if (showAddBar) {
                        addTaskValue = defaultNewTaskValue()
                    }
                },
                containerColor = ColorVencimento,
                contentColor = androidx.compose.ui.graphics.Color.White
            ) {
                Icon(if (showAddBar) Icons.Filled.Close else Icons.Filled.Add, contentDescription = tr("Nova tarefa"))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 8.dp)) {
            if (showAddBar) {
                AddTaskBar(
                    value = addTaskValue,
                    onValueChange = { addTaskValue = it },
                    onSubmit = {
                        viewModel.addTask(addTaskValue.text)
                        addTaskValue = TextFieldValue("")
                        showAddBar = false
                    },
                    suggestions = tagSuggestions,
                    focusRequester = addFocusRequester,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            if (showFilterBar) {
                FilterBar(
                    value = filterText,
                    onValueChange = { viewModel.setFilterText(it) },
                    focusRequester = filterFocusRequester,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)
            ) {
                items(filteredTasks, key = { it.rawLine }) { task ->
                    TaskItem(
                        task = task,
                        onToggleCompleted = { viewModel.toggleCompleted(task) },
                        onEdit = { editingTask = task },
                        onDeleteRequest = { deletingLine = task.rawLine }
                    )
                }
            }
        }
    }

    editingTask?.let { task ->
        EditTaskDialog(
            initialRawLine = task.rawLine,
            onDismiss = { editingTask = null },
            onSave = { newLine ->
                viewModel.updateTask(task.rawLine, newLine)
                editingTask = null
            }
        )
    }

    deletingLine?.let { line ->
        DeleteConfirmDialog(
            onConfirm = { viewModel.deleteTask(line); deletingLine = null },
            onDismiss = { deletingLine = null }
        )
    }

    if (showCalendar) {
        CalendarScreen(allTasks = allTasks, onDismiss = { showCalendar = false })
    }

    if (showTimeline) {
        TimelineScreen(allTasks = allTasks, onDismiss = { showTimeline = false })
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }

    if (showHelp) {
        HelpDialog(onDismiss = { showHelp = false })
    }
}
