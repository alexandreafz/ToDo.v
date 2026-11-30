#!/usr/bin/env bash
#
# instalar.sh - instala o ToDo.v para o seu usuário (sem sudo)
#               installs ToDo.v for your user (no sudo needed)
#
# Uso / Usage:
#   ./instalar.sh                  instala os dois / installs both (desktop + tui)
#   ./instalar.sh desktop          só o app gráfico / only the graphical app (todo-ver)
#   ./instalar.sh tui              só o app de terminal / only the terminal app (todov)
#   ./instalar.sh --desinstalar    remove o que foi instalado / uninstalls
#   PREFIX=/outro/lugar ./instalar.sh   outro prefixo (padrão ~/.local) / other prefix
#
# O app Android não é instalado por aqui: baixe o .apk na página de versões
# (releases) ou compile com Android Studio — veja o README.
# The Android app is not installed by this script: download the .apk from the
# releases page or build it with Android Studio — see the README.

set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PREFIX="${PREFIX:-$HOME/.local}"
BIN="${PREFIX}/bin"
SHARE="${PREFIX}/share"
APPDIR="${SHARE}/todo-ver"

desinstalar() {
    echo "-- Removendo / Removing ToDo.v de / from ${PREFIX}"
    rm -rf -- "${APPDIR}"
    rm -f -- "${BIN}/todo-ver" "${BIN}/todov" \
        "${SHARE}/applications/todo-ver.desktop" \
        "${SHARE}/icons/hicolor/scalable/apps/todo-ver.svg"
    echo "Pronto. Suas tarefas (ToDo.n.md) não foram tocadas. / Done. Your tasks (ToDo.n.md) were not touched."
    exit 0
}

instalar_desktop() {
    command -v python3 > /dev/null || {
        echo "Falta o Python 3 / Python 3 is missing (Debian/Ubuntu: sudo apt install python3 python3-venv)"
        exit 1
    }
    echo "-- Instalando / Installing todo-ver (desktop) em / into ${APPDIR}"
    mkdir -p "${APPDIR}" "${BIN}" "${SHARE}/applications" "${SHARE}/icons/hicolor/scalable/apps"
    if [[ ! -x "${APPDIR}/venv/bin/python" ]]; then
        python3 -m venv "${APPDIR}/venv" || {
            echo "Não foi possível criar o ambiente virtual / Could not create the virtual environment"
            echo "  Debian/Ubuntu: sudo apt install python3-venv"
            exit 1
        }
    fi
    "${APPDIR}/venv/bin/pip" install -q --upgrade pip
    "${APPDIR}/venv/bin/pip" install -q -r "${RAIZ}/desktop/requirements.txt"
    install -m 644 "${RAIZ}/desktop/todo_ver.py" "${APPDIR}/todo_ver.py"
    install -m 644 "${RAIZ}/desktop/korg-todo.svg" "${APPDIR}/korg-todo.svg"
    install -m 644 "${RAIZ}/desktop/korg-todo.svg" "${SHARE}/icons/hicolor/scalable/apps/todo-ver.svg"
    cat > "${BIN}/todo-ver" << LAUNCHER
#!/bin/sh
# ToDo.v (desktop) - arquivo de tarefas / task file: \$1, \$TODOV_FILE ou / or ~/ToDo.n/ToDo.n.md
exec "${APPDIR}/venv/bin/python" "${APPDIR}/todo_ver.py" "\$@"
LAUNCHER
    chmod 755 "${BIN}/todo-ver"
    sed "s|^Exec=.*|Exec=${BIN}/todo-ver|" "${RAIZ}/desktop/todo-ver.desktop" \
        > "${SHARE}/applications/todo-ver.desktop"
    command -v update-desktop-database > /dev/null && update-desktop-database -q "${SHARE}/applications" 2> /dev/null || true
}

instalar_tui() {
    command -v go > /dev/null || {
        echo "Falta o Go >= 1.23 / Go >= 1.23 is missing: https://go.dev/dl/"
        echo "  Debian 13 / Ubuntu 25.04+: sudo apt install golang-go"
        exit 1
    }
    echo "-- Compilando / Building todov (tui) em / into ${BIN}"
    mkdir -p "${BIN}"
    (cd "${RAIZ}/tui" && go build -buildvcs=false -trimpath -ldflags "-s -w" -o "${BIN}/todov" .)
}

[[ "${1:-}" == "--desinstalar" || "${1:-}" == "--uninstall" ]] && desinstalar

ALVOS=("$@")
[[ ${#ALVOS[@]} -gt 0 ]] || ALVOS=(desktop tui)
for a in "${ALVOS[@]}"; do
    case "$a" in
        desktop) instalar_desktop ;;
        tui) instalar_tui ;;
        *) echo "Opção desconhecida / unknown option: $a (use desktop, tui ou / or --desinstalar)"; exit 1 ;;
    esac
done

cat << FIM

Pronto! / Done!
  todo-ver   -> app gráfico / graphical app (também no menu / also in the app menu)
  todov      -> app de terminal / terminal app
Arquivo de tarefas / task file: ~/ToDo.n/ToDo.n.md
  (outro / other: todo-ver /caminho/ToDo.n.md · todov -f /caminho/ToDo.n.md · ou / or TODOV_FILE=...)
Para remover / To remove: ./instalar.sh --desinstalar
FIM
case ":$PATH:" in *":${BIN}:"*) ;; *) echo "Aviso / Note: adicione / add ${BIN} ao / to PATH." ;; esac
