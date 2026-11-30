package main

import (
	"fmt"
	"strings"
	"time"

	"github.com/charmbracelet/bubbles/textarea"
	"github.com/charmbracelet/bubbles/textinput"
	tea "github.com/charmbracelet/bubbletea"
	"github.com/charmbracelet/lipgloss"
)

type mode int

const (
	modeList mode = iota
	modeAdd
	modeFilter
	modeEdit
	modeConfirm
	modeHelp
	modeCalendar
	modeTimeline
)

const maxSuggestions = 6

type model struct {
	store Store
	tasks []string // todas as linhas, já ordenadas
	tags  []string // @contextos e +projetos conhecidos

	visible       []int // índices em tasks que passam pelos filtros
	cursor        int   // posição em visible
	offset        *int  // primeira linha exibida da lista (ponteiro: View ajusta a rolagem)
	showCompleted bool

	mode      mode
	addInput  textinput.Model
	filter    textinput.Model
	editArea  textarea.Model
	suggest   []string
	suggestIx int

	calendar calendarView
	timeline timelineView

	status    string
	statusErr bool

	width, height int
}

func newModel(store Store) (model, error) {
	tasks, err := store.Load()
	if err != nil {
		return model{}, err
	}

	add := textinput.New()
	add.Prompt = "＋ "
	add.PromptStyle = sAccent
	add.Placeholder = tr("Nova tarefa...")
	add.Cursor.Style = sAccent

	flt := textinput.New()
	flt.Prompt = "⌕ "
	flt.PromptStyle = sMuted
	flt.Placeholder = tr("Filtrar...  (!termo para excluir)")

	ta := textarea.New()
	ta.ShowLineNumbers = false
	ta.Prompt = ""
	ta.CharLimit = 0
	ta.SetHeight(3)
	ta.FocusedStyle.CursorLine = lipgloss.NewStyle()
	ta.FocusedStyle.Base = lipgloss.NewStyle()

	m := model{store: store, tasks: tasks, addInput: add, filter: flt, editArea: ta, width: 80, height: 24, offset: new(int)}
	m.tags = collectTags(tasks)
	m.rebuild()
	return m, nil
}

func (m model) Init() tea.Cmd { return nil }

// ---------- estado ----------

func (m *model) rebuild() {
	m.visible = m.visible[:0]
	for i, l := range m.tasks {
		if !matchFilter(l, m.filter.Value(), false) {
			continue
		}
		if isDone(l) && !m.showCompleted {
			continue
		}
		m.visible = append(m.visible, i)
	}
	if m.cursor >= len(m.visible) {
		m.cursor = len(m.visible) - 1
	}
	if m.cursor < 0 {
		m.cursor = 0
	}
}

func (m *model) setStatus(s string, isErr bool) { m.status, m.statusErr = s, isErr }

// commit ordena, salva e tenta manter o cursor sobre `focus`.
func (m *model) commit(focus string) {
	sortTasks(m.tasks)
	m.tags = collectTags(m.tasks)
	if err := m.store.Save(m.tasks); err != nil {
		m.setStatus(tr("Erro ao salvar: ")+err.Error(), true)
	}
	m.rebuild()
	if focus == "" {
		return
	}
	for vi, ti := range m.visible {
		if m.tasks[ti] == focus {
			m.cursor = vi
			return
		}
	}
}

func (m *model) reload() {
	tasks, err := m.store.Load()
	if err != nil {
		m.setStatus(tr("Erro ao recarregar: ")+err.Error(), true)
		return
	}
	m.tasks = tasks
	m.tags = collectTags(tasks)
	m.rebuild()
	m.setStatus(fmt.Sprintf(tr("Recarregado · %d tarefas"), len(tasks)), false)
}

func (m model) current() (int, bool) {
	if len(m.visible) == 0 {
		return -1, false
	}
	return m.visible[m.cursor], true
}

// ---------- update ----------

