package com.alexandre.todov.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lê e grava tarefas em uma pasta escolhida via Storage Access Framework (SAF).
 *
 * Usa os MESMOS nomes de arquivo do app original (ToDo.n.md, .backup/, Timelinep.md,
 * Timelinec.md) para que, se a pasta escolhida for a mesma sincronizada pelo Dropbox/
 * Syncthing/etc. usada no desktop, os dois apps leiam e escrevam o mesmo arquivo.
 */
class TaskRepository(private val context: Context) {

    fun openTree(treeUriString: String): DocumentFile? =
        runCatching { DocumentFile.fromTreeUri(context, Uri.parse(treeUriString)) }.getOrNull()
            ?.takeIf { it.canRead() }

    private fun findOrCreateFile(dir: DocumentFile, name: String): DocumentFile? =
        dir.findFile(name) ?: dir.createFile("text/markdown", name)

    private fun findOrCreateDir(dir: DocumentFile, name: String): DocumentFile? =
        dir.findFile(name)?.takeIf { it.isDirectory } ?: dir.createDirectory(name)

    /** Retorna null se a pasta ou o arquivo não puderem ser lidos (diferente de um arquivo vazio). */
    fun readTasks(treeUriString: String): List<String>? {
        val root = openTree(treeUriString) ?: return null
        val file = root.findFile(MAIN_FILE_NAME) ?: return null
        val text = runCatching {
            context.contentResolver.openInputStream(file.uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        }.getOrNull() ?: return null

        return text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    }

    fun writeTasks(treeUriString: String, tasks: List<String>): Boolean {
        val root = openTree(treeUriString) ?: return false
        val file = findOrCreateFile(root, MAIN_FILE_NAME) ?: return false
        return runCatching {
            context.contentResolver.openOutputStream(file.uri, "wt")?.use { out ->
                out.write((tasks.joinToString("\n") + "\n").toByteArray(Charsets.UTF_8))
            }
        }.isSuccess
    }

    /** Copia o arquivo principal para .backup/ToDo.v_yyyyMMdd_HHmmss.bak, como no app original. */
    fun makeBackup(treeUriString: String) {
        val root = openTree(treeUriString) ?: return
        val mainFile = root.findFile(MAIN_FILE_NAME) ?: return
        val backupDir = findOrCreateDir(root, BACKUP_DIR_NAME) ?: return
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val backupFile = backupDir.createFile("application/octet-stream", "$BACKUP_PREFIX${timestamp}.bak")
            ?: return

        runCatching {
            context.contentResolver.openInputStream(mainFile.uri)?.use { input ->
                context.contentResolver.openOutputStream(backupFile.uri, "wt")?.use { output ->
                    input.copyTo(output)
                }
            }
        }
    }

    /** Gera Timelinep.md (pendentes) e Timelinec.md (todas), como `generate_timeline_files`. */
    fun generateTimelineFiles(treeUriString: String, allTasks: List<String>) {
        val root = openTree(treeUriString) ?: return
        val pending = allTasks.filter { !it.startsWith("x ") }

        writeText(root, TIMELINEP_NAME, TimelineMarkdownBuilder.build(pending, isPendingOnly = true))
        writeText(root, TIMELINEC_NAME, TimelineMarkdownBuilder.build(allTasks, isPendingOnly = false))
    }

    /** Só grava se o conteúdo mudou, para não disparar uploads (e conflitos) à toa na sincronização. */
    private fun writeText(root: DocumentFile, name: String, content: String) {
        val file = findOrCreateFile(root, name) ?: return
        val current = runCatching {
            context.contentResolver.openInputStream(file.uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        }.getOrNull()
        if (current == content) return
        runCatching {
            context.contentResolver.openOutputStream(file.uri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
        }
    }

    companion object {
        const val MAIN_FILE_NAME = "ToDo.n.md"
        const val BACKUP_DIR_NAME = ".backup"
        const val TIMELINEP_NAME = "Timelinep.md"
        const val TIMELINEC_NAME = "Timelinec.md"
        const val BACKUP_PREFIX = "ToDo.v_"
    }
}
