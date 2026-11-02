package com.hehcker.deviceinfo

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.hehcker.deviceinfo.ui.navigation.AppNavigation
import com.hehcker.deviceinfo.ui.splash.LocalSplashHandoff
import com.hehcker.deviceinfo.ui.splash.SplashHandoff
import com.hehcker.deviceinfo.ui.splash.SplashOverlay
import com.hehcker.deviceinfo.ui.theme.DeviceInfoTheme

class MainActivity : ComponentActivity() {
    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val playSplash = savedInstanceState == null
        splashScreen.setOnExitAnimationListener { it.remove() }

        setContent {
            DeviceInfoTheme {
                val handoff = remember { SplashHandoff(playing = playSplash) }
                CompositionLocalProvider(LocalSplashHandoff provides handoff) {
                    Box {
                        Scaffold(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            AppNavigation()
                        }
                        SplashOverlay(handoff)
                    }
                }
            }
        }
    }
}
