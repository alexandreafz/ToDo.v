package com.alexandre.todov.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import com.alexandre.todov.model.TaskParser
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Espelha as tarefas pendentes com `due:` como eventos de dia inteiro na agenda Google
 * chamada [CALENDAR_NAME], via Calendar Provider do Android (a sincronização com o
 * Google fica por conta do próprio sistema).
 *
 * Cada evento criado pelo app leva na descrição a marca `ToDo.v:<chave>`, onde a chave
 * é um hash da linha crua da tarefa. A cada chamada de [reconcile], eventos marcados
 * sem tarefa pendente correspondente são apagados e tarefas sem evento ganham um —
 * assim edições, conclusões e exclusões feitas no desktop também são refletidas.
 * Eventos sem a marca (criados à mão na agenda) nunca são tocados.
 */
class CalendarSync(private val context: Context) {

    sealed class Result {
        data class Ok(val created: Int, val deleted: Int) : Result()
        object CalendarNotFound : Result()
        object NoPermission : Result()
    }

    private val mutex = Mutex()

    /**
     * [currentTasks] é lido já dentro do lock, para que reconciliações enfileiradas
     * sempre usem a lista mais recente, e não uma cópia antiga.
     */
    suspend fun reconcile(currentTasks: () -> List<String>): Result = mutex.withLock {
        try {
            val calendarId = findCalendarId() ?: return Result.CalendarNotFound

            val desired = currentTasks()
                .filter {
                    !it.startsWith("x ") && TaskParser.REGEX_DUE.containsMatchIn(it) &&
                        // Tarefas vindas da agenda já têm o evento original; não duplicar
                        !REGEX_IMPORTED_TAG.containsMatchIn(it)
                }
                .associateBy { keyOf(it) }

            var deleted = 0
            val existingKeys = mutableSetOf<String>()
            for ((eventId, key) in queryAppEvents(calendarId)) {
                // Apaga eventos órfãos e também duplicatas da mesma chave
                if (key !in desired || !existingKeys.add(key)) {
                    deleteEvent(eventId)
                    deleted++
                }
            }

            var created = 0
            for ((key, line) in desired) {
                if (key !in existingKeys && insertEvent(calendarId, key, line)) created++
            }

            Result.Ok(created, deleted)
        } catch (e: SecurityException) {
            Result.NoPermission
        }
    }

    /**
     * Evento da agenda principal marcado com #todo ou +todo, a partir de hoje.
     * [tags] são os +projetos do título, que vão para depois do due:.
     */
    data class TodoEvent(
        val eventId: Long,
        val title: String,
        val due: String,
        val until: String?,
        val recurring: Boolean,
        val tags: List<String> = emptyList()
    ) {
        fun toTaskLine(today: String): String {
            val allTags = (tags + IMPORTED_TAG + (if (recurring) listOf(RECURRING_TAG) else emptyList()))
                .distinctBy { it.lowercase() }
            return "(A) $today $title due:$due" + (until?.let { " until:$it" } ?: "") +
                allTags.joinToString("") { " $it" }
        }
    }

    /**
     * Eventos da agenda principal com `#todo` ou `+todo` no título ou na descrição que começam hoje
     * ou depois. Retorna null sem permissão de leitura (ou se a agenda [CALENDAR_NAME] não
     * existir, já que é ela que define a conta).
     *
     * Agenda principal = a da conta Google dona de [CALENDAR_NAME] cujo dono é a própria
     * conta (no Google, só a principal tem o e-mail da conta como identificador).
     * Eventos recorrentes contam só pela primeira ocorrência (e ganham [RECURRING_TAG]).
     */
    fun findTodoEvents(): List<TodoEvent>? = try {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        // Eventos de dia inteiro ficam à meia-noite UTC, que pode ser antes da meia-noite local
        val threshold = minOf(parseLocalDay(today) ?: 0L, parseUtcDay(today) ?: 0L)

        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.RRULE
        )
        val selection = "${CalendarContract.Events.DELETED} = 0 AND " +
            "${CalendarContract.Events.ACCOUNT_TYPE} = ? AND " +
            "${CalendarContract.Events.ACCOUNT_NAME} = ? AND " +
            "${CalendarContract.Events.OWNER_ACCOUNT} = ${CalendarContract.Events.ACCOUNT_NAME} AND " +
            "${CalendarContract.Events.DTSTART} >= ? AND " +
            "(${CalendarContract.Events.TITLE} LIKE ? OR ${CalendarContract.Events.DESCRIPTION} LIKE ?)"
        val account = findTodoCalendarAccount() ?: return null
        val args = arrayOf(
            GOOGLE_ACCOUNT_TYPE,
            account,
            threshold.toString(),
            "%$TODO_WORD%",
            "%$TODO_WORD%"
        )

