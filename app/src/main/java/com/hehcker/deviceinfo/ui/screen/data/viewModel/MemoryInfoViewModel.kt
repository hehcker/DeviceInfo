package com.hehcker.deviceinfo.ui.screen.data.viewModel

import android.app.Application
import android.text.format.Formatter
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hehcker.deviceinfo.data.DataRepository
import com.hehcker.deviceinfo.data.memory.MemoryInfo
import com.hehcker.deviceinfo.data.memory.StorageDevice
import com.hehcker.deviceinfo.data.memory.StorageType
import com.hehcker.deviceinfo.data.memory.SwapInfo
import com.hehcker.deviceinfo.settings
import com.hehcker.deviceinfo.ui.component.list.UiItem
import com.hehcker.deviceinfo.ui.component.list.UsageUi
import com.hehcker.deviceinfo.ui.component.list.addIfValid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.io.File

data class LabeledUsage(val label: String, val usage: UsageUi)

data class MemoryUiState(
    val ramUsage: UsageUi,
    val ramItems: List<UiItem>,
    val swaps: List<LabeledUsage>,
    val storageUsage: UsageUi,
    val storageItems: List<UiItem>,
    val deviceItems: List<UiItem>,
    val lifeTimes: List<LabeledUsage>,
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
        fun usage(used: Long, total: Long, details: String? = null): UsageUi {
            val fraction = if (total > 0) (used.toFloat() / total).coerceIn(0f, 1f) else 0f
            return UsageUi(
                fraction = fraction,
                percent = "${(fraction * 100).toInt()}%",
                summary = "${size(used)} / ${size(total)}",
                details = details,
            )
        }

        val ram = info.ram
        val storage = info.internalStorage
        val device = info.storageDevice
        return MemoryUiState(
            ramUsage = usage(ram.total - ram.available, ram.total),
            ramItems = buildList {
                addIfValid("Available", size(ram.available))
                addIfValid("Low memory threshold", size(ram.threshold))
                addIfValid("Low memory", if (ram.lowMemory) "Yes" else "No")
            },
            swaps = buildList {
                if (info.swaps.size != 1 && info.swapTotal > 0) {
                    add(LabeledUsage("Total", usage(info.swapTotal - info.swapFree, info.swapTotal)))
                }
                info.swaps.forEach { swap ->
                    val details = "${File(swap.filename).name}"
                    add(LabeledUsage(swapTitle(swap), usage(swap.used, swap.size, details)))
                }
            },
            storageUsage = usage(storage.total - storage.available, storage.total),
            storageItems = buildList {
                addIfValid("Available", size(storage.available))
                addIfValid("Free", size(storage.free))
            },
            deviceItems = buildList {
                if (device == null) return@buildList
                addIfValid("Type", listOfNotNull(typeName(device.type), device.version).joinToString(" "))
                addIfValid("Manufacturer", device.vendor)
                addIfValid("Model", device.model)
                addIfValid("Firmware", device.firmware)
                addIfValid("Pre-EOL info", preEolText(device.preEolInfo))
            },
            lifeTimes = device?.let(::lifeTimeUsages).orEmpty(),
        )
    }

    private fun swapTitle(swap: SwapInfo) = when {
        "zram" in swap.filename -> "zram"
        swap.type.equals("partition", ignoreCase = true) -> "Swap partition"
        swap.type.equals("file", ignoreCase = true) -> "Swap file"
        else -> "Swap"
    }

    private fun typeName(type: StorageType) = when (type) {
        StorageType.UFS -> "UFS"
        StorageType.EMMC -> "eMMC"
        StorageType.NVME -> "NVMe"
    }

    private fun lifeTimeUsages(device: StorageDevice): List<LabeledUsage> = buildList {
        val emmc = device.type == StorageType.EMMC
        device.lifeTimeA?.let(::jedecLifeTime)?.let {
            add(LabeledUsage("Remaining life A", if (emmc) it.copy(details = "SLC") else it))
        }
        device.lifeTimeB?.let(::jedecLifeTime)?.let {
            add(LabeledUsage("Remaining life B", if (emmc) it.copy(details = "MLC/TLC") else it))
        }
        device.lifeTimeC?.let { used ->
            add(LabeledUsage("Remaining life C",
                UsageUi(fraction = (100 - used) / 100f, percent = "${100 - used}%", summary = "$used% used")
            ))
        }
    }

    // 0x05 = 40-50% used = 50-60% left
    private fun jedecLifeTime(value: Int): UsageUi? = when (value) {
        in 1..10 -> UsageUi(
            fraction = (10 - value) / 10f,
            percent = "${(10 - value) * 10}–${(11 - value) * 10}%",
            summary = "${(value - 1) * 10}–${value * 10}% used",
        )
        0x0B -> UsageUi(fraction = 0f, percent = "0%", summary = "Estimated life exceeded")
        else -> null
    }

    private fun preEolText(value: Int?) = when (value) {
        1 -> "Normal"
        2 -> "Warning: 80% of reserved blocks used"
        3 -> "Critical: 90% of reserved blocks used"
        else -> null
    }

    private fun formatSize(bytes: Long, useMegaBytes: Boolean): String =
        if (useMegaBytes) "%,d MB".format(bytes / 1_000_000)
        else Formatter.formatShortFileSize(getApplication(), bytes)

    private companion object {
        const val POLL_INTERVAL_MS = 2_000L
    }
}
