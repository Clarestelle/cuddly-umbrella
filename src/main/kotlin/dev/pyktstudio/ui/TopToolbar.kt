package dev.pyktstudio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pyktstudio.model.IdeUiState
import dev.pyktstudio.theme.LocalIdeColors

@Composable
fun TopToolbar(
    state: IdeUiState,
    onRun: () -> Unit,
    onStop: () -> Unit,
    onSave: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val colors = LocalIdeColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(colors.surface)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "PyKt Studio",
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = state.activeTab?.title ?: "未選取檔案",
                color = colors.textSecondary,
                fontSize = 13.sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(onClick = onSave, enabled = state.activeTab != null) {
                Icon(
                    Icons.Default.Save,
                    contentDescription = "儲存",
                    modifier = Modifier.size(16.dp),
                    tint = colors.textSecondary
                )
                Spacer(Modifier.width(6.dp))
                Text("儲存", color = colors.textPrimary, fontSize = 13.sp)
            }

            if (state.isRunning) {
                TextButton(
                    onClick = onStop,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = "停止",
                        modifier = Modifier.size(16.dp),
                        tint = colors.error
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("停止", color = colors.error, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                TextButton(
                    onClick = onRun,
                    enabled = state.activeTab != null,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "執行",
                        modifier = Modifier.size(16.dp),
                        tint = colors.accent
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("執行", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }

            IconButton(onClick = onToggleTheme) {
                Icon(
                    imageVector = if (state.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "切換主題",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.border)
    )
}
