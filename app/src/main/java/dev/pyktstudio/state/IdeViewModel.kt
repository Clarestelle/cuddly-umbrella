package dev.pyktstudio.state

import dev.pyktstudio.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class IdeViewModel(private var rootDir: File) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm:ss")

    private val _state = MutableStateFlow(IdeUiState(rootDir = rootDir))
    val state: StateFlow<IdeUiState> = _state.asStateFlow()

    private var activeProcess: Process? = null

    init {
        ensureSampleFile()
        refreshFileTree()
        val initialFile = File(rootDir, "main.py")
        if (initialFile.exists()) {
            openFile(initialFile)
        }
    }

    private fun ensureSampleFile() {
        val mainFile = File(rootDir, "main.py")
        if (!mainFile.exists()) {
            mainFile.writeText(
                """
                # PyKt Studio 範例程式
                def greet(name: str) -> str:
                    return f"你好，{name}！歡迎使用 PyKt Studio。"

                if __name__ == "__main__":
                    print(greet("Kotlin 開發者"))
                    for i in range(1, 6):
                        print(f"第 {i} 次迴圈平方值: {i * i}")
                """.trimIndent() + "\n"
            )
        }
    }

    fun listProjects(): List<File> =
        rootDir.parentFile?.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name } ?: listOf(rootDir)

    fun switchProject(dir: File) {
        if (dir.absolutePath == rootDir.absolutePath) return
        stopProcess()
        rootDir = dir.apply { mkdirs() }
        _state.update { it.copy(rootDir = rootDir, tabs = emptyList(), activeFile = null, expandedDirs = emptySet()) }
        ensureSampleFile(); refreshFileTree()
        val initialFile = File(rootDir, "main.py")
        if (initialFile.exists()) openFile(initialFile)
    }

    fun createProject(name: String) {
        val clean = name.trim().replace(Regex("[^A-Za-z0-9_\\-\\u4e00-\\u9fff]"), "_")
        if (clean.isBlank()) return
        switchProject(File(rootDir.parentFile ?: rootDir, clean))
    }

    fun refreshFileTree() {
        val nodes = buildTree(rootDir, depth = 0)
        _state.update { it.copy(fileTree = nodes) }
    }

    private fun buildTree(dir: File, depth: Int): List<FileNode> {
        val children = dir.listFiles()
            ?.filterNot { it.name.startsWith(".") }
            ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            ?: return emptyList()

        return children.map { file ->
            FileNode(
                file = file,
                name = file.name,
                isDirectory = file.isDirectory,
                children = if (file.isDirectory) buildTree(file, depth + 1) else emptyList(),
                depth = depth
            )
        }
    }

    fun toggleDirectory(dir: File) {
        val key = dir.absolutePath
        _state.update { current ->
            val updated = if (key in current.expandedDirs) {
                current.expandedDirs - key
            } else {
                current.expandedDirs + key
            }
            current.copy(expandedDirs = updated)
        }
    }

    fun openFile(file: File) {
        if (file.isDirectory || !file.exists()) return
        val existing = _state.value.tabs.firstOrNull { it.file.absolutePath == file.absolutePath }
        if (existing != null) {
            _state.update { it.copy(activeFile = file) }
            return
        }
        val text = file.readText()
        val tab = EditorTab(
            file = file,
            title = file.name,
            content = text,
            savedContent = text
        )
        _state.update { current ->
            current.copy(
                tabs = current.tabs + tab,
                activeFile = file
            )
        }
        analyzeProblems(file, text)
    }

    fun closeTab(file: File) {
        _state.update { current ->
            val remaining = current.tabs.filterNot { it.file.absolutePath == file.absolutePath }
            val nextActive = when {
                current.activeFile?.absolutePath != file.absolutePath -> current.activeFile
                else -> remaining.lastOrNull()?.file
            }
            current.copy(tabs = remaining, activeFile = nextActive)
        }
    }

    fun updateActiveContent(newText: String) {
        val target = _state.value.activeFile ?: return
        _state.update { current ->
            val updatedTabs = current.tabs.map { tab ->
                if (tab.file.absolutePath == target.absolutePath) {
                    tab.copy(content = newText)
                } else tab
            }
            current.copy(tabs = updatedTabs)
        }
        analyzeProblems(target, newText)
    }

    fun saveActiveFile() {
        val tab = _state.value.activeTab ?: return
        tab.file.writeText(tab.content)
        _state.update { current ->
            val updated = current.tabs.map {
                if (it.file.absolutePath == tab.file.absolutePath) {
                    it.copy(savedContent = tab.content)
                } else it
            }
            current.copy(tabs = updated)
        }
        appendConsole(ConsoleKind.INFO, "已儲存 ${tab.title}")
    }

    fun createFile(name: String, parentDir: File = rootDir) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val newFile = File(parentDir, cleanName)
        if (!newFile.exists()) {
            newFile.parentFile?.mkdirs()
            newFile.writeText("")
            refreshFileTree()
            openFile(newFile)
        }
    }

    fun deleteFile(file: File) {
        if (!file.exists()) return
        file.deleteRecursively()
        closeTab(file)
        refreshFileTree()
    }

    fun runActiveFile() {
        val tab = _state.value.activeTab ?: return
        if (!tab.file.name.endsWith(".py")) {
            appendConsole(ConsoleKind.STDERR, "僅支援執行 .py Python 檔案")
            return
        }
        saveActiveFile()
        stopProcess()

        _state.update {
            it.copy(
                isRunning = true,
                bottomTab = BottomTab.CONSOLE,
                activeSection = if (it.settings.autoSwitchToTerminalOnRun) IdeSection.TERMINAL else it.activeSection
            )
        }
        appendConsole(ConsoleKind.INFO, "執行：${_state.value.settings.pythonBinary} ${tab.file.name}")

        scope.launch {
            try {
                val builder = ProcessBuilder(_state.value.settings.pythonBinary, tab.file.absolutePath)
                    .directory(rootDir)
                    .redirectErrorStream(false)

                val process = builder.start()
                activeProcess = process

                val stdoutJob = launch {
                    BufferedReader(InputStreamReader(process.inputStream)).useLines { lines ->
                        lines.forEach { appendConsole(ConsoleKind.STDOUT, it) }
                    }
                }
                val stderrJob = launch {
                    BufferedReader(InputStreamReader(process.errorStream)).useLines { lines ->
                        lines.forEach { appendConsole(ConsoleKind.STDERR, it) }
                    }
                }

                stdoutJob.join()
                stderrJob.join()
                val exitCode = process.waitFor()

                if (exitCode == 0) {
                    appendConsole(ConsoleKind.SUCCESS, "程序執行完成 (結束代碼 0)")
                } else {
                    appendConsole(ConsoleKind.STDERR, "程序異常結束 (結束代碼 $exitCode)")
                }
            } catch (ex: Exception) {
                appendConsole(ConsoleKind.STDERR, "無法啟動 Python 直譯器：${ex.message}")
            } finally {
                activeProcess = null
                _state.update { it.copy(isRunning = false) }
            }
        }
    }

    fun stopProcess() {
        activeProcess?.let { proc ->
            if (proc.isAlive) {
                proc.destroyForcibly()
                appendConsole(ConsoleKind.INFO, "已手動中止執行程序")
            }
        }
        activeProcess = null
        _state.update { it.copy(isRunning = false) }
    }

    fun clearConsole() {
        _state.update { it.copy(consoleEntries = emptyList()) }
    }

    fun selectSection(section: IdeSection) {
        _state.update { it.copy(activeSection = section) }
    }

    fun selectSettingsCategory(category: SettingsCategory?) {
        _state.update { it.copy(settingsCategory = category) }
    }

    fun updateSettings(transform: (IdeSettings) -> IdeSettings) {
        _state.update { it.copy(settings = transform(it.settings)) }
    }

    fun resetSettings() {
        _state.update { it.copy(settings = IdeSettings()) }
    }

    fun selectBottomTab(tab: BottomTab) {
        _state.update { it.copy(bottomTab = tab) }
    }

    fun toggleTheme() {
        _state.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun updateCursor(line: Int, column: Int) {
        _state.update { it.copy(cursorLine = line, cursorColumn = column) }
    }

    private fun appendConsole(kind: ConsoleKind, text: String) {
        val entry = ConsoleEntry(
            kind = kind,
            text = text,
            timestamp = LocalTime.now().format(timeFormat)
        )
        _state.update { it.copy(consoleEntries = it.consoleEntries + entry) }
    }

    private fun analyzeProblems(file: File, source: String) {
        if (!file.name.endsWith(".py")) return
        val issues = mutableListOf<ProblemItem>()
        source.lines().forEachIndexed { idx, line ->
            val trimmed = line.trim()
            if (line.contains("\t")) {
                issues += ProblemItem(
                    file = file,
                    line = idx + 1,
                    column = line.indexOf('\t') + 1,
                    severity = ProblemSeverity.WARNING,
                    message = "建議使用 4 個空格替代 Tab 縮排 (PEP 8)"
                )
            }
            if (Regex("^(def|class|if|elif|else|for|while|try|except|finally)\b.*").matches(trimmed) &&
                !trimmed.startsWith("#") && !trimmed.endsWith(":")
            ) {
                issues += ProblemItem(
                    file = file,
                    line = idx + 1,
                    column = line.length,
                    severity = ProblemSeverity.ERROR,
                    message = "區塊宣告結尾缺少冒號 ':'"
                )
            }
        }
        _state.update { it.copy(problems = issues) }
    }
}
