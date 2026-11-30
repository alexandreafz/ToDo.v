package main

import (
	"fmt"
	"strings"
	"time"

	tea "github.com/charmbracelet/bubbletea"
	"github.com/charmbracelet/lipgloss"
)

type dayStatus struct{ periodo, pessoal, comum, concluida bool }

type calendarView struct {
	tasks         []string
	sel           time.Time
	status        map[string]*dayStatus
	width, height int
}

var (
	calFg        = lipgloss.Color("#2C3E50")
	calPessoal   = lipgloss.NewStyle().Background(lipgloss.Color("#ffd6dc")).Foreground(calFg).Bold(true)
	calComum     = lipgloss.NewStyle().Background(lipgloss.Color("#c8e6c9")).Foreground(calFg).Bold(true)
	calPeriodo   = lipgloss.NewStyle().Background(lipgloss.Color("#E6D5F7")).Foreground(calFg).Bold(true)
	calConcluida = lipgloss.NewStyle().Background(lipgloss.Color("#dadada")).Foreground(lipgloss.Color("#7F8C8D"))
	calSelected  = lipgloss.NewStyle().Background(lipgloss.Color("#2980B9")).Foreground(lipgloss.Color("#FFFFFF")).Bold(true)
	calPlain     = lipgloss.NewStyle().Foreground(colText)
	calWeekend   = lipgloss.NewStyle().Foreground(colMuted)
)

func newCalendarView(tasks []string, w, h int) calendarView {
	now, _ := time.Parse(dateLayout, today())
	c := calendarView{tasks: tasks, sel: now, width: w, height: h, status: map[string]*dayStatus{}}

	for _, line := range tasks {
		start, end, ok := dueRange(line)
		if !ok {
			continue
		}
		hasUntil := reUntil.MatchString(line)
		completed := isDone(line)
		pessoal := strings.Contains(line, "@pessoal")
		for d := start; !d.After(end); d = d.AddDate(0, 0, 1) {
			key := d.Format(dateLayout)
			st := c.status[key]
			if st == nil {
				st = &dayStatus{}
				c.status[key] = st
			}
			if completed {
				// concluída "domina" todo o intervalo due:..until:
				st.concluida = true
				continue
			}
			if hasUntil {
				st.periodo = true
			}
			// a tarefa real no due: tem prioridade sobre a cor do período
			if d.Equal(start) {
				if pessoal {
					st.pessoal = true
				} else {
					st.comum = true
				}
			}
		}
	}
	return c
}

func (c *calendarView) resize(w, h int) { c.width, c.height = w, h }

func (c calendarView) update(msg tea.KeyMsg) (calendarView, bool) {
	switch msg.String() {
	case "esc", "q", "c", "ctrl+k":
		return c, true
	case "left", "h":
		c.sel = c.sel.AddDate(0, 0, -1)
	case "right", "l":
		c.sel = c.sel.AddDate(0, 0, 1)
	case "up", "k":
		c.sel = c.sel.AddDate(0, 0, -7)
	case "down", "j":
		c.sel = c.sel.AddDate(0, 0, 7)
	case "pgup", "[", "<":
		c.sel = c.sel.AddDate(0, -1, 0)
	case "pgdown", "]", ">":
		c.sel = c.sel.AddDate(0, 1, 0)
	case "home", "t", ".":
		c.sel, _ = time.Parse(dateLayout, today())
	}
	return c, false
}

func (c calendarView) styleFor(key string) (lipgloss.Style, bool) {
	st := c.status[key]
	switch {
	case st == nil:
		return lipgloss.Style{}, false
	case st.pessoal:
		return calPessoal, true
	case st.comum:
		return calComum, true
	case st.periodo:
		return calPeriodo, true
	case st.concluida:
		return calConcluida, true
	}
	return lipgloss.Style{}, false
}

