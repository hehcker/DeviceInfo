package com.hehcker.deviceinfo.data.memory

import kotlinx.serialization.Serializable

@Serializable
data class MemoryInfo(
    val ram: RamInfo,
    val internalStorage: StorageInfo,
    val swaps: List<SwapInfo>,
    val swapTotal: Long = 0,
    val swapFree: Long = 0,
    val storageDevice: StorageDevice? = null,
)

@Serializable
data class RamInfo(
    val total: Long,
    val available: Long,
    val threshold: Long,
    val lowMemory: Boolean
)

@Serializable
data class StorageInfo(
    val total: Long,
    val available: Long,
    val free: Long
)

@Serializable
data class SwapInfo(
    val filename: String,
    val type: String,
    val size: Long,
    val used: Long,
    val priority: Int
)
