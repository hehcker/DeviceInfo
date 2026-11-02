package com.hehcker.deviceinfo.core.sysfs

import android.system.Os
import androidx.annotation.WorkerThread
import com.hehcker.deviceinfo.core.shell.ShellExecutor
import java.io.File
import java.nio.file.Paths

object SysFs {

    @WorkerThread
    fun read(path: String): String? =
        ShellExecutor.readLines(path, logFailures = false)?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }

    // /sys/block/sda -> /sys/devices/platform/.../block/sda
    @WorkerThread
    fun resolve(path: String): String? {
        runCatching {
            val target = Os.readlink(path)
            return Paths.get(path).parent.resolve(target).normalize().toString()
        }
        if (File(path).isDirectory) return path
        return ShellExecutor.executeAsRootIfEnabled("readlink -f '$path'", logFailures = false)
            ?.takeIf { it.isSuccess }?.output?.firstOrNull()?.trim()?.takeIf { it.startsWith("/") }
    }

    @WorkerThread
    fun list(dir: String): List<String>? {
        File(dir).list()?.let { return it.toList() }
        return ShellExecutor.executeAsRootIfEnabled("ls '$dir'", logFailures = false)
            ?.takeIf { it.isSuccess }?.output?.map(String::trim)?.filter(String::isNotEmpty)
    }
}
