package com.alexandre.todov.data

import com.alexandre.todov.model.MESES_NOMES
import com.alexandre.todov.model.tr
import com.alexandre.todov.model.TaskParser
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Gera o conteúdo markdown dos arquivos Timelinep.md (pendentes) e Timelinec.md (todas),
 * replicando `build_md` / `generate_timeline_files` do app original.
 */
object TimelineMarkdownBuilder {

    private val REGEX_PRIORITY_PREFIX = Regex("""^\([A-Z]\)\s*""")
    private val REGEX_DATE_PREFIX = Regex("""^\d{4}-\d{2}-\d{2}\s*""")
    private val REGEX_DUE_WORD = Regex("""\bdue:\d{4}-\d{2}-\d{2}\b""")
    private val REGEX_UNTIL_WORD = Regex("""\buntil:\d{4}-\d{2}-\d{2}\b""")
    private val REGEX_COMPLETED_DATE = Regex("""^x\s(\d{4}-\d{2}-\d{2})\s*""")

    private val isoToDisplay = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private data class CleanResult(val content: String, val isCompleted: Boolean, val prefixDate: String)

    private fun cleanTaskLine(rawLine: String): CleanResult {
        val isCompleted = rawLine.startsWith("x ")
        var line = rawLine
        var prefixDate = ""

        if (isCompleted) {
            val match = REGEX_COMPLETED_DATE.find(line)
            if (match != null) {
                prefixDate = match.groupValues[1] + " "
                line = line.substring(match.value.length)
            }
        }

        line = line.replace(REGEX_PRIORITY_PREFIX, "")
        line = line.replace(REGEX_DATE_PREFIX, "")
        line = line.replace(REGEX_DUE_WORD, "")
        line = line.replace(REGEX_UNTIL_WORD, "")

        return CleanResult(line.trim(), isCompleted, prefixDate)
    }

    fun build(tasksList: List<String>, isPendingOnly: Boolean): String {
        val title = if (isPendingOnly) {
            tr("# Timeline de Tarefas Pendentes \n\n*Apenas tarefas não concluídas*\n\n")
        } else {
            tr("# Timeline de Tarefas \n\n*Inclui tarefas pendentes e concluídas*\n\n")
        }

        // month key (year, month) -> lines
        val timelineData = linkedMapOf<Pair<Int, Int>, MutableList<String>>()

        for (line in tasksList) {
            val dueMatch = TaskParser.REGEX_DUE.find(line) ?: continue
            val dt = runCatching { isoFormat.parse(dueMatch.groupValues[1]) }.getOrNull() ?: continue
            val cal = java.util.Calendar.getInstance().apply { time = dt }
            val key = cal.get(java.util.Calendar.YEAR) to (cal.get(java.util.Calendar.MONTH) + 1)
            timelineData.getOrPut(key) { mutableListOf() }.add(line)
        }

        val sb = StringBuilder(title)

        for ((year, month) in timelineData.keys.sortedWith(compareBy({ it.first }, { it.second }))) {
            sb.append("## ${MESES_NOMES[month]} $year\n\n")

            for (line in timelineData[year to month]!!) {
                val dueMatch = TaskParser.REGEX_DUE.find(line) ?: continue
                val (content, isCompleted, prefixDate) = cleanTaskLine(line)

                val dueDisplay = runCatching {
                    isoFormat.parse(dueMatch.groupValues[1])?.let { isoToDisplay.format(it) }
                }.getOrNull() ?: tr("Sem data")

                val checkbox = if (isCompleted) "[x]" else "[ ]"

                sb.append("- $checkbox $prefixDate$content *(${tr("vencimento:")} $dueDisplay)*\n")
            }

            sb.append("\n")
        }

        return sb.toString()
    }
}
