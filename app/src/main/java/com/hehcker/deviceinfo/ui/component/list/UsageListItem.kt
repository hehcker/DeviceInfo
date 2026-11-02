package com.hehcker.deviceinfo.ui.component.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

data class UsageUi(
    // 0..1
    val fraction: Float,
    val percent: String,
    val summary: String,
    val details: String? = null,
) {
    val copyText: String
        get() = listOf(percent, summary, details.orEmpty()).filter { it.isNotBlank() }.joinToString(", ")
}

// list item with a progress bar
@Composable
fun UsageListItem(
    label: String,
    usage: UsageUi,
    position: GroupPosition,
    modifier: Modifier = Modifier,
    enableCopyMenu: Boolean = true,
) {
    CopyMenuBox(label = label, value = usage.copyText, enabled = enableCopyMenu) { isMenuOpen, onLongClick ->
        InfoListItem(
            headlineContent = { UsageContent(label, usage) },
            modifier = modifier,
            position = position,
            isMenuOpen = isMenuOpen,
            onLongClick = onLongClick
        )
    }
}

@Composable
private fun UsageContent(label: String, usage: UsageUi) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = typography.titleMedium)
            Text(text = usage.percent, style = typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { usage.fraction },
            modifier = Modifier.fillMaxWidth(),
            strokeCap = StrokeCap.Round,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = usage.summary, style = typography.bodySmall, color = secondary)
            if (!usage.details.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = usage.details,
                    style = typography.bodySmall,
                    color = secondary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}
