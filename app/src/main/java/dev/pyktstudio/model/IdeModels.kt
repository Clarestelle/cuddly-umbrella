package dev.pyktstudio.model

import java.io.File

data class FileNode(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val children: List<FileNode> = emptyList(),
    val depth: Int = 0
)

data class EditorTab(
    val file: File,
    val title: String,
    val content: String,
    val savedContent: String
) {
    val isDirty: Boolean get() = content != savedContent
}

enum class ConsoleKind {
    STDOUT, STDERR, INFO, SUCCESS
}

data class ConsoleEntry(
    val kind: ConsoleKind,
    val text: String,
    val timestamp: String
)

enum class ProblemSeverity {
    ERROR, WARNING
}

data class ProblemItem(
    val file: File,
    val line: Int,
    val column: Int,
    val severity: ProblemSeverity,
    val message: String
)

enum class IdeSection(val label: String) {
    EDITOR("編輯"),
    TERMINAL("終端"),
    SETTINGS("設定")
}

enum class BottomTab(val label: String) {
    TERMINAL("互動終端機"),
    CONSOLE("執行輸出"),
    PROBLEMS("問題診斷")
}

enum class SettingsCategory(val label: String, val description: String) {
    APPEARANCE("外觀設定", "主題、字型、工作區與手勢導航"),
    EDITOR("編輯器設定", "字體、行高、自動補全與儲存行為"),
    TERMINAL("終端機設定", "顯示格式、捲動與紀錄上限"),
    PYTHON("Python 環境", "直譯器、啟動檔與執行保護"),
    SHORTCUTS("快捷鍵與備份", "鍵盤快捷鍵速查與專案備份")
}

data class IdeSettings(
    val showExplorerByDefault: Boolean = true,
    val gesturesEnabled: Boolean = true,
    val editorFontSize: Int = 13,
    val indentSize: Int = 4,
    val showLineNumbers: Boolean = true,
    val wordWrap: Boolean = false,
    val autoCloseBrackets: Boolean = true,
    val formatOnSave: Boolean = false,
    val trimTrailingWhitespace: Boolean = true,
    val terminalFontSize: Int = 13,
    val showTimestamps: Boolean = true,
    val autoSwitchToTerminalOnRun: Boolean = true,
    val autoScrollTerminal: Boolean = true,
    val saveBeforeRun: Boolean = true,
    val pythonBinary: String = "python3"
)

data class IdeUiState(
    val rootDir: File,
    val activeSection: IdeSection = IdeSection.EDITOR,
    val settingsCategory: SettingsCategory? = null,
    val settings: IdeSettings = IdeSettings(),
    val fileTree: List<FileNode> = emptyList(),
    val expandedDirs: Set<String> = emptySet(),
    val tabs: List<EditorTab> = emptyList(),
    val activeFile: File? = null,
    val consoleEntries: List<ConsoleEntry> = emptyList(),
    val problems: List<ProblemItem> = emptyList(),
    val bottomTab: BottomTab = BottomTab.TERMINAL,
    val isRunning: Boolean = false,
    val isDarkTheme: Boolean = true,
    val cursorLine: Int = 1,
    val cursorColumn: Int = 1
) {
    val activeTab: EditorTab?
        get() = tabs.firstOrNull { it.file.absolutePath == activeFile?.absolutePath }
}
