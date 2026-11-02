package com.hehcker.deviceinfo.data.memory

import kotlinx.serialization.Serializable

@Serializable
enum class StorageType { UFS, EMMC, NVME }

@Serializable
data class StorageDevice(
    val type: StorageType,
    val version: String? = null,
    val vendor: String? = null,
    val model: String? = null,
    val firmware: String? = null,
    // 0x01..0x0A 
    val lifeTimeA: Int? = null,
    val lifeTimeB: Int? = null,
    val lifeTimeC: Int? = null, // google shit, % used
    val preEolInfo: Int? = null,
)
