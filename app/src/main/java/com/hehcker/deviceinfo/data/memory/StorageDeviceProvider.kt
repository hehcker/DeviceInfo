package com.hehcker.deviceinfo.data.memory

import android.os.SystemProperties
import android.util.Log
import androidx.annotation.WorkerThread
import com.hehcker.deviceinfo.core.shell.ShellExecutor
import com.hehcker.deviceinfo.core.sysfs.SysFs
import java.io.File

// ufs: health_descriptor/ (upstream), health/ (google), scsi_host/hostN/lt (samsung)
// emmc: life_time, pre_eol_info on the card
// huawei: /proc/bootdevice/
object StorageDeviceProvider {
    private const val TAG = "StorageDeviceProvider"

    private val UFS_HINT = Regex("ufs", RegexOption.IGNORE_CASE)
    private val EMMC_HINT = Regex("mmc|sdhci|sdio|msdc", RegexOption.IGNORE_CASE)
    private val SCSI_HOST = Regex("/host(\\d+)/")

    @Volatile
    private var cache: Pair<Boolean, StorageDevice?>? = null

    @WorkerThread
    fun get(): StorageDevice? {
        val root = ShellExecutor.rootEnabled
        cache?.let { (cachedRoot, device) -> if (cachedRoot == root) return device }
        val device = runCatching { detect() }
            .onFailure { Log.w(TAG, "Storage device detection failed", it) }
            .getOrNull()
        cache = root to device
        return device
    }

    private fun detect(): StorageDevice? {
        val disk = findDataDisk()
        val diskName = disk?.substringAfterLast('/')
        val type = when {
            diskName == null -> null
            diskName.startsWith("mmcblk") || "/mmc_host/" in disk -> StorageType.EMMC
            diskName.startsWith("nvme") -> StorageType.NVME
            diskName.startsWith("sd") -> StorageType.UFS
            else -> null
        } ?: typeFromBootDevice() ?: return null

        val diskPath = disk ?: when (type) {
            StorageType.UFS -> SysFs.resolve("/sys/block/sda")
            StorageType.EMMC -> SysFs.resolve("/sys/block/mmcblk0")
            StorageType.NVME -> null
        }
        val device = when (type) {
            StorageType.UFS -> readUfs(diskPath)
            StorageType.EMMC -> readEmmc(diskPath)
            StorageType.NVME -> readNvme(diskPath)
        }
        return withProcBootDevice(device)
    }

    private fun findDataDisk(): String? {
        val majorMinor = File("/proc/self/mountinfo").useLines { lines ->
            lines.map { it.split(' ') }.firstOrNull { it.size > 4 && it[4] == "/data" }?.get(2)
        } ?: return null

        var path = SysFs.resolve("/sys/dev/block/$majorMinor") ?: return null
        var depth = 0
        while ("/virtual/" in path) {
            if (depth++ > 4) return null
            val slave = SysFs.list("$path/slaves")?.firstOrNull() ?: return null
            path = SysFs.resolve("$path/slaves/$slave") ?: return null
        }
        // .../block/sda/sda32 -> .../block/sda
        val parent = path.substringBeforeLast('/')
        return if (parent.substringBeforeLast('/').endsWith("/block")) parent else path
    }

    // 1d84000.ufshc, soc/11270000.ufshci
    private fun typeFromBootDevice(): StorageType? {
        val bootDevice = listOf("ro.boot.bootdevice", "ro.boot.boot_devices")
            .joinToString(" ") { runCatching { SystemProperties.get(it) }.getOrNull().orEmpty() }
        return when {
            UFS_HINT.containsMatchIn(bootDevice) -> StorageType.UFS
            EMMC_HINT.containsMatchIn(bootDevice) -> StorageType.EMMC
            else -> when (SysFs.read("/proc/bootdevice/type")?.toIntOrNull()) {
                1 -> StorageType.UFS
                0 -> StorageType.EMMC
                else -> null
            }
        }
    }

    private fun readUfs(disk: String?): StorageDevice {
        // .../1d84000.ufshc/host0/target0:0:0/0:0:0:0
        val scsi = disk?.let { SysFs.resolve("$it/device") }
        val hostMatch = scsi?.let { SCSI_HOST.find(it) }
        val host = hostMatch?.let { scsi.substring(0, it.range.first) }
        val scsiHost = hostMatch?.let { "/sys/class/scsi_host/host${it.groupValues[1]}" }

        fun scsi(name: String) = scsi?.let { SysFs.read("$it/$name") }
        fun host(name: String) = host?.let { SysFs.read("$it/$name") }
        fun scsiHost(name: String) = scsiHost?.let { SysFs.read("$it/$name") }

        val version = host("device_descriptor/specification_version")?.let(::parseHex)
            ?: scsi("spec_version")?.let(::parseHex)
        val manufacturerId = (host("device_descriptor/manufacturer_id")
            ?: scsiHost("man_id") ?: scsi("man_id"))?.let(::parseHex)

        return StorageDevice(
            type = StorageType.UFS,
            version = version?.let(::ufsVersion),
            vendor = scsi("vendor")?.let(::vendorName) ?: manufacturerId?.let(UFS_VENDORS::get),
            model = scsi("model") ?: host("string_descriptors/product_name"),
            firmware = scsi("rev") ?: host("string_descriptors/product_revision"),
            lifeTimeA = (host("health_descriptor/life_time_estimation_a") ?: host("health/lifetimeA")
                ?: scsiHost("lt"))?.let(::parseLifeTime),
            lifeTimeB = (host("health_descriptor/life_time_estimation_b") ?: host("health/lifetimeB"))
                ?.let(::parseLifeTime),
            lifeTimeC = (host("health_descriptor/life_time_estimation_c") ?: host("health/lifetimeC"))
                ?.let(::parseHex)?.takeIf { it in 0..100 },
            preEolInfo = (host("health_descriptor/eol_info") ?: host("health/eol"))?.let(::parsePreEol),
        )
    }

