package com.alexandre.todov.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.alexandre.todov.model.tr
import com.alexandre.todov.model.trf
import com.alexandre.todov.ui.theme.ColorDialogBg
import com.alexandre.todov.ui.theme.ColorTextPrimary
import com.alexandre.todov.ui.theme.ColorVencimento

const val AUTHOR_URL = "https://github.com/alexandreafz/alexandreafz"
const val REPO_URL = "https://github.com/alexandreafz/ToDo.v"
const val LICENSE_URL = "https://github.com/alexandreafz/ToDo.v/blob/main/LICENSE"

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val linkStyle = TextLinkStyles(SpanStyle(color = ColorVencimento, textDecoration = TextDecoration.Underline))

    @Composable
    fun Line(label: String, text: String, url: String) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ColorTextPrimary)) { append("$label: ") }
                withLink(LinkAnnotation.Url(url, linkStyle)) { append(text) }
            },
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(6.dp))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ColorDialogBg,
        title = { Text("ToDo.v") },
        text = {
            Column {
                Text(trf("Versão %s", APP_VERSION), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("Gerenciador de tarefas em texto puro (todo.txt) para Android, desktop Linux e terminal, feito para morar dentro do cofre do Obsidian."),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                Line(tr("Autor"), "Alexandre Ferreira", AUTHOR_URL)
                Line("GitHub", "github.com/alexandreafz/alexandreafz", AUTHOR_URL)
                Line(tr("Código-fonte"), "github.com/alexandreafz/ToDo.v", REPO_URL)
                Line(tr("Licença"), "MIT", LICENSE_URL)
                Spacer(Modifier.height(4.dp))
                Text(
                    "© 2026 Alexandre Ferreira. " + tr("Distribuído sob a Licença MIT."),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Fechar")) }
        }
    )
}
