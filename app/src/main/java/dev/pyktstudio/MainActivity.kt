package dev.pyktstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import dev.pyktstudio.state.IdeViewModel
import dev.pyktstudio.ui.IdeApp
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val workspaceDir = remember {
                File(getExternalFilesDir(null), "PyKtWorkspace").apply { mkdirs() }
            }
            val viewModel = remember { IdeViewModel(workspaceDir) }
            IdeApp(viewModel = viewModel)
        }
    }
}
