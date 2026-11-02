package com.hehcker.deviceinfo

import android.app.Application
import android.content.Context
import com.hehcker.deviceinfo.core.settings.SettingsManager
import com.hehcker.deviceinfo.core.shell.ShellExecutor
import org.lsposed.hiddenapibypass.HiddenApiBypass

class DeviceInfoApplication : Application() {
    val settings by lazy { SettingsManager(this) }

    override fun onCreate() {
        super.onCreate()
        ShellExecutor.init(settings)
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        runCatching {
            HiddenApiBypass.addHiddenApiExemptions("Landroid/view/Display;")
        }
    }
}

val Context.settings: SettingsManager
    get() = (applicationContext as DeviceInfoApplication).settings
