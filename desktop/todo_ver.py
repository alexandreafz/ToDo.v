import sys, os, re, shutil
import html
from datetime import datetime
from pathlib import Path

from PySide6.QtWidgets import (
    QApplication, QMainWindow, QWidget, QVBoxLayout, QHBoxLayout,
    QCheckBox, QLabel, QFrame, QScrollArea, QPushButton, QLineEdit,
    QMessageBox, QCalendarWidget, QTextEdit, QDialog, QCompleter
)

from PySide6.QtGui import (
    QShortcut, QKeySequence, QIcon, QColor,
    QTextCharFormat, QFont
)

from PySide6.QtCore import (
    Qt, Signal, QDate, QEvent, QStringListModel, QTimer, QLocale
)


VERSAO = "1.1.0"

AUTHOR_URL = "https://github.com/alexandreafz/alexandreafz"
REPO_URL = "https://github.com/alexandreafz/ToDo.v"
LICENSE_URL = "https://github.com/alexandreafz/ToDo.v/blob/main/LICENSE"


# ---------- Idioma / Language ----------
# Português ou inglês, conforme o idioma do sistema.
# Para forçar um deles: TODOV_IDIOMA=pt ou TODOV_IDIOMA=en
# Portuguese or English, following the system language.
# To force one: TODOV_IDIOMA=pt or TODOV_IDIOMA=en

def detect_language():
    forced = os.environ.get("TODOV_IDIOMA", "").strip().lower()
    if forced in ("pt", "en"):
        return forced
    for var in ("LANGUAGE", "LC_ALL", "LC_MESSAGES", "LANG"):
        value = os.environ.get(var, "")
        if value:
            return "pt" if value.lower().startswith("pt") else "en"
    return "en"


LANG = detect_language()

EN = {
    "Timeline de Tarefas": "Task Timeline",
    "Filtrar... (use 'check' p/ feitas, '!check' p/ pendentes)":
        "Filter... (use 'check' for done, '!check' for pending)",
    "Fechar": "Close",
    "Nenhuma tarefa correspondente encontrada.": "No matching tasks found.",
    "Calendário de Tarefas": "Task Calendar",
    "<b>Tarefas do dia selecionado:</b>": "<b>Tasks for the selected day:</b>",
    "Nenhuma tarefa para este dia.": "No tasks for this day.",
    "Vencimento:": "Due:",
    "Até:": "Until:",
    "Criado em:": "Created on:",
    "Confirmar": "Confirm",
    "Excluir esta tarefa?": "Delete this task?",
    "Sim": "Yes",
    "Não": "No",
    "O arquivo foi alterado em outro aparelho; as alterações foram mescladas":
        "The file was changed on another device; the changes were merged",
    "Erro ao criar backup:": "Error creating backup:",
    "Nova tarefa... Ctrl+N": "New task... Ctrl+N",
    "Filtrar... Ctrl+F": "Filter... Ctrl+F",
    "Ajuda": "Help",
    "Atalhos:": "Shortcuts:",
    "Ctrl+N: Nova": "Ctrl+N: New",
    "Ctrl+Enter: Salvar edição": "Ctrl+Enter: Save edit",
    "Ctrl+D: Inserir data": "Ctrl+D: Insert date",
    "Ctrl+F: Buscar": "Ctrl+F: Search",
    "Ctrl+K: Calendário": "Ctrl+K: Calendar",
    "Ctrl+R: Recarregar": "Ctrl+R: Reload",
    "Ctrl+J: Concluídas": "Ctrl+J: Completed",
    "Ctrl+H: Ajuda": "Ctrl+H: Help",
    "Versão:": "Version:",
    "Sobre": "About",
    "Licença:": "License:",
    "Código-fonte:": "Source code:",
    "# Timeline de Tarefas Pendentes": "# Pending Tasks Timeline",
    "*Apenas tarefas não concluídas*": "*Only tasks not yet completed*",
    "# Timeline de Tarefas": "# Task Timeline",
    "*Inclui tarefas pendentes e concluídas*": "*Includes pending and completed tasks*",
    "Sem data": "No date",
    "vencimento:": "due:",
    "Erro ao gerar Timelines:": "Error generating Timelines:",
}

MONTHS = {
    "pt": ["Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho", "Julho",
           "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"],
    "en": ["January", "February", "March", "April", "May", "June", "July",
           "August", "September", "October", "November", "December"],
}


def tr(text):
    """Traduz um texto em português para o idioma atual / Translates to the current language."""
    if LANG == "pt":
        return text
    return EN.get(text, text)


def month_names():
    return {i + 1: name for i, name in enumerate(MONTHS[LANG])}


def resolve_file_path():
    """
    Arquivo de tarefas, nesta ordem de prioridade:
      1. primeiro argumento da linha de comando: python todo_ver.py /caminho/ToDo.n.md
      2. variável de ambiente TODOV_FILE
      3. padrão: ~/ToDo.n/ToDo.n.md
    Backups e Timelines ficam na mesma pasta do arquivo.
    """

    if len(sys.argv) > 1 and not sys.argv[1].startswith("-"):
        path = sys.argv[1]
    else:
        path = os.environ.get(
            "TODOV_FILE",
            os.path.join("~", "ToDo.n", "ToDo.n.md")
        )

    return os.path.abspath(os.path.expanduser(path))


FILE_PATH = resolve_file_path()
DATA_DIR = os.path.dirname(FILE_PATH)
BACKUP_DIR = os.path.join(DATA_DIR, ".backup")
TIMELINEP_PATH = os.path.join(DATA_DIR, "Timelinep.md")
TIMELINEC_PATH = os.path.join(DATA_DIR, "Timelinec.md")

