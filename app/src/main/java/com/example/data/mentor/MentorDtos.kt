package com.example.data.mentor

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

object VerificationTiers {
    const val VERIFIED_LOCAL_AND_SANDBOX = "verified_local_and_sandbox"
    const val VERIFIED_LOCAL_RAG = "verified_local_rag"
    const val VERIFIED_SEARCH_GROUNDED = "verified_search_grounded"
    const val UNVERIFIED_GENERAL_KNOWLEDGE = "unverified_general_knowledge"
    const val INSUFFICIENT_CONTEXT = "insufficient_context"
    const val OFFLINE_LOCAL_RAG = "offline_local_rag"
}

@JsonClass(generateAdapter = true)
data class Eli5Dto(
    @Json(name = "analogy_title") val analogyTitle: String = "",
    @Json(name = "story") val story: String = "",
    @Json(name = "one_rule") val oneRule: String = ""
)

@JsonClass(generateAdapter = true)
data class BreakdownStepDto(
    @Json(name = "title") val title: String = "",
    @Json(name = "explanation") val explanation: String = "",
    @Json(name = "status") val status: String = "ok" // "ok" | "warn" | "bug"
)

@JsonClass(generateAdapter = true)
data class OneTapFsrsCardDto(
    @Json(name = "title") val title: String = "",
    @Json(name = "module") val module: String = "MS SQL",
    @Json(name = "question") val question: String = "",
    @Json(name = "ideal_answer") val idealAnswer: String = "",
    @Json(name = "key_points") val keyPoints: List<String> = emptyList(),
    @Json(name = "red_flag") val redFlag: String = "",
    @Json(name = "verification_prompt") val verificationPrompt: String = ""
)

@JsonClass(generateAdapter = true)
data class MentorResponseDto(
    @Json(name = "verification_tier") val verificationTier: String = VerificationTiers.UNVERIFIED_GENERAL_KNOWLEDGE,
    @Json(name = "tldr") val tldr: String = "",
    @Json(name = "eli5") val eli5: Eli5Dto = Eli5Dto(),
    @Json(name = "analyst_breakdown") val analystBreakdown: List<BreakdownStepDto> = emptyList(),
    @Json(name = "cfo_impact") val cfoImpact: String = "",
    @Json(name = "fixed_tsql") val fixedTsql: String = "",
    @Json(name = "sandbox_dataset_id") val sandboxDatasetId: String = "",
    @Json(name = "sandbox_verification_sql") val sandboxVerificationSql: String = "",
    @Json(name = "missing_context_question") val missingContextQuestion: String = "",
    @Json(name = "one_tap_fsrs_card") val oneTapFsrsCard: OneTapFsrsCardDto = OneTapFsrsCardDto()
)

@JsonClass(generateAdapter = true)
data class GroundingCitationDto(
    @Json(name = "title") val title: String = "",
    @Json(name = "uri") val uri: String = "",
    @Json(name = "source_type") val sourceType: String = "web" // "local_kb" | "web" | "sandbox"
)

@JsonClass(generateAdapter = true)
data class GroundingMetadataCacheDto(
    @Json(name = "citations") val citations: List<GroundingCitationDto> = emptyList(),
    @Json(name = "web_search_queries") val webSearchQueries: List<String> = emptyList(),
    @Json(name = "search_entry_point_html") val searchEntryPointHtml: String? = null
)
