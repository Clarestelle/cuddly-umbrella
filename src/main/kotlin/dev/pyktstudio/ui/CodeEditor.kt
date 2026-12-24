package dev.pyktstudio.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pyktstudio.model.EditorTab
import dev.pyktstudio.model.IdeUiState
import dev.pyktstudio.theme.LocalIdeColors
import dev.pyktstudio.theme.MonoFontFamily
import java.io.File

@Composable
fun CodeEditorPane(
    state: IdeUiState,
    modifier: Modifier = Modifier,
    onSelectTab: (File) -> Unit,
    onCloseTab: (File) -> Unit,
    onContentChange: (String) -> Unit,
    onSaveShortcut: () -> Unit,
    onRunShortcut: () -> Unit
) {
    val colors = LocalIdeColors.current
    val activeTab = state.activeTab

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // 分頁列
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(colors.surface)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            state.tabs.forEach { tab ->
                EditorTabItem(
                    tab = tab,
                    selected = tab.file.absolutePath == state.activeFile?.absolutePath,
                    onClick = { onSelectTab(tab.file) },
                    onClose = { onCloseTab(tab.file) }
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))

        if (activeTab == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("請從左側選擇一個檔案開始編輯", color = colors.textSecondary, fontSize = 14.sp)
            }
            return@Column
        }

        val verticalScroll = rememberScrollState()
        val horizontalScroll = rememberScrollState()
        val lineCount = remember(activeTab.content) {
            activeTab.content.count { it == '\n' } + 1
        }
        val visualTransformation = remember(colors) {
            PythonVisualTransformation(colors)
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScroll)
                .padding(vertical = 12.dp)
        ) {
            // 行號欄
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .padding(end = 12.dp),
                horizontalAlignment = Alignment.End
            ) {
                for (i in 1..lineCount) {
                    Text(
                        text = i.toString(),
                        color = colors.comment,
                        fontFamily = MonoFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 21.sp
                    )
                }
            }

            // 程式碼編輯器
            BasicTextField(
                value = activeTab.content,
                onValueChange = onContentChange,
                visualTransformation = visualTransformation,
                cursorBrush = SolidColor(colors.accent),
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontFamily = MonoFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 21.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(horizontalScroll)
                    .padding(end = 24.dp)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && (event.isCtrlPressed || event.isMetaPressed)) {
                            when (event.key) {
                                Key.S -> {
                                    onSaveShortcut()
                                    true
                                }
                                Key.Enter -> {
                                    onRunShortcut()
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
            )
        }
    }
}

@Composable
private fun EditorTabItem(
    tab: EditorTab,
    selected: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalIdeColors.current
    Column(
        modifier = Modifier
            .height(36.dp)
            .background(if (selected) colors.canvas else colors.surface)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (tab.isDirty) "${tab.title} *" else tab.title,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
            )
            IconButton(onClick = onClose, modifier = Modifier.size(18.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "關閉分頁",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) colors.accent else colors.surface)
        )
    }
}
