package com.androidharness.app.data.env

import java.io.File

/** Fixed engine source locations inside the AndroidHarness private filesystem.
 * Presence is a packaging check, not a claim of runtime readiness.
 */
class MxcEngineLayout(filesDir: File) {
    val root = File(filesDir.canonicalFile, "mxc-engines")
    val eve = File(root, "Eve")
    val oracle = File(root, "MXC-STARFIELD")
    val gtxLml = File(root, "GTX-LML")

    data class SourceCheck(val engine: String, val directory: File, val missing: List<String>) {
        val sourcePresent: Boolean get() = missing.isEmpty()
    }

    private fun check(engine: String, directory: File, required: List<String>): SourceCheck {
        val expected = directory.absoluteFile
        val canonical = runCatching { directory.canonicalFile }.getOrNull()
        if (canonical != expected || !directory.isDirectory) {
            return SourceCheck(engine, directory, required)
        }
        val missing = required.filter { relative ->
            val file = File(directory, relative)
            !file.isFile || runCatching { file.canonicalFile != file.absoluteFile }.getOrDefault(true)
        }
        return SourceCheck(engine, directory, missing)
    }

    fun inspect(): List<SourceCheck> = listOf(
        check("Eve Ultra", eve, listOf(
            "eve_ultra.py", "runtime/eve_ultra/engine.py",
            "runtime/eve_ultra/pcm16_transport.py", "launchers/ultra_one.sh"
        )),
        check("Oracle K2.5 Swarmtech", oracle, listOf(
            "gtx_lml_k25_swarmtech.py", "StarfieldOracle/core/oracle_core.py",
            "core/gtx_lml_k25_swarmtech/runtime/conversation_substrate.py",
            "core/gtx_lml_k25_swarmtech/runtime/pcm16_transport.py",
            "launchers/starfield_one.sh"
        )),
        check("GTX-LML substrate", gtxLml, listOf("gtx_lml/__init__.py", "gtx_lml/runtime.py"))
    )
}