COLOR_APP_BG = "#DCDCDC"
COLOR_EDIT_BG = "#e5e5e5"
COLOR_CARD_ACTIVE = "#EAEAEA"
COLOR_CARD_DONE = "#D3D3D3"
COLOR_FILTER_BG = "#e5e5e5"
COLOR_CHECKBOX_BORDER = "#555555"
COLOR_TEXT_PRIMARY = "#2C3E50"
COLOR_TEXT_TAGS = "#7F8C8D"
COLOR_VENCIMENTO = "#2980B9"

# De quanto em quanto tempo (ms) verificar se a sincronização alterou o arquivo
FILE_CHECK_INTERVAL_MS = 2000


def merge_tasks(base, mine, theirs):
    """
    Mesclagem de três vias, linha a linha (cada tarefa é uma linha).

    base: o arquivo da última vez que o lemos/gravamos;
    mine: a lista atual do app (base + alterações feitas aqui);
    theirs: o arquivo agora (base + alterações vindas da sincronização).

    Aplica sobre theirs as linhas que removemos e as que acrescentamos desde base.
    Editar uma tarefa = remover a linha antiga e acrescentar a nova. Nada se perde:
    se os dois lados editaram a mesma tarefa de formas diferentes, ficam as duas versões.
    """

    removed = list(base)
    for line in mine:
        if line in removed:
            removed.remove(line)

    added = list(mine)
    for line in base:
        if line in added:
            added.remove(line)

    result = list(theirs)
    for line in removed:
        if line in result:
            result.remove(line)

    # Se o outro lado já fez a mesma alteração, não duplica
    for line in added:
        if line not in result:
            result.append(line)

    return result


def read_task_lines(path):
    """Linhas não vazias do arquivo, ou None se ele não existir."""

    try:
        with open(path, "r", encoding="utf-8") as f:
            return [l.strip() for l in f.readlines() if l.strip()]
    except FileNotFoundError:
        return None


def write_if_changed(path, content):
    """
    Grava só se o conteúdo mudou (evita uploads e conflitos à toa) e de forma atômica:
    escreve num temporário e o renomeia por cima, para o Dropbox nunca enviar um
    arquivo pela metade. Nomes "~*.tmp" são ignorados pelo Dropbox.
    """

    try:
        with open(path, "r", encoding="utf-8") as f:
            if f.read() == content:
                return
    except FileNotFoundError:
        pass

    tmp_path = os.path.join(
        os.path.dirname(path),
        f"~{os.path.basename(path)}.tmp"
    )

    with open(tmp_path, "w", encoding="utf-8") as f:
        f.write(content)

    os.replace(tmp_path, path)


def file_signature(path):

    try:
        st = os.stat(path)
        return (st.st_mtime_ns, st.st_size)
    except OSError:
        return None


PRIORITY_COLORS = {
    'A': "#E74C3C",
    'B': "#E67E22",
    'C': "#F1C40F",
    'D': "#2ECC71",
    'E': "#3498DB",
    'F': "#91addb",
    'G': "#c5c5db",
    'H': "#d7d4db",
    'T': "#9B59B6"
}


class TagLineEdit(QLineEdit):

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        self._completer = None

    def setCompleter(self, completer):

        if self._completer:
            self._completer.activated.disconnect()

        self._completer = completer

        if not self._completer:
            return

        self._completer.setWidget(self)
        self._completer.setCompletionMode(QCompleter.PopupCompletion)
        self._completer.activated.connect(self.insert_completion)

    def insert_completion(self, completion):

        if self._completer.widget() != self:
            return

        tc = self.text()
        extra = completion[len(self._completer.completionPrefix()):]
        self.setText(tc + extra)

    def keyPressEvent(self, event):

        if self._completer and self._completer.popup().isVisible():

            if event.key() in (
                Qt.Key_Enter,
                Qt.Key_Return,
                Qt.Key_Escape,
                Qt.Key_Tab,
                Qt.Key_Backtab
            ):
                event.ignore()
                return

        super().keyPressEvent(event)

        if not self._completer:
            return

        text = self.text()
        current_word = text.split()[-1] if text.strip() else ""

        if current_word.startswith(('@', '+')):

            self._completer.setCompletionPrefix(current_word)

            popup = self._completer.popup()

            popup.setCurrentIndex(
                self._completer.completionModel().index(0, 0)
            )

            cr = self.cursorRect()

            cr.setWidth(
                self._completer.popup().sizeHintForColumn(0)
                + self._completer.popup().verticalScrollBar().sizeHint().width()
            )

            self._completer.complete(cr)

        else:
            self._completer.popup().hide()


