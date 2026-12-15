package com.androidharness.app.llm

import com.androidharness.app.core.ChatMessage
import com.androidharness.app.core.Role
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.Proxy
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Explicit, same-device text bridge to the authenticated CIN-Core Omega 8.3 API.
 *
 * This provider never enrolls the Android device, binds CIN identity, transfers
 * memory, or forwards Harness tool schemas/device commands. CIN remains the
 * sole inference owner; this adapter is text transport only.
 */
object CinCoreProvider : LlmProvider {
    const val ID = "cin-core"
    const val BASE_URL = "http://127.0.0.1:6969/runtime/control-deck/cin/openai/v1"
    const val MODEL = "omega83-canonical"

    val config = ProviderConfig(
        id = ID,
        name = "CIN-Core",
        type = ProviderType.OPENAI_COMPAT,
        baseUrl = BASE_URL,
        model = MODEL,
    )

    private val client = OkHttpClient.Builder()
        .addNetworkInterceptor(com.androidharness.app.llm.debug.DebugInterceptor())
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .proxy(Proxy.NO_PROXY)
        .proxyAuthenticator(Authenticator.NONE)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun isAllowedBaseUrl(value: String): Boolean = runCatching {
        val uri = URI(value.trim())
        val host = uri.host?.lowercase()
        uri.scheme == "http" &&
            host != null && host in setOf("127.0.0.1", "localhost", "::1") &&
            uri.port == 6969 &&
            uri.rawUserInfo == null &&
            uri.rawQuery == null &&
            uri.rawFragment == null &&
            uri.path == "/runtime/control-deck/cin/openai/v1"
    }.getOrDefault(false)

    override fun streamChat(
        config: ProviderConfig,
        apiKey: String,
        systemPrompt: String,
        messages: List<ChatMessage>,
        tools: List<ToolSchema>,
        options: RequestOptions,
    ): Flow<StreamEvent> = flow {
        if (!isAllowedBaseUrl(config.baseUrl)) {
            emit(StreamEvent.Failure("CIN-Core bridge must use the same-device loopback endpoint."))
            return@flow
        }
        if (apiKey.isBlank()) {
            emit(StreamEvent.Failure("Enter the CIN-Core operator token in this provider's connection controls."))
            return@flow
        }
        if (messages.any { it.images.isNotEmpty() || it.imageData.isNotEmpty() }) {
            emit(StreamEvent.Failure("The CIN-Core bridge currently accepts text-only messages."))
            return@flow
        }

        val requestMessages = buildList {
            if (systemPrompt.isNotBlank()) add("system" to systemPrompt)
            messages.forEach { message ->
                val role = when (message.role) {
                    Role.SYSTEM -> "system"
                    Role.USER -> "user"
                    Role.ASSISTANT -> "assistant"
                    Role.TOOL -> "tool"
                }
                if (message.text.isNotBlank()) add(role to message.text)
            }
        }
        if (requestMessages.isEmpty()) {
            emit(StreamEvent.Failure("A non-empty text message is required."))
            return@flow
        }

        val body = buildJsonObject {
            put("model", config.model)
            put("stream", true)
            put("max_tokens", options.maxOutputTokens.coerceIn(1, 65_536))
            putJsonArray("messages") {
                requestMessages.forEach { (role, text) ->
                    add(buildJsonObject {
                        put("role", role)
                        put("content", text)
                    })
                }
            }
        }
        val builder = Request.Builder()
            .url(config.baseUrl.trimEnd('/') + "/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "text/event-stream")
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        val request = ProviderHeaders.apply(
            builder, config, options.debugAttempt, options.debugKeySlot, options.debugGroup,
        ).build()

        emit(StreamEvent.ThinkingConfigured("CIN-Core · Omega 8.3 · text-only"))
        var done = false
        ProviderFactory.sseJson(request, client).collect { element ->
            val root = element as? JsonObject ?: return@collect
            val choice = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@collect
            val delta = choice["delta"] as? JsonObject
            val text = (delta?.get("content") as? JsonPrimitive)?.contentOrNull
            if (!text.isNullOrEmpty()) emit(StreamEvent.TextDelta(text))
            val finish = (choice["finish_reason"] as? JsonPrimitive)?.contentOrNull
            if (!finish.isNullOrBlank()) {
                emit(StreamEvent.Done(finish))
                done = true
            }
        }
        if (!done) emit(StreamEvent.Done())
    }
}
