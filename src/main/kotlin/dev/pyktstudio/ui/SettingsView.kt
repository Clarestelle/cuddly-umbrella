package dev.pyktstudio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pyktstudio.model.IdeSettings
import dev.pyktstudio.model.IdeUiState
import dev.pyktstudio.model.SettingsCategory
import dev.pyktstudio.theme.LocalIdeColors
import dev.pyktstudio.ui.components.IdeSettingsNavRow
import dev.pyktstudio.ui.components.IdeSettingsSliderRow
import dev.pyktstudio.ui.components.IdeSettingsToggleRow
import dev.pyktstudio.ui.components.IdeSubScreenHeader
import dev.pyktstudio.ui.gestures.ideEdgeSwipeBack

@Composable
fun SettingsView(
    state: IdeUiState,
    onSelectCategory: (SettingsCategory?) -> Unit,
    onToggleTheme: () -> Unit,
    onUpdateSettings: ((IdeSettings) -> IdeSettings) -> Unit,
    onResetSettings: () -> Unit
) {
    val colors = LocalIdeColors.current
    val settings = state.settings
    val activeCategory = state.settingsCategory

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .ideEdgeSwipeBack(
                enabled = settings.gesturesEnabled && activeCategory != null,
                onBack = { onSelectCategory(null) }
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeCategory == null) {
            Text(
                text = "設定",
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "選擇以下子選項進入對應的獨立設定介面。",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))

            SettingsCategory.entries.forEach { category ->
                IdeSettingsNavRow(
                    title = category.label,
                    description = category.description,
                    onClick = { onSelectCategory(category) }
                )
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onResetSettings) {
                Text("重設所有設定為預設值", fontSize = 12.sp)
            }
            return@Column
        }

        IdeSubScreenHeader(
            title = activeCategory.label,
            description = activeCategory.description,
            onBack = { onSelectCategory(null) }
        )

        when (activeCategory) {
            SettingsCategory.APPEARANCE -> {
                IdeSettingsToggleRow(
                    title = "深色主題模式",
                    description = "切換整體深色或淺色配色風格",
                    checked = state.isDarkTheme,
                    onCheckedChange = { onToggleTheme() }
                )
                IdeSettingsToggleRow(
                    title = "預設展開專案檔案欄",
                    description = "進入編輯器時自動顯示左側檔案總管",
                    checked = settings.showExplorerByDefault,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(showExplorerByDefault = next) }
                    }
                )
                IdeSettingsToggleRow(
                    title = "啟用手勢導航",
                    description = "左右滑動切換主介面，子頁面左緣右滑返回",
                    checked = settings.gesturesEnabled,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(gesturesEnabled = next) }
                    }
                )
            }

            SettingsCategory.EDITOR -> {
                IdeSettingsSliderRow(
                    title = "編輯器字體大小",
                    value = settings.editorFontSize,
                    range = 12f..20f,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(editorFontSize = next) }
                    }
                )
                IdeSettingsToggleRow(
                    title = "顯示行號",
                    description = "在編輯區左側顯示行號欄",
                    checked = settings.showLineNumbers,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(showLineNumbers = next) }
                    }
                )
                IdeSettingsToggleRow(
                    title = "自動換行",
                    description = "超過視窗寬度時自動折行顯示",
                    checked = settings.wordWrap,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(wordWrap = next) }
                    }
                )
                IdeSettingsToggleRow(
                    title = "自動補全括號與引號",
                    description = "輸入 (、[、{、引號時自動補上閉合符號",
                    checked = settings.autoCloseBrackets,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(autoCloseBrackets = next) }
                    }
                )
                IdeSettingsToggleRow(
                    title = "儲存時自動格式化 Python",
                    description = "Ctrl+S 儲存時自動整理程式碼排版",
                    checked = settings.formatOnSave,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(formatOnSave = next) }
                    }
                )
                IdeSettingsToggleRow(
                    title = "儲存時清除行尾空白",
                    description = "自動移除每行結尾的多餘空格",
                    checked = settings.trimTrailingWhitespace,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(trimTrailingWhitespace = next) }
                    }
                )
            }

            SettingsCategory.TERMINAL -> {
                IdeSettingsSliderRow(
                    title = "終端機字體大小",
                    value = settings.terminalFontSize,
                    range = 12f..18f,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(terminalFontSize = next) }
                    }
                )
                IdeSettingsToggleRow(
                    title = "新輸出自動捲動至底部",
                    description = "執行指令後自動捲動到最新輸出",
                    checked = settings.autoScrollTerminal,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(autoScrollTerminal = next) }
                    }
                )
                IdeSettingsToggleRow(
                    title = "執行程式時自動切換至終端機",
                    description = "點擊執行後自動跳轉到獨立終端機檢視輸出",
                    checked = settings.autoSwitchToTerminalOnRun,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(autoSwitchToTerminalOnRun = next) }
                    }
                )
                IdeSettingsToggleRow(
                    title = "顯示時間戳記",
                    description = "在終端機每行訊息前顯示執行時間",
                    checked = settings.showTimestamps,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(showTimestamps = next) }
                    }
                )
            }

            SettingsCategory.PYTHON -> {
                OutlinedTextField(
                    value = settings.pythonBinary,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(pythonBinary = next) }
                    },
                    label = { Text("Python 直譯器路徑") },
                    singleLine = true
                )
                IdeSettingsToggleRow(
                    title = "執行前自動儲存修改",
                    description = "執行程式前自動存檔目前編輯內容",
                    checked = settings.saveBeforeRun,
                    onCheckedChange = { next ->
                        onUpdateSettings { it.copy(saveBeforeRun = next) }
                    }
                )
            }

            SettingsCategory.SHORTCUTS -> {
                listOf(
                    "Ctrl + Enter" to "執行目前 Python 檔案",
                    "Ctrl + S" to "儲存目前檔案",
                    "Ctrl + F" to "搜尋與取代程式碼",
                    "Ctrl + /" to "註解 / 取消註解選取行",
                    "Alt + ↑ / ↓" to "上下移動目前程式碼行"
                ).forEach { (shortcut, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, color = colors.textSecondary, fontSize = 13.sp)
                        Text(shortcut, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