class TimelineDialog(QDialog):

    def __init__(self, tasks, parent=None):

        super().__init__(parent)

        self.setWindowTitle(tr("Timeline de Tarefas"))
        self.setMinimumSize(600, 600)
        self.all_tasks = tasks

        layout = QVBoxLayout(self)

        self.search_bar = QLineEdit()

        self.search_bar.setPlaceholderText(
            tr("Filtrar... (use 'check' p/ feitas, '!check' p/ pendentes)")
        )

        self.search_bar.setStyleSheet(
            f"padding: 8px; "
            f"border: 1px solid #AAA; "
            f"background-color: {COLOR_FILTER_BG}; "
            f"color: #2C3E50; "
        )

        self.search_bar.setText("!check")
        self.search_bar.textChanged.connect(self.update_timeline)
        layout.addWidget(self.search_bar)

        self.display = QTextEdit()
        self.display.setReadOnly(True)

        self.display.setStyleSheet(
            f"background-color: {COLOR_EDIT_BG}; "
            f"color: #2C3E50; "
            f"font-family: 'Hack', monospace; "
            f"font-size: 13px; "
            f"border: 1px solid #CCC; "
            f"padding: 10px; "
        )

        layout.addWidget(self.display)

        self.update_timeline()

        btn_fechar = QPushButton(tr("Fechar"))
        btn_fechar.clicked.connect(self.accept)
        layout.addWidget(btn_fechar)

    def update_timeline(self):

        f_text = self.search_bar.text().lower().strip()
        timeline_data = {}

        meses_nomes = month_names()

        for line in self.all_tasks:

            is_completed = line.startswith("x ")

            if f_text == "check" and not is_completed:
                continue

            if f_text == "!check" and is_completed:
                continue

            if f_text and f_text not in ("check", "!check"):

                if f_text.startswith("!"):

                    negation_term = f_text[1:]

                    if (
                        negation_term
                        and negation_term in line.lower()
                    ):
                        continue

                elif f_text not in line.lower():
                    continue

            due_match = re.search(
                r'due:(\d{4}-\d{2}-\d{2})',
                line
            )

            if due_match:

                date_str = due_match.group(1)

                dt_obj = datetime.strptime(
                    date_str,
                    "%Y-%m-%d"
                )

                month_key = (
                    dt_obj.year,
                    dt_obj.month
                )

                if month_key not in timeline_data:
                    timeline_data[month_key] = {}

                if date_str not in timeline_data[month_key]:
                    timeline_data[month_key][date_str] = []

                timeline_data[month_key][date_str].append(
                    line.strip()
                )

        # IMPORTANTE:
        # Não usamos "html" como nome da variável, pois "html"
        # é também o módulo importado acima.
        timeline_html = ""

        for year, month in sorted(timeline_data.keys()):

            timeline_html += (
                f"<h2 style='"
                f"color: #2C3E50; "
                f"background-color: #BDC3C7; "
                f"padding: 5px; "
                f"border-radius: 3px;'>"
                f"{meses_nomes[month]} {year}"
                f"</h2>"
            )

            month_days = timeline_data[(year, month)]

            for date_str in sorted(month_days.keys()):

                dt_display = datetime.strptime(
                    date_str,
                    "%Y-%m-%d"
                ).strftime("%d/%m")

                timeline_html += (
                    f"<h4 style='"
                    f"color: {COLOR_VENCIMENTO}; "
                    f"margin-left: 10px; "
                    f"margin-bottom: 2px;'>"
                    f"● {dt_display}"
                    f"</h4>"
                )

                for task in month_days[date_str]:

                    clean_task = task.replace(
                        f"due:{date_str}",
                        ""
                    ).strip()

                    # Remove until: da descrição da Timeline.
                    clean_task = re.sub(
                        r'\buntil:\d{4}-\d{2}-\d{2}\b',
                        '',
                        clean_task
                    ).strip()

                    clean_task = re.sub(
                        r'^\([A-Z]\)\s*',
                        '',
                        clean_task
                    )

                    clean_task = re.sub(
                        r'^\d{4}-\d{2}-\d{2}\s*',
                        '',
                        clean_task
                    )

                    if clean_task.startswith("x "):

                        timeline_html += (
                            f"<p style='"
                            f"color: #888; "
                            f"text-decoration: line-through; "
                            f"margin-left: 30px; "
                            f"margin-top: 0px;'>"
                            f"{html.escape(clean_task[2:])}"
                            f"</p>"
                        )

                    else:

                        timeline_html += (
                            f"<p style='"
                            f"margin-left: 30px; "
                            f"margin-top: 0px;'>"
                            f"{html.escape(clean_task)}"
                            f"</p>"
                        )

        if not timeline_html:

            timeline_html = (
                "<p align='center'>"
                + tr("Nenhuma tarefa correspondente encontrada.") +
                "</p>"
            )

        self.display.setHtml(timeline_html)