func (m model) Update(msg tea.Msg) (tea.Model, tea.Cmd) {
	switch msg := msg.(type) {
	case tea.WindowSizeMsg:
		m.width, m.height = msg.Width, msg.Height
		m.addInput.Width = m.innerWidth() - 8
		m.filter.Width = m.innerWidth() - 8
		m.editArea.SetWidth(m.innerWidth() - 12)
		m.calendar.resize(msg.Width, msg.Height)
		m.timeline.resize(msg.Width, msg.Height)
		return m, nil
	case tea.KeyMsg:
		if msg.String() == "ctrl+c" {
			return m, tea.Quit
		}
		switch m.mode {
		case modeAdd:
			return m.updateAdd(msg)
		case modeFilter:
			return m.updateFilter(msg)
		case modeEdit:
			return m.updateEdit(msg)
		case modeConfirm:
			return m.updateConfirm(msg)
		case modeHelp:
			m.mode = modeList
			return m, nil
		case modeCalendar:
			var done bool
			m.calendar, done = m.calendar.update(msg)
			if done {
				m.mode = modeList
			}
			return m, nil
		case modeTimeline:
			var done bool
			var cmd tea.Cmd
			m.timeline, done, cmd = m.timeline.update(msg)
			if done {
				m.mode = modeList
			}
			return m, cmd
		}
		return m.updateList(msg)
	}
	return m, nil
}

func (m model) updateList(msg tea.KeyMsg) (tea.Model, tea.Cmd) {
	m.status = ""
	switch msg.String() {
	case "q":
		return m, tea.Quit
	case "up", "k":
		if m.cursor > 0 {
			m.cursor--
		}
	case "down", "j":
		if m.cursor < len(m.visible)-1 {
			m.cursor++
		}
	case "pgup":
		m.cursor = max(0, m.cursor-5)
	case "pgdown":
		m.cursor = min(len(m.visible)-1, m.cursor+5)
		m.cursor = max(0, m.cursor)
	case "home", "g":
		m.cursor = 0
	case "end", "G":
		m.cursor = max(0, len(m.visible)-1)
	case " ", "x":
		if i, ok := m.current(); ok {
			m.tasks[i] = toggleDone(m.tasks[i])
			if isDone(m.tasks[i]) {
				m.setStatus(tr("✔ Tarefa concluída"), false)
			} else {
				m.setStatus(tr("Tarefa reaberta"), false)
			}
			m.commit(m.tasks[i])
		}
	case "enter", "e":
		if i, ok := m.current(); ok {
			if isDone(m.tasks[i]) {
				m.setStatus(tr("Tarefas concluídas não podem ser editadas"), true)
				break
			}
			m.editArea.SetValue(m.tasks[i])
			m.editArea.CursorEnd()
			m.mode = modeEdit
			return m, m.editArea.Focus()
		}
	case "n", "a", "ctrl+n":
		t := today()
		m.addInput.SetValue("(A) " + t + "  due:" + t + "  ")
		m.addInput.SetCursor(len([]rune("(A) " + t + " ")))
		m.suggest = nil
		m.mode = modeAdd
		return m, m.addInput.Focus()
	case "/", "f", "ctrl+f":
		m.mode = modeFilter
		return m, m.filter.Focus()
	case "d", "delete":
		if _, ok := m.current(); ok {
			m.mode = modeConfirm
		}
	case "v", "ctrl+j":
		m.showCompleted = !m.showCompleted
		m.rebuild()
		if m.showCompleted {
			m.setStatus(tr("Mostrando concluídas"), false)
		} else {
			m.setStatus(tr("Ocultando concluídas"), false)
		}
	case "r", "ctrl+r":
		m.reload()
	case "c", "ctrl+k":
		m.calendar = newCalendarView(m.tasks, m.width, m.height)
		m.mode = modeCalendar
	case "t", "ctrl+l":
		m.timeline = newTimelineView(m.tasks, m.width, m.height)
		m.mode = modeTimeline
		return m, m.timeline.input.Focus()
	case "?", "h", "ctrl+h":
		m.mode = modeHelp
	case "esc":
		if m.filter.Value() != "" {
			m.filter.SetValue("")
			m.rebuild()
		}
	}
	return m, nil
}

