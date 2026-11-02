@file:OptIn(ExperimentalMaterial3Api::class)

package com.hehcker.deviceinfo.ui.screen.settings

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hehcker.deviceinfo.core.shell.ShellExecutor
import com.hehcker.deviceinfo.data.DataRepository
import com.hehcker.deviceinfo.settings
import com.hehcker.deviceinfo.ui.component.header.DataScreenHeader
import com.hehcker.deviceinfo.ui.component.icon.SwitchIcon
import com.hehcker.deviceinfo.ui.component.list.GroupPosition
import com.hehcker.deviceinfo.ui.component.list.InfoListItem
import com.hehcker.deviceinfo.ui.component.list.listGroup
import com.hehcker.deviceinfo.ui.theme.CustomColors.topBarColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = context.settings
    val useRoot by settings.useRoot.collectAsStateWithLifecycle()
    val useMegaBytes by settings.useMegaBytes.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(DataRepository.generateDump(context).toByteArray())
                    } ?: error("Can't open $uri")
                }.onFailure { it.printStackTrace() }.isSuccess
            }
            val message = if (success) "Exported successfully" else "Failed to export"
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val jsonString = try {
                context.contentResolver.openInputStream(it)?.use { stream ->
                    stream.bufferedReader().readText()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }

            if (jsonString != null && DataRepository.importDump(jsonString)) {
                Toast.makeText(context, "Imported successfully", Toast.LENGTH_SHORT).show()
                onBack()
            } else {
                Toast.makeText(context, "Failed to import", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun toggleRoot(enable: Boolean) {
        if (!enable) {
            settings.setUseRoot(false)
            return
        }
        // ask for root right away
        scope.launch {
            val granted = withContext(Dispatchers.IO) { ShellExecutor.requestRoot() }
            settings.setUseRoot(granted)
            if (!granted) Toast.makeText(context, "Root access denied", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            DataScreenHeader(
                title = "Settings",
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
            listGroup(title = "System Information") {
                item { position ->
                    InfoListItem(
                        headlineContent = {
                            Text(
                                "Export",
                                style = typography.titleMedium
                            )
                        },
                        supportingContent = { Text("Save data as human readable json") },
                        onClick = { exportLauncher.launch("di_export_${Build.MODEL}_${System.currentTimeMillis()}.json") },
                        position = position
                    )
                }
                item { position ->
                    InfoListItem(
                        headlineContent = {
                            Text(
                                "Load",
                                style = typography.titleMedium
                            )
                        },
                        supportingContent = { Text("Import json file to inspect another system") },
                        onClick = { importLauncher.launch(arrayOf("application/json", "application/octet-stream")) },
                        position = position
                    )
                }
            }
            listGroup(title = "Root", topSpacing = 20.dp) {
                item { position ->
                    SwitchItem(
                        title = "Use root",
                        summary = "Read data apps can't access: swap devices, storage chip and its wear",
                        checked = useRoot,
                        onCheckedChange = ::toggleRoot,
                        position = position
                    )
                }
            }
            listGroup(title = "Appearance", topSpacing = 20.dp) {
                item { position ->
                    SwitchItem(
                        title = "Sizes in megabytes",
                        summary = "Show memory and storage sizes in MB",
                        checked = useMegaBytes,
                        onCheckedChange = settings::setUseMegaBytes,
                        position = position
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchItem(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: GroupPosition,
) {
    InfoListItem(
        headlineContent = { Text(title, style = typography.titleMedium) },
        supportingContent = { Text(summary) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                thumbContent = { SwitchIcon(checked) },
            )
        },
        onClick = { onCheckedChange(!checked) },
        position = position
    )
}
