# ToDo.v — Android

[English](#english) · [Português](#português)

<img src="../docs/screenshots/en/android-list.png" width="300" alt="ToDo.v Android">

## English

Android app (Kotlin + Jetpack Compose), Android 8.0+.

**Install**: download `ToDo.v-<version>.apk` from the
[latest release](https://github.com/alexandreafz/ToDo.v/releases/latest), or open this folder in
Android Studio and run it (or `./gradlew assembleDebug`).

**First run**: tap *Select folder* and choose the folder that holds (or will hold) `ToDo.n.md`.
The app reads and writes through Android's folder picker (SAF), so the folder must be kept in sync
by another app — I use [Dropsync](https://play.google.com/store/apps/details?id=com.ttxapps.dropsync)
with Dropbox; Syncthing or FolderSync also work.

**Google Calendar (optional)** — *Menu ⋮ › Sync with Google Calendar*:
- pending tasks with `due:` become events in a calendar named **"ToDo.v"** (create it first in
  Google Calendar); `until:` sets the end date; completing or deleting the task removes the event;
- events from today on with `#todo` or `+todo` in the title or description, in the account's main
  calendar, are imported once as `+cal` tasks.

**Help and About**: *Menu ⋮ › Help* explains everything by topic; *Menu ⋮ › About* shows the
version, the MIT license and links to the author's page and the source code.

**Language**: phone language, or *Settings › System › Languages › App languages › ToDo.v*.

<img src="../docs/screenshots/en/android-help.png" width="240" alt="Help"> <img src="../docs/screenshots/en/android-about.png" width="240" alt="About">

## Português

App Android (Kotlin + Jetpack Compose), Android 8.0+.

**Instalar**: baixe o `ToDo.v-<versão>.apk` na
[última versão](https://github.com/alexandreafz/ToDo.v/releases/latest), ou abra esta pasta no
Android Studio e rode (ou `./gradlew assembleDebug`).

**Primeira execução**: toque em *Selecionar pasta* e escolha a pasta que tem (ou terá) o `ToDo.n.md`.
O app lê e grava pelo seletor de pastas do Android (SAF), então a pasta precisa ser mantida
sincronizada por outro app — eu uso o
[Dropsync](https://play.google.com/store/apps/details?id=com.ttxapps.dropsync) com o Dropbox;
Syncthing ou FolderSync também servem.

**Google Agenda (opcional)** — *Menu ⋮ › Sincronizar com Google Agenda*:
- tarefas pendentes com `due:` viram eventos numa agenda chamada **"ToDo.v"** (crie-a antes no
  Google Agenda); `until:` define a data final; concluir ou apagar a tarefa remove o evento;
- eventos de hoje em diante com `#todo` ou `+todo` no título ou na descrição, na agenda principal
  da conta, são importados uma única vez como tarefas `+cal`.

**Ajuda e Sobre**: *Menu ⋮ › Ajuda* explica tudo por tópicos; *Menu ⋮ › Sobre* mostra a versão,
a licença MIT e os links para a página do autor e o código-fonte.

**Idioma**: o do celular, ou *Configurações › Sistema › Idiomas › Idiomas dos apps › ToDo.v*.

<img src="../docs/screenshots/pt/android-ajuda.png" width="240" alt="Ajuda"> <img src="../docs/screenshots/pt/android-sobre.png" width="240" alt="Sobre">
