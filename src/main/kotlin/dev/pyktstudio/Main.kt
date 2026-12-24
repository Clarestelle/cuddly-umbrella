package dev.pyktstudio

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.pyktstudio.state.IdeViewModel
import dev.pyktstudio.ui.IdeApp
import java.io.File

fun main() = application {
    val workspaceDir = remember {
        val sampleDir = File(System.getProperty("user.home"), "PyKtWorkspace")
        if (!sampleDir.exists()) sampleDir.mkdirs()
        sampleDir
    }
    val viewModel = remember { IdeViewModel(workspaceDir) }
    val windowState = rememberWindowState(width = 1360.dp, height = 860.dp)

    Window(
        onCloseRequest = {
            viewModel.stopProcess()
            exitApplication()
        },
        state = windowState,
        title = "PyKt Studio — Python IDE"
    ) {
        IdeApp(viewModel = viewModel)
    }
}
