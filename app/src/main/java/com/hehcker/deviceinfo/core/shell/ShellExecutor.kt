package com.hehcker.deviceinfo.core.shell

import android.util.Log
import androidx.annotation.WorkerThread
import com.hehcker.deviceinfo.core.settings.SettingsManager
import com.topjohnwu.superuser.Shell
import java.io.File
import java.util.concurrent.TimeUnit

object ShellExecutor {
    private const val TAG = "ShellExecutor"
    private const val TIMEOUT_SECONDS = 10L

    private lateinit var settings: SettingsManager

    data class Result(val exitCode: Int, val output: List<String>) {
        val isSuccess: Boolean get() = exitCode == 0
    }

    fun init(settings: SettingsManager) {
        this.settings = settings
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_REDIRECT_STDERR)
                .setTimeout(TIMEOUT_SECONDS)
        )
    }

    val rootEnabled: Boolean get() = settings.useRoot.value

    @WorkerThread
    fun execute(command: String): Result? =
        if (rootEnabled) executeAsRoot(command) else executeAsApp(command)

    @WorkerThread
    fun executeAsRootIfEnabled(command: String, logFailures: Boolean = true): Result? =
        if (rootEnabled) executeAsRoot(command, logFailures) else null

    @WorkerThread
    fun readLines(path: String, logFailures: Boolean = true): List<String>? {
        runCatching { return File(path).readLines() }
        return executeAsRootIfEnabled("cat '$path'", logFailures)?.takeIf { it.isSuccess }?.output
    }

    @WorkerThread
    fun requestRoot(): Boolean = runCatching { Shell.getShell().isRoot }.getOrDefault(false)

    @WorkerThread
    private fun executeAsRoot(command: String, logFailures: Boolean = true): Result? {
        if (!requestRoot()) {
            Log.w(TAG, "root is enabled but not granted, why?")
            return null
        }
        return runCatching {
            val result = Shell.cmd(command).exec()
            Result(result.code, result.out).also {
                if (!it.isSuccess && logFailures) Log.w(TAG, "failed to exec: (${it.exitCode}): $command\n${it.output}")
            }
        }.onFailure { Log.e(TAG, "failed to exec: $command", it) }.getOrNull()
    }

    @WorkerThread
    private fun executeAsApp(command: String): Result? = runCatching {
        val process = ProcessBuilder("sh", "-c", command)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readLines() }
        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            Log.w(TAG, "command timed out: $command")
            return null
        }
        Result(process.exitValue(), output).also {
            if (!it.isSuccess) Log.w(TAG, "command failed (${it.exitCode}): $command\n${it.output}")
        }
    }.onFailure { Log.e(TAG, "command failure: $command", it) }.getOrNull()
}
