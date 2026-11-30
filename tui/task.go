package main

import (
	"fmt"
	"io"
	"os"
	"path/filepath"
	"regexp"
	"sort"
	"strings"
	"time"
)

const dateLayout = "2006-01-02"

var (
	reDue        = regexp.MustCompile(`due:(\d{4}-\d{2}-\d{2})`)
	reUntil      = regexp.MustCompile(`until:(\d{4}-\d{2}-\d{2})`)
	reDoneFull   = regexp.MustCompile(`^x\s(\d{4}-\d{2}-\d{2}\s)?`)
	rePriority   = regexp.MustCompile(`^\(([A-Z])\)`)
	reDate       = regexp.MustCompile(`\d{4}-\d{2}-\d{2}`)
	reTags       = regexp.MustCompile(`@[^\s]+|\+[^\s]+|due:\d{4}-\d{2}-\d{2}|until:\d{4}-\d{2}-\d{2}`)
	reCtxProj    = regexp.MustCompile(`@[^\s]+|\+[^\s]+`)
	reNewTask    = regexp.MustCompile(`^\([A-E]\)\s\d{4}-\d{2}-\d{2}`)
	rePrioPrefix = regexp.MustCompile(`^\([A-Z]\)\s*`)
	reDatePrefix = regexp.MustCompile(`^\d{4}-\d{2}-\d{2}\s*`)
	reDueWord    = regexp.MustCompile(`\bdue:\d{4}-\d{2}-\d{2}\b`)
	reUntilWord  = regexp.MustCompile(`\buntil:\d{4}-\d{2}-\d{2}\b`)
	reDoneDate   = regexp.MustCompile(`^x\s(\d{4}-\d{2}-\d{2})\s*`)
)

func today() string { return time.Now().Format(dateLayout) }

func isDone(line string) bool { return strings.HasPrefix(line, "x ") }

// Task é a visão "parseada" de uma linha no formato todo.txt.
type Task struct {
	Raw          string
	Completed    bool
	Priority     string
	CreationDate string
	Text         string
	Tags         []string // @contextos e +projetos
	Due          string
	Until        string
}

func parseTask(line string) Task {
	t := Task{Raw: line, Completed: isDone(line)}

	content := line
	if t.Completed {
		content = reDoneFull.ReplaceAllString(line, "")
	}

	if m := rePriority.FindStringSubmatch(content); m != nil {
		t.Priority = m[1]
	}

	// Primeira data que não faz parte de due:/until:
	for _, loc := range reDate.FindAllStringIndex(content, -1) {
		before := content[:loc[0]]
		if strings.HasSuffix(before, "due:") || strings.HasSuffix(before, "until:") {
			continue
		}
		t.CreationDate = content[loc[0]:loc[1]]
		break
	}

	display := content
	if t.Priority != "" {
		display = strings.Replace(display, "("+t.Priority+")", "", -1)
	}
	if t.CreationDate != "" {
		display = strings.Replace(display, t.CreationDate, "", 1)
	}

	raw := reTags.FindAllString(display, -1)
	for _, tag := range raw {
		switch {
		case strings.HasPrefix(tag, "due:"):
			t.Due = strings.TrimPrefix(tag, "due:")
		case strings.HasPrefix(tag, "until:"):
			t.Until = strings.TrimPrefix(tag, "until:")
		default:
			t.Tags = append(t.Tags, tag)
		}
	}
	for _, tag := range raw {
		display = strings.Replace(display, tag, "", -1)
	}
	t.Text = strings.Join(strings.Fields(display), " ")
	return t
}

// dueRange devolve o intervalo due:..until: de uma linha (ok=false se não há due válido).
func dueRange(line string) (start, end time.Time, ok bool) {
	m := reDue.FindStringSubmatch(line)
	if m == nil {
		return
	}
	start, err := time.Parse(dateLayout, m[1])
	if err != nil {
		return
	}
	end = start
	if u := reUntil.FindStringSubmatch(line); u != nil {
		if e, err := time.Parse(dateLayout, u[1]); err == nil && !e.Before(start) {
			end = e
		}
	}
	return start, end, true
}

func sortKey(line string) (int, string) {
	done := 0
	if isDone(line) {
		done = 1
	}
	due := "9999-12-31"
	if m := reDue.FindStringSubmatch(line); m != nil {
		due = m[1]
	}
	return done, due
}

func sortTasks(tasks []string) {
	sort.SliceStable(tasks, func(i, j int) bool {
		di, ui := sortKey(tasks[i])
		dj, uj := sortKey(tasks[j])
		if di != dj {
			return di < dj
		}
		return ui < uj
	})
}

// matchFilter aplica o filtro de texto: substring, ou "!termo" para negação.
// Com checkWords, "check" e "!check" filtram concluídas/pendentes.
func matchFilter(line, filter string, checkWords bool) bool {
	f := strings.ToLower(strings.TrimSpace(filter))
	if f == "" {
		return true
	}
	if checkWords {
		switch f {
		case "check":
			return isDone(line)
		case "!check":
			return !isDone(line)
		}
	}
	l := strings.ToLower(line)
	if strings.HasPrefix(f, "!") {
		neg := f[1:]
		return neg == "" || !strings.Contains(l, neg)
	}
	return strings.Contains(l, f)
}

func toggleDone(line string) string {
	if isDone(line) {
		return reDoneFull.ReplaceAllString(line, "")
	}
	return "x " + today() + " " + line
}

