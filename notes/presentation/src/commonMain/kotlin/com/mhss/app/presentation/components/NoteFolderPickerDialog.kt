package com.mhss.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mhss.app.domain.model.NoteFolder
import com.mhss.app.ui.Res
import com.mhss.app.ui.cancel
import com.mhss.app.ui.change_folder
import com.mhss.app.ui.ic_check
import com.mhss.app.ui.ic_folder
import com.mhss.app.ui.none
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun NoteFolderPickerDialog(
    folders: List<NoteFolder>,
    selectedFolderId: String?,
    onDismiss: () -> Unit,
    onFolderSelected: (NoteFolder?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.change_folder)) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    FolderPickerRow(
                        name = stringResource(Res.string.none),
                        selected = selectedFolderId == null,
                        onClick = { onFolderSelected(null) }
                    )
                }
                items(folders, key = { it.id }) { folder ->
                    FolderPickerRow(
                        name = folder.name,
                        selected = selectedFolderId == folder.id,
                        onClick = { onFolderSelected(folder) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        }
    )
}

@Composable
private fun FolderPickerRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
        else MaterialTheme.colorScheme.onSurfaceVariant
        Icon(painterResource(Res.drawable.ic_folder), null, Modifier.size(20.dp), tint = contentColor)
        Text(
            text = name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (selected) {
            Icon(painterResource(Res.drawable.ic_check), null, Modifier.size(20.dp), tint = contentColor)
        }
    }
}
