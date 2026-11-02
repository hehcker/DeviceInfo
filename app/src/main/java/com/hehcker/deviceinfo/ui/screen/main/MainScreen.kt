package com.hehcker.deviceinfo.ui.screen.main

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import com.hehcker.deviceinfo.ui.splash.splashIconTarget
import com.hehcker.deviceinfo.ui.component.icon.AppIcon
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hehcker.deviceinfo.R
import com.hehcker.deviceinfo.data.DataRepository
import com.hehcker.deviceinfo.ui.component.header.main.InspectWarningHeader
import com.hehcker.deviceinfo.ui.component.icon.CircleIcon
import com.hehcker.deviceinfo.ui.component.list.InfoListItem
import com.hehcker.deviceinfo.ui.component.list.listGroup
import com.hehcker.deviceinfo.ui.navigation.Screen
import com.hehcker.deviceinfo.ui.theme.CustomColors.topBarColors

private data class MainEntry(
    val title: String,
    val subtitle: String,
    @param:DrawableRes val icon: Int,
    val colorIndex: Int,
    val screen: Screen,
)

private val mainEntries = listOf(
    MainEntry("Device", "Model, manufacturer, board, and hardware", R.drawable.ic_device, 0, Screen.DeviceInfo),
    MainEntry("System", "Android version, build details", R.drawable.ic_system, 1, Screen.SystemInfo),
    MainEntry("Display", "Display size, modes, hdr and other features", R.drawable.ic_display, 2, Screen.DisplayInfo),
    MainEntry("Battery", "Cycles, temperature, and health", R.drawable.ic_battery, 3, Screen.BatteryInfo),
    MainEntry("Memory", "RAM, storage, and swap usage", R.drawable.ic_memory, 4, Screen.MemoryInfo),
    MainEntry("sample", "samples", R.drawable.ic_back, 9, Screen.Sample),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onNavigate: (Screen) -> Unit) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val importedDump by DataRepository.importedDump.collectAsState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(size = 32.dp, modifier = Modifier.splashIconTarget())
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = importedDump?.deviceInfo?.model ?: "Device Info",
                            style = typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onNavigate(Screen.Settings) }) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_settings),
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = topBarColors,
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .background(topBarColors.containerColor)
                .padding(horizontal = 16.dp)
                .fillMaxSize(),
            contentPadding = innerPadding
        ) {
            listGroup {
                if (importedDump != null) {
                    item(key = "inspect_warning") { position ->
                        InspectWarningHeader(position)
                    }
                }
                items(mainEntries, key = { it.title }) { entry, position ->
                    InfoListItem(
                        headlineContent = {
                            Text(
                                text = entry.title,
                                style = typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        supportingContent = {
                            Text(
                                text = entry.subtitle,
                                style = typography.bodyMedium
                            )
                        },
                        leadingContent = {
                            CircleIcon(
                                icon = ImageVector.vectorResource(entry.icon),
                                contentDescription = entry.title,
                                colorIndex = entry.colorIndex
                            )
                        },
                        position = position,
                        onClick = { onNavigate(entry.screen) }
                    )
                }
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
