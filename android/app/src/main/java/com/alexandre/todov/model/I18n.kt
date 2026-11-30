package com.alexandre.todov.model

import java.util.Locale

/*
 * Idioma / Language
 * Português ou inglês, conforme o idioma do aparelho (ou o idioma escolhido
 * para o app em Configurações > Sistema > Idiomas).
 * Portuguese or English, following the device language (or the per-app
 * language chosen in Settings > System > Languages).
 */

val isPortuguese: Boolean
    get() = Locale.getDefault().language == "pt"

/** Traduz um texto em português para o idioma atual / Translates to the current language. */
fun tr(pt: String): String = if (isPortuguese) pt else EN[pt] ?: pt

/** Como [tr], com argumentos no estilo String.format / Like [tr], with format arguments. */
fun trf(pt: String, vararg args: Any?): String = tr(pt).format(*args)

val appLocale: Locale
    get() = if (isPortuguese) Locale("pt", "BR") else Locale.US

private val EN = mapOf(
    // Ajuda / Help
    "Ajuda" to "Help",
    "Fechar" to "Close",
    // Exclusão / Delete
    "Confirmar" to "Confirm",
    "Excluir esta tarefa?" to "Delete this task?",
    "Sim" to "Yes",
    "Não" to "No",
    // Timeline
    "Timeline de Tarefas" to "Task Timeline",
    "Filtrar... (\"check\" p/ feitas, \"!check\" p/ pendentes)" to
        "Filter... (\"check\" for done, \"!check\" for pending)",
    "Nenhuma tarefa correspondente encontrada." to "No matching tasks found.",
    // Edição / Editing
    "Editar tarefa" to "Edit task",
    "Inserir data limite (until:)" to "Insert end date (until:)",
    "Inserir data de vencimento" to "Insert due date",
    "Salvar" to "Save",
    "Cancelar" to "Cancel",
    "Filtrar... (use ! para negar, ex: !feito)" to "Filter... (use ! to negate, e.g. !done)",
    "Nova tarefa..." to "New task...",
    // Calendário / Calendar
    "Calendário de Tarefas" to "Task Calendar",
    "Mês anterior" to "Previous month",
    "Próximo mês" to "Next month",
    "Tarefas do dia selecionado:" to "Tasks for the selected day:",
    "Nenhuma tarefa para este dia." to "No tasks for this day.",
    // Tarefa / Task
    "Criada em %s" to "Created on %s",
    "Criada em: %s" to "Created on: %s",
    "Editar" to "Edit",
    "Excluir" to "Delete",
    "Vencimento: " to "Due: ",
    "Até: " to "Until: ",
    // Tela principal / Main screen
    "Permissão de agenda negada" to "Calendar permission denied",
    "Buscar" to "Search",
    "Calendário" to "Calendar",
    "Mais opções" to "More options",
    "Ocultar concluídas" to "Hide completed",
    "Mostrar concluídas" to "Show completed",
    "Recarregar" to "Reload",
    "Sincronizar com Google Agenda" to "Sync with Google Calendar",
    "Trocar pasta" to "Change folder",
    "Nova tarefa" to "New task",
    // Mensagens / Messages
    "Tarefas recarregadas" to "Tasks reloaded",
    "O arquivo foi alterado em outro aparelho; as alterações foram mescladas" to
        "The file was changed on another device; the changes were merged",
    "%d tarefa(s) #todo importada(s) da agenda" to "%d #todo task(s) imported from the calendar",
    "Google Agenda sincronizada (%d evento(s) criado(s))" to "Google Calendar synced (%d event(s) created)",
    "Agenda Google \"%s\" não encontrada no aparelho" to "Google calendar \"%s\" not found on this device",
    "Sem permissão de acesso à agenda" to "No permission to access the calendar",
    // Primeira execução / First run
    "Bem-vindo ao ToDo.v" to "Welcome to ToDo.v",
    "Escolha a pasta onde suas tarefas serão guardadas (ex.: a pasta sincronizada pelo Dropbox/Syncthing). O app vai criar/ler o arquivo ToDo.n.md, a pasta .backup e os arquivos Timelinep.md e Timelinec.md dentro dela, do mesmo jeito que o app de desktop." to
        "Choose the folder where your tasks will be kept (e.g. the folder synced by Dropbox/Syncthing). The app will create/read the ToDo.n.md file, the .backup folder and the Timelinep.md and Timelinec.md files inside it, just like the desktop app.",
    "Selecionar pasta" to "Select folder",
    // Sobre / About
    "Sobre" to "About",
    "Gerenciador de tarefas em texto puro (todo.txt) para Android, desktop Linux e terminal, feito para morar dentro do cofre do Obsidian." to
        "Plain-text task manager (todo.txt) for Android, Linux desktop and terminal, made to live inside your Obsidian vault.",
    "Versão %s" to "Version %s",
    "Distribuído sob a Licença MIT." to "Released under the MIT License.",
    "Autor" to "Author",
    "Código-fonte" to "Source code",
    "Licença" to "License",
    // Timelines .md
    "# Timeline de Tarefas Pendentes \n\n*Apenas tarefas não concluídas*\n\n" to
        "# Pending Tasks Timeline \n\n*Only tasks not yet completed*\n\n",
    "# Timeline de Tarefas \n\n*Inclui tarefas pendentes e concluídas*\n\n" to
        "# Task Timeline \n\n*Includes pending and completed tasks*\n\n",
    "Sem data" to "No date",
    "vencimento:" to "due:",
)
