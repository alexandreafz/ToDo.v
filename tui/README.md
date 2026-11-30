# ToDo.v — terminal (`todov`)

[English](#english) · [Português](#português)

![ToDo.v terminal](../docs/screenshots/en/tui-list.png)

## English

Terminal app in Go, built with [Bubble Tea](https://github.com/charmbracelet/bubbletea) and
[Lip Gloss](https://github.com/charmbracelet/lipgloss). Needs Go 1.23+.

```sh
../instalar.sh tui                     # builds into ~/.local/bin/todov
# or:
go build -o todov . && ./todov -f /path/ToDo.n.md
```

- Task file: `-f`, `$TODOV_FILE` or `~/ToDo.n/ToDo.n.md`.
- Language: system language, or `TODOV_IDIOMA=en` / `TODOV_IDIOMA=pt`.
- Adapts to light and dark terminals; vim keys (`j` `k` `g` `G`) work in the list.
- Press `?` inside the app for all shortcuts. On exit (`q`) it writes `Timelinep.md` and `Timelinec.md`.

## Português

App de terminal em Go, feito com [Bubble Tea](https://github.com/charmbracelet/bubbletea) e
[Lip Gloss](https://github.com/charmbracelet/lipgloss). Requer Go 1.23+.

```sh
../instalar.sh tui                     # compila em ~/.local/bin/todov
# ou:
go build -o todov . && ./todov -f /caminho/ToDo.n.md
```

- Arquivo de tarefas: `-f`, `$TODOV_FILE` ou `~/ToDo.n/ToDo.n.md`.
- Idioma: o do sistema, ou `TODOV_IDIOMA=pt` / `TODOV_IDIOMA=en`.
- Se adapta a terminais claros e escuros; teclas do vim (`j` `k` `g` `G`) funcionam na lista.
- Aperte `?` dentro do app para ver todos os atalhos. Ao sair (`q`), grava `Timelinep.md` e `Timelinec.md`.