class CalendarDialog(QDialog):

    def __init__(self, tasks, parent=None):

        super().__init__(parent)

        self.setWindowTitle(tr("Calendário de Tarefas"))
        self.setMinimumSize(500, 550)
        self.tasks = tasks

        layout = QVBoxLayout(self)

        self.calendar = QCalendarWidget()
        self.calendar.setGridVisible(True)
        self.calendar.selectionChanged.connect(
            self.update_task_list
        )

        layout.addWidget(self.calendar)

        layout.addWidget(
            QLabel(tr("<b>Tarefas do dia selecionado:</b>"))
        )

        self.task_display = QTextEdit()
        self.task_display.setReadOnly(True)

        self.task_display.setStyleSheet(
            f"background-color: {COLOR_EDIT_BG}; "
            f"color: #2C3E50; "
            f"font-family: 'Hack', monospace; "
            f"font-size: 12px; "
            f"border: 1px solid #CCC; "
        )

        layout.addWidget(self.task_display)

        self.setup_calendar_formats()
        self.update_task_list()

        btn_fechar = QPushButton(tr("Fechar"))
        btn_fechar.clicked.connect(self.accept)
        layout.addWidget(btn_fechar)

    def setup_calendar_formats(self):

        fmt_concluida = QTextCharFormat()
        fmt_concluida.setBackground(
            QColor("#dadada")
        )

        fmt_pendente_comum = QTextCharFormat()
        fmt_pendente_comum.setBackground(
            QColor("#c8e6c9")
        )
        fmt_pendente_comum.setFontWeight(
            QFont.Bold
        )

        fmt_pendente_pessoal = QTextCharFormat()
        fmt_pendente_pessoal.setBackground(
            QColor("#ffd6dc")
        )
        fmt_pendente_pessoal.setFontWeight(
            QFont.Bold
        )

        # Lilás/roxo claro para períodos com until:
        fmt_periodo = QTextCharFormat()
        fmt_periodo.setBackground(
            QColor("#E6D5F7")
        )
        fmt_periodo.setFontWeight(
            QFont.Bold
        )

        date_status = {}

        for line in self.tasks:

            due_match = re.search(
                r'due:(\d{4}-\d{2}-\d{2})',
                line
            )

            if not due_match:
                continue

            until_match = re.search(
                r'until:(\d{4}-\d{2}-\d{2})',
                line
            )

            start_date = QDate.fromString(
                due_match.group(1),
                "yyyy-MM-dd"
            )

            end_date = (
                QDate.fromString(
                    until_match.group(1),
                    "yyyy-MM-dd"
                )
                if until_match
                else start_date
            )

            if not start_date.isValid():
                continue

            if (
                not end_date.isValid()
                or end_date < start_date
            ):
                end_date = start_date

            is_completed = line.startswith("x ")
            is_pessoal = "@pessoal" in line

            d = start_date

            while d <= end_date:

                date_str = d.toString(
                    "yyyy-MM-dd"
                )

                if date_str not in date_status:

                    date_status[date_str] = {
                        "periodo": False,
                        "pessoal": False,
                        "comum": False,
                        "concluida": False
                    }

                if is_completed:

                    # Tarefa concluída "domina" todo o
                    # intervalo (due: até until:), não
                    # apenas o dia do due:.
                    date_status[
                        date_str
                    ]["concluida"] = True

                else:

                    if until_match:

                        date_status[
                            date_str
                        ]["periodo"] = True

                    # A tarefa real no due: tem prioridade
                    # sobre a cor lilás do período.
                    if d == start_date:

                        if is_pessoal:

                            date_status[
                                date_str
                            ]["pessoal"] = True

                        else:

                            date_status[
                                date_str
                            ]["comum"] = True

                d = d.addDays(1)

        for date_str, status in date_status.items():

            qd = QDate.fromString(
                date_str,
                "yyyy-MM-dd"
            )

            if not qd.isValid():
                continue

            if status["pessoal"]:

                self.calendar.setDateTextFormat(
                    qd,
                    fmt_pendente_pessoal
                )

            elif status["comum"]:

                self.calendar.setDateTextFormat(
                    qd,
                    fmt_pendente_comum
                )

            elif status["periodo"]:

                self.calendar.setDateTextFormat(
                    qd,
                    fmt_periodo
                )

            elif status["concluida"]:

                self.calendar.setDateTextFormat(
                    qd,
                    fmt_concluida
                )

    def update_task_list(self):

        selected_date = self.calendar.selectedDate()
        day_tasks = []

        for line in self.tasks:

            due_match = re.search(
                r'due:(\d{4}-\d{2}-\d{2})',
                line
            )

            if not due_match:
                continue

            until_match = re.search(
                r'until:(\d{4}-\d{2}-\d{2})',
                line
            )

            start_date = QDate.fromString(
                due_match.group(1),
                "yyyy-MM-dd"
            )

            end_date = (
                QDate.fromString(
                    until_match.group(1),
                    "yyyy-MM-dd"
                )
                if until_match
                else start_date
            )

            if not start_date.isValid():
                continue

            if (
                not end_date.isValid()
                or end_date < start_date
            ):
                end_date = start_date

            if (
                start_date
                <= selected_date
                <= end_date
            ):
                day_tasks.append(
                    line.strip()
                )

        self.task_display.setPlainText(
            "\n".join(day_tasks)
            if day_tasks
            else
            tr("Nenhuma tarefa para este dia.")
        )


