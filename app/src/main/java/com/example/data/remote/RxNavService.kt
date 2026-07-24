package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface RxNavService {

    @GET("REST/approximateTerm.json")
    suspend fun getApproximateMatch(
        @Query("term") term: String,
        @Query("maxEntries") maxEntries: Int = 5
    ): ApproximateTermResponse

    @GET("REST/spellingsuggestions.json")
    suspend fun getSpellingSuggestions(
        @Query("term") term: String
    ): SpellingSuggestionsResponse

    @GET("REST/interaction/list.json")
    suspend fun getInteractionsForList(
        @Query("rxcuis") rxcuis: String
    ): InteractionListResponse

    companion object {
        const val BASE_URL = "https://rxnav.nlm.nih.gov/"
    }
}