func normalizeNew(text string) string {
	text = strings.TrimSpace(text)
	if !reNewTask.MatchString(text) {
		text = "(A) " + today() + " " + text
	}
	return text
}

func collectTags(tasks []string) []string {
	set := map[string]bool{}
	for _, l := range tasks {
		for _, t := range reCtxProj.FindAllString(l, -1) {
			set[t] = true
		}
	}
	out := make([]string, 0, len(set))
	for t := range set {
		out = append(out, t)
	}
	sort.Strings(out)
	return out
}

// ---------- Arquivos ----------

type Store struct {
	File, BackupDir, TimelineP, TimelineC string
}

func newStore(file string) Store {
	dir := filepath.Dir(file)
	return Store{
		File:      file,
		BackupDir: filepath.Join(dir, ".backup"),
		TimelineP: filepath.Join(dir, "Timelinep.md"),
		TimelineC: filepath.Join(dir, "Timelinec.md"),
	}
}

func (s Store) Backup() error {
	src, err := os.Open(s.File)
	if os.IsNotExist(err) {
		return nil
	} else if err != nil {
		return err
	}
	defer src.Close()
	if err := os.MkdirAll(s.BackupDir, 0o755); err != nil {
		return err
	}
	name := filepath.Join(s.BackupDir, "ToDo.v_"+time.Now().Format("20060102_150405")+".bak")
	dst, err := os.Create(name)
	if err != nil {
		return err
	}
	defer dst.Close()
	if _, err := io.Copy(dst, src); err != nil {
		return err
	}
	if st, err := os.Stat(s.File); err == nil {
		os.Chtimes(name, st.ModTime(), st.ModTime())
	}
	return nil
}

func (s Store) Load() ([]string, error) {
	data, err := os.ReadFile(s.File)
	if os.IsNotExist(err) {
		return nil, nil
	} else if err != nil {
		return nil, err
	}
	var tasks []string
	for _, l := range strings.Split(string(data), "\n") {
		if l = strings.TrimSpace(l); l != "" {
			tasks = append(tasks, l)
		}
	}
	sortTasks(tasks)
	return tasks, nil
}

func (s Store) Save(tasks []string) error {
	return os.WriteFile(s.File, []byte(strings.Join(tasks, "\n")+"\n"), 0o644)
}

func (s Store) WriteTimelines(tasks []string) error {
	var pending []string
	for _, t := range tasks {
		if !isDone(t) {
			pending = append(pending, t)
		}
	}
	if err := os.WriteFile(s.TimelineP, []byte(buildTimelineMD(pending, true)), 0o644); err != nil {
		return err
	}
	return os.WriteFile(s.TimelineC, []byte(buildTimelineMD(tasks, false)), 0o644)
}

func cleanTaskLine(line string) (content string, completed bool, prefixDate string) {
	completed = isDone(line)
	if completed {
		if loc := reDoneDate.FindStringSubmatchIndex(line); loc != nil {
			prefixDate = line[loc[2]:loc[3]] + " "
			line = line[loc[1]:]
		}
	}
	line = rePrioPrefix.ReplaceAllString(line, "")
	line = reDatePrefix.ReplaceAllString(line, "")
	line = reDueWord.ReplaceAllString(line, "")
	line = reUntilWord.ReplaceAllString(line, "")
	return strings.TrimSpace(line), completed, prefixDate
}

type monthKey struct{ Year, Month int }

func groupByMonth(tasks []string) ([]monthKey, map[monthKey][]string) {
	groups := map[monthKey][]string{}
	for _, l := range tasks {
		m := reDue.FindStringSubmatch(l)
		if m == nil {
			continue
		}
		d, err := time.Parse(dateLayout, m[1])
		if err != nil {
			continue
		}
		k := monthKey{d.Year(), int(d.Month())}
		groups[k] = append(groups[k], l)
	}
	keys := make([]monthKey, 0, len(groups))
	for k := range groups {
		keys = append(keys, k)
	}
	sort.Slice(keys, func(i, j int) bool {
		if keys[i].Year != keys[j].Year {
			return keys[i].Year < keys[j].Year
		}
		return keys[i].Month < keys[j].Month
	})
	return keys, groups
}

func buildTimelineMD(tasks []string, pendingOnly bool) string {
	var b strings.Builder
	if pendingOnly {
		b.WriteString(tr("# Timeline de Tarefas Pendentes \n\n*Apenas tarefas não concluídas*\n\n"))
	} else {
		b.WriteString(tr("# Timeline de Tarefas \n\n*Inclui tarefas pendentes e concluídas*\n\n"))
	}
	keys, groups := groupByMonth(tasks)
	for _, k := range keys {
		fmt.Fprintf(&b, "## %s %d\n\n", mesesNomes[k.Month], k.Year)
		for _, line := range groups[k] {
			m := reDue.FindStringSubmatch(line)
			content, completed, prefix := cleanTaskLine(line)
			dueDisplay := tr("Sem data")
			if d, err := time.Parse(dateLayout, m[1]); err == nil {
				dueDisplay = d.Format("02/01/2006")
			}
			box := "[ ]"
			if completed {
				box = "[x]"
			}
			fmt.Fprintf(&b, tr("- %s %s%s *(vencimento: %s)*\n"), box, prefix, content, dueDisplay)
		}
		b.WriteString("\n")
	}
	return b.String()
}
