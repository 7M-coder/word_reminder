package com.wordtranslator.app.data

import com.wordtranslator.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class TranslationResult {
    data class Success(val entry: WordEntry, val fromCache: Boolean) : TranslationResult()
    data class Error(val message: String) : TranslationResult()
}

class WordRepository(
    private val supabaseApi: SupabaseApi = NetworkModule.supabaseApi,
    private val geminiApi: GeminiApi = NetworkModule.geminiApi
) {

    suspend fun translate(rawWord: String): TranslationResult = withContext(Dispatchers.IO) {
        val word = rawWord.trim()
        if (word.isEmpty()) return@withContext TranslationResult.Error("Please enter a word.")

        try {
            val existing = supabaseApi.findWord(wordFilter = "eq.${word.lowercase()}")
            if (existing.isSuccessful) {
                val match = existing.body()?.firstOrNull()
                if (match != null) {
                    return@withContext TranslationResult.Success(match, fromCache = true)
                }
            }
        } catch (e: Exception) {
            return@withContext TranslationResult.Error("Couldn't reach the database: ${e.message}")
        }

        val translations = try {
            fetchGeminiTranslation(word)
        } catch (e: Exception) {
            return@withContext TranslationResult.Error("Couldn't get a translation: ${e.message}")
        }

        if (translations.isEmpty()) {
            return@withContext TranslationResult.Error("No translation was returned. Try again.")
        }

        try {
            val insertResponse = supabaseApi.insertWord(NewWordEntry(word = word.lowercase(), translations = translations))
            val saved = insertResponse.body()?.firstOrNull()
                ?: WordEntry(word = word.lowercase(), translations = translations)
            TranslationResult.Success(saved, fromCache = false)
        } catch (e: Exception) {
            // Translation succeeded even if saving failed; still show it to the user.
            TranslationResult.Success(
                WordEntry(word = word.lowercase(), translations = translations),
                fromCache = false
            )
        }
    }

    suspend fun listSavedWords(): List<WordEntry> = withContext(Dispatchers.IO) {
        val response = supabaseApi.listWords()
        if (response.isSuccessful) response.body() ?: emptyList() else emptyList()
    }

    suspend fun deleteWord(id: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            supabaseApi.deleteWord(idFilter = "eq.$id").isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    private suspend fun fetchGeminiTranslation(word: String): List<String> {
        val prompt = """
            Translate the English word "$word" into Arabic.
            Reply with ONLY the translation, nothing else.
            If the word has multiple common meanings, give up to 3 short Arabic words or phrases separated by commas.
            Do not use full sentences, explanations, or transliteration. Arabic script only.
        """.trimIndent()

        val request = GeminiRequest(contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))))
        val response = geminiApi.generateContent(apiKey = BuildConfig.GEMINI_API_KEY, request = request)

        if (!response.isSuccessful) {
            throw IllegalStateException("Gemini API error ${response.code()}")
        }

        val text = response.body()
            ?.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.firstOrNull()
            ?.text
            ?: ""

        return text
            .split(",", "،", "\n")
            .map { it.trim().trim('.', ' ') }
            .filter { it.isNotEmpty() }
            .take(3)
    }
}
