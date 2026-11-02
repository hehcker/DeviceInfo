package com.hehcker.deviceinfo.data.memory

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import androidx.annotation.WorkerThread
import com.hehcker.deviceinfo.core.shell.ShellExecutor

object MemoryInfoProvider {
    @WorkerThread
    fun get(context: Context): MemoryInfo {
        val memInfo = readMemInfo()
        return MemoryInfo(
            ram = getRamInfo(context),
            internalStorage = getInternalStorageInfo(),
            swaps = getSwaps(),
            swapTotal = memInfo["SwapTotal"] ?: 0,
            swapFree = memInfo["SwapFree"] ?: 0,
            storageDevice = StorageDeviceProvider.get(),
        )
    }

    private fun readMemInfo(): Map<String, Long> =
        ShellExecutor.readLines("/proc/meminfo").orEmpty().mapNotNull { line ->
            val name = line.substringBefore(':', "").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val kib = line.substringAfter(':').trim().substringBefore(' ').toLongOrNull()
                ?: return@mapNotNull null
            name to kib * 1024
        }.toMap()

    private fun getRamInfo(context: Context): RamInfo {
        val activityManager = context.getSystemService(ActivityManager::class.java)
        val info = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
        return RamInfo(
            total = info.totalMem,
            available = info.availMem,
            threshold = info.threshold,
            lowMemory = info.lowMemory
        )
    }

    private fun getInternalStorageInfo(): StorageInfo {
        val stat = StatFs(Environment.getDataDirectory().path)
        return StorageInfo(
            total = stat.totalBytes,
            available = stat.availableBytes,
            free = stat.freeBytes
        )
    }

    // Filename          Type        Size     Used    Priority
    // /dev/block/zram0  partition   4194300  1024    -2
    @WorkerThread
    private fun getSwaps(): List<SwapInfo> {
        val lines = ShellExecutor.readLines("/proc/swaps") ?: return emptyList()
        return lines.drop(1).mapNotNull { line ->
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size < 5) return@mapNotNull null
            SwapInfo(
                filename = parts[0],
                type = parts[1],
                size = (parts[2].toLongOrNull() ?: return@mapNotNull null) * 1024,
                used = (parts[3].toLongOrNull() ?: 0L) * 1024,
                priority = parts[4].toIntOrNull() ?: 0
            )
        }
    }
}