func (m model) updateAdd(msg tea.KeyMsg) (tea.Model, tea.Cmd) {
	switch msg.String() {
	case "esc":
		m.addInput.SetValue("")
		m.addInput.Blur()
		m.mode = modeList
		return m, nil
	case "enter":
		text := strings.TrimSpace(m.addInput.Value())
		m.addInput.SetValue("")
		m.addInput.Blur()
		m.mode = modeList
		if text != "" {
			line := normalizeNew(text)
			m.tasks = append(m.tasks, line)
			m.commit(line)
			m.setStatus(tr("✚ Tarefa adicionada"), false)
		}
		return m, nil
	case "ctrl+d":
		insertInput(&m.addInput, " due:"+today()+" ")
		m.updateSuggestions()
		return m, nil
	case "tab":
		if len(m.suggest) > 0 {
			m.acceptSuggestion()
		}
		return m, nil
	case "up", "shift+tab":
		if len(m.suggest) > 0 {
			m.suggestIx = (m.suggestIx - 1 + len(m.suggest)) % len(m.suggest)
		}
		return m, nil
	case "down":
		if len(m.suggest) > 0 {
			m.suggestIx = (m.suggestIx + 1) % len(m.suggest)
		}
		return m, nil
	}
	var cmd tea.Cmd
	m.addInput, cmd = m.addInput.Update(msg)
	m.updateSuggestions()
	return m, cmd
}

func (m model) updateFilter(msg tea.KeyMsg) (tea.Model, tea.Cmd) {
	switch msg.String() {
	case "esc":
		m.filter.SetValue("")
		m.filter.Blur()
		m.mode = modeList
		m.rebuild()
		return m, nil
	case "enter", "down", "up":
		m.filter.Blur()
		m.mode = modeList
		return m, nil
	}
	var cmd tea.Cmd
	m.filter, cmd = m.filter.Update(msg)
	m.cursor = 0
	m.rebuild()
	return m, cmd
}

func (m model) updateEdit(msg tea.KeyMsg) (tea.Model, tea.Cmd) {
	switch msg.String() {
	case "esc":
		m.editArea.Blur()
		m.mode = modeList
		return m, nil
	case "enter", "ctrl+s":
		m.editArea.Blur()
		m.mode = modeList
		newRaw := strings.Join(strings.Fields(strings.ReplaceAll(m.editArea.Value(), "\n", " ")), " ")
		if i, ok := m.current(); ok && newRaw != "" && newRaw != m.tasks[i] {
			m.tasks[i] = newRaw
			m.commit(newRaw)
			m.setStatus(tr("✎ Tarefa atualizada"), false)
		}
		return m, nil
	case "ctrl+d":
		m.editArea.InsertString(" due:" + today() + " ")
		return m, nil
	}
	var cmd tea.Cmd
	m.editArea, cmd = m.editArea.Update(msg)
	return m, cmd
}

func (m model) updateConfirm(msg tea.KeyMsg) (tea.Model, tea.Cmd) {
	switch strings.ToLower(msg.String()) {
	case "s", "y", "enter":
		if i, ok := m.current(); ok {
			m.tasks = append(m.tasks[:i], m.tasks[i+1:]...)
			m.commit("")
			m.setStatus(tr("✖ Tarefa excluída"), false)
		}
		m.mode = modeList
	case "n", "esc", "q":
		m.mode = modeList
	}
	return m, nil
}

// ---------- autocompletar @contexto / +projeto ----------

func insertInput(ti *textinput.Model, s string) {
	r := []rune(ti.Value())
	pos := ti.Position()
	ti.SetValue(string(r[:pos]) + s + string(r[pos:]))
	ti.SetCursor(pos + len([]rune(s)))
}

// currentWord devolve a palavra que termina no cursor e onde ela começa.
func currentWord(ti textinput.Model) (string, int) {
	r := []rune(ti.Value())
	pos := min(ti.Position(), len(r))
	start := pos
	for start > 0 && r[start-1] != ' ' {
		start--
	}
	return string(r[start:pos]), start
}

func (m *model) updateSuggestions() {
	m.suggest, m.suggestIx = nil, 0
	word, _ := currentWord(m.addInput)
	if word == "" || (word[0] != '@' && word[0] != '+') {
		return
	}
	lw := strings.ToLower(word)
	for _, t := range m.tags {
		lt := strings.ToLower(t)
		if strings.HasPrefix(lt, lw) && lt != lw {
			m.suggest = append(m.suggest, t)
			if len(m.suggest) == maxSuggestions {
				break
			}
		}
	}
}