    private fun readEmmc(disk: String?): StorageDevice {
        // .../mmc_host/mmc0/mmc0:0001
        val card = disk?.let { SysFs.resolve("$it/device") }
        fun card(name: String) = card?.let { SysFs.read("$it/$name") }

        val lifeTime = card("life_time")?.split(Regex("\\s+"))
        return StorageDevice(
            type = StorageType.EMMC,
            version = card("rev")?.let(::parseHex)?.let(::emmcVersion),
            vendor = card("manfid")?.let(::parseHex)?.let(EMMC_VENDORS::get),
            model = card("name"),
            firmware = card("fwrev"),
            lifeTimeA = (lifeTime?.getOrNull(0) ?: card("life_time_est_typ_a"))?.let(::parseLifeTime),
            lifeTimeB = (lifeTime?.getOrNull(1) ?: card("life_time_est_typ_b"))?.let(::parseLifeTime),
            preEolInfo = card("pre_eol_info")?.let(::parsePreEol),
        )
    }

    private fun readNvme(disk: String?): StorageDevice {
        val controller = disk?.let { SysFs.resolve("$it/device") }
        fun controller(name: String) = controller?.let { SysFs.read("$it/$name") }
        return StorageDevice(
            type = StorageType.NVME,
            model = controller("model"),
            firmware = controller("firmware_rev"),
        )
    }

    // hisilicon trash
    private fun withProcBootDevice(device: StorageDevice): StorageDevice {
        val complete = device.vendor != null && device.model != null &&
            device.lifeTimeA != null && device.lifeTimeB != null && device.preEolInfo != null
        if (complete || SysFs.read("/proc/bootdevice/type") == null) return device
        fun proc(name: String) = SysFs.read("/proc/bootdevice/$name")

        val vendors = if (device.type == StorageType.UFS) UFS_VENDORS else EMMC_VENDORS
        return device.copy(
            vendor = device.vendor ?: proc("manfid")?.let(::parseHex)?.let(vendors::get),
            model = device.model ?: proc("product_name"),
            lifeTimeA = device.lifeTimeA ?: proc("life_time_est_typ_a")?.let(::parseLifeTime),
            lifeTimeB = device.lifeTimeB ?: proc("life_time_est_typ_b")?.let(::parseLifeTime),
            preEolInfo = device.preEolInfo ?: proc("pre_eol_info")?.let(::parsePreEol),
        )
    }

    // with or without 0x
    private fun parseHex(raw: String): Int? =
        raw.trim().removePrefix("0x").removePrefix("0X").toIntOrNull(16)

    // samsung prints it as %u or %x depending on kernel
    private fun parseLifeTime(raw: String): Int? {
        val value = raw.trim().lowercase()
        val parsed = if (value.startsWith("0x")) value.drop(2).toIntOrNull(16)
        else value.toIntOrNull() ?: value.toIntOrNull(16)
        return parsed?.takeIf { it in 0..0x0B }
    }

    private fun parsePreEol(raw: String): Int? = parseHex(raw)?.takeIf { it in 0..3 }

    // 0x0310 -> 3.1
    private fun ufsVersion(bcd: Int): String? =
        if (bcd <= 0) null else "${bcd shr 8}.${(bcd shr 4) and 0xF}"

    // ref: mmc-utils
    private fun emmcVersion(rev: Int): String? = when (rev) {
        0 -> "4.0"
        1 -> "4.1"
        2 -> "4.2"
        3 -> "4.3"
        5 -> "4.41"
        6 -> "4.5"
        7 -> "5.0"
        8, 9 -> "5.1"
        else -> null
    }

    private fun vendorName(raw: String): String {
        val vendor = raw.trim()
        val key = vendor.lowercase()
        return when {
            "samsung" in key -> "Samsung"
            "hynix" in key -> "SK hynix"
            "micron" in key -> "Micron"
            "kioxia" in key -> "Kioxia"
            "toshiba" in key -> "Toshiba"
            key == "wdc" || "western" in key -> "Western Digital"
            "sandisk" in key -> "SanDisk"
            "ymtc" in key -> "YMTC"
            else -> vendor
        }
    }

    // ref: ufs_quirks.h
    private val UFS_VENDORS = mapOf(
        0x01CE to "Samsung",
        0x01AD to "SK hynix",
        0x012C to "Micron",
        0x0198 to "Kioxia",
        0x0145 to "Western Digital",
        0x08B6 to "HiSilicon",
    )

    // ref: mmc core quirks, mmc-utils
    private val EMMC_VENDORS = mapOf(
        0x11 to "Kioxia",
        0x13 to "Micron",
        0x15 to "Samsung",
        0x45 to "SanDisk",
        0x70 to "Kingston",
        0x90 to "SK hynix",
        0xFE to "Micron",
    )
}
