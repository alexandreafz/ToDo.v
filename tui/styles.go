package main

import "github.com/charmbracelet/lipgloss"

type ac = lipgloss.AdaptiveColor

var (
	colAccent  = ac{Light: "#2980B9", Dark: "#5DADE2"}
	colText    = ac{Light: "#2C3E50", Dark: "#E5E9F0"}
	colMuted   = ac{Light: "#7F8C8D", Dark: "#7F8C8D"}
	colSubtle  = ac{Light: "#BDC3C7", Dark: "#3B4252"}
	colDue     = ac{Light: "#2980B9", Dark: "#5DADE2"}
	colOverdue = ac{Light: "#C0392B", Dark: "#E74C3C"}
	colToday   = ac{Light: "#D35400", Dark: "#F39C12"}
	colContext = ac{Light: "#8E44AD", Dark: "#BB8FCE"}
	colProject = ac{Light: "#16A085", Dark: "#48C9B0"}
	colDone    = ac{Light: "#27AE60", Dark: "#2ECC71"}
	colSelBg   = ac{Light: "#E3ECF3", Dark: "#262D3A"}
)

var priorityColors = map[string]string{
	"A": "#E74C3C",
	"B": "#E67E22",
	"C": "#F1C40F",
	"D": "#2ECC71",
	"E": "#3498DB",
	"F": "#91addb",
	"G": "#c5c5db",
	"H": "#d7d4db",
	"T": "#9B59B6",
}

func priorityColor(p string) lipgloss.TerminalColor {
	if c, ok := priorityColors[p]; ok {
		return lipgloss.Color(c)
	}
	return colSubtle
}

var (
	sTitle = lipgloss.NewStyle().Bold(true).
		Foreground(lipgloss.Color("#FFFFFF")).
		Background(lipgloss.Color("#2980B9")).
		Padding(0, 1)
	sBadge  = lipgloss.NewStyle().Foreground(colMuted)
	sText   = lipgloss.NewStyle().Foreground(colText)
	sMuted  = lipgloss.NewStyle().Foreground(colMuted)
	sDone   = lipgloss.NewStyle().Foreground(colMuted).Strikethrough(true)
	sDue    = lipgloss.NewStyle().Foreground(colDue).Bold(true)
	sOver   = lipgloss.NewStyle().Foreground(colOverdue).Bold(true)
	sToday  = lipgloss.NewStyle().Foreground(colToday).Bold(true)
	sCtx    = lipgloss.NewStyle().Foreground(colContext)
	sProj   = lipgloss.NewStyle().Foreground(colProject)
	sCheck  = lipgloss.NewStyle().Foreground(colDone).Bold(true)
	sAccent = lipgloss.NewStyle().Foreground(colAccent).Bold(true)
	sKey    = lipgloss.NewStyle().Foreground(colAccent).Bold(true)
	sStatus = lipgloss.NewStyle().Foreground(colDone)
	sError  = lipgloss.NewStyle().Foreground(colOverdue).Bold(true)

	sInputBox = lipgloss.NewStyle().
			Border(lipgloss.RoundedBorder()).
			BorderForeground(colAccent).
			Padding(0, 1)
	sFilterBox = lipgloss.NewStyle().
			Border(lipgloss.RoundedBorder()).
			BorderForeground(colMuted).
			Padding(0, 1)
	sModal = lipgloss.NewStyle().
		Border(lipgloss.RoundedBorder()).
		BorderForeground(colAccent).
		Padding(1, 3)
	sPanel = lipgloss.NewStyle().
		Border(lipgloss.RoundedBorder()).
		BorderForeground(colSubtle).
		Padding(0, 1)
	sMonthHeader = lipgloss.NewStyle().Bold(true).
			Foreground(lipgloss.Color("#FFFFFF")).
			Background(lipgloss.Color("#34495E")).
			Padding(0, 1)
)