class TaskWidget(QFrame):

    task_changed = Signal(str, str)
    task_deleted = Signal(str)

    def __init__(
        self,
        raw_line,
        parent=None
    ):

        super().__init__(parent)

        self.raw_line = raw_line
        self.original_line = raw_line

        self.parse_task(raw_line)
        self.init_ui()

    def parse_task(self, line):

        self.completed = line.startswith("x ")

        content = (
            re.sub(
                r'^x\s(\d{4}-\d{2}-\d{2}\s)?',
                '',
                line
            )
            if self.completed
            else line
        )

        prio_match = re.search(
            r'^\(([A-Z])\)',
            content
        )

        self.priority = (
            prio_match.group(1)
            if prio_match
            else None
        )

        date_create_match = re.search(
            r'(?<!due:)(\d{4}-\d{2}-\d{2})',
            content
        )

        self.creation_date = (
            date_create_match.group(1)
            if date_create_match
            else ""
        )

        display_text = content

        if self.priority:
            display_text = display_text.replace(
                f"({self.priority})",
                ""
            )

        if self.creation_date:
            display_text = display_text.replace(
                self.creation_date,
                "",
                1
            )

        raw_tags = re.findall(
            r'@[^\s]+|\+[^\s]+|'
            r'due:\d{4}-\d{2}-\d{2}|'
            r'until:\d{4}-\d{2}-\d{2}',
            display_text
        )

        self.display_tags = []

        for tag in raw_tags:

            if tag.startswith("due:"):

                date_part = tag.replace(
                    "due:",
                    ""
                )

                try:

                    dt = datetime.strptime(
                        date_part,
                        "%Y-%m-%d"
                    )

                    self.display_tags.append(
                        f'{tr("Vencimento:")} '
                        f'<span style="color: '
                        f'{COLOR_VENCIMENTO};">'
                        f' {dt.strftime("%d-%m-%Y")}'
                        f'</span>'
                    )

                except:

                    self.display_tags.append(tag)

            elif tag.startswith("until:"):

                date_part = tag.replace(
                    "until:",
                    ""
                )

                try:

                    dt = datetime.strptime(
                        date_part,
                        "%Y-%m-%d"
                    )

                    self.display_tags.append(
                        f'{tr("Até:")} '
                        f'<span style="color: '
                        f'{COLOR_VENCIMENTO};">'
                        f' {dt.strftime("%d-%m-%Y")}'
                        f'</span>'
                    )

                except:

                    self.display_tags.append(tag)

            else:

                self.display_tags.append(tag)

        for tag in raw_tags:
            display_text = display_text.replace(
                tag,
                ""
            )

        self.display_text = display_text.strip()

    def init_ui(self):

        self.setObjectName("TaskFrame")
        self.setCursor(Qt.PointingHandCursor)

        self.layout = QHBoxLayout(self)

        self.cb = QCheckBox()
        self.cb.setChecked(self.completed)
        self.cb.stateChanged.connect(
            self.on_checkbox_clicked
        )

        self.cb.setStyleSheet(
            f"QCheckBox::indicator {{ "
            f"border: 1px solid {COLOR_CHECKBOX_BORDER}; "
            f"background: white; "
            f"width: 14px; "
            f"height: 14px; "
            f"border-radius: 2px; "
            f"}} "
            f"QCheckBox::indicator:checked {{ "
            f"background-color: #2ECC71; "
            f"}} "
        )

        self.layout.addWidget(self.cb)

        if self.priority and not self.completed:

            self.prio_bar = QFrame()
            self.prio_bar.setFixedWidth(4)

            self.prio_bar.setStyleSheet(
                f"background: "
                f"{PRIORITY_COLORS.get(self.priority, '#ccc')}; "
            )

            self.layout.addWidget(
                self.prio_bar
            )

        self.text_stack = QWidget()

        self.stack_layout = QVBoxLayout(
            self.text_stack
        )

        self.stack_layout.setContentsMargins(
            0, 0, 0, 0
        )

        self.lbl = QLabel(
            self.display_text
        )

        self.lbl.setWordWrap(True)

        self.lbl_tags = QLabel(
            "   ".join(
                self.display_tags
            )
        )

        self.lbl_tags.setTextFormat(
            Qt.RichText
        )

        self.lbl_tags.setStyleSheet(
            f"color: {COLOR_TEXT_TAGS}; "
            f"font-size: 11px; "
            f"font-weight: bold; "
        )

        self.edit_field = QTextEdit()
        self.edit_field.setAcceptRichText(False)
        self.edit_field.setMinimumHeight(85)
        self.edit_field.setVisible(False)

        self.edit_field.setStyleSheet(
            f"background-color: {COLOR_EDIT_BG}; "
            f"border: 1px solid #999; "
            f"color: #2C3E50; "
            f"font-size: 13px; "
            f"padding: 5px; "
            f"border-radius: 3px; "
        )

        self.edit_field.installEventFilter(self)

        self.stack_layout.addWidget(self.lbl)
        self.stack_layout.addWidget(self.edit_field)
        self.stack_layout.addWidget(self.lbl_tags)

        self.layout.addWidget(
            self.text_stack,
            stretch=1
        )

        if self.creation_date:

            btn_info = QPushButton("★")
            btn_info.setFixedSize(18, 18)

            btn_info.setToolTip(
                f"{tr('Criado em:')} {self.creation_date}"
            )

            btn_info.setStyleSheet(
                "border: none; "
                "color: #999; "
                "font-size: 10px; "
                "background-color: transparent; "
                "border-radius: 9px; "
            )

            self.layout.addWidget(btn_info)

        self.btn_del = QPushButton("✖")
        self.btn_del.setFixedSize(18, 18)

        self.btn_del.setStyleSheet(
            f"border: none; "
            f"color: #999; "
            f"font-size: 14px; "
            f"background: transparent; "
        )

        self.btn_del.clicked.connect(
            self.request_delete
        )

        self.layout.addWidget(
            self.btn_del
        )

        self.update_style()

    def update_style(self):

        if self.completed:

            self.lbl.setStyleSheet(
                f"color: {COLOR_TEXT_TAGS}; "
            )

            self.setStyleSheet(
                f"#TaskFrame {{ "
                f"background: {COLOR_CARD_DONE}; "
                f"border-radius: 5px; "
                f"}} "
            )

        else:

            self.lbl.setStyleSheet(
                f"font-weight: 500; "
                f"color: {COLOR_TEXT_PRIMARY}; "
                f"font-size: 13px; "
            )

            self.setStyleSheet(
                f"#TaskFrame {{ "
                f"background: {COLOR_CARD_ACTIVE}; "
                f"border-radius: 5px; "
                f"border: 1px solid #CCC; "
                f"}} "
            )

    def mouseDoubleClickEvent(self, event):

        if not self.completed:

            self.lbl.setVisible(False)
            self.lbl_tags.setVisible(False)

            self.edit_field.setPlainText(
                self.raw_line
            )

            self.edit_field.setVisible(True)
            self.edit_field.setFocus()

            cursor = self.edit_field.textCursor()
            cursor.movePosition(cursor.End)
            self.edit_field.setTextCursor(cursor)

    def eventFilter(self, source, event):

        if (
            event.type() == QEvent.KeyPress
            and source is self.edit_field
        ):

            if (
                event.key() == Qt.Key_D
                and event.modifiers()
                & Qt.ControlModifier
            ):

                today = datetime.now().strftime(
                    "%Y-%m-%d"
                )

                self.edit_field.insertPlainText(
                    f" due:{today} "
                )

                return True

            if (
                event.key() == Qt.Key_Return
                and event.modifiers()
                & Qt.ControlModifier
            ):

                self.finish_editing()
                return True

            elif event.key() == Qt.Key_Escape:

                self.cancel_editing()
                return True

        return super().eventFilter(
            source,
            event
        )

    def finish_editing(self):

        new_raw = (
            self.edit_field
            .toPlainText()
            .strip()
            .replace("\n", " ")
        )

        if (
            new_raw
            and new_raw != self.raw_line
        ):

            self.task_changed.emit(
                self.original_line,
                new_raw
            )

        else:

            self.cancel_editing()

    def cancel_editing(self):

        self.edit_field.setVisible(False)
        self.lbl.setVisible(True)
        self.lbl_tags.setVisible(True)

    def request_delete(self):

        msg = QMessageBox(self)

        msg.setWindowTitle(tr("Confirmar"))
        msg.setText(tr("Excluir esta tarefa?"))

        sim = msg.addButton(
            tr("Sim"),
            QMessageBox.YesRole
        )

        msg.addButton(
            tr("Não"),
            QMessageBox.NoRole
        )

        msg.setStyleSheet(
            "QMessageBox { "
            "background-color: #F5F5F5; "
            "} "
            "QLabel { "
            "color: #2C3E50; "
            "min-width: 200px; "
            "qproperty-alignment: 'AlignCenter'; "
            "} "
        )

        msg.exec()

        if msg.clickedButton() == sim:

            self.task_deleted.emit(
                self.original_line
            )

    def on_checkbox_clicked(self):

        is_checked = self.cb.isChecked()

        today = datetime.now().strftime(
            "%Y-%m-%d"
        )

        if is_checked:

            new_line = (
                f"x {today} {self.raw_line}"
                if not self.raw_line.startswith("x ")
                else self.raw_line
            )

        else:

            new_line = re.sub(
                r'^x\s(\d{4}-\d{2}-\d{2}\s)?',
                '',
                self.raw_line
            )

        self.task_changed.emit(
            self.original_line,
            new_line
        )