func (m *model) acceptSuggestion() {
	_, start := currentWord(m.addInput)
	r := []rune(m.addInput.Value())
	pos := m.addInput.Position()
	s := m.suggest[m.suggestIx] + " "
	m.addInput.SetValue(string(r[:start]) + s + string(r[pos:]))
	m.addInput.SetCursor(start + len([]rune(s)))
	m.suggest = nil
}

// ---------- view ----------

func (m model) innerWidth() int { return max(20, m.width-4) }

func (m model) View() string {
	switch m.mode {
	case modeCalendar:
		return m.calendar.view()
	case modeTimeline:
		return m.timeline.view()
	case modeHelp:
		return lipgloss.Place(m.width, m.height, lipgloss.Center, lipgloss.Center, helpBox())
	case modeConfirm:
		return lipgloss.Place(m.width, m.height, lipgloss.Center, lipgloss.Center, m.confirmBox())
	}

	w := m.innerWidth()
	var top []string
	top = append(top, m.header(w), "")

	if m.mode == modeAdd {
		top = append(top, sInputBox.Width(w-2).Render(m.addInput.View()))
		if len(m.suggest) > 0 {
			var sl []string
			for i, s := range m.suggest {
				if i == m.suggestIx {
					sl = append(sl, sAccent.Render("❯ "+s))
				} else {
					sl = append(sl, sMuted.Render("  "+s))
				}
			}
			top = append(top, lipgloss.NewStyle().PaddingLeft(3).Render(strings.Join(sl, "\n")))
		}
	}
	if m.mode == modeFilter || m.filter.Value() != "" {
		box := sFilterBox
		if m.mode == modeFilter {
			box = box.BorderForeground(colAccent)
		}
		top = append(top, box.Width(w-2).Render(m.filter.View()))
	}

	footer := m.footer(w)
	head := strings.Join(top, "\n")
	listH := m.height - lipgloss.Height(head) - lipgloss.Height(footer) - 1
	list := m.renderList(w, max(1, listH))

	page := lipgloss.JoinVertical(lipgloss.Left, head, list, footer)
	return lipgloss.NewStyle().Padding(0, 2).Render(page)
}

func (m model) header(w int) string {
	var pend, done, over, dueToday int
	t := today()
	for _, l := range m.tasks {
		if isDone(l) {
			done++
			continue
		}
		pend++
		if d := reDue.FindStringSubmatch(l); d != nil {
			if d[1] < t {
				over++
			} else if d[1] == t {
				dueToday++
			}
		}
	}
	left := sTitle.Render("✔ ToDo.v") + "  " +
		sText.Bold(true).Render(fmt.Sprint(pend)) + sBadge.Render(tr(" pendentes"))
	if dueToday > 0 {
		left += sBadge.Render(" · ") + sToday.Render(fmt.Sprint(dueToday)) + sBadge.Render(" hoje")
	}
	if over > 0 {
		left += sBadge.Render(" · ") + sOver.Render(fmt.Sprint(over)) + sBadge.Render(tr(" atrasadas"))
	}
	left += sBadge.Render(fmt.Sprintf(tr(" · %d concluídas"), done))

	right := sMuted.Render(time.Now().Format("02/01/2006"))
	if m.showCompleted {
		right = sCheck.Render(tr("◉ concluídas visíveis")) + "  " + right
	}
	gap := max(1, w-lipgloss.Width(left)-lipgloss.Width(right))
	return "\n" + left + strings.Repeat(" ", gap) + right
}

