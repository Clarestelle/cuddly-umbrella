package dev.pyktstudio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.pyktstudio.model.IdeSection
import dev.pyktstudio.state.IdeViewModel
import dev.pyktstudio.theme.LocalIdeColors
import dev.pyktstudio.theme.PyKtIdeTheme
import dev.pyktstudio.ui.components.IdeBottomNavBar
import dev.pyktstudio.ui.components.IdeStatusFooter
import dev.pyktstudio.ui.gestures.ideHorizontalResize
import dev.pyktstudio.ui.gestures.ideSwipeNavigation

@Composable
fun IdeApp(viewModel: IdeViewModel) {
    val state by viewModel.state.collectAsState()
    var sidebarWidth by remember { mutableStateOf(240.dp) }
    val sections = IdeSection.entries

    fun navigateBySwipe(delta: Int) {
        val nextIndex = sections.indexOf(state.activeSection) + delta
        if (nextIndex in sections.indices) {
            viewModel.selectSection(sections[nextIndex])
        }
    }

    PyKtIdeTheme(darkTheme = state.isDarkTheme) {
        val colors = LocalIdeColors.current

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
        ) {
            // 依底部導覽列或水平滑動手勢切換三個獨立全高介面
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .ideSwipeNavigation(
                        enabled = state.settings.gesturesEnabled &&
                            !(state.activeSection == IdeSection.SETTINGS && state.settingsCategory != null),
                        onSwipeLeft = { navigateBySwipe(1) },
                        onSwipeRight = { navigateBySwipe(-1) }
                    )
            ) {
                when (state.activeSection) {
                    IdeSection.EDITOR -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            TopToolbar(
                                state = state,
                                onRun = { viewModel.runActiveFile() },
                                onStop = { viewModel.stopProcess() },
                                onSave = { viewModel.saveActiveFile() },
                                onToggleTheme = { viewModel.toggleTheme() },
                                projects = viewModel.listProjects(),
                                onSwitchProject = viewModel::switchProject,
                                onCreateProject = viewModel::createProject
                            )

                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                FileExplorer(
                                    state = state,
                                    modifier = Modifier.width(sidebarWidth),
                                    onToggleDir = viewModel::toggleDirectory,
                                    onOpenFile = viewModel::openFile,
                                    onCreateFile = viewModel::createFile,
                                    onDeleteFile = viewModel::deleteFile
                                )

                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(colors.border)
                                        .ideHorizontalResize { deltaDp ->
                                            sidebarWidth = (sidebarWidth.value + deltaDp).coerceIn(180f, 420f).dp
                                        }
                                )

                                CodeEditorPane(
                                    state = state,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onSelectTab = viewModel::openFile,
                                    onCloseTab = viewModel::closeTab,
                                    onContentChange = viewModel::updateActiveContent,
                                    onSaveShortcut = viewModel::saveActiveFile,
                                    onRunShortcut = viewModel::runActiveFile
                                )
                            }

                            IdeStatusFooter(
                                items = listOf(
                                    "第 ${state.cursorLine} 行，第 ${state.cursorColumn} 欄",
                                    "空格: ${state.settings.indentSize}",
                                    "UTF-8",
                                    "Python 3"
                                )
                            )
                        }
                    }

                    IdeSection.TERMINAL -> {
                        TerminalView(
                            state = state,
                            onSelectTab = viewModel::selectBottomTab,
                            onRun = { viewModel.runActiveFile() },
                            onClearConsole = viewModel::clearConsole,
                            onBackToEditor = { viewModel.selectSection(IdeSection.EDITOR) }
                        )
                    }

                    IdeSection.SETTINGS -> {
                        SettingsView(
                            state = state,
                            onSelectCategory = viewModel::selectSettingsCategory,
                            onToggleTheme = viewModel::toggleTheme,
                            onUpdateSettings = viewModel::updateSettings,
                            onResetSettings = viewModel::resetSettings
                        )
                    }
                }
            }

            IdeBottomNavBar(
                activeSection = state.activeSection,
                onSelectSection = { section ->
                    viewModel.selectSection(section)
                    if (section == IdeSection.SETTINGS) {
                        viewModel.selectSettingsCategory(null)
                    }
                }
            )
        }
    }
}
