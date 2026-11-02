package com.hehcker.deviceinfo.core.settings

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsManager(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _useRoot = MutableStateFlow(prefs.getBoolean(KEY_USE_ROOT, false))
    val useRoot: StateFlow<Boolean> = _useRoot.asStateFlow()

    private val _useMegaBytes = MutableStateFlow(prefs.getBoolean(KEY_USE_MB, false))
    val useMegaBytes: StateFlow<Boolean> = _useMegaBytes.asStateFlow()

    fun setUseRoot(value: Boolean) {
        prefs.edit { putBoolean(KEY_USE_ROOT, value) }
        _useRoot.value = value
    }

    fun setUseMegaBytes(value: Boolean) {
        prefs.edit { putBoolean(KEY_USE_MB, value) }
        _useMegaBytes.value = value
    }

    private companion object {
        const val KEY_USE_ROOT = "use_root"
        const val KEY_USE_MB = "use_mb"
    }
}
