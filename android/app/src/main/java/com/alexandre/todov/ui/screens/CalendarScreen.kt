package com.alexandre.todov.ui.screens

import androidx.compose.foundation.background
import com.alexandre.todov.model.appLocale
import com.alexandre.todov.model.tr
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.alexandre.todov.model.MESES_NOMES
import com.alexandre.todov.model.computeDateStatus
import com.alexandre.todov.model.tasksForDate
import com.alexandre.todov.ui.theme.ColorAppBg
import com.alexandre.todov.ui.theme.ColorCalConcluida
import com.alexandre.todov.ui.theme.ColorCalPendenteComum
import com.alexandre.todov.ui.theme.ColorCalPendentePessoal
import com.alexandre.todov.ui.theme.ColorCalPeriodo
import com.alexandre.todov.ui.theme.ColorTextPrimary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(allTasks: List<String>, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = ColorAppBg) {
            CalendarContent(allTasks = allTasks, onDismiss = onDismiss)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarContent(allTasks: List<String>, onDismiss: () -> Unit) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val dateStatus = remember(allTasks) { computeDateStatus(allTasks) }
    val dayTasks = remember(allTasks, selectedDate) { tasksForDate(allTasks, selectedDate) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Calendário de Tarefas")) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Fechar"))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = tr("Mês anterior"))
                }
                Text(
                    "${MESES_NOMES[currentMonth.monthValue]} ${currentMonth.year}",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = tr("Próximo mês"))
                }
            }

            WeekdayHeader()

            CalendarGrid(
                yearMonth = currentMonth,
                selectedDate = selectedDate,
                dateStatus = dateStatus,
                onDaySelected = { selectedDate = it }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Text(tr("Tarefas do dia selecionado:"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)

            if (dayTasks.isEmpty()) {
                Text(
                    tr("Nenhuma tarefa para este dia."),
                    color = ColorTextPrimary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    items(dayTasks) { line ->
                        Text(
                            line,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeader() {
    val days = listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    Row(modifier = Modifier.fillMaxWidth()) {
        days.forEach { day ->
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    day.getDisplayName(TextStyle.SHORT, appLocale).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CalendarGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    dateStatus: Map<LocalDate, com.alexandre.todov.model.DayStatus>,
    onDaySelected: (LocalDate) -> Unit
) {
    val firstOfMonth = yearMonth.atDay(1)
    // Segunda-feira = 0 ... Domingo = 6
    val offset = (firstOfMonth.dayOfWeek.value + 6) % 7
    val daysInMonth = yearMonth.lengthOfMonth()

    val cells = mutableListOf<LocalDate?>()
    repeat(offset) { cells.add(null) }
    for (day in 1..daysInMonth) cells.add(yearMonth.atDay(day))
    while (cells.size % 7 != 0) cells.add(null)

    Column {
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (date != null) {
                            val status = dateStatus[date]
                            val bg = when {
                                status?.pessoal == true -> ColorCalPendentePessoal
                                status?.comum == true -> ColorCalPendenteComum
                                status?.periodo == true -> ColorCalPeriodo
                                status?.concluida == true -> ColorCalConcluida
                                else -> null
                            }
                            val isSelected = date == selectedDate
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .then(if (bg != null) Modifier.background(bg) else Modifier)
                                    .then(
                                        if (isSelected) Modifier.background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                            CircleShape
                                        ) else Modifier
                                    )
                                    .clickable { onDaySelected(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    date.dayOfMonth.toString(),
                                    fontWeight = if (status != null) FontWeight.Bold else FontWeight.Normal,
                                    color = ColorTextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
