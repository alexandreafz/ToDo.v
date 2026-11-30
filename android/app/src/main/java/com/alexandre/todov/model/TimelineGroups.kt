package com.alexandre.todov.model

data class TimelineTaskLine(val text: String, val completed: Boolean)
data class TimelineDay(val isoDate: String, val displayDate: String, val tasks: List<TimelineTaskLine>)
data class TimelineMonth(val year: Int, val month: Int, val days: List<TimelineDay>)

private val REGEX_UNTIL_WORD = Regex("""\buntil:\d{4}-\d{2}-\d{2}\b""")
private val REGEX_PRIORITY_PREFIX = Regex("""^\([A-Z]\)\s*""")
private val REGEX_DATE_PREFIX = Regex("""^\d{4}-\d{2}-\d{2}\s*""")

private fun cleanForTimelineDisplay(task: String, dateStr: String): TimelineTaskLine {
    var clean = task.replace("due:$dateStr", "").trim()
    clean = clean.replace(REGEX_UNTIL_WORD, "").trim()
    clean = clean.replace(REGEX_PRIORITY_PREFIX, "")
    clean = clean.replace(REGEX_DATE_PREFIX, "")

    return if (clean.startsWith("x ")) {
        TimelineTaskLine(clean.substring(2), true)
    } else {
        TimelineTaskLine(clean, false)
    }
}

/** Replica `TimelineDialog.update_timeline`: filtra, agrupa por mês e por dia de vencimento. */
fun buildTimelineGroups(allTasks: List<String>, filterTextRaw: String): List<TimelineMonth> {
    val f = filterTextRaw.lowercase().trim()

    // (ano, mes) -> dataIso -> linhas cruas
    val timelineData = linkedMapOf<Pair<Int, Int>, LinkedHashMap<String, MutableList<String>>>()

    for (line in allTasks) {
        val isCompleted = line.startsWith("x ")

        if (f == "check" && !isCompleted) continue
        if (f == "!check" && isCompleted) continue

        if (f.isNotEmpty() && f != "check" && f != "!check") {
            if (f.startsWith("!")) {
                val negation = f.removePrefix("!")
                if (negation.isNotEmpty() && line.lowercase().contains(negation)) continue
            } else if (!line.lowercase().contains(f)) {
                continue
            }
        }

        val dueMatch = TaskParser.REGEX_DUE.find(line) ?: continue
        val dateStr = dueMatch.groupValues[1]
        val date = runCatching { java.time.LocalDate.parse(dateStr) }.getOrNull() ?: continue

        val key = date.year to date.monthValue
        timelineData.getOrPut(key) { linkedMapOf() }
            .getOrPut(dateStr) { mutableListOf() }
            .add(line.trim())
    }

    return timelineData.entries
        .sortedWith(compareBy({ it.key.first }, { it.key.second }))
        .map { (key, daysMap) ->
            val (year, month) = key
            val days = daysMap.entries.sortedBy { it.key }.map { (dateStr, lines) ->
                TimelineDay(
                    isoDate = dateStr,
                    displayDate = isoToDayMonth(dateStr) ?: dateStr,
                    tasks = lines.map { cleanForTimelineDisplay(it, dateStr) }
                )
            }
            TimelineMonth(year, month, days)
        }
}
