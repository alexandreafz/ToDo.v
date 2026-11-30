package com.alexandre.todov.viewmodel

import android.app.Application
import com.alexandre.todov.model.trf
import com.alexandre.todov.model.tr
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alexandre.todov.data.CalendarSync
import com.alexandre.todov.data.SettingsRepository
import com.alexandre.todov.data.TaskMerge
import com.alexandre.todov.data.TaskRepository
import com.alexandre.todov.model.Task
import com.alexandre.todov.model.TaskParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

class TodoViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val taskRepository = TaskRepository(application)
    private val calendarSync = CalendarSync(application)

    // Linhas cruas, sempre ordenadas (pendentes primeiro, depois por vencimento).
    private val _allTasks = MutableStateFlow<List<String>>(emptyList())
    val allTasks: StateFlow<List<String>> = _allTasks.asStateFlow()

    private val _filterText = MutableStateFlow("")
    val filterText: StateFlow<String> = _filterText.asStateFlow()

    private val _showCompleted = MutableStateFlow(false)
    val showCompleted: StateFlow<Boolean> = _showCompleted.asStateFlow()

    private val _treeUri = MutableStateFlow<String?>(null)
    val treeUri: StateFlow<String?> = _treeUri.asStateFlow()

    /** Vira true quando a pasta salva já foi lida do disco (evita piscar a tela de setup na abertura). */
    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _calendarSyncEnabled = MutableStateFlow(false)
    val calendarSyncEnabled: StateFlow<Boolean> = _calendarSyncEnabled.asStateFlow()

    /** Só espelhamos na agenda uma lista que veio de uma leitura/gravação bem-sucedida do arquivo. */
    @Volatile private var tasksMatchFile = false

    /** Conteúdo do arquivo na última leitura/gravação: a base da mesclagem com o que chegar da sincronização. */
    private var baseTasks: List<String>? = null

    /** Uma leitura/mesclagem/gravação do arquivo por vez. */
    private val fileMutex = Mutex()

    /** Evita repetir o mesmo aviso de erro da agenda a cada gravação. */
    @Volatile private var lastCalendarProblem: CalendarSync.Result? = null

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val tagSuggestions: StateFlow<List<String>> = _allTasks
        .map { tasks -> tasks.flatMap { TaskParser.extractContextsAndProjects(it) }.distinct().sorted() }
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())

    val filteredTasks: StateFlow<List<Task>> = combine(_allTasks, _filterText, _showCompleted) { tasks, filter, showDone ->
        val f = filter.trim().lowercase()
        tasks.filter { line ->
            val matchesFilter = when {
                f.isEmpty() -> true
                f.startsWith("!") -> {
                    val negation = f.removePrefix("!")
                    !(negation.isNotEmpty() && line.lowercase().contains(negation))
                }
                else -> line.lowercase().contains(f)
            }
            val matchesDone = showDone || !line.startsWith("x ")
            matchesFilter && matchesDone
        }.map { TaskParser.parse(it) }
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())

    init {
        settingsRepository.showCompleted.onEach { _showCompleted.value = it }.launchIn(viewModelScope)
        settingsRepository.calendarSync.onEach { _calendarSyncEnabled.value = it }.launchIn(viewModelScope)
        settingsRepository.treeUri.onEach { uri ->
            if (uri != _treeUri.value) {
                // Pasta nova: nada da lista anterior deve ser mesclado nela
                _allTasks.value = emptyList()
                baseTasks = null
                tasksMatchFile = false
            }
            _treeUri.value = uri
            _settingsLoaded.value = true
            if (uri != null) loadFromFile()
        }.launchIn(viewModelScope)
    }

    fun setTreeUri(context: android.content.Context, uri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        viewModelScope.launch {
            settingsRepository.setTreeUri(uri.toString())
        }
    }

    fun changeFolder() {
        viewModelScope.launch { settingsRepository.clearTreeUri() }
    }

    fun loadFromFile() {
        val uri = _treeUri.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            withContext(Dispatchers.IO) { taskRepository.makeBackup(uri) }
            syncWithFile()
            _isLoading.value = false
            if (!importCalendarTodos()) syncCalendar()
        }
    }

    fun reload() {
        loadFromFile()
        _snackbarMessage.value = tr("Tarefas recarregadas")
    }

    /**
     * Chamado sempre que o app volta ao primeiro plano: traz o que o Dropsync/Syncthing
     * baixou enquanto o app estava em segundo plano, antes que o usuário edite uma lista velha.
     */
    fun refreshFromFile() {
        if (_treeUri.value == null || baseTasks == null) return
        viewModelScope.launch {
            val result = syncWithFile()
            if (!importCalendarTodos() && result.changedElsewhere) syncCalendar()
        }
    }

    private fun sortTasks(tasks: List<String>): List<String> =
        tasks.sortedWith(compareBy({ TaskParser.sortKey(it).first }, { TaskParser.sortKey(it).second }))

    private fun persist(newTasks: List<String>) {
        if (_treeUri.value == null) return
        _allTasks.value = sortTasks(newTasks)
        viewModelScope.launch { writeToFile() }
    }

    private suspend fun writeToFile(): Boolean {
        val written = syncWithFile().ok
        if (written) syncCalendar()
        return written
    }

    private class SyncResult(val ok: Boolean, val changedElsewhere: Boolean)

    /**
     * Relê o arquivo e mescla (três vias, ver [TaskMerge]) com a lista em memória, em vez de
     * sobrescrevê-lo: o que outro aparelho gravou desde a última leitura é preservado.
     * Só grava se sobrar alguma alteração nossa que o arquivo ainda não tenha.
     *
     * Roda na thread principal (viewModelScope), então lê e atualiza [_allTasks] sem corrida
     * com as ações da tela; só a leitura/gravação do arquivo vai para Dispatchers.IO.
     */
    private suspend fun syncWithFile(): SyncResult = fileMutex.withLock {
        val uri = _treeUri.value ?: return@withLock SyncResult(ok = false, changedElsewhere = false)
        val mine = _allTasks.value
        val base = baseTasks
        val disk = withContext(Dispatchers.IO) { taskRepository.readTasks(uri) }

        val changedElsewhere = disk != null && base != null && !TaskMerge.sameLines(disk, base)
        val merged = sortTasks(if (disk == null) mine else TaskMerge.merge(base ?: emptyList(), mine, disk))

        val needsWrite = if (disk == null) merged.isNotEmpty() else !TaskMerge.sameLines(merged, disk)
        val ok = if (needsWrite) {
            withContext(Dispatchers.IO) {
                taskRepository.writeTasks(uri, merged).also {
                    // Adaptação para Android: como não existe um "fechar app" confiável,
                    // regeneramos as Timelines a cada gravação, e não só ao fechar.
                    if (it) taskRepository.generateTimelineFiles(uri, merged)
                }
            }
        } else {
            disk != null
        }

        tasksMatchFile = ok
        if (ok) baseTasks = merged else if (disk != null) baseTasks = disk
        // Mantém o que o usuário tenha alterado na tela enquanto líamos/gravávamos
        _allTasks.value = sortTasks(TaskMerge.merge(mine, _allTasks.value, merged))

        if (changedElsewhere && base != null && !TaskMerge.sameLines(mine, base)) {
            _snackbarMessage.value = tr("O arquivo foi alterado em outro aparelho; as alterações foram mescladas")
        }
        SyncResult(ok, changedElsewhere)
    }

    /**
     * Traz como tarefas +cal os eventos com #todo ou +todo (de hoje em diante) da agenda principal.
     * Cada evento é importado uma única vez: concluir ou apagar a tarefa não a faz voltar.
     * Retorna true se gravou tarefas novas (e, portanto, já sincronizou a agenda).
     */
    private suspend fun importCalendarTodos(): Boolean {
        if (!tasksMatchFile || !settingsRepository.calendarSync.first()) return false
        val found = withContext(Dispatchers.IO) { calendarSync.findTodoEvents() } ?: return false
        val imported = settingsRepository.importedEvents.first()

        val current = _allTasks.value
        val newEvents = found.filter { ev ->
            ev.eventId.toString() !in imported &&
                // Mesma tarefa já no arquivo (ex.: importada em outro aparelho ou antes de reinstalar)
                current.none { it.contains(ev.title) && it.contains("due:${ev.due}") }
        }
        // Esquece IDs de eventos que já passaram ou perderam o #todo/+todo, para o conjunto não crescer
        val stillValid = found.map { it.eventId.toString() }.toSet()
        val keep = imported intersect stillValid

        if (newEvents.isEmpty()) {
            if (keep != imported) settingsRepository.setImportedEvents(keep)
            return false
        }

        _allTasks.value = sortTasks(current + newEvents.map { it.toTaskLine(today()) }.distinct())
        if (!writeToFile()) return false

        settingsRepository.setImportedEvents(keep + newEvents.map { it.eventId.toString() })
        _snackbarMessage.value = trf("%d tarefa(s) #todo importada(s) da agenda", newEvents.size)
        return true
    }

    /** Liga/desliga a sincronização. Ao desligar, os eventos já criados permanecem na agenda. */
    fun setCalendarSync(enabled: Boolean) {
        _calendarSyncEnabled.value = enabled
        viewModelScope.launch {
            settingsRepository.setCalendarSync(enabled)
            if (enabled) {
                lastCalendarProblem = null
                if (!importCalendarTodos()) syncCalendar(reportSuccess = true)
            }
        }
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    private suspend fun syncCalendar(reportSuccess: Boolean = false) {
        if (!tasksMatchFile || !settingsRepository.calendarSync.first()) return
        val result = withContext(Dispatchers.IO) { calendarSync.reconcile { _allTasks.value } }
        val message = when (result) {
            is CalendarSync.Result.Ok -> {
                lastCalendarProblem = null
                if (reportSuccess) trf("Google Agenda sincronizada (%d evento(s) criado(s))", result.created) else null
            }
            CalendarSync.Result.CalendarNotFound ->
                trf("Agenda Google \"%s\" não encontrada no aparelho", CalendarSync.CALENDAR_NAME)
            CalendarSync.Result.NoPermission ->
                tr("Sem permissão de acesso à agenda")
        }
        if (result !is CalendarSync.Result.Ok) {
            if (result == lastCalendarProblem) return
            lastCalendarProblem = result
        }
        if (message != null) _snackbarMessage.value = message
    }

    fun addTask(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        val finalText = if (!Regex("""^\([A-E]\)\s\d{4}-\d{2}-\d{2}""").containsMatchIn(text)) {
            "(A) ${today()} $text"
        } else {
            text
        }

        persist(_allTasks.value + finalText)
    }

    fun updateTask(old: String, new: String) {
        val current = _allTasks.value.toMutableList()
        val idx = current.indexOf(old)
        if (idx == -1) return
        current[idx] = new
        persist(current)
    }

    fun deleteTask(line: String) {
        val current = _allTasks.value.toMutableList()
        if (current.remove(line)) {
            persist(current)
        }
    }

    fun toggleCompleted(task: Task) {
        val newLine = if (!task.completed) {
            if (task.rawLine.startsWith("x ")) task.rawLine else "x ${today()} ${task.rawLine}"
        } else {
            Regex("""^x\s(\d{4}-\d{2}-\d{2}\s)?""").replaceFirst(task.rawLine, "")
        }
        updateTask(task.rawLine, newLine)
    }

    fun setFilterText(text: String) {
        _filterText.value = text
    }

    fun toggleShowCompleted() {
        val newValue = !_showCompleted.value
        _showCompleted.value = newValue
        viewModelScope.launch { settingsRepository.setShowCompleted(newValue) }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }
}
