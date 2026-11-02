package com.hehcker.deviceinfo.ui.screen.data.viewModel

import android.app.Application
import android.text.format.Formatter
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hehcker.deviceinfo.data.DataRepository
import com.hehcker.deviceinfo.data.memory.MemoryInfo
import com.hehcker.deviceinfo.data.memory.SwapInfo
import com.hehcker.deviceinfo.settings
import com.hehcker.deviceinfo.ui.component.list.UiItem
import com.hehcker.deviceinfo.ui.component.list.addIfValid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

data class UsageUi(
    val fraction: Float,
    val percent: String,
    val summary: String,
)

data class SwapUi(
    val title: String,
    val path: String,
    val usage: UsageUi,
    val priority: String,
)

data class MemoryUiState(
    val ramUsage: UsageUi,
    val ramItems: List<UiItem>,
    val swaps: List<SwapUi>,
    val storageUsage: UsageUi,
    val storageItems: List<UiItem>,
)

class MemoryInfoViewModel(application: Application) : AndroidViewModel(application) {

    private val memoryInfo = flow {
        while (true) {
            emit(DataRepository.getMemoryInfo(application))
            delay(POLL_INTERVAL_MS)
        }
    }.flowOn(Dispatchers.IO)

    val uiState: StateFlow<MemoryUiState?> =
        combine(memoryInfo, application.settings.useMegaBytes, ::buildUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun buildUiState(info: MemoryInfo, useMegaBytes: Boolean): MemoryUiState {
        fun size(bytes: Long) = formatSize(bytes, useMegaBytes)
        fun usage(used: Long, total: Long): UsageUi {
            val fraction = if (total > 0) (used.toFloat() / total).coerceIn(0f, 1f) else 0f
            return UsageUi(fraction, "${(fraction * 100).toInt()}%", "${size(used)} / ${size(total)}")
        }

        val ram = info.ram
        val storage = info.internalStorage
        return MemoryUiState(
            ramUsage = usage(ram.total - ram.available, ram.total),
            ramItems = buildList {
                addIfValid("Available", size(ram.available))
                addIfValid("Low memory threshold", size(ram.threshold))
                addIfValid("Low memory", if (ram.lowMemory) "Yes" else "No")
            },
            swaps = info.swaps.map { swap ->
                SwapUi(
                    title = swapTitle(swap),
                    path = swap.filename,
                    usage = usage(swap.used, swap.size),
                    priority = "Priority ${swap.priority}",
                )
            },
            storageUsage = usage(storage.total - storage.available, storage.total),
            storageItems = buildList {
                addIfValid("Available", size(storage.available))
                // includes reserved blocks
                addIfValid("Free", size(storage.free))
            },
        )
    }

    private fun swapTitle(swap: SwapInfo) = when {
        "zram" in swap.filename -> "zram"
        swap.type.equals("partition", ignoreCase = true) -> "Swap partition"
        swap.type.equals("file", ignoreCase = true) -> "Swap file"
        else -> "Swap"
    }

    // decimal units like Formatter
    private fun formatSize(bytes: Long, useMegaBytes: Boolean): String =
        if (useMegaBytes) "%,d MB".format(bytes / 1_000_000)
        else Formatter.formatShortFileSize(getApplication(), bytes)

    private companion object {
        const val POLL_INTERVAL_MS = 2_000L
    }
}
