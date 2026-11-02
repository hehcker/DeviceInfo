package com.hehcker.deviceinfo.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.hehcker.deviceinfo.ui.screen.data.BatteryInfoScreen
import com.hehcker.deviceinfo.ui.screen.data.MemoryInfoScreen
import com.hehcker.deviceinfo.ui.screen.main.MainScreen
import com.hehcker.deviceinfo.ui.screen.settings.SettingsScreen
import com.hehcker.deviceinfo.ui.screen.data.DeviceInfoScreen
import com.hehcker.deviceinfo.ui.screen.data.SystemInfoScreen
import com.hehcker.deviceinfo.ui.screen.data.DisplayInfoScreen
import com.hehcker.deviceinfo.ui.screen.data.SampleScreen

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppNavigation() {
    val backStack = remember { mutableStateListOf<Screen>(Screen.Main) }
    val density = LocalDensity.current
    val offsetPx = with(density) { ACTIVITY_TRANSITION_OFFSET.roundToPx() }
    val marginPx = with(density) { PREDICTIVE_BACK_MARGIN.roundToPx() }
    val scrim = Color.Black.copy(
        alpha = if (isSystemInDarkTheme()) PREDICTIVE_BACK_SCRIM_DARK else PREDICTIVE_BACK_SCRIM_LIGHT
    )

    fun push(screen: Screen) {
        if (backStack.last() != screen) backStack.add(screen)
    }

    fun pop() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    NavDisplay(
        backStack = backStack,
        onBack = ::pop,
        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            rememberPredictiveBackDecorator(),
        ),
        transitionSpec = { activityOpenTransition(offsetPx) },
        popTransitionSpec = { activityCloseTransition(offsetPx) },
        predictivePopTransitionSpec = { swipeEdge ->
            activityPredictiveBack(swipeEdge, offsetPx, marginPx, scrim)
        },
        entryProvider = entryProvider {
            entry<Screen.Main> {
                MainScreen(
                    onNavigate = ::push
                )
            }
            entry<Screen.Settings> {
                SettingsScreen(
                    onBack = ::pop
                )
            }
            entry<Screen.DeviceInfo> {
                DeviceInfoScreen(
                    onBack = ::pop
                )
            }
            entry<Screen.SystemInfo> {
                SystemInfoScreen(
                    onBack = ::pop
                )
            }
            entry<Screen.DisplayInfo> {
                DisplayInfoScreen(
                    onBack = ::pop
                )
            }
            entry<Screen.BatteryInfo> {
                BatteryInfoScreen(
                    onBack = ::pop
                )
            }
            entry<Screen.MemoryInfo> {
                MemoryInfoScreen(
                    onBack = ::pop
                )
            }
            entry<Screen.Sample> {
                SampleScreen(
                    onBack = ::pop
                )
            }
        }
    )
}
