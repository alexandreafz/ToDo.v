package com.alexandre.todov.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.alexandre.todov.model.isPortuguese
import com.alexandre.todov.model.tr
import com.alexandre.todov.ui.theme.ColorDialogBg
import com.alexandre.todov.ui.theme.ColorTextPrimary
import com.alexandre.todov.ui.theme.ColorVencimento

const val APP_VERSION = "1.6.0"

/** Um tópico da ajuda: título e pares (o quê, explicação). / A help topic: title and (what, explanation) pairs. */
private class HelpTopic(val title: String, val items: List<Pair<String, String>>)

private val HELP_PT = listOf(
    HelpTopic(
        "Tarefas",
        listOf(
            "Botão +" to "Nova tarefa. Já vem com prioridade (A), a data de hoje e due: de hoje.",
            "Ícones no campo" to "Inserem due: (vencimento) ou until: (data limite) com a data de hoje.",
            "Toque duplo ou ✎" to "Editar a tarefa.",
            "Caixa de seleção" to "Concluir ou reabrir.",
            "✕" to "Excluir (pede confirmação).",
            "ⓘ" to "Mostra a data de criação."
        )
    ),
    HelpTopic(
        "Formato",
        listOf(
            "(A) … (H), (T)" to "Prioridade. Define a cor da barra da tarefa.",
            "+projeto  @contexto" to "Etiquetas. Ao digitar + ou @ aparecem sugestões.",
            "due:AAAA-MM-DD" to "Vencimento.",
            "until:AAAA-MM-DD" to "Fim de um período: a tarefa vale do due: até o until:.",
            "@pessoal" to "Destacada em rosa no calendário."
        )
    ),
    HelpTopic(
        "Barra superior",
        listOf(
            "Lupa" to "Filtrar a lista. Use !termo para ocultar as linhas que contêm \"termo\".",
            "Calendário" to "Verde: pendentes · lilás: períodos · rosa: @pessoal · cinza: concluídas. Toque num dia para ver as tarefas.",
            "Timeline" to "Tarefas por mês e dia. No filtro: check (feitas), !check (pendentes) ou qualquer palavra."
        )
    ),
    HelpTopic(
        "Menu ⋮",
        listOf(
            "Mostrar concluídas" to "Mostra ou oculta as tarefas concluídas.",
            "Recarregar" to "Lê o arquivo de novo.",
            "Sincronizar com Google Agenda" to "Liga ou desliga a sincronização (veja abaixo).",
            "Trocar pasta" to "Escolhe outra pasta de dados.",
            "Sobre" to "Versão, autor e licença."
        )
    ),
    HelpTopic(
        "Google Agenda",
        listOf(
            "Envio" to "Tarefas pendentes com due: viram eventos na agenda \"ToDo.v\" (crie-a antes no Google Agenda). until: define a data final.",
            "Remoção" to "Concluir ou apagar a tarefa remove o evento.",
            "Importação" to "Eventos de hoje em diante com #todo ou +todo no título ou na descrição, na agenda principal, viram tarefas +cal, uma única vez. Recorrentes: só a 1ª ocorrência, com +recorrente.",
            "+cal" to "Tarefas +cal não são enviadas de volta à agenda."
        )
    ),
    HelpTopic(
        "Arquivos",
        listOf(
            "ToDo.n.md" to "As tarefas, uma por linha (formato todo.txt).",
            "Timelinep.md / Timelinec.md" to "Pendentes / todas por mês, em Markdown, para ler no Obsidian. Atualizados a cada alteração.",
            ".backup/" to "Uma cópia do arquivo a cada abertura do app.",
            "Sincronização" to "Mantenha a pasta sincronizada com Dropsync, Syncthing ou parecido. Se o arquivo mudar em outro aparelho, as alterações são mescladas."
        )
    )
)

private val HELP_EN = listOf(
    HelpTopic(
        "Tasks",
        listOf(
            "+ button" to "New task. It starts with priority (A), today's date and due: today.",
            "Icons in the field" to "Insert due: (due date) or until: (end date) with today's date.",
            "Double tap or ✎" to "Edit the task.",
            "Checkbox" to "Complete or reopen.",
            "✕" to "Delete (asks for confirmation).",
            "ⓘ" to "Shows the creation date."
        )
    ),
    HelpTopic(
        "Format",
        listOf(
            "(A) … (H), (T)" to "Priority. Sets the color of the task bar.",
            "+project  @context" to "Tags. Typing + or @ shows suggestions.",
            "due:YYYY-MM-DD" to "Due date.",
            "until:YYYY-MM-DD" to "End of a period: the task spans from due: to until:.",
            "@pessoal" to "Highlighted in pink on the calendar (pessoal = personal)."
        )
    ),
    HelpTopic(
        "Top bar",
        listOf(
            "Magnifier" to "Filter the list. Use !term to hide lines that contain \"term\".",
            "Calendar" to "Green: pending · lilac: periods · pink: @pessoal · grey: completed. Tap a day to see its tasks.",
            "Timeline" to "Tasks by month and day. In the filter: check (done), !check (pending) or any word."
        )
    ),
    HelpTopic(
        "Menu ⋮",
        listOf(
            "Show completed" to "Shows or hides completed tasks.",
            "Reload" to "Reads the file again.",
            "Sync with Google Calendar" to "Turns syncing on or off (see below).",
            "Change folder" to "Picks another data folder.",
            "About" to "Version, author and license."
        )
    ),
    HelpTopic(
        "Google Calendar",
        listOf(
            "Sending" to "Pending tasks with due: become events in the \"ToDo.v\" calendar (create it first in Google Calendar). until: sets the end date.",
            "Removing" to "Completing or deleting the task removes the event.",
            "Importing" to "Events from today on with #todo or +todo in the title or description, in the main calendar, become +cal tasks, only once. Recurring events: only the 1st occurrence, with +recorrente.",
            "+cal" to "+cal tasks are not sent back to the calendar."
        )
    ),
    HelpTopic(
        "Files",
        listOf(
            "ToDo.n.md" to "The tasks, one per line (todo.txt format).",
            "Timelinep.md / Timelinec.md" to "Pending / all tasks by month, in Markdown, to read in Obsidian. Updated on every change.",
            ".backup/" to "A copy of the file every time the app opens.",
            "Syncing" to "Keep the folder synced with Dropsync, Syncthing or similar. If the file changes on another device, the changes are merged."
        )
    )
)

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    val topics = if (isPortuguese) HELP_PT else HELP_EN
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ColorDialogBg,
        title = { Text(tr("Ajuda")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                topics.forEachIndexed { index, topic ->
                    if (index > 0) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    }
                    Text(
                        topic.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ColorVencimento
                    )
                    Spacer(Modifier.height(4.dp))
                    topic.items.forEach { (what, how) ->
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ColorTextPrimary)) {
                                    append(what)
                                }
                                append("  ")
                                append(how)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Fechar")) }
        }
    )
}