func (m model) footer(w int) string {
	var line string
	if m.status != "" {
		st := sStatus
		if m.statusErr {
			st = sError
		}
		line = st.Render(m.status)
	} else {
		var keys [][2]string
		switch m.mode {
		case modeAdd:
			keys = [][2]string{{"enter", tr("salvar")}, {"tab", tr("completar tag")}, {"ctrl+d", tr("data de hoje")}, {"esc", tr("cancelar")}}
		case modeEdit:
			keys = [][2]string{{"enter", tr("salvar")}, {"ctrl+d", tr("data de hoje")}, {"esc", tr("cancelar")}}
		case modeFilter:
			keys = [][2]string{{"enter", tr("aplicar")}, {"esc", tr("limpar")}}
		default:
			keys = [][2]string{{"n", tr("nova")}, {tr("espaço"), tr("concluir")}, {"enter", tr("editar")}, {"d", tr("excluir")},
				{"/", tr("filtrar")}, {"v", tr("concluídas")}, {"c", tr("calendário")}, {"t", "timeline"}, {"?", tr("ajuda")}, {"q", tr("sair")}}
		}
		line = keyHints(keys, w)
	}
	pos := ""
	if len(m.visible) > 0 {
		pos = sMuted.Render(fmt.Sprintf("%d/%d", m.cursor+1, len(m.visible)))
	}
	gap := max(1, w-lipgloss.Width(line)-lipgloss.Width(pos))
	rule := lipgloss.NewStyle().Foreground(colSubtle).Render(strings.Repeat("─", w))
	return rule + "\n" + line + strings.Repeat(" ", gap) + pos
}

func keyHints(keys [][2]string, w int) string {
	var parts []string
	used := 0
	for _, k := range keys {
		p := sKey.Render(k[0]) + " " + sMuted.Render(k[1])
		if used+lipgloss.Width(p)+3 > w-8 {
			break
		}
		parts = append(parts, p)
		used += lipgloss.Width(p) + 3
	}
	return strings.Join(parts, sMuted.Render(" · "))
}

func (m model) renderList(w, h int) string {
	if len(m.visible) == 0 {
		msg := tr("Nenhuma tarefa por aqui ✨")
		if m.filter.Value() != "" {
			msg = tr("Nenhuma tarefa corresponde ao filtro.")
		}
		return lipgloss.Place(w, h, lipgloss.Center, lipgloss.Center, sMuted.Render(msg))
	}

	var lines []string
	selStart, selEnd := 0, 0
	for vi, ti := range m.visible {
		if vi == m.cursor {
			selStart = len(lines)
		}
		block := m.renderTask(ti, vi == m.cursor, w)
		lines = append(lines, strings.Split(block, "\n")...)
		if vi == m.cursor {
			selEnd = len(lines)
		}
		lines = append(lines, "")
	}

	// rolagem: garante que o item selecionado esteja visível
	off := *m.offset
	if selStart < off {
		off = selStart
	}
	if selEnd > off+h {
		off = selEnd - h
	}
	off = max(0, min(off, len(lines)-h))
	*m.offset = off
	end := min(len(lines), off+h)
	out := lines[off:end]
	for len(out) < h {
		out = append(out, "")
	}
	return strings.Join(out, "\n")
}

func (m model) renderTask(ti int, selected bool, w int) string {
	t := parseTask(m.tasks[ti])

	marker := "  "
	if selected {
		marker = sAccent.Render("❯ ")
	}
	bar := lipgloss.NewStyle().Foreground(priorityColor(t.Priority)).Render("▌")
	if t.Priority == "" || t.Completed {
		bar = lipgloss.NewStyle().Foreground(colSubtle).Render("▏")
	}
	box := sMuted.Render("○")
	if t.Completed {
		box = sCheck.Render("●")
	}
	prefix := marker + bar + " " + box + " "
	indent := "  " + bar + "   "
	textW := max(10, w-lipgloss.Width(prefix))

	if selected && m.mode == modeEdit {
		return lipgloss.JoinHorizontal(lipgloss.Top, prefix, sInputBox.Width(textW-2).Render(m.editArea.View()))
	}

	ts := sText
	if t.Completed {
		ts = sDone
	} else if selected {
		ts = ts.Bold(true)
	}
	text := t.Text
	if text == "" {
		text = tr("(sem descrição)")
	}
	wrapped := strings.Split(lipgloss.NewStyle().Width(textW).Render(text), "\n")
	var b strings.Builder
	for i, l := range wrapped {
		if i == 0 {
			b.WriteString(prefix)
		} else {
			b.WriteString("\n" + indent)
		}
		b.WriteString(ts.Render(strings.TrimRight(l, " ")))
	}

	if meta := m.renderMeta(t); meta != "" {
		b.WriteString("\n" + indent + lipgloss.NewStyle().Width(textW).Render(meta))
	}
	return b.String()
}

