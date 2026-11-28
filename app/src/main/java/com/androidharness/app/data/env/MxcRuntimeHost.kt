package com.androidharness.app.data.env

import android.content.Context
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * AndroidHarness-owned host preparation and read-only preflight.
 * Never starts an engine, enrolls a device, grants permissions, or falls back
 * to an external Termux/SSH/Shizuku environment.
 */
class MxcRuntimeHost(context: Context, private val linuxEnv: LinuxEnvironmentManager) {
    val layout = MxcEngineLayout(context.filesDir)

    data class Preflight(
        val privateRoot: String,
        val pythonAvailable: Boolean,
        val sources: List<MxcEngineLayout.SourceCheck>,
        val hostSourceReady: Boolean,
        val runtimeVerified: Boolean = false
    )

    suspend fun preflight(): Preflight = withContext(Dispatchers.IO) {
        val sources = layout.inspect()
        // No repository imports, no arbitrary shell input and no credentials.
        // The fixed command only proves that Harness's bundled Python runs.
        val prefix = linuxEnv.prefix.canonicalFile
        val pythonFile = File(prefix, "bin/python3")
        val pythonAvailable = if (linuxEnv.bashExecutable() == null ||
            !pythonFile.isFile || !pythonFile.canonicalPath.startsWith(prefix.path + File.separator)) {
            false
        } else {
            runCatching {
                val process = linuxEnv.shellProcessBuilder(
                    "python3 -I -c 'import sys; raise SystemExit(0 if sys.version_info >= (3, 10) else 1)'"
                ).directory(prefix).redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).start()
                try {
                    process.waitFor(8, TimeUnit.SECONDS) && process.exitValue() == 0
                } finally {
                    if (process.isAlive) process.destroyForcibly()
                }
            }.getOrDefault(false)
        }
        Preflight(layout.root.path, pythonAvailable, sources,
            pythonAvailable && sources.all { it.sourcePresent })
    }
}
