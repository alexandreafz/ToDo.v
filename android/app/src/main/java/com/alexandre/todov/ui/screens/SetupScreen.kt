package com.alexandre.todov.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import com.alexandre.todov.model.tr
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Tela exibida quando nenhuma pasta foi escolhida ainda.
 * Equivale a apontar o app para a mesma pasta usada por FILE_PATH/BACKUP_DIR/TIMELINE*_PATH
 * no script original — escolha a pasta "ToDo.n" sincronizada (Dropbox, Syncthing, etc.).
 */
@Composable
fun SetupScreen(onFolderChosen: (android.net.Uri) -> Unit) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) onFolderChosen(uri) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.FolderOpen,
            contentDescription = null,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        Text(
            text = tr("Bem-vindo ao ToDo.v"),
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = tr(
                "Escolha a pasta onde suas tarefas serão guardadas (ex.: a pasta " +
                    "sincronizada pelo Dropbox/Syncthing). O app vai criar/ler o arquivo " +
                    "ToDo.n.md, a pasta .backup e os arquivos Timelinep.md e Timelinec.md " +
                    "dentro dela, do mesmo jeito que o app de desktop."
            ),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        Button(onClick = { launcher.launch(null) }) {
            Text(tr("Selecionar pasta"))
        }
    }
}