        val result = mutableListOf<TodoEvent>()
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI, projection, selection, args, null
        )?.use { c ->
            while (c.moveToNext()) {
                val rawTitle = c.getString(1) ?: ""
                val description = c.getString(2) ?: ""
                if (MARKER in description) continue
                // LIKE também casa "#todos", "todolist"...; aqui exigimos a marcação exata
                if (!REGEX_TODO_TAG.containsMatchIn(rawTitle) && !REGEX_TODO_TAG.containsMatchIn(description)) continue

                val withoutTodo = REGEX_TODO_TAG.replace(rawTitle, "")
                // Demais +projetos (+nove, +cal...) saem do título e vão para depois do due:
                val tags = REGEX_PROJECT_TAG.findAll(withoutTodo).map { it.value }.toList()
                val title = REGEX_PROJECT_TAG.replace(withoutTodo, "").replace(Regex("""\s+"""), " ").trim()
                if (title.isEmpty()) continue

                val allDay = c.getInt(5) == 1
                val zone = if (allDay) TimeZone.getTimeZone("UTC") else TimeZone.getDefault()
                val start = c.getLong(3)
                val due = formatDay(start, zone)
                if (due < today) continue
                val until = if (allDay && !c.isNull(4)) {
                    formatDay(c.getLong(4) - DAY_MS, zone).takeIf { it > due }
                } else null

                val recurring = !c.getString(6).isNullOrBlank()

                result += TodoEvent(c.getLong(0), title, due, until, recurring, tags)
            }
        }
        result
    } catch (e: SecurityException) {
        null
    }

    /** Conta Google dona da agenda [CALENDAR_NAME]. */
    private fun findTodoCalendarAccount(): String? {
        val selection = "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} = ? AND " +
            "${CalendarContract.Calendars.ACCOUNT_TYPE} = ?"
        return context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars.ACCOUNT_NAME),
            selection, arrayOf(CALENDAR_NAME, GOOGLE_ACCOUNT_TYPE), null
        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }

    private fun findCalendarId(): Long? {
        val projection = arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.SYNC_EVENTS)
        val selection = "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} = ? AND " +
            "${CalendarContract.Calendars.ACCOUNT_TYPE} = ? AND " +
            "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
        val args = arrayOf(
            CALENDAR_NAME,
            GOOGLE_ACCOUNT_TYPE,
            CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString()
        )
        val (id, syncEvents) = context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI, projection, selection, args, null
        )?.use { c ->
            if (c.moveToFirst()) c.getLong(0) to c.getInt(1) else null
        } ?: return null

        // Se a agenda estiver com a sincronização desligada no aparelho, os eventos não subiriam
        if (syncEvents == 0) {
            runCatching {
                val values = ContentValues().apply {
                    put(CalendarContract.Calendars.SYNC_EVENTS, 1)
                    put(CalendarContract.Calendars.VISIBLE, 1)
                }
                context.contentResolver.update(
                    ContentUris.withAppendedId(CalendarContract.Calendars.CONTENT_URI, id),
                    values, null, null
                )
            }
        }
        return id
    }

    /** Pares (id do evento, chave) de todos os eventos criados pelo app na agenda. */
    private fun queryAppEvents(calendarId: Long): List<Pair<Long, String>> {
        val projection = arrayOf(CalendarContract.Events._ID, CalendarContract.Events.DESCRIPTION)
        val selection = "${CalendarContract.Events.CALENDAR_ID} = ? AND " +
            "${CalendarContract.Events.DELETED} = 0 AND " +
            "${CalendarContract.Events.DESCRIPTION} LIKE ?"
        val args = arrayOf(calendarId.toString(), "%$MARKER%")
        val result = mutableListOf<Pair<Long, String>>()
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI, projection, selection, args, null
        )?.use { c ->
            while (c.moveToNext()) {
                val key = REGEX_MARKER.find(c.getString(1) ?: "")?.groupValues?.get(1) ?: continue
                result += c.getLong(0) to key
            }
        }
        return result
    }

    private fun insertEvent(calendarId: Long, key: String, line: String): Boolean {
        val task = TaskParser.parse(line)
        val start = parseUtcDay(task.dueDate ?: return false) ?: return false
        // until: vira a data final (inclusiva); eventos de dia inteiro terminam à meia-noite do dia seguinte
        val last = task.untilDate?.let { parseUtcDay(it) }?.takeIf { it >= start } ?: start

        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, task.displayText.ifEmpty { line })
            put(CalendarContract.Events.DESCRIPTION, "$line\n\n$MARKER$key")
            put(CalendarContract.Events.DTSTART, start)
            put(CalendarContract.Events.DTEND, last + DAY_MS)
            put(CalendarContract.Events.ALL_DAY, 1)
            put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
            put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_FREE)
        }
        return context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) != null
    }

    private fun deleteEvent(eventId: Long) {
        context.contentResolver.delete(
            ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId), null, null
        )
    }

    private fun parseUtcDay(isoDate: String): Long? = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC"); isLenient = false }
            .parse(isoDate)?.time
    }.getOrNull()

    private fun parseLocalDay(isoDate: String): Long? = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(isoDate)?.time
    }.getOrNull()

    private fun formatDay(millis: Long, zone: TimeZone): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = zone }.format(Date(millis))

    private fun keyOf(line: String): String =
        MessageDigest.getInstance("SHA-1").digest(line.toByteArray(Charsets.UTF_8))
            .take(8).joinToString("") { "%02x".format(it) }

    companion object {
        const val CALENDAR_NAME = "ToDo.v"
        const val IMPORTED_TAG = "+cal"
        const val RECURRING_TAG = "+recorrente"
        private val REGEX_IMPORTED_TAG = Regex("""(^|\s)\+cal(\s|$)""")
        private const val GOOGLE_ACCOUNT_TYPE = "com.google"
        private const val MARKER = "ToDo.v:"
        /** Casa tanto #todo quanto +todo na busca da agenda; o filtro exato é [REGEX_TODO_TAG]. */
        private const val TODO_WORD = "todo"
        private val REGEX_TODO_TAG = Regex("""(?<!\S)[#+]todo\b""", RegexOption.IGNORE_CASE)
        private val REGEX_PROJECT_TAG = Regex("""(?<!\S)\+[\p{L}\p{N}_.\-]+""")
        private val REGEX_MARKER = Regex("""ToDo\.v:([0-9a-f]{16})""")
        private const val DAY_MS = 24L * 60 * 60 * 1000

        val PERMISSIONS = arrayOf(
            android.Manifest.permission.READ_CALENDAR,
            android.Manifest.permission.WRITE_CALENDAR
        )
    }
}
