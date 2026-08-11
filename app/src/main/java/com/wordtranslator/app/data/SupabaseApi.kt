package com.wordtranslator.app.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Thin wrapper around Supabase's auto-generated PostgREST API for the "words" table.
 * Base URL is https://<project>.supabase.co/rest/v1/
 */
interface SupabaseApi {

    @GET("words")
    suspend fun findWord(
        @Query("word") wordFilter: String, // e.g. "eq.hello"
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): Response<List<WordEntry>>

    @POST("words")
    suspend fun insertWord(
        @Body entry: NewWordEntry,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<WordEntry>>

    @GET("words")
    suspend fun listWords(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<WordEntry>>

    @DELETE("words/{id}")
    suspend fun deleteWord(
        @Path("id") id: Long,
        @Header("Prefer") prefer: String = "return=minimal"
    ): Response<Unit>
}
