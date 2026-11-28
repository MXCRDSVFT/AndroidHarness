package com.androidharness.app.data.env

import java.io.File
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class MxcEngineLayoutTest {
    @Test fun sourcePresenceNeverInventsEngineFiles() {
        val temp = Files.createTempDirectory("mxc-layout").toFile()
        try {
            val layout = MxcEngineLayout(temp)
            val before = layout.inspect()
            assertEquals(3, before.size)
            assertTrue(before.none { it.sourcePresent })
            before.forEach { source ->
                source.missing.forEach { relative ->
                    File(source.directory, relative).apply {
                        parentFile!!.mkdirs()
                        writeText("# source fixture")
                    }
                }
            }
            assertTrue(layout.inspect().all { it.sourcePresent })
            File(layout.oracle, "gtx_lml_k25_swarmtech.py").delete()
            assertFalse(layout.inspect().first { it.engine.startsWith("Oracle") }.sourcePresent)
            assertTrue(layout.inspect().first { it.engine == "Eve Ultra" }.sourcePresent)
        } finally {
            temp.deleteRecursively()
        }
    }

    @Test fun externalSymlinkCannotSatisfySourceCheck() {
        val temp = Files.createTempDirectory("mxc-link").toFile()
        try {
            val layout = MxcEngineLayout(temp)
            val source = layout.inspect().first()
            val external = File(temp, "external").apply { mkdirs() }
            source.missing.forEach { relative ->
                File(external, relative).apply {
                    parentFile!!.mkdirs()
                    writeText("# external fixture")
                }
            }
            layout.root.mkdirs()
            Files.createSymbolicLink(layout.eve.toPath(), external.toPath())
            assertFalse(layout.inspect().first().sourcePresent)
        } finally {
            temp.deleteRecursively()
        }
    }
}
