package com.example.workspace.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

data class GeminiResponse(
    val text: String,
)

data class GeminiTurn(
    val role: String,
    val text: String,
)

class GeminiClient {
    suspend fun generate(
        apiKey: String,
        modelName: String,
        prompt: String,
        systemInstruction: String? = null,
        history: List<GeminiTurn> = emptyList(),
        responseMimeType: String? = null,
        responseJsonSchema: JSONObject? = null,
        maxOutputTokens: Int = 2048,
    ): Result<GeminiResponse> = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { continuation ->
            val connectionRef = AtomicReference<HttpURLConnection?>()
            continuation.invokeOnCancellation {
                connectionRef.getAndSet(null)?.disconnect()
            }
            val result = runCatching {
                val cleanModel = modelName.trim().ifBlank { "gemini-3-flash-preview" }
                val encodedKey = URLEncoder.encode(apiKey, Charsets.UTF_8.name())
                val endpoint = URL("$BASE_URL/$cleanModel:generateContent?key=$encodedKey")
                val connection = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 45_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                connectionRef.set(connection)
                if (!continuation.isActive) {
                    connectionRef.getAndSet(null)?.disconnect()
                    return@suspendCancellableCoroutine
                }

                val generationConfig = JSONObject()
                    .put("temperature", 0.35)
                    .put("topP", 0.9)
                    .put("maxOutputTokens", maxOutputTokens)
                if (responseMimeType != null) {
                    generationConfig.put("responseMimeType", responseMimeType)
                }
                if (responseJsonSchema != null) {
                    generationConfig.put("responseJsonSchema", responseJsonSchema)
                }
                if (cleanModel == EXPERT_MODEL) {
                    generationConfig.put(
                        "thinkingConfig",
                        JSONObject().put("thinkingBudget", -1),
                    )
                }

                if (cleanModel.startsWith("gemini-3")) {
                    val thinkingLevel = if (cleanModel.contains("pro")) "high" else "minimal"
                    generationConfig.put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevel))
                }

                val contents = JSONArray()
                history.takeLast(MAX_HISTORY_TURNS).forEach { turn ->
                    contents.put(
                        JSONObject()
                            .put("role", if (turn.role == "model") "model" else "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", turn.text.take(MAX_HISTORY_CHARS)))),
                    )
                }
                contents.put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", prompt))),
                )

                val body = JSONObject()
                    .put("contents", contents)
                    .put("generationConfig", generationConfig)
                if (!systemInstruction.isNullOrBlank()) {
                    body.put(
                        "systemInstruction",
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", systemInstruction)),
                        ),
                    )
                }

                connection.outputStream.use { stream ->
                    stream.write(body.toString().toByteArray(Charsets.UTF_8))
                }

                val statusCode = connection.responseCode
                val responseText = if (statusCode in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                }
                connection.disconnect()

                if (statusCode !in 200..299) {
                    throw GeminiException(errorMessageFor(statusCode))
                }

                val output = extractText(responseText)
                if (output.isBlank()) {
                    throw GeminiException("Die KI hat gerade keine Antwort gefunden. Versuch es noch einmal.")
                }
                GeminiResponse(output.trim())
            }.fold(
                onSuccess = { Result.success(it) },
                onFailure = { throwable ->
                    Result.failure(
                        when (throwable) {
                            is CancellationException -> throwable
                            is GeminiException -> throwable
                            is IOException -> GeminiException("Die KI ist gerade nicht erreichbar. Prüfe deine Verbindung und versuch es erneut.")
                            else -> GeminiException("Die KI-Anfrage konnte nicht verarbeitet werden.")
                        },
                    )
                },
            )
            connectionRef.getAndSet(null)?.disconnect()
            if (continuation.isActive) {
                continuation.resume(result)
            }
        }
    }

    private fun extractText(responseText: String): String {
        val root = JSONObject(responseText)
        val candidates = root.optJSONArray("candidates") ?: return ""
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        return buildString {
            for (index in 0 until parts.length()) {
                val text = parts.optJSONObject(index)?.optString("text").orEmpty()
                if (text.isNotBlank()) append(text)
            }
        }
    }

    private fun errorMessageFor(statusCode: Int): String =
        when (statusCode) {
            400 -> "Diese Anfrage ließ sich nicht verarbeiten. Kürze sie oder wähle weniger Kontext."
            401, 403 -> "Der API-Key wird nicht akzeptiert. Prüfe ihn unter Einstellungen > KI."
            408 -> "Die Antwort hat zu lange gebraucht. Versuch es noch einmal."
            404 -> "Dieser Antwortmodus ist gerade nicht verfügbar. Wähle in den Einstellungen einen anderen."
            429 -> "Für den Moment sind zu viele Anfragen gestellt worden. Versuch es später noch einmal."
            in 500..599 -> "Die KI ist gerade nicht erreichbar. Deine lokalen Inhalte bleiben unverändert."
            else -> "Die Anfrage wurde nicht angenommen. Versuch es noch einmal."
        }

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        private const val EXPERT_MODEL = "gemini-2.5-pro"
        private const val MAX_HISTORY_TURNS = 12
        private const val MAX_HISTORY_CHARS = 2_000
    }
}

class GeminiException(message: String) : Exception(message)
