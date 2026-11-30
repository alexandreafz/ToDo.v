package main

import (
	"os"
	"strings"
)

// Idioma / Language
// Português ou inglês, conforme o idioma do sistema.
// Para forçar um deles: TODOV_IDIOMA=pt ou TODOV_IDIOMA=en
// Portuguese or English, following the system language.
// To force one: TODOV_IDIOMA=pt or TODOV_IDIOMA=en

var lang = detectLanguage()

func detectLanguage() string {
	if f := strings.ToLower(strings.TrimSpace(os.Getenv("TODOV_IDIOMA"))); f == "pt" || f == "en" {
		return f
	}
	for _, v := range []string{"LANGUAGE", "LC_ALL", "LC_MESSAGES", "LANG"} {
		if val := os.Getenv(v); val != "" {
			if strings.HasPrefix(strings.ToLower(val), "pt") {
				return "pt"
			}
			return "en"
		}
	}
	return "en"
}

// tr traduz um texto em português para o idioma atual.
// tr translates a Portuguese text into the current language.
func tr(s string) string {
	if lang == "pt" {
		return s
	}
	if t, ok := en[s]; ok {
		return t
	}
	return s
}

var mesesNomes, diasSemana, diasCurtos []string

func init() {
	if lang == "pt" {
		mesesNomes = []string{"", "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
			"Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"}
		diasSemana = []string{"domingo", "segunda-feira", "terça-feira", "quarta-feira",
			"quinta-feira", "sexta-feira", "sábado"}
		diasCurtos = []string{"Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb"}
	} else {
		mesesNomes = []string{"", "January", "February", "March", "April", "May", "June",
			"July", "August", "September", "October", "November", "December"}
		diasSemana = []string{"Sunday", "Monday", "Tuesday", "Wednesday",
			"Thursday", "Friday", "Saturday"}
		diasCurtos = []string{"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"}
	}
}

var en = map[string]string{
	// main.go
	"arquivo de tarefas (formato todo.txt)": "task file (todo.txt format)",
	"Erro ao criar backup:":                 "Error creating backup:",
	"Erro ao ler tarefas:":                  "Error reading tasks:",
	"Erro ao gerar Timelines:":              "Error generating Timelines:",

	// timeline.go
	"Filtrar... ('check' feitas, '!check' pendentes, '!termo' exclui)": "Filter... ('check' done, '!check' pending, '!term' excludes)",
	"Nenhuma tarefa correspondente encontrada.":                        "No matching tasks found.",
	"  hoje":  "  today",
	"digite":  "type",
	"filtrar": "filter",
	"rolar":   "scroll",
	"voltar":  "back",

	// calendar.go
	" pendente":                     " pending",
	" período":                      " period",
	" concluída":                    " completed",
	"Nenhuma tarefa para este dia.": "No tasks for this day.",
	"✔ ToDo.v · Calendário":         "✔ ToDo.v · Calendar",
	"Tarefas de ":                   "Tasks for ",
	"dia":                           "day",
	"mês":                           "month",
	"hoje":                          "today",

	// task.go (Timelines .md)
	"# Timeline de Tarefas Pendentes \n\n*Apenas tarefas não concluídas*\n\n": "# Pending Tasks Timeline \n\n*Only tasks not yet completed*\n\n",
	"# Timeline de Tarefas \n\n*Inclui tarefas pendentes e concluídas*\n\n":   "# Task Timeline \n\n*Includes pending and completed tasks*\n\n",
	"Sem data":                       "No date",
	"- %s %s%s *(vencimento: %s)*\n": "- %s %s%s *(due: %s)*\n",

	// model.go
	"Nova tarefa...":                            "New task...",
	"Filtrar...  (!termo para excluir)":         "Filter...  (!term to exclude)",
	"Erro ao salvar: ":                          "Error saving: ",
	"Erro ao recarregar: ":                      "Error reloading: ",
	"Recarregado · %d tarefas":                  "Reloaded · %d tasks",
	"✔ Tarefa concluída":                        "✔ Task completed",
	"Tarefa reaberta":                           "Task reopened",
	"Tarefas concluídas não podem ser editadas": "Completed tasks cannot be edited",
	"Mostrando concluídas":                      "Showing completed",
	"Ocultando concluídas":                      "Hiding completed",
	"✚ Tarefa adicionada":                       "✚ Task added",
	"✎ Tarefa atualizada":                       "✎ Task updated",
	"✖ Tarefa excluída":                         "✖ Task deleted",
	" pendentes":                                " pending",
	" atrasadas":                                " overdue",
	" · %d concluídas":                          " · %d completed",
	"◉ concluídas visíveis":                     "◉ completed visible",
	"completar tag":                             "complete tag",
	"salvar":                                    "save",
	"data de hoje":                              "today's date",
	"cancelar":                                  "cancel",
	"aplicar":                                   "apply",
	"limpar":                                    "clear",
	"nova":                                      "new",
	"espaço":                                    "space",
	"concluir":                                  "complete",
	"editar":                                    "edit",
	"excluir":                                   "delete",
	"concluídas":                                "completed",
	"calendário":                                "calendar",
	"ajuda":                                     "help",
	"sair":                                      "quit",
	"Nenhuma tarefa por aqui ✨":                 "No tasks here ✨",
	"Nenhuma tarefa corresponde ao filtro.":     "No task matches the filter.",
	"(sem descrição)":                           "(no description)",
	"até ":                                      "until ",
	"◷ %s · atrasada %dd":                       "◷ %s · overdue %dd",
	" · hoje":                                   " · today",
	"◷ %s · em %dd":                             "◷ %s · in %dd",
	" · amanhã":                                 " · tomorrow",
	"Excluir esta tarefa?":                      "Delete this task?",
	"s":                                         "y",
	" sim   ":                                   " yes   ",
	" não":                                      " no",
	"Nova tarefa":                               "New task",
	"Editar tarefa":                             "Edit task",
	"espaço  x":                                 "space  x",
	"Concluir / reabrir":                        "Complete / reopen",
	"Excluir":                                   "Delete",
	"Inserir data de hoje (ao editar)":          "Insert today's date (while editing)",
	"Completar @contexto / +projeto":            "Complete @context / +project",
	"Filtrar (!termo exclui)":                   "Filter (!term excludes)",
	"Mostrar/ocultar concluídas":                "Show/hide completed",
	"Calendário":                                "Calendar",
	"Recarregar arquivo":                        "Reload file",
	"Navegar":                                   "Navigate",
	"Sair (gera Timelines .md)":                 "Quit (writes Timelines .md)",
	"✔ ToDo.v · Atalhos":                        "✔ ToDo.v · Shortcuts",
	"Versão ":                                   "Version ",
	"qualquer tecla fecha":                      "any key closes",
	"✔ ToDo.v · Sobre":                          "✔ ToDo.v · About",
	"Licença: MIT":                              "License: MIT",
	"Código-fonte: ":                            "Source code: ",
}
