package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ApproximateTermResponse(
    @Json(name = "approximateGroup") val approximateGroup: ApproximateGroup? = null
)

@JsonClass(generateAdapter = true)
data class ApproximateGroup(
    @Json(name = "candidate") val candidate: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    @Json(name = "rxcui") val rxcui: String? = null,
    @Json(name = "score") val score: String? = null
)

@JsonClass(generateAdapter = true)
data class SpellingSuggestionsResponse(
    @Json(name = "suggestionGroup") val suggestionGroup: SuggestionGroup? = null
)

@JsonClass(generateAdapter = true)
data class SuggestionGroup(
    @Json(name = "suggestionList") val suggestionList: SuggestionList? = null
)

@JsonClass(generateAdapter = true)
data class SuggestionList(
    @Json(name = "suggestion") val suggestion: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class InteractionListResponse(
    @Json(name = "fullInteractionTypeGroup") val fullInteractionTypeGroup: List<FullInteractionTypeGroup>? = null
)

@JsonClass(generateAdapter = true)
data class FullInteractionTypeGroup(
    @Json(name = "sourceName") val sourceName: String? = null,
    @Json(name = "fullInteractionType") val fullInteractionType: List<FullInteractionType>? = null
)

@JsonClass(generateAdapter = true)
data class FullInteractionType(
    @Json(name = "comment") val comment: String? = null,
    @Json(name = "minConcept") val minConcept: List<MinConcept>? = null,
    @Json(name = "interactionPair") val interactionPair: List<InteractionPair>? = null
)

@JsonClass(generateAdapter = true)
data class MinConcept(
    @Json(name = "rxcui") val rxcui: String? = null,
    @Json(name = "name") val name: String? = null
)

@JsonClass(generateAdapter = true)
data class InteractionPair(
    @Json(name = "interactionConcept") val interactionConcept: List<InteractionConcept>? = null,
    @Json(name = "severity") val severity: String? = null,
    @Json(name = "description") val description: String? = null
)

@JsonClass(generateAdapter = true)
data class InteractionConcept(
    @Json(name = "minConceptItem") val minConceptItem: MinConceptItem? = null
)

@JsonClass(generateAdapter = true)
data class MinConceptItem(
    @Json(name = "rxcui") val rxcui: String? = null,
    @Json(name = "name") val name: String? = null
)
