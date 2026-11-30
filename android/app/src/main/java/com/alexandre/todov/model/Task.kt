package com.alexandre.todov.model

/**
 * Representa uma tag exibida junto à tarefa (contexto @, projeto +, ou datas due:/until:).
 */
sealed class TagDisplay {
    data class Due(val isoDate: String) : TagDisplay()
    data class Until(val isoDate: String) : TagDisplay()
    data class Plain(val text: String) : TagDisplay()
}

/**
 * Modelo de uma tarefa no formato todo.txt, já parseada para exibição.
 * `rawLine` é sempre a fonte da verdade persistida em disco.
 */
data class Task(
    val rawLine: String,
    val completed: Boolean,
    val completionDate: String?,
    val priority: Char?,
    val creationDate: String?,
    val displayText: String,
    val tags: List<TagDisplay>,
    val dueDate: String?,
    val untilDate: String?
)

object TaskParser {

    private val REGEX_COMPLETED_PREFIX = Regex("""^x\s(\d{4}-\d{2}-\d{2}\s)?""")
    private val REGEX_COMPLETED_DATE = Regex("""^x\s(\d{4}-\d{2}-\d{2})""")
    private val REGEX_PRIORITY = Regex("""^\(([A-Z])\)""")
    private val REGEX_CREATION_DATE = Regex("""(?<!due:)(\d{4}-\d{2}-\d{2})""")
    private val REGEX_TAGS = Regex("""@\S+|\+\S+|due:\d{4}-\d{2}-\d{2}|until:\d{4}-\d{2}-\d{2}""")
    val REGEX_DUE = Regex("""due:(\d{4}-\d{2}-\d{2})""")
    val REGEX_UNTIL = Regex("""until:(\d{4}-\d{2}-\d{2})""")
    private val REGEX_CONTEXT_PROJECT = Regex("""(@\S+|\+\S+)""")

    fun parse(line: String): Task {
        val completed = line.startsWith("x ")

        val completionDate = if (completed) {
            REGEX_COMPLETED_DATE.find(line)?.groupValues?.get(1)
        } else null

        val content = if (completed) {
            REGEX_COMPLETED_PREFIX.replaceFirst(line, "")
        } else line

        val priority = REGEX_PRIORITY.find(content)?.groupValues?.get(1)?.firstOrNull()

        val creationDate = REGEX_CREATION_DATE.find(content)?.groupValues?.get(1)

        var displayText = content
        if (priority != null) {
            displayText = displayText.replace("($priority)", "")
        }
        if (creationDate != null) {
            displayText = displayText.removeFirstOccurrence(creationDate)
        }

        val rawTags = REGEX_TAGS.findAll(displayText).map { it.value }.toList()

        val tags = rawTags.map { tag ->
            when {
                tag.startsWith("due:") -> TagDisplay.Due(tag.removePrefix("due:"))
                tag.startsWith("until:") -> TagDisplay.Until(tag.removePrefix("until:"))
                else -> TagDisplay.Plain(tag)
            }
        }

        for (tag in rawTags) {
            displayText = displayText.replace(tag, "")
        }
        displayText = displayText.trim()

        val dueDate = (REGEX_DUE.find(line))?.groupValues?.get(1)
        val untilDate = (REGEX_UNTIL.find(line))?.groupValues?.get(1)

        return Task(
            rawLine = line,
            completed = completed,
            completionDate = completionDate,
            priority = priority,
            creationDate = creationDate,
            displayText = displayText,
            tags = tags,
            dueDate = dueDate,
            untilDate = untilDate
        )
    }

    /** Chave de ordenação: pendentes antes de concluídas, depois por data de vencimento. */
    fun sortKey(line: String): Pair<Int, String> {
        val isDone = if (line.startsWith("x ")) 1 else 0
        val due = REGEX_DUE.find(line)?.groupValues?.get(1) ?: "9999-12-31"
        return isDone to due
    }

    /** Extrai todas as tags @contexto e +projeto de uma linha, para autocompletar. */
    fun extractContextsAndProjects(line: String): List<String> =
        REGEX_CONTEXT_PROJECT.findAll(line).map { it.value }.toList()
}

private fun String.removeFirstOccurrence(target: String): String {
    val idx = indexOf(target)
    return if (idx == -1) this else removeRange(idx, idx + target.length)
}

