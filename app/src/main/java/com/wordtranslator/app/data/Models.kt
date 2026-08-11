package com.wordtranslator.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Row shape for the "words" table in Supabase.
 * translations is stored as a Postgres text[] (up to 3 short Arabic meanings).
 */
@Serializable
data class WordEntry(
    val id: Long? = null,
    val word: String,
    val translations: List<String>,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class NewWordEntry(
    val word: String,
    val translations: List<String>
)

// --- Gemini request/response shapes (Generative Language API) ---

@Serializable
data class GeminiRequest(
    val contents: List<GeminiContent>
)

@Serializable
data class GeminiContent(
    val parts: List<GeminiPart>
)

@Serializable
data class GeminiPart(
    val text: String
)

@Serializable
data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList()
)

@Serializable
data class GeminiCandidate(
    val content: GeminiContent? = null
)
