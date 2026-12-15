package com.androidharness.app.llm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CinCoreProviderTest {
    @Test fun `default endpoint is same-device loopback only`() {
        assertTrue(CinCoreProvider.isAllowedBaseUrl(CinCoreProvider.BASE_URL))
        assertTrue(CinCoreProvider.isAllowedBaseUrl(
            "http://localhost:6969/runtime/control-deck/cin/openai/v1"
        ))
    }

    @Test fun `remote and altered endpoints are rejected`() {
        assertFalse(CinCoreProvider.isAllowedBaseUrl(
            "http://192.168.1.10:6969/runtime/control-deck/cin/openai/v1"
        ))
        assertFalse(CinCoreProvider.isAllowedBaseUrl(
            "https://127.0.0.1:6969/runtime/control-deck/cin/openai/v1"
        ))
        assertFalse(CinCoreProvider.isAllowedBaseUrl(
            "http://127.0.0.1:6970/runtime/control-deck/cin/openai/v1"
        ))
        assertFalse(CinCoreProvider.isAllowedBaseUrl(
            "http://token@127.0.0.1:6969/runtime/control-deck/cin/openai/v1"
        ))
        assertFalse(CinCoreProvider.isAllowedBaseUrl(
            "http://127.0.0.1:6969/runtime/openclaw"
        ))
    }

    @Test fun `loopback provider never substitutes a keyless local sentinel`() {
        assertEquals("", CinCoreProvider.config.effectiveApiKey(null))
        assertEquals("operator-token", CinCoreProvider.config.effectiveApiKey("operator-token"))
    }

    @Test fun `operator token transport bypasses proxies and redirects`() {
        val candidates = listOf(
            java.io.File("src/main/java/com/androidharness/app/llm/CinCoreProvider.kt"),
            java.io.File("app/src/main/java/com/androidharness/app/llm/CinCoreProvider.kt"),
        )
        val sourceFile = candidates.firstOrNull { it.isFile }
        assertTrue("CIN-Core provider source must be present", sourceFile != null)
        val source = requireNotNull(sourceFile).readText()
        assertTrue(source.contains("Proxy.NO_PROXY"))
        assertTrue(source.contains("Authenticator.NONE"))
        assertTrue(source.contains(".followRedirects(false)"))
        assertTrue(source.contains(".followSslRedirects(false)"))
    }

    @Test fun `provider is a transport client not an identity binding`() {
        assertEquals("cin-core", CinCoreProvider.config.id)
        assertEquals("omega83-canonical", CinCoreProvider.config.model)
        assertEquals(ProviderType.OPENAI_COMPAT, CinCoreProvider.config.type)
    }
}
