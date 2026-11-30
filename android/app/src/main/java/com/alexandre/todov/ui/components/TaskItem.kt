package com.alexandre.todov.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import com.alexandre.todov.model.trf
import com.alexandre.todov.model.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.alexandre.todov.model.Task
import com.alexandre.todov.model.TagDisplay
import com.alexandre.todov.model.isoToBrDash
import com.alexandre.todov.ui.theme.ColorCardActive
import com.alexandre.todov.ui.theme.ColorCardDone
import com.alexandre.todov.ui.theme.ColorCheckboxBorder
import com.alexandre.todov.ui.theme.ColorTextPrimary
import com.alexandre.todov.ui.theme.ColorTextTags
import com.alexandre.todov.ui.theme.ColorVencimento
import com.alexandre.todov.ui.theme.PriorityColorDefault
import com.alexandre.todov.ui.theme.PriorityColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TaskItem(
    task: Task,
    onToggleCompleted: () -> Unit,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showInfo by remember { mutableStateOf(false) }

    val bg = if (task.completed) ColorCardDone else ColorCardActive

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .then(
                if (!task.completed) Modifier.border(1.dp, Color(0xFFCCCCCC), RoundedCornerShape(5.dp))
                else Modifier
            )
            .combinedClickable(
                onClick = {},
                onDoubleClick = { if (!task.completed) onEdit() }
            )
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .height(IntrinsicSize.Min)
    ) {
        Checkbox(
            checked = task.completed,
            onCheckedChange = { onToggleCompleted() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.secondary,
                uncheckedColor = ColorCheckboxBorder
            )
        )

        if (task.priority != null && !task.completed) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .padding(vertical = 4.dp)
                    .background(PriorityColors[task.priority] ?: PriorityColorDefault)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
        ) {
            Text(
                text = task.displayText,
                color = if (task.completed) ColorTextTags else ColorTextPrimary,
                fontWeight = if (task.completed) FontWeight.Normal else FontWeight.Medium,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (task.completed) TextDecoration.LineThrough else null
            )

            if (task.tags.isNotEmpty()) {
                Text(
                    text = buildTagsAnnotatedString(task.tags),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        if (task.creationDate != null) {
            IconButton(onClick = { showInfo = !showInfo }, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Filled.Info,
                    contentDescription = trf("Criada em %s", task.creationDate),
                    tint = ColorTextTags,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (!task.completed) {
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.Edit, contentDescription = tr("Editar"), tint = ColorTextTags, modifier = Modifier.size(16.dp))
            }
        }

        IconButton(onClick = onDeleteRequest, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = tr("Excluir"), tint = ColorTextTags, modifier = Modifier.size(16.dp))
        }
    }

    if (showInfo && task.creationDate != null) {
        Text(
            text = trf("Criada em: %s", isoToBrDash(task.creationDate) ?: task.creationDate),
            style = MaterialTheme.typography.bodySmall,
            color = ColorTextTags,
            modifier = Modifier.padding(start = 40.dp, bottom = 4.dp)
        )
    }
}

private fun buildTagsAnnotatedString(tags: List<TagDisplay>) = buildAnnotatedString {
    tags.forEachIndexed { index, tag ->
        if (index > 0) append("   ")
        when (tag) {
            is TagDisplay.Due -> {
                withStyle(SpanStyle(color = ColorTextTags, fontWeight = FontWeight.Bold)) { append(tr("Vencimento: ")) }
                withStyle(SpanStyle(color = ColorVencimento, fontWeight = FontWeight.Bold)) {
                    append(isoToBrDash(tag.isoDate) ?: tag.isoDate)
                }
            }
            is TagDisplay.Until -> {
                withStyle(SpanStyle(color = ColorTextTags, fontWeight = FontWeight.Bold)) { append(tr("Até: ")) }
                withStyle(SpanStyle(color = ColorVencimento, fontWeight = FontWeight.Bold)) {
                    append(isoToBrDash(tag.isoDate) ?: tag.isoDate)
                }
            }
            is TagDisplay.Plain -> {
                withStyle(SpanStyle(color = ColorTextTags, fontWeight = FontWeight.Bold)) { append(tag.text) }
            }
        }
    }
}
