package main

import (
	"flag"
	"fmt"
	"os"
	"path/filepath"

	tea "github.com/charmbracelet/bubbletea"
)

const versao = "1.1.0"

// defaultFile: $TODOV_FILE ou ~/ToDo.n/ToDo.n.md
func defaultFile() string {
	if f := os.Getenv("TODOV_FILE"); f != "" {
		return f
	}
	home, err := os.UserHomeDir()
	if err != nil {
		return "ToDo.n.md"
	}
	return filepath.Join(home, "ToDo.n", "ToDo.n.md")
}

func main() {
	file := flag.String("f", defaultFile(), tr("arquivo de tarefas (formato todo.txt)"))
	flag.Parse()

	// Cria a pasta do arquivo de tarefas na primeira execução
	if err := os.MkdirAll(filepath.Dir(*file), 0o755); err != nil {
		fmt.Fprintln(os.Stderr, err)
		os.Exit(1)
	}
	store := newStore(*file)
	if err := store.Backup(); err != nil {
		fmt.Fprintln(os.Stderr, tr("Erro ao criar backup:"), err)
	}

	m, err := newModel(store)
	if err != nil {
		fmt.Fprintln(os.Stderr, tr("Erro ao ler tarefas:"), err)
		os.Exit(1)
	}

	final, err := tea.NewProgram(m, tea.WithAltScreen()).Run()
	if err != nil {
		fmt.Fprintln(os.Stderr, err)
		os.Exit(1)
	}
	if err := store.WriteTimelines(final.(model).tasks); err != nil {
		fmt.Fprintln(os.Stderr, tr("Erro ao gerar Timelines:"), err)
	}
}
