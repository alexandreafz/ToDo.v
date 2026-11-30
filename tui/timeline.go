package main

import (
	"fmt"
	"sort"
	"strconv"
	"strings"
	"time"

	"github.com/charmbracelet/bubbles/textinput"
	"github.com/charmbracelet/bubbles/viewport"
	tea "github.com/charmbracelet/bubbletea"
	"github.com/charmbracelet/lipgloss"
)

type timelineView struct {
	tasks         []string
	input         textinput.Model
	vp            viewport.Model
	width, height int
}

func newTimelineView(tasks []string, w, h int) timelineView {
	in := textinput.New()
	in.Prompt = "⌕ "
	in.PromptStyle = sAccent
	in.Placeholder = tr("Filtrar... ('check' feitas, '!check' pendentes, '!termo' exclui)")
	in.SetValue("!check")
	in.CursorEnd()

	tl := timelineView{tasks: tasks, input: in, vp: viewport.New(w, h)}
	tl.resize(w, h)
	return tl
}

func (tl *timelineView) resize(w, h int) {
	tl.width, tl.height = w, h
	tl.input.Width = max(10, w-12)
	tl.vp.Width = max(10, w-4)
	tl.vp.Height = max(3, h-9)
	tl.refresh()
}

func (tl timelineView) update(msg tea.KeyMsg) (timelineView, bool, tea.Cmd) {
	switch msg.String() {
	case "esc", "ctrl+l":
		return tl, true, nil
	case "up", "down", "pgup", "pgdown", "ctrl+u":
		var cmd tea.Cmd
		tl.vp, cmd = tl.vp.Update(msg)
		return tl, false, cmd
	case "home":
		tl.vp.GotoTop()
		return tl, false, nil
	case "end":
		tl.vp.GotoBottom()
		return tl, false, nil
	}
	var cmd tea.Cmd
	tl.input, cmd = tl.input.Update(msg)
	tl.refresh()
	tl.vp.GotoTop()
	return tl, false, cmd
}

func (tl *timelineView) refresh() {
	if tl.vp.Width == 0 {
		return
	}
	var filtered []string
	for _, l := range tl.tasks {
		if matchFilter(l, tl.input.Value(), true) {
			filtered = append(filtered, l)
		}
	}
	tl.vp.SetContent(renderTimeline(filtered, tl.vp.Width))
}

func renderTimeline(tasks []string, w int) string {
	keys, groups := groupByMonth(tasks)
	if len(keys) == 0 {
		return "\n" + lipgloss.PlaceHorizontal(w, lipgloss.Center,
			sMuted.Render(tr("Nenhuma tarefa correspondente encontrada.")))
	}
	todayKey := today()
	textW := max(10, w-8)

	var b strings.Builder
	for ki, k := range keys {
		if ki > 0 {
			b.WriteString("\n")
		}
		b.WriteString(sMonthHeader.Render(strings.ToUpper(mesesNomes[k.Month]) + " " + strconv.Itoa(k.Year)))
		b.WriteString("\n")

		byDay := map[string][]string{}
		var days []string
		for _, l := range groups[k] {
			d := reDue.FindStringSubmatch(l)[1]
			if _, ok := byDay[d]; !ok {
				days = append(days, d)
			}
			byDay[d] = append(byDay[d], l)
		}
		sort.Strings(days)

		for _, day := range days {
			dt, _ := time.Parse(dateLayout, day)
			label := dt.Format("02/01") + " " + sMuted.Render(string([]rune(diasSemana[dt.Weekday()])[:3]))
			dot := sDue
			switch {
			case day == todayKey:
				dot = sToday
				label += sToday.Render(tr("  hoje"))
			case day < todayKey:
				dot = sMuted
			}
			b.WriteString("\n" + dot.Render(" ● ") + sText.Bold(true).Render(label) + "\n")

			for _, line := range byDay[day] {
				t := parseTask(line)
				content, completed, _ := cleanTaskLine(line)
				content = strings.Join(strings.Fields(content), " ")
				bar := lipgloss.NewStyle().Foreground(priorityColor(t.Priority)).Render("│")
				if completed {
					bar = sMuted.Render("│")
				}
				body := highlightTags(content, completed, textW)
				for _, l := range strings.Split(body, "\n") {
					b.WriteString("   " + bar + "  " + l + "\n")
				}
			}
		}
	}
	return b.String()
}

func highlightTags(content string, completed bool, w int) string {
	if completed {
		return sDone.Width(w).Render("✓ " + content)
	}
	words := strings.Fields(content)
	for i, wd := range words {
		switch {
		case strings.HasPrefix(wd, "@"):
			words[i] = sCtx.Render(wd)
		case strings.HasPrefix(wd, "+"):
			words[i] = sProj.Render(wd)
		default:
			words[i] = sText.Render(wd)
		}
	}
	return lipgloss.NewStyle().Width(w).Render(strings.Join(words, " "))
}

func (tl timelineView) view() string {
	header := sTitle.Render("✔ ToDo.v · Timeline")
	input := sInputBox.Width(tl.width - 6).Render(tl.input.View())
	pct := sMuted.Render(fmt.Sprintf("%.0f%%", tl.vp.ScrollPercent()*100))
	footer := keyHints([][2]string{{tr("digite"), tr("filtrar")}, {"↑↓ pgup pgdn", tr("rolar")}, {"esc", tr("voltar")}}, tl.width-10)
	gap := max(1, tl.width-4-lipgloss.Width(footer)-lipgloss.Width(pct))
	return lipgloss.NewStyle().Padding(1, 2, 0).Render(lipgloss.JoinVertical(lipgloss.Left,
		header, input, tl.vp.View(), footer+strings.Repeat(" ", gap)+pct))
}
