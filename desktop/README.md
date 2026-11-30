# ToDo.v — desktop (`todo-ver`)

[English](#english) · [Português](#português)

![ToDo.v desktop](../docs/screenshots/en/desktop-list.png)

## English

Graphical app in Python + Qt (PySide6). One file: [`todo_ver.py`](todo_ver.py).

```sh
../instalar.sh desktop                 # installs into ~/.local (command: todo-ver)
# or, without installing:
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
.venv/bin/python todo_ver.py [/path/ToDo.n.md]
```

- Task file: first argument, `$TODOV_FILE` or `~/ToDo.n/ToDo.n.md`.
- Language: system language, or `TODOV_IDIOMA=en` / `TODOV_IDIOMA=pt`.
- Every 2 seconds it checks whether the file was changed by the sync (Dropbox, Dropsync...) and
  merges the changes; it writes `Timelinep.md` and `Timelinec.md` when the window closes.

See the [main README](../README.md) for features and shortcuts.

## Português

App gráfico em Python + Qt (PySide6). Um único arquivo: [`todo_ver.py`](todo_ver.py).

```sh
../instalar.sh desktop                 # instala em ~/.local (comando: todo-ver)
# ou, sem instalar:
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
.venv/bin/python todo_ver.py [/caminho/ToDo.n.md]
```

- Arquivo de tarefas: primeiro argumento, `$TODOV_FILE` ou `~/ToDo.n/ToDo.n.md`.
- Idioma: o do sistema, ou `TODOV_IDIOMA=pt` / `TODOV_IDIOMA=en`.
- A cada 2 segundos verifica se a sincronização (Dropbox, Dropsync...) alterou o arquivo e mescla
  as alterações; grava `Timelinep.md` e `Timelinec.md` ao fechar a janela.

Veja o [README principal](../README.md#português) para recursos e atalhos.
