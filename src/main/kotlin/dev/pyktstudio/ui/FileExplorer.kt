package dev.pyktstudio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pyktstudio.model.FileNode
import dev.pyktstudio.model.IdeUiState
import dev.pyktstudio.theme.LocalIdeColors
import java.io.File

@Composable
fun FileExplorer(
    state: IdeUiState,
    modifier: Modifier = Modifier,
    onToggleDir: (File) -> Unit,
    onOpenFile: (File) -> Unit,
    onCreateFile: (String) -> Unit,
    onDeleteFile: (File) -> Unit
) {
    val colors = LocalIdeColors.current
    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("script.py") }

    val flattened = remember(state.fileTree, state.expandedDirs) {
        buildList {
            fun walk(nodes: List<FileNode>) {
                for (node in nodes) {
                    add(node)
                    if (node.isDirectory && node.file.absolutePath in state.expandedDirs) {
                        walk(node.children)
                    }
                }
            }
            walk(state.fileTree)
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(colors.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "專案檔案",
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            IconButton(
                onClick = { showNewFileDialog = true },
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    Icons.Default.NoteAdd,
                    contentDescription = "新增檔案",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(flattened, key = { it.file.absolutePath }) { node ->
                val isActive = state.activeFile?.absolutePath == node.file.absolutePath
                val isExpanded = node.file.absolutePath in state.expandedDirs

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .background(if (isActive) colors.accentMuted else colors.surface)
                        .clickable {
                            if (node.isDirectory) onToggleDir(node.file) else onOpenFile(node.file)
                        }
                        .padding(start = (12 + node.depth * 14).dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (node.isDirectory) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Spacer(Modifier.width(19.dp))
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            tint = if (node.name.endsWith(".py")) colors.functionName else colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = node.name,
                        color = if (isActive) colors.textPrimary else colors.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (!node.isDirectory && isActive) {
                        IconButton(
                            onClick = { onDeleteFile(node.file) },
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "刪除",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("新增檔案") },
            text = {
                OutlinedTextField(
                    value = newFileName,
                    onValueChange = { newFileName = it },
                    label = { Text("檔名（例如 app.py）") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreateFile(newFileName)
                    showNewFileDialog = false
                }) { Text("建立") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("取消") }
            }
        )
    }
}
