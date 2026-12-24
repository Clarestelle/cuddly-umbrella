# PyKt Studio — Kotlin Compose for Desktop Python IDE

這是一套以 **Kotlin 2.0 + Compose Multiplatform (Desktop)** 實作的 Python IDE 用戶界面。

## 目錄結構
- `settings.gradle.kts` — Gradle 專案設定
- `build.gradle.kts` — Compose Multiplatform 與 Coroutines 相依套件
- `src/main/kotlin/dev/pyktstudio/Main.kt` — 桌面視窗進入點
- `src/main/kotlin/dev/pyktstudio/theme/IdeTheme.kt` — 深/淺雙色主題
- `src/main/kotlin/dev/pyktstudio/model/IdeModels.kt` — 資料模型
- `src/main/kotlin/dev/pyktstudio/state/IdeViewModel.kt` — 狀態管理與 ProcessBuilder 執行
- `src/main/kotlin/dev/pyktstudio/ui/PythonSyntaxHighlighter.kt` — 即時語法高亮
- `src/main/kotlin/dev/pyktstudio/ui/TopToolbar.kt` — 工具列
- `src/main/kotlin/dev/pyktstudio/ui/FileExplorer.kt` — 專案檔案樹
- `src/main/kotlin/dev/pyktstudio/ui/CodeEditor.kt` — 獨立程式碼編輯器與分頁
- `src/main/kotlin/dev/pyktstudio/ui/TerminalView.kt` — 獨立終端機與執行輸出介面
- `src/main/kotlin/dev/pyktstudio/ui/gestures/IdeGestures.kt` — 模組化手勢修飾符
- `src/main/kotlin/dev/pyktstudio/ui/components/IdeComponents.kt` — 共用 UI 基礎元件
- `src/main/kotlin/dev/pyktstudio/ui/SettingsView.kt` — 獨立設定介面與子選項
- `src/main/kotlin/dev/pyktstudio/ui/IdeApp.kt` — 底部導覽列與獨立介面切換

## 啟動方式
1. 安裝 JDK 17+ 與 Python 3。
2. 以 IntelliJ IDEA 開啟本資料夾並同步 Gradle。
3. 執行 `./gradlew run` 即可開啟桌面 IDE 視窗。
