# ToDo.v

**A plain-text task manager (todo.txt) for Linux desktop, terminal and Android — made to live inside your Obsidian vault.**
**Um gerenciador de tarefas em texto puro (todo.txt) para desktop Linux, terminal e Android — feito para morar dentro do seu cofre do Obsidian.**

[English](#english) · [Português](#português)

![ToDo.v](docs/screenshots/en/cover.png)

---

## English

All your tasks live in **one plain-text file**, `ToDo.n.md`, one task per line in the
[todo.txt](https://github.com/todotxt/todo.txt) format. Three apps read and write the same file:

| App | What it is |
|---|---|
| [**desktop**](desktop/) — `todo-ver` | Graphical app (Python + Qt/PySide6): task cards, calendar, timeline, filter, tag autocompletion. |
| [**tui**](tui/) — `todov` | Terminal app (Go + Bubble Tea): the same list, calendar and timeline, driven by the keyboard. |
| [**android**](android/) — *ToDo.v* | Android app (Kotlin + Jetpack Compose): the same file on your phone, plus optional sync with Google Calendar. |

The interface is in English or Brazilian Portuguese, following the system language
(force one with `TODOV_IDIOMA=en` or `TODOV_IDIOMA=pt`; on Android, follow the phone language
or pick one for the app in *Settings › System › Languages › App languages*).

### ✨ Features

- **Plain text, no lock-in**: `ToDo.n.md` is a normal todo.txt file; you can open it in any editor.
- **Priorities with colors** — `(A)` red, `(B)` orange, `(C)` yellow, `(D)` green, `(E)` blue… `(T)` purple.
- **Due dates and periods** — `due:2026-12-18` sets the date; `until:2026-12-23` turns it into a
  period (a trip, a course...), shown on every day in between.
- **Projects and contexts** — `+work`, `@phone`, with autocompletion.
- **Calendar** — days with pending tasks in green, periods in lilac, `@pessoal` (personal) in pink,
  completed in grey; tap/click a day to see its tasks.
- **Timeline** — tasks grouped by month and day. Filter with any word, `check` (done), `!check`
  (pending) or `!word` (hide lines containing *word*).
- **Markdown timelines for Obsidian** — on closing (desktop/terminal) or on every change (Android)
  the apps write `Timelinep.md` (pending) and `Timelinec.md` (all tasks) next to `ToDo.n.md`, as
  notes ready to read in Obsidian.
- **Automatic backup** — each time an app opens, a copy goes to `.backup/`.
- **Safe with sync** — files are written atomically and, if the file changed on another device
  while the app was open, the changes are **merged line by line** instead of overwritten.
- **Android + Google Calendar** (optional) — pending tasks with `due:` become events in a
  calendar called "ToDo.v"; events with `#todo` or `+todo` in your main calendar become `+cal` tasks.

### 🗂️ How I use it: Obsidian + Dropbox + Dropsync

```
Dropbox/
└── Obsidian vault/
    └── ToDo.n/
        ├── ToDo.n.md        ← the tasks (todo.txt)
        ├── Timelinep.md     ← pending tasks by month (generated)
        ├── Timelinec.md     ← all tasks by month (generated)
        └── .backup/         ← automatic backups
```

1. The `ToDo.n` folder lives **inside my [Obsidian](https://obsidian.md) vault**, so the tasks and
   the two timelines show up as notes in Obsidian, on the PC and on the phone.
2. On the PC the vault is inside the **Dropbox** folder. `todo-ver` and `todov` open
   `ToDo.n/ToDo.n.md` directly from there.
3. On Android, **[Dropsync](https://play.google.com/store/apps/details?id=com.ttxapps.dropsync)**
   keeps the same folder synced with Dropbox, and the ToDo.v app points to it (on first run,
   *Select folder*). Any app that syncs a real folder works too (Syncthing, FolderSync...) —
   the official Dropbox and Google Drive apps don't, because they don't expose folders to other apps.
4. Edit anywhere: PC (graphical or terminal), phone, or even straight in Obsidian. Everything
   ends up in the same `ToDo.n.md`.

### 📥 Installing

**Linux (desktop + terminal)** — one script, for your user only (no `sudo`), into `~/.local`:

```sh
git clone https://github.com/alexandreafz/ToDo.v.git
cd ToDo.v
./instalar.sh              # both apps
./instalar.sh desktop      # only the graphical app (todo-ver)
./instalar.sh tui          # only the terminal app (todov)
./instalar.sh --desinstalar   # uninstall (your tasks are not touched)
```

Requirements: **Python 3.9+** with `venv` (the script installs PySide6 in its own virtual
environment) for the desktop app, and **Go 1.23+** for the terminal app.
On Debian/Ubuntu: `sudo apt install python3-venv golang-go`.

**Android 8.0+** — download `ToDo.v-<version>.apk` from the [**latest release**][release] and open
it on the phone (allow installing from unknown sources), or build it from [`android/`](android/)
with Android Studio.

> [!NOTE]
> Tested on **Debian 13** (KDE Plasma 6) and on Android. It should work on other
> distributions and phones, but they have not been tested.

### ▶️ Running

Both PC apps look for the task file in this order:

1. the path given on the command line;
2. the `TODOV_FILE` environment variable;
3. `~/ToDo.n/ToDo.n.md` (default).

The folder of that file is also where `.backup/`, `Timelinep.md` and `Timelinec.md` go.
If the file doesn't exist yet, it is created with your first task.

```sh
todo-ver                                           # graphical app, default file
todo-ver ~/Dropbox/Obsidian/ToDo.n/ToDo.n.md       # graphical app, another file
todov -f ~/Dropbox/Obsidian/ToDo.n/ToDo.n.md       # terminal app
export TODOV_FILE=~/Dropbox/Obsidian/ToDo.n/ToDo.n.md   # set it once in ~/.bashrc
TODOV_IDIOMA=en todov                              # force English
```

Without installing: `python3 desktop/todo_ver.py` (with PySide6 installed) or
`cd tui && go run . -f /path/ToDo.n.md`. A sample file is in [`exemplo/ToDo.n.en.md`](exemplo/ToDo.n.en.md).

### 📝 Task format

```
(A) 2026-11-20 Deliver quarterly report +work @computer due:2026-12-02
(B) 2026-11-28 Beach vacation +travel due:2026-12-18 until:2026-12-23
x 2026-11-28 (A) 2026-11-20 Renew passport @errands due:2026-11-27
```

`(A)` priority · `2026-11-20` creation date · `+work` project · `@computer` context ·
`due:` due date · `until:` end of a period · `x 2026-11-28` completed on that date.

### ⌨️ Shortcuts

| Desktop (`todo-ver`) | Terminal (`todov`) | Action |
|---|---|---|
| Ctrl+N | `n` | New task |
| double click | `enter` / `e` | Edit task |
| Ctrl+Enter | `enter` | Save edit |
| Ctrl+D | `ctrl+d` | Insert today's date |
| checkbox | `space` / `x` | Complete / reopen |
| ✖ | `d` / `del` | Delete |
| Ctrl+F | `/` | Filter |
| Ctrl+J | `v` | Show/hide completed |
| Ctrl+K | `c` | Calendar |
| Ctrl+L | `t` | Timeline |
| Ctrl+R | `r` | Reload file |
| Ctrl+H | `?` | Help, version, license and links |
| close window | `q` | Quit (writes the Timelines) |

### 📸 Screenshots

*All screenshots use made-up tasks.*

**Desktop** — list, new task, filter, calendar, timeline and help

| | | |
|---|---|---|
| ![](docs/screenshots/en/desktop-list.png) | ![](docs/screenshots/en/desktop-new-task.png) | ![](docs/screenshots/en/desktop-filter.png) |
| ![](docs/screenshots/en/desktop-calendar.png) | ![](docs/screenshots/en/desktop-timeline.png) | ![](docs/screenshots/en/desktop-help.png) |

**Terminal** — list, calendar, timeline and help

| | |
|---|---|
| ![](docs/screenshots/en/tui-list.png) | ![](docs/screenshots/en/tui-calendar.png) |
| ![](docs/screenshots/en/tui-timeline.png) | ![](docs/screenshots/en/tui-help.png) |

**Android** — list, new task, calendar, timeline, menu, help (by topic) and About

| | | |
|---|---|---|
| ![](docs/screenshots/en/android-list.png) | ![](docs/screenshots/en/android-new-task.png) | ![](docs/screenshots/en/android-calendar.png) |
| ![](docs/screenshots/en/android-timeline.png) | ![](docs/screenshots/en/android-menu.png) | ![](docs/screenshots/en/android-help.png) |
| ![](docs/screenshots/en/android-help-2.png) | ![](docs/screenshots/en/android-about.png) | |

### ☕ Support the project

If ToDo.v helped you, consider buying me a coffee:

<a href="https://buymeacoffee.com/alexandreafz"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Buy me a coffee" height="60" width="217"></a>

### Author and license

Made by **Alexandre Ferreira** — <https://github.com/alexandreafz/alexandreafz>.
Project page: <https://github.com/alexandreafz/ToDo.v>.
Released under the [MIT License](LICENSE). Each app shows its version, license and these links:
in the help window (desktop: Ctrl+H; terminal: `?`) and in *Menu ⋮ › About* on Android.

*ToDo.v is an independent project, not affiliated with or endorsed by Obsidian, Dropbox, Dropsync,
Google or todo.txt. All product names mentioned belong to their owners.*

---

## Português

Todas as suas tarefas ficam em **um único arquivo de texto**, `ToDo.n.md`, uma tarefa por linha,
no formato [todo.txt](https://github.com/todotxt/todo.txt). Três apps leem e gravam o mesmo arquivo:

| App | O que é |
|---|---|
| [**desktop**](desktop/) — `todo-ver` | App gráfico (Python + Qt/PySide6): cartões de tarefas, calendário, timeline, filtro, autocompletar de tags. |
| [**tui**](tui/) — `todov` | App de terminal (Go + Bubble Tea): a mesma lista, calendário e timeline, tudo pelo teclado. |
| [**android**](android/) — *ToDo.v* | App Android (Kotlin + Jetpack Compose): o mesmo arquivo no celular, com sincronização opcional com o Google Agenda. |

A interface fica em português do Brasil ou em inglês, conforme o idioma do sistema
(para forçar um deles: `TODOV_IDIOMA=pt` ou `TODOV_IDIOMA=en`; no Android, segue o idioma do
celular ou o escolhido para o app em *Configurações › Sistema › Idiomas › Idiomas dos apps*).

![ToDo.v](docs/screenshots/pt/capa.png)

### ✨ Recursos

- **Texto puro, sem prisão**: o `ToDo.n.md` é um arquivo todo.txt comum; abre em qualquer editor.
- **Prioridades coloridas** — `(A)` vermelho, `(B)` laranja, `(C)` amarelo, `(D)` verde, `(E)` azul… `(T)` roxo.
- **Vencimentos e períodos** — `due:2026-12-18` define a data; `until:2026-12-23` transforma em
  período (uma viagem, um curso...), mostrado em todos os dias do intervalo.
- **Projetos e contextos** — `+trabalho`, `@telefone`, com autocompletar.
- **Calendário** — dias com tarefas pendentes em verde, períodos em lilás, `@pessoal` em rosa,
  concluídas em cinza; toque/clique num dia para ver as tarefas.
- **Timeline** — tarefas agrupadas por mês e dia. Filtre por qualquer palavra, `check` (feitas),
  `!check` (pendentes) ou `!palavra` (oculta as linhas que contêm *palavra*).
- **Timelines em Markdown para o Obsidian** — ao fechar (desktop/terminal) ou a cada alteração
  (Android), os apps gravam `Timelinep.md` (pendentes) e `Timelinec.md` (todas) ao lado do
  `ToDo.n.md`, como notas prontas para ler no Obsidian.
- **Backup automático** — a cada abertura, uma cópia vai para `.backup/`.
- **Seguro com sincronização** — a gravação é atômica e, se o arquivo mudou em outro aparelho com o
  app aberto, as alterações são **mescladas linha a linha** em vez de sobrescritas.
- **Android + Google Agenda** (opcional) — tarefas pendentes com `due:` viram eventos numa agenda
  chamada "ToDo.v"; eventos com `#todo` ou `+todo` na agenda principal viram tarefas `+cal`.

### 🗂️ Como eu uso: Obsidian + Dropbox + Dropsync

```
Dropbox/
└── Cofre do Obsidian/
    └── ToDo.n/
        ├── ToDo.n.md        ← as tarefas (todo.txt)
        ├── Timelinep.md     ← pendentes por mês (gerado)
        ├── Timelinec.md     ← todas por mês (gerado)
        └── .backup/         ← backups automáticos
```

1. A pasta `ToDo.n` fica **dentro do meu cofre do [Obsidian](https://obsidian.md)**, então as tarefas e
   as duas timelines aparecem como notas no Obsidian, no PC e no celular.
2. No PC, o cofre fica dentro da pasta do **Dropbox**. O `todo-ver` e o `todov` abrem
   `ToDo.n/ToDo.n.md` direto de lá.
3. No Android, o **[Dropsync](https://play.google.com/store/apps/details?id=com.ttxapps.dropsync)**
   mantém a mesma pasta sincronizada com o Dropbox, e o app ToDo.v aponta para ela (na primeira
   execução, *Selecionar pasta*). Qualquer app que sincronize uma pasta de verdade também serve
   (Syncthing, FolderSync...) — os apps oficiais do Dropbox e do Google Drive não servem, porque não
   mostram pastas para outros apps.
4. Edite onde quiser: no PC (gráfico ou terminal), no celular ou até direto no Obsidian. Tudo vai
   parar no mesmo `ToDo.n.md`.

### 📥 Instalação

**Linux (desktop + terminal)** — um script, só para o seu usuário (sem `sudo`), em `~/.local`:

```sh
git clone https://github.com/alexandreafz/ToDo.v.git
cd ToDo.v
./instalar.sh              # os dois apps
./instalar.sh desktop      # só o app gráfico (todo-ver)
./instalar.sh tui          # só o app de terminal (todov)
./instalar.sh --desinstalar   # desinstalar (suas tarefas não são tocadas)
```

Requisitos: **Python 3.9+** com `venv` (o script instala o PySide6 num ambiente virtual próprio)
para o app gráfico, e **Go 1.23+** para o app de terminal.
No Debian/Ubuntu: `sudo apt install python3-venv golang-go`.

**Android 8.0+** — baixe o `ToDo.v-<versão>.apk` na [**última versão**][release] e abra no celular
(permita instalar de fontes desconhecidas), ou compile a pasta [`android/`](android/) no Android Studio.

> [!NOTE]
> Testado no **Debian 13** (KDE Plasma 6) e no Android. Em outras distribuições e celulares
> deve funcionar, mas não foi testado.

### ▶️ Execução

Os dois apps do PC procuram o arquivo de tarefas nesta ordem:

1. o caminho passado na linha de comando;
2. a variável de ambiente `TODOV_FILE`;
3. `~/ToDo.n/ToDo.n.md` (padrão).

A pasta desse arquivo também recebe a `.backup/`, o `Timelinep.md` e o `Timelinec.md`.
Se o arquivo ainda não existir, ele é criado com a sua primeira tarefa.

```sh
todo-ver                                           # app gráfico, arquivo padrão
todo-ver ~/Dropbox/Obsidian/ToDo.n/ToDo.n.md       # app gráfico, outro arquivo
todov -f ~/Dropbox/Obsidian/ToDo.n/ToDo.n.md       # app de terminal
export TODOV_FILE=~/Dropbox/Obsidian/ToDo.n/ToDo.n.md   # defina uma vez no ~/.bashrc
TODOV_IDIOMA=pt todov                              # força português
```

Sem instalar: `python3 desktop/todo_ver.py` (com o PySide6 instalado) ou
`cd tui && go run . -f /caminho/ToDo.n.md`. Há um arquivo de exemplo em [`exemplo/ToDo.n.md`](exemplo/ToDo.n.md).

### 📝 Formato das tarefas

```
(A) 2026-11-20 Entregar relatório trimestral +trabalho @computador due:2026-12-02
(B) 2026-11-28 Férias na praia +viagem due:2026-12-18 until:2026-12-23
x 2026-11-28 (A) 2026-11-20 Renovar passaporte @rua due:2026-11-27
```

`(A)` prioridade · `2026-11-20` data de criação · `+trabalho` projeto · `@computador` contexto ·
`due:` vencimento · `until:` fim de um período · `x 2026-11-28` concluída nessa data.

### ⌨️ Atalhos

| Desktop (`todo-ver`) | Terminal (`todov`) | Ação |
|---|---|---|
| Ctrl+N | `n` | Nova tarefa |
| clique duplo | `enter` / `e` | Editar tarefa |
| Ctrl+Enter | `enter` | Salvar edição |
| Ctrl+D | `ctrl+d` | Inserir a data de hoje |
| caixa de seleção | `espaço` / `x` | Concluir / reabrir |
| ✖ | `d` / `del` | Excluir |
| Ctrl+F | `/` | Filtrar |
| Ctrl+J | `v` | Mostrar/ocultar concluídas |
| Ctrl+K | `c` | Calendário |
| Ctrl+L | `t` | Timeline |
| Ctrl+R | `r` | Recarregar o arquivo |
| Ctrl+H | `?` | Ajuda, versão, licença e links |
| fechar a janela | `q` | Sair (grava as Timelines) |

### 📸 Capturas de tela

*Todas as capturas usam tarefas fictícias.*

**Desktop** — lista, nova tarefa, filtro, calendário, timeline e ajuda

| | | |
|---|---|---|
| ![](docs/screenshots/pt/desktop-lista.png) | ![](docs/screenshots/pt/desktop-nova-tarefa.png) | ![](docs/screenshots/pt/desktop-filtro.png) |
| ![](docs/screenshots/pt/desktop-calendario.png) | ![](docs/screenshots/pt/desktop-timeline.png) | ![](docs/screenshots/pt/desktop-ajuda.png) |

**Terminal** — lista, calendário, timeline e ajuda

| | |
|---|---|
| ![](docs/screenshots/pt/tui-lista.png) | ![](docs/screenshots/pt/tui-calendario.png) |
| ![](docs/screenshots/pt/tui-timeline.png) | ![](docs/screenshots/pt/tui-ajuda.png) |

**Android** — lista, nova tarefa, calendário, timeline, menu, ajuda (por tópicos) e Sobre

| | | |
|---|---|---|
| ![](docs/screenshots/pt/android-lista.png) | ![](docs/screenshots/pt/android-nova-tarefa.png) | ![](docs/screenshots/pt/android-calendario.png) |
| ![](docs/screenshots/pt/android-timeline.png) | ![](docs/screenshots/pt/android-menu.png) | ![](docs/screenshots/pt/android-ajuda.png) |
| ![](docs/screenshots/pt/android-ajuda-2.png) | ![](docs/screenshots/pt/android-sobre.png) | |

### ☕ Apoie o projeto

Se o ToDo.v te ajudou, considere me pagar um café:

<a href="https://buymeacoffee.com/alexandreafz"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Me pague um café" height="60" width="217"></a>

### Autor e licença

Feito por **Alexandre Ferreira** — <https://github.com/alexandreafz/alexandreafz>.
Página do projeto: <https://github.com/alexandreafz/ToDo.v>.
Distribuído sob a [Licença MIT](LICENSE). Cada app mostra a versão, a licença e esses links:
na janela de ajuda (desktop: Ctrl+H; terminal: `?`) e em *Menu ⋮ › Sobre* no Android.

*O ToDo.v é um projeto independente, sem vínculo com o Obsidian, o Dropbox, o Dropsync, o Google ou o
todo.txt nem endossado por eles. Os nomes de produtos citados pertencem aos seus donos.*

[release]: https://github.com/alexandreafz/ToDo.v/releases/latest