class KomodoViewer(QMainWindow):

    def __init__(self):

        super().__init__()

        self.setWindowTitle("ToDo.v")
        self.resize(700, 700)

        self.show_completed = False
        self.all_tasks = []

        # Conteúdo do arquivo na última leitura/gravação: base da mesclagem
        self.base_tasks = None
        self.last_file_signature = None

        self.setObjectName(
            "todo.v.app"
        )

        icon_path = os.path.join(
            os.path.dirname(__file__),
            "korg-todo.svg"
        )

        if os.path.exists(icon_path):
            self.setWindowIcon(
                QIcon(icon_path)
            )

        # Cria a pasta do arquivo de tarefas na primeira execução
        os.makedirs(DATA_DIR, exist_ok=True)

        self.make_backup()
        self.init_ui()
        self.setup_shortcuts()
        self.load_from_file()

        self.file_check_timer = QTimer(self)
        self.file_check_timer.timeout.connect(
            self.check_file_changed
        )
        self.file_check_timer.start(
            FILE_CHECK_INTERVAL_MS
        )

    def is_busy(self):
        """Editando uma tarefa ou com diálogo modal aberto: recarregar agora apagaria a edição."""

        if QApplication.activeModalWidget() is not None:
            return True

        for i in range(self.tasks_layout.count()):

            w = self.tasks_layout.itemAt(i).widget()

            if (
                isinstance(w, TaskWidget)
                and w.edit_field.isVisible()
            ):
                return True

        return False

    def check_file_changed(self):
        """Traz para a tela o que o Dropbox baixou enquanto o app estava aberto."""

        if file_signature(FILE_PATH) == self.last_file_signature:
            return

        if self.is_busy():
            return  # tenta de novo no próximo tique

        self.sync_with_file()

    def sync_with_file(self):
        """
        Relê o arquivo e mescla com a lista em memória (ver merge_tasks), em vez de
        sobrescrevê-lo: o que o celular gravou desde a última leitura é preservado.
        Só grava se sobrar alguma alteração daqui que o arquivo ainda não tenha.
        """

        mine = list(self.all_tasks)
        base = self.base_tasks
        disk = read_task_lines(FILE_PATH)

        if disk is None:
            merged = mine
        else:
            merged = merge_tasks(base or [], mine, disk)

        merged.sort(key=self.get_sort_key)

        if (
            (disk is None and merged)
            or (disk is not None and sorted(merged) != sorted(disk))
        ):
            write_if_changed(
                FILE_PATH,
                "\n".join(merged) + "\n"
            )
            self.base_tasks = list(merged)
        else:
            self.base_tasks = disk

        self.last_file_signature = file_signature(FILE_PATH)
        self.all_tasks = merged

        if (
            disk is not None
            and base is not None
            and sorted(disk) != sorted(base)
            and sorted(mine) != sorted(base)
        ):
            self.statusBar().showMessage(
                tr("O arquivo foi alterado em outro aparelho; "
                   "as alterações foram mescladas"),
                8000
            )

        self.update_tags_completer()
        self.refresh_interface()

    def closeEvent(self, event):

        self.generate_timeline_files()
        event.accept()

    def make_backup(self):

        if not os.path.exists(FILE_PATH):
            return

        if not os.path.exists(BACKUP_DIR):
            os.makedirs(
                BACKUP_DIR,
                exist_ok=True
            )

        timestamp = datetime.now().strftime(
            "%Y%m%d_%H%M%S"
        )

        try:

            shutil.copy2(
                FILE_PATH,
                os.path.join(
                    BACKUP_DIR,
                    f"ToDo.v_{timestamp}.bak"
                )
            )

        except Exception as e:

            print(
                f"{tr('Erro ao criar backup:')} {e}"
            )

    def init_ui(self):

        central = QWidget()

        central.setStyleSheet(
            f"background-color: {COLOR_APP_BG}; "
        )

        self.setCentralWidget(central)

        self.main_layout = QVBoxLayout(
            central
        )

        self.add_input = TagLineEdit()

        self.add_input.setPlaceholderText(
            tr("Nova tarefa... Ctrl+N")
        )

        self.add_input.setVisible(False)

        self.add_input.setStyleSheet(
            f"padding: 10px; "
            f"border: 2px solid #3498DB; "
            f"background-color: {COLOR_EDIT_BG}; "
            f"color: #2C3E50; "
            f"margin-bottom: 5px; "
        )

        self.add_input.returnPressed.connect(
            self.add_new_task
        )

        self.add_input.installEventFilter(
            self
        )

        self.main_layout.addWidget(
            self.add_input
        )

        self.completer = QCompleter()
        self.completer.setCaseSensitivity(
            Qt.CaseInsensitive
        )

        self.add_input.setCompleter(
            self.completer
        )

        self.search_bar = QLineEdit()

        self.search_bar.setPlaceholderText(
            tr("Filtrar... Ctrl+F")
        )

        self.search_bar.setVisible(False)

        self.search_bar.setStyleSheet(
            f"padding: 8px; "
            f"border: 1px solid #AAA; "
            f"background-color: {COLOR_FILTER_BG}; "
            f"color: #2C3E50; "
            f"margin-bottom: 5px; "
        )

        self.search_bar.textChanged.connect(
            self.refresh_interface
        )

        self.search_bar.installEventFilter(
            self
        )

        self.main_layout.addWidget(
            self.search_bar
        )

        self.scroll = QScrollArea()

        self.scroll.setWidgetResizable(
            True
        )

        self.scroll.setFrameShape(
            QFrame.NoFrame
        )

        self.container = QWidget()

        self.tasks_layout = QVBoxLayout(
            self.container
        )

        self.tasks_layout.setAlignment(
            Qt.AlignTop
        )

        self.tasks_layout.setSpacing(
            8
        )

        self.scroll.setWidget(
            self.container
        )

        self.main_layout.addWidget(
            self.scroll
        )

    def update_tags_completer(self):

        tags = set()

        for line in self.all_tasks:

            tags.update(
                re.findall(
                    r'(@[^\s]+|\+[^\s]+)',
                    line
                )
            )

        self.completer.setModel(
            QStringListModel(
                sorted(list(tags))
            )
        )

    def eventFilter(self, source, event):

        if event.type() == QEvent.KeyPress:

            if (
                event.key() == Qt.Key_D
                and event.modifiers()
                & Qt.ControlModifier
                and source is self.add_input
            ):

                self.add_input.insert(
                    f" due:{datetime.now().strftime('%Y-%m-%d')} "
                )

                return True

            if event.key() == Qt.Key_Escape:

                if source is self.add_input:

                    self.add_input.clear()
                    self.add_input.setVisible(False)
                    return True

                if source is self.search_bar:

                    self.search_bar.clear()
                    self.search_bar.setVisible(False)
                    return True

        return super().eventFilter(
            source,
            event
        )

    def setup_shortcuts(self):

        QShortcut(
            QKeySequence("Ctrl+F"),
            self,
            self.toggle_filter_bar
        )

        QShortcut(
            QKeySequence("Ctrl+J"),
            self,
            self.toggle_completed_visibility
        )

        QShortcut(
            QKeySequence("Ctrl+N"),
            self,
            self.toggle_add_input
        )

        QShortcut(
            QKeySequence("Ctrl+R"),
            self,
            self.load_from_file
        )

        QShortcut(
            QKeySequence("Ctrl+H"),
            self,
            self.show_help
        )

        QShortcut(
            QKeySequence("Ctrl+K"),
            self,
            self.show_calendar_tasks
        )

        QShortcut(
            QKeySequence("Ctrl+L"),
            self,
            self.show_timeline
        )

    def show_timeline(self):

        TimelineDialog(
            self.all_tasks,
            self
        ).exec()

    def show_calendar_tasks(self):

        CalendarDialog(
            self.all_tasks,
            self
        ).exec()

    def get_sort_key(self, line):

        is_done = (
            1
            if line.startswith("x ")
            else 0
        )

        due_match = re.search(
            r'due:(\d{4}-\d{2}-\d{2})',
            line
        )

        return (
            is_done,
            (
                due_match.group(1)
                if due_match
                else "9999-12-31"
            )
        )

    def load_from_file(self):

        self.sync_with_file()

    def refresh_interface(self):

        while self.tasks_layout.count():

            item = self.tasks_layout.takeAt(0)

            if item.widget():
                item.widget().deleteLater()

        f_text = (
            self.search_bar
            .text()
            .lower()
        )

        for line in self.all_tasks:

            if f_text:

                if f_text.startswith("!"):

                    if (
                        f_text[1:]
                        and f_text[1:]
                        in line.lower()
                    ):
                        continue

                elif f_text not in line.lower():

                    continue

            if (
                line.startswith("x ")
                and not self.show_completed
            ):
                continue

            tw = TaskWidget(line)

            tw.task_changed.connect(
                self.update_task
            )

            tw.task_deleted.connect(
                self.delete_task
            )

            self.tasks_layout.addWidget(
                tw
            )

    def update_task(self, old, new):

        if old in self.all_tasks:

            self.all_tasks[
                self.all_tasks.index(old)
            ] = new

        else:

            # A tarefa mudou em outro aparelho durante a edição: guarda a
            # versão editada aqui em vez de descartá-la
            self.all_tasks.append(new)

        self.save_to_file()

    def delete_task(self, line):

        if line in self.all_tasks:

            self.all_tasks.remove(line)
            self.save_to_file()

    def add_new_task(self):

        text = (
            self.add_input
            .text()
            .strip()
        )

        if text:

            today = datetime.now().strftime(
                "%Y-%m-%d"
            )

            if not re.search(
                r'^\([A-E]\)\s\d{4}-\d{2}-\d{2}',
                text
            ):

                text = (
                    f"(A) {today} {text}"
                )

            self.all_tasks.append(text)

            self.add_input.clear()
            self.add_input.setVisible(False)

            self.save_to_file()

    def save_to_file(self):

        self.sync_with_file()

    def toggle_add_input(self):

        is_visible = (
            not self.add_input.isVisible()
        )

        self.add_input.setVisible(
            is_visible
        )

        if is_visible:

            self.update_tags_completer()

            today = datetime.now().strftime(
                "%Y-%m-%d"
            )

            self.add_input.setText(
                f"(A) {today}  due:{today}  "
            )

            self.add_input.setFocus()

            self.add_input.setCursorPosition(
                len(f"(A) {today} ")
            )

    def toggle_filter_bar(self):

        self.search_bar.setVisible(
            not self.search_bar.isVisible()
        )

        if self.search_bar.isVisible():
            self.search_bar.setFocus()

    def toggle_completed_visibility(self):

        self.show_completed = (
            not self.show_completed
        )

        self.refresh_interface()

    def show_help(self):

        msg = QMessageBox(self)

        msg.setWindowTitle(tr("Ajuda"))

        msg.setText(
            f"<b>{tr('Atalhos:')}</b><br><br>"
            f"{tr('Ctrl+N: Nova')}<br>"
            f"{tr('Ctrl+Enter: Salvar edição')}<br>"
            f"{tr('Ctrl+D: Inserir data')}<br>"
            f"{tr('Ctrl+F: Buscar')}<br>"
            f"{tr('Ctrl+K: Calendário')}<br>"
            f"Ctrl+L: Timeline<br>"
            f"{tr('Ctrl+R: Recarregar')}<br>"
            f"{tr('Ctrl+J: Concluídas')}<br>"
            f"{tr('Ctrl+H: Ajuda')}<br><br>"
            f"<b>{tr('Sobre')}</b><br><br>"
            f"ToDo.v {VERSAO}<br>"
            f"© 2026 Alexandre Ferreira<br>"
            f"{tr('Licença:')} <a href='{LICENSE_URL}'>MIT</a><br>"
            f"GitHub: <a href='{AUTHOR_URL}'>github.com/alexandreafz/alexandreafz</a><br>"
            f"{tr('Código-fonte:')} <a href='{REPO_URL}'>github.com/alexandreafz/ToDo.v</a>"
        )

        # Links clicáveis (abrem no navegador)
        msg.setTextFormat(Qt.RichText)
        msg.setTextInteractionFlags(Qt.TextBrowserInteraction)
        for label in msg.findChildren(QLabel):
            label.setOpenExternalLinks(True)

        msg.exec()

    def generate_timeline_files(self):

        meses_nomes = month_names()

        def clean_task_line(line):

            is_completed = line.startswith("x ")
            prefix_date = ""

            if is_completed:

                match = re.match(
                    r'^x\s(\d{4}-\d{2}-\d{2})\s*',
                    line
                )

                if match:

                    prefix_date = (
                        match.group(1)
                        + " "
                    )

                    line = line[
                        match.end():
                    ]

            line = re.sub(
                r'^\([A-Z]\)\s*',
                '',
                line
            )

            line = re.sub(
                r'^\d{4}-\d{2}-\d{2}\s*',
                '',
                line
            )

            line = re.sub(
                r'\bdue:\d{4}-\d{2}-\d{2}\b',
                '',
                line
            )

            line = re.sub(
                r'\buntil:\d{4}-\d{2}-\d{2}\b',
                '',
                line
            )

            return (
                line.strip(),
                is_completed,
                prefix_date
            )

        def build_md(
            tasks_list,
            is_pending_only=False
        ):

            title = (
                tr("# Timeline de Tarefas Pendentes") + " \n\n"
                + tr("*Apenas tarefas não concluídas*") + "\n\n"
                if is_pending_only
                else
                tr("# Timeline de Tarefas") + " \n\n"
                + tr("*Inclui tarefas pendentes e concluídas*") + "\n\n"
            )

            timeline_data = {}

            for line in tasks_list:

                due_match = re.search(
                    r'due:(\d{4}-\d{2}-\d{2})',
                    line
                )

                if due_match:

                    try:

                        dt_obj = datetime.strptime(
                            due_match.group(1),
                            "%Y-%m-%d"
                        )

                        month_key = (
                            dt_obj.year,
                            dt_obj.month
                        )

                        if month_key not in timeline_data:
                            timeline_data[month_key] = []

                        timeline_data[
                            month_key
                        ].append(line)

                    except ValueError:

                        pass

            md = title

            for year, month in sorted(
                timeline_data.keys()
            ):

                md += (
                    f"## "
                    f"{meses_nomes[month]} "
                    f"{year}\n\n"
                )

                for line in timeline_data[
                    (year, month)
                ]:

                    due_match = re.search(
                        r'due:(\d{4}-\d{2}-\d{2})',
                        line
                    )

                    if not due_match:
                        continue

                    (
                        content,
                        is_completed,
                        prefix_date
                    ) = clean_task_line(line)

                    try:

                        due_display = (
                            datetime.strptime(
                                due_match.group(1),
                                "%Y-%m-%d"
                            ).strftime(
                                "%d/%m/%Y"
                            )
                        )

                    except:

                        due_display = tr("Sem data")

                    checkbox = (
                        "[x]"
                        if is_completed
                        else "[ ]"
                    )

                    md += (
                        f"- {checkbox} "
                        f"{prefix_date}"
                        f"{content} "
                        f"*({tr('vencimento:')} "
                        f"{due_display})*\n"
                    )

                md += "\n"

            return md

        try:

            pending_tasks = [
                t
                for t in self.all_tasks
                if not t.startswith("x ")
            ]

            write_if_changed(
                TIMELINEP_PATH,
                build_md(
                    pending_tasks,
                    is_pending_only=True
                )
            )

            write_if_changed(
                TIMELINEC_PATH,
                build_md(
                    self.all_tasks
                )
            )

        except Exception as e:

            print(
                f"{tr('Erro ao gerar Timelines:')} {e}"
            )


if __name__ == "__main__":

    app = QApplication(sys.argv)

    # Calendário (nomes de meses e dias) no mesmo idioma do app
    QLocale.setDefault(
        QLocale(QLocale.Portuguese, QLocale.Brazil)
        if LANG == "pt"
        else QLocale(QLocale.English, QLocale.UnitedStates)
    )

    app.setDesktopFileName(
        "todo-ver"
    )

    window = KomodoViewer()

    window.show()

    sys.exit(
        app.exec()
    )
