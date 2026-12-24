package dev.pyktstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.pyktstudio.model.IdeSection
import dev.pyktstudio.theme.LocalIdeColors

@Composable
fun IdeBottomNavBar(
    activeSection: IdeSection,
    onSelectSection: (IdeSection) -> Unit
) {
    val colors = LocalIdeColors.current
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(colors.surface)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IdeSection.entries.forEach { section ->
            val selected = activeSection == section
            val icon = when (section) {
                IdeSection.EDITOR -> Icons.Default.Code
                IdeSection.TERMINAL -> Icons.Default.Terminal
                IdeSection.SETTINGS -> Icons.Default.Settings
            }
            Column(
                modifier = Modifier
                    .width(112.dp)
                    .fillMaxHeight()
                    .clickable { onSelectSection(section) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(2.dp)
                        .background(if (selected) colors.accent else colors.surface)
                )
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = section.label,
                        tint = if (selected) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = section.label,
                        color = if (selected) colors.accent else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
fun IdeSettingsNavRow(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val colors = LocalIdeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(description, color = colors.textSecondary, fontSize = 12.sp)
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
}

@Composable
fun IdeSubScreenHeader(
    title: String,
    description: String,
    backLabel: String = "返回設定",
    onBack: () -> Unit
) {
    val colors = LocalIdeColors.current
    Row(
        modifier = Modifier
            .clickable(onClick = onBack)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.ChevronLeft,
            contentDescription = backLabel,
            tint = colors.accent,
            modifier = Modifier.size(18.dp)
        )
        Text(backLabel, color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
    Text(title, color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    Text(description, color = colors.textSecondary, fontSize = 12.sp)
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
}

@Composable
fun IdeSettingsToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalIdeColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(description, color = colors.textSecondary, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun IdeSettingsSliderRow(
    title: String,
    value: Int,
    range: ClosedFloatingPointRange<Float>,
    unit: String = "px",
    onValueChange: (Int) -> Unit
) {
    val colors = LocalIdeColors.current
    Text("$title：$value $unit", color = colors.textPrimary, fontSize = 14.sp)
    Slider(
        value = value.toFloat(),
        onValueChange = { onValueChange(it.toInt()) },
        valueRange = range
    )
}

@Composable
fun IdeStatusFooter(items: List<String>) {
    val colors = LocalIdeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .background(colors.surface)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items.forEach { text ->
            Text(text, color = colors.textSecondary, fontSize = 11.sp)
        }
    }
}