func (m model) renderMeta(t Task) string {
	var parts []string
	if t.Due != "" {
		parts = append(parts, dueLabel(t.Due, t.Completed))
	}
	if t.Until != "" {
		parts = append(parts, sMuted.Render(tr("até "))+sDue.Render(fmtDate(t.Until)))
	}
	for _, tag := range t.Tags {
		if strings.HasPrefix(tag, "@") {
			parts = append(parts, sCtx.Render(tag))
		} else {
			parts = append(parts, sProj.Render(tag))
		}
	}
	if t.CreationDate != "" {
		parts = append(parts, sMuted.Render("★ "+fmtDate(t.CreationDate)))
	}
	return strings.Join(parts, "  ")
}

func fmtDate(s string) string {
	if d, err := time.Parse(dateLayout, s); err == nil {
		return d.Format("02-01-2006")
	}
	return s
}

func dueLabel(due string, completed bool) string {
	d, err := time.Parse(dateLayout, due)
	if err != nil {
		return sDue.Render("due:" + due)
	}
	now, _ := time.Parse(dateLayout, today())
	days := int(d.Sub(now).Hours() / 24)
	date := d.Format("02-01-2006")
	if completed {
		return sMuted.Render("◷ " + date)
	}
	switch {
	case days < 0:
		return sOver.Render(fmt.Sprintf(tr("◷ %s · atrasada %dd"), date, -days))
	case days == 0:
		return sToday.Render("◷ " + date + tr(" · hoje"))
	case days == 1:
		return sDue.Render("◷ " + date + tr(" · amanhã"))
	default:
		return sDue.Render(fmt.Sprintf(tr("◷ %s · em %dd"), date, days))
	}
}

func (m model) confirmBox() string {
	text := ""
	if i, ok := m.current(); ok {
		text = parseTask(m.tasks[i]).Text
	}
	body := lipgloss.JoinVertical(lipgloss.Center,
		sError.Render(tr("Excluir esta tarefa?")),
		"",
		sText.Width(min(50, m.width-12)).Align(lipgloss.Center).Render(text),
		"",
		sKey.Render(tr("s"))+sMuted.Render(tr(" sim   "))+sKey.Render("n")+sMuted.Render(tr(" não")),
	)
	return sModal.BorderForeground(colOverdue).Render(body)
}

func helpBox() string {
	rows := [][2]string{
		{"n  ctrl+n", tr("Nova tarefa")},
		{"enter  e", tr("Editar tarefa")},
		{tr("espaço  x"), tr("Concluir / reabrir")},
		{"d  del", tr("Excluir")},
		{"ctrl+d", tr("Inserir data de hoje (ao editar)")},
		{"tab", tr("Completar @contexto / +projeto")},
		{"/  ctrl+f", tr("Filtrar (!termo exclui)")},
		{"v  ctrl+j", tr("Mostrar/ocultar concluídas")},
		{"c  ctrl+k", tr("Calendário")},
		{"t  ctrl+l", "Timeline"},
		{"r  ctrl+r", tr("Recarregar arquivo")},
		{"↑↓  j k  g G", tr("Navegar")},
		{"q  ctrl+c", tr("Sair (gera Timelines .md)")},
	}
	var lines []string
	for _, r := range rows {
		lines = append(lines, sKey.Width(14).Render(r[0])+sText.Render(r[1]))
	}
	return sModal.Render(lipgloss.JoinVertical(lipgloss.Left,
		sTitle.Render(tr("✔ ToDo.v · Atalhos")), "",
		strings.Join(lines, "\n"), "",
		sTitle.Render(tr("✔ ToDo.v · Sobre")), "",
		sText.Render(tr("Versão ")+versao+"  ·  © 2026 Alexandre Ferreira"),
		sText.Render(tr("Licença: MIT")),
		sKey.Render("https://github.com/alexandreafz/alexandreafz"),
		sMuted.Render(tr("Código-fonte: ")+"https://github.com/alexandreafz/ToDo.v"), "",
		sMuted.Render(tr("qualquer tecla fecha")),
	))
}
