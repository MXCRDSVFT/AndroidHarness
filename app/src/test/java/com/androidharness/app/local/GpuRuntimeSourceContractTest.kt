package com.androidharness.app.local

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GpuRuntimeSourceContractTest {
    private val cmake by lazy { File("src/main/cpp/CMakeLists.txt").readText() }
    private val runtimeRevision by lazy { File("src/main/cpp/AH_GPU_RUNTIME_REVISION").readText().trim() }

    @Test fun nativeBuildUsesThePinnedMXCAhGpuRuntimeSource() {
        assertTrue(runtimeRevision.matches(Regex("[0-9a-f]{40}")))
        assertTrue(runtimeRevision == "e6562740e1f976d9df99b6ff15fd7ead27ad1d60")
        assertTrue(cmake.contains("GIT_REPOSITORY https://github.com/MXCRDSVFT/AH-GPU-Runtime.git"))
        assertTrue(cmake.contains("GIT_TAG ${'$'}{AH_GPU_RUNTIME_REVISION}"))
        assertTrue(cmake.contains("FetchContent_Populate(ah_gpu_runtime)"))
        assertTrue(cmake.contains("file(COPY ${'$'}{AH_GPU_VULKAN_SOURCE} DESTINATION ${'$'}{llama_SOURCE_DIR}/ggml/src)"))
        assertTrue(cmake.contains("FetchContent_MakeAvailable(llama)"))
        assertTrue(cmake.contains("set(GGML_VULKAN ON CACHE BOOL"))
    }

    @Test fun cpuOnlyAndUnsupportedAbiPathsRemainAvailable() {
        assertTrue(cmake.contains("add_library(harness_local SHARED local_unavailable.cpp)"))
        assertTrue(cmake.contains("add_library(harness_gpu_unavailable SHARED gpu_unavailable.cpp)"))
        assertTrue(cmake.contains("target_link_libraries(harness_local PRIVATE llama llama-common mtmd)"))
    }
}
