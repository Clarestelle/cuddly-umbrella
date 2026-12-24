package dev.pyktstudio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pyktstudio.model.*
import dev.pyktstudio.theme.LocalIdeColors
import dev.pyktstudio.theme.MonoFontFamily

@Composable
fun TerminalView(
    state: IdeUiState,
    onSelectTab: (BottomTab) -> Unit,
    onRun: () -> Unit,
    onClearConsole: () -> Unit,
    onBackToEditor: () -> Unit
) {
    val colors = LocalIdeColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(colors.surface)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                BottomTab.entries.forEach { tab ->
                    val selected = tab == state.bottomTab
                    val count = if (tab == BottomTab.PROBLEMS && state.problems.isNotEmpty()) {
                        " (${state.problems.size})"
                    } else ""
                    Text(
                        text = "${tab.label}$count",
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 8.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onBackToEditor) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "返回編輯器",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("返回編輯器", color = colors.textPrimary, fontSize = 12.sp)
                }
                Button(
                    onClick = onRun,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "執行", modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("執行目前檔案", fontSize = 12.sp)
                }
                IconButton(onClick = onClearConsole) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = "清除畫面",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))

        val fontSize = state.settings.terminalFontSize.sp

        when (state.bottomTab) {
            BottomTab.CONSOLE -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.consoleEntries.isEmpty()) {
                        item {
                            Text(
                                "尚無執行輸出，點擊右上角「執行目前檔案」開始。",
                                color = colors.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        items(state.consoleEntries) { entry ->
                            val textColor = when (entry.kind) {
                                ConsoleKind.STDOUT -> colors.textPrimary
                                ConsoleKind.STDERR -> colors.error
                                ConsoleKind.SUCCESS -> colors.success
                                ConsoleKind.INFO -> colors.textSecondary
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (state.settings.showTimestamps) {
                                    Text(
                                        text = entry.timestamp,
                                        color = colors.comment,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = entry.text,
                                    color = textColor,
                                    fontFamily = MonoFontFamily,
                                    fontSize = fontSize
                                )
                            }
                        }
                    }
                }
            }

            BottomTab.TERMINAL -> {
                Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    Text(
                        text = "工作目錄：${state.rootDir.absolutePath}",
                        color = colors.textSecondary,
                        fontFamily = MonoFontFamily,
                        fontSize = fontSize
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "直譯器：${state.settings.pythonBinary}",
                        color = colors.textSecondary,
                        fontFamily = MonoFontFamily,
                        fontSize = fontSize
                    )
                }
            }

            BottomTab.PROBLEMS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.problems.isEmpty()) {
                        item {
                            Text("目前檔案沒有發現語法問題。", color = colors.textSecondary, fontSize = 13.sp)
                        }
                    } else {
                        items(state.problems) { issue ->
                            val color = if (issue.severity == ProblemSeverity.ERROR) colors.error else colors.warning
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (issue.severity == ProblemSeverity.ERROR) "錯誤" else "警告",
                                    color = color,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = issue.message,
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${issue.file.name}:${issue.line}:${issue.column}",
                                    color = colors.textSecondary,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
