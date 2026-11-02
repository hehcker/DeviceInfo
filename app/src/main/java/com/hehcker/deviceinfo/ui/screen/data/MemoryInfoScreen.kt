@file:OptIn(ExperimentalMaterial3Api::class)

package com.hehcker.deviceinfo.ui.screen.data

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hehcker.deviceinfo.ui.component.header.DataScreenHeader
import com.hehcker.deviceinfo.ui.component.list.GroupPosition
import com.hehcker.deviceinfo.ui.component.list.InfoListItem
import com.hehcker.deviceinfo.ui.component.list.listGroup
import com.hehcker.deviceinfo.ui.screen.data.viewModel.MemoryInfoViewModel
import com.hehcker.deviceinfo.ui.screen.data.viewModel.UsageUi
import com.hehcker.deviceinfo.ui.theme.CustomColors.topBarColors

@Composable
fun MemoryInfoScreen(
    onBack: () -> Unit,
    viewModel: MemoryInfoViewModel = viewModel(
        factory = ViewModelProvider.AndroidViewModelFactory.getInstance(
            LocalContext.current.applicationContext as android.app.Application
        )
    )
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    LaunchedEffect(Unit) { scrollBehavior.state.heightOffset = scrollBehavior.state.heightOffsetLimit }

    // no polling in background
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            DataScreenHeader(
                title = "Memory",
                onBack = onBack,
                scrollBehavior = scrollBehavior
            )
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) { innerPadding ->
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .background(topBarColors.containerColor)
                .padding(horizontal = 16.dp)
                .fillMaxSize(),
            contentPadding = innerPadding
        ) {
            val ui = state ?: return@LazyColumn

            item { Spacer(modifier = Modifier.height(16.dp)) }

            listGroup(title = "RAM") {
                item { position -> UsageItem("Usage", ui.ramUsage, position) }
                items(ui.ramItems) { item, position ->
                    InfoListItem(label = item.label, value = item.value, position = position)
                }
            }

            // needs root
            listGroup(title = "Swap", topSpacing = 20.dp) {
                items(ui.swaps) { swap, position ->
                    UsageItem(
                        label = swap.title,
                        usage = swap.usage,
                        position = position,
                        details = "${swap.path} · ${swap.priority}"
                    )
                }
            }

            listGroup(title = "Internal storage", topSpacing = 20.dp) {
                item { position -> UsageItem("Usage", ui.storageUsage, position) }
                items(ui.storageItems) { item, position ->
                    InfoListItem(label = item.label, value = item.value, position = position)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun UsageItem(
    label: String,
    usage: UsageUi,
    position: GroupPosition,
    details: String? = null,
) {
    InfoListItem(
        headlineContent = {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = label, style = typography.titleMedium)
                    Text(
                        text = usage.percent,
                        style = typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { usage.fraction },
                    modifier = Modifier.fillMaxWidth(),
                    strokeCap = StrokeCap.Round,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = usage.summary,
                    style = typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (details != null) {
                    Text(
                        text = details,
                        style = typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        position = position
    )
}
