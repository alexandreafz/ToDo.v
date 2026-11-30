package com.alexandre.todov.model

import java.time.LocalDate

class DayStatus {
    var periodo: Boolean = false
    var pessoal: Boolean = false
    var comum: Boolean = false
    var concluida: Boolean = false
}

/**
 * Recalcula, para TODAS as tarefas com due:, o status de cada dia do calendário
 * (replicando `setup_calendar_formats` do app original). Tarefas com until: preenchem
 * todo o intervalo [due, until].
 */
fun computeDateStatus(allTasks: List<String>): Map<LocalDate, DayStatus> {
    val map = HashMap<LocalDate, DayStatus>()

    for (line in allTasks) {
        val dueMatch = TaskParser.REGEX_DUE.find(line) ?: continue
        val untilMatch = TaskParser.REGEX_UNTIL.find(line)

        val startDate = runCatching { LocalDate.parse(dueMatch.groupValues[1]) }.getOrNull() ?: continue
        var endDate = untilMatch?.let { runCatching { LocalDate.parse(it.groupValues[1]) }.getOrNull() } ?: startDate
        if (endDate.isBefore(startDate)) endDate = startDate

        val isCompleted = line.startsWith("x ")
        val isPessoal = line.contains("@pessoal")

        var d = startDate
        while (!d.isAfter(endDate)) {
            val status = map.getOrPut(d) { DayStatus() }
            if (isCompleted) {
                status.concluida = true
            } else {
                if (untilMatch != null) status.periodo = true
                if (d == startDate) {
                    if (isPessoal) status.pessoal = true else status.comum = true
                }
            }
            d = d.plusDays(1)
        }
    }

    return map
}

/** Tarefas cuja janela [due, until] cobre a data informada. */
fun tasksForDate(allTasks: List<String>, date: LocalDate): List<String> {
    return allTasks.filter { line ->
        val dueMatch = TaskParser.REGEX_DUE.find(line) ?: return@filter false
        val untilMatch = TaskParser.REGEX_UNTIL.find(line)

        val startDate = runCatching { LocalDate.parse(dueMatch.groupValues[1]) }.getOrNull() ?: return@filter false
        var endDate = untilMatch?.let { runCatching { LocalDate.parse(it.groupValues[1]) }.getOrNull() } ?: startDate
        if (endDate.isBefore(startDate)) endDate = startDate

        !date.isBefore(startDate) && !date.isAfter(endDate)
    }
}