func (c calendarView) grid() string {
	first := time.Date(c.sel.Year(), c.sel.Month(), 1, 0, 0, 0, 0, time.UTC)
	last := first.AddDate(0, 1, -1)
	todayKey := today()

	cell := lipgloss.NewStyle().Width(4).Align(lipgloss.Center)
	title := fmt.Sprintf("‹  %s %d  ›", mesesNomes[first.Month()], first.Year())

	var rows []string
	rows = append(rows, lipgloss.PlaceHorizontal(34, lipgloss.Center, sAccent.Render(title)), "")

	var head []string
	for i, d := range diasCurtos {
		st := sMuted
		if i == 0 || i == 6 {
			st = sMuted.Faint(true)
		}
		head = append(head, st.Inherit(cell).Render(d))
	}
	rows = append(rows, strings.Join(head, " "), "")

	var week []string
	for i := 0; i < int(first.Weekday()); i++ {
		week = append(week, cell.Render(""))
	}
	for d := first; !d.After(last); d = d.AddDate(0, 0, 1) {
		key := d.Format(dateLayout)
		label := fmt.Sprintf("%2d", d.Day())
		var st lipgloss.Style
		if d.Equal(c.sel) {
			st = calSelected
		} else if s, ok := c.styleFor(key); ok {
			st = s
		} else if d.Weekday() == time.Sunday || d.Weekday() == time.Saturday {
			st = calWeekend
		} else {
			st = calPlain
		}
		if key == todayKey {
			st = st.Underline(true)
		}
		week = append(week, st.Inherit(cell).Render(label))
		if d.Weekday() == time.Saturday {
			rows = append(rows, strings.Join(week, " "), "")
			week = nil
		}
	}
	if len(week) > 0 {
		rows = append(rows, strings.Join(week, " "), "")
	}

	item := lipgloss.NewStyle().Width(17)
	legend := []string{
		item.Render(calComum.Render("  ") + sMuted.Render(tr(" pendente"))),
		item.Render(calPessoal.Render("  ") + sMuted.Render(" @pessoal")),
		item.Render(calPeriodo.Render("  ") + sMuted.Render(tr(" período"))),
		item.Render(calConcluida.Render("  ") + sMuted.Render(tr(" concluída"))),
	}
	rows = append(rows, legend[0]+legend[1], legend[2]+legend[3])
	return strings.Join(rows, "\n")
}

func (c calendarView) dayTasks(w int) string {
	var lines []string
	for _, line := range c.tasks {
		start, end, ok := dueRange(line)
		if !ok || c.sel.Before(start) || c.sel.After(end) {
			continue
		}
		t := parseTask(line)
		box, ts := sMuted.Render("○"), sText
		if t.Completed {
			box, ts = sCheck.Render("●"), sDone
		}
		bar := lipgloss.NewStyle().Foreground(priorityColor(t.Priority)).Render("▌")
		body := ts.Width(w - 4).Render(t.Text)
		var meta []string
		if t.Until != "" {
			meta = append(meta, sMuted.Render(fmtDate(t.Due)+" → "+fmtDate(t.Until)))
		}
		for _, tag := range t.Tags {
			if strings.HasPrefix(tag, "@") {
				meta = append(meta, sCtx.Render(tag))
			} else {
				meta = append(meta, sProj.Render(tag))
			}
		}
		block := body
		if len(meta) > 0 {
			block += "\n" + lipgloss.NewStyle().Width(w-4).Render(strings.Join(meta, "  "))
		}
		lines = append(lines, lipgloss.JoinHorizontal(lipgloss.Top, bar+" "+box+" ", block), "")
	}
	head := sAccent.Render(tr("Tarefas de ")+c.sel.Format("02/01/2006")) +
		sMuted.Render(" · "+diasSemana[c.sel.Weekday()])
	if len(lines) == 0 {
		return head + "\n\n" + sMuted.Render(tr("Nenhuma tarefa para este dia."))
	}
	return head + "\n\n" + strings.Join(lines, "\n")
}

func (c calendarView) view() string {
	header := sTitle.Render(tr("✔ ToDo.v · Calendário"))
	footer := keyHints([][2]string{{"←↑↓→", tr("dia")}, {"[ ]", tr("mês")}, {"t", tr("hoje")}, {"esc", tr("voltar")}}, c.width)

	grid := sPanel.Render(c.grid())
	gridW, gridH := lipgloss.Width(grid), lipgloss.Height(grid)
	bodyH := c.height - 5

	var body string
	if c.width-4 >= gridW+40 {
		listW := c.width - 4 - gridW - 2
		list := clipLines(c.dayTasks(listW-4), max(gridH, bodyH)-2)
		body = lipgloss.JoinHorizontal(lipgloss.Top, grid, "  ",
			sPanel.Width(listW-2).Height(max(gridH, min(bodyH, lipgloss.Height(list)+2))-2).Render(list))
	} else {
		listW := min(c.width-4, 80)
		list := clipLines(c.dayTasks(listW-4), max(3, bodyH-gridH-2))
		body = lipgloss.JoinVertical(lipgloss.Left, grid, sPanel.Width(listW-2).Render(list))
	}
	return lipgloss.NewStyle().Padding(1, 2, 0).Render(
		lipgloss.JoinVertical(lipgloss.Left, header, "", clipLines(body, bodyH), "", footer))
}

func clipLines(s string, n int) string {
	lines := strings.Split(s, "\n")
	if n <= 0 || len(lines) <= n {
		return s
	}
	lines = lines[:n]
	lines[n-1] = sMuted.Render("…")
	return strings.Join(lines, "\n")
}
