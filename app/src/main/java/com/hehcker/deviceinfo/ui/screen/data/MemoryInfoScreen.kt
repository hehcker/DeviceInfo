@file:OptIn(ExperimentalMaterial3Api::class)

package com.hehcker.deviceinfo.ui.screen.data

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hehcker.deviceinfo.ui.component.header.DataScreenHeader
import com.hehcker.deviceinfo.ui.component.list.InfoListItem
import com.hehcker.deviceinfo.ui.component.list.UsageListItem
import com.hehcker.deviceinfo.ui.component.list.listGroup
import com.hehcker.deviceinfo.ui.screen.data.viewModel.MemoryInfoViewModel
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
                item { position -> UsageListItem("Usage", ui.ramUsage, position) }
                items(ui.ramItems) { item, position ->
                    InfoListItem(label = item.label, value = item.value, position = position)
                }
            }

            // per-device lines need root
            listGroup(title = "Swap", topSpacing = 20.dp) {
                items(ui.swaps) { swap, position ->
                    UsageListItem(swap.label, swap.usage, position)
                }
            }

            listGroup(title = "Internal storage", topSpacing = 20.dp) {
                item { position -> UsageListItem("Usage", ui.storageUsage, position) }
                items(ui.storageItems) { item, position ->
                    InfoListItem(label = item.label, value = item.value, position = position)
                }
            }

            listGroup(title = "Storage device", topSpacing = 20.dp) {
                items(ui.deviceItems) { item, position ->
                    InfoListItem(label = item.label, value = item.value, position = position)
                }
                items(ui.lifeTimes) { lifeTime, position ->
                    UsageListItem(lifeTime.label, lifeTime.usage, position)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
