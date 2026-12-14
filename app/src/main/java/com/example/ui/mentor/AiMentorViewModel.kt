package com.example.ui.mentor

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FinDataDatabase
import com.example.data.local.MentorMessageEntity
import com.example.data.mentor.AiMentorRepository
import com.example.data.mentor.Eli5Dto
import com.example.data.mentor.GroundingCitationDto
import com.example.data.mentor.MentorResponseDto
import com.example.data.mentor.OneTapFsrsCardDto
import com.example.data.rag.RagChunkHit
import com.example.data.repository.FinDataRepository
import com.example.settings.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AiMentorViewModel"
private const val DEFAULT_SESSION_ID = "default_mentor_session"

sealed interface MentorRequestState {
    data object Idle : MentorRequestState
    data class Loading(val statusText: String) : MentorRequestState
    data class Error(val message: String) : MentorRequestState
}

data class MentorChatItem(
    val id: Long,
    val role: String, // "user" | "mentor"
    val rawPrompt: String,
    val response: MentorResponseDto? = null,
    val verificationTier: String? = null,
    val citations: List<GroundingCitationDto> = emptyList(),
    val webSearchQueries: List<String> = emptyList(),
    val searchEntryPointHtml: String? = null,
    val sqlVerified: Boolean = false,
    val savedLessonId: String? = null
)

data class PendingDuplicateCardSave(
    val messageId: Long,
    val card: OneTapFsrsCardDto,
    val eli5: Eli5Dto,
    val existingLessonTitle: String
)

data class AiMentorUiState(
    val inputText: String = "",
    val useGoogleGrounding: Boolean = false,
    val requestState: MentorRequestState = MentorRequestState.Idle,
    val messages: List<MentorChatItem> = emptyList(),
    val offlineRagHits: List<RagChunkHit> = emptyList(),
    val pendingDuplicateSave: PendingDuplicateCardSave? = null
)

private data class MentorLocalState(
    val inputText: String = "",
    val useGoogleGrounding: Boolean = false,
    val requestState: MentorRequestState = MentorRequestState.Idle,
    val offlineRagHits: List<RagChunkHit> = emptyList(),
    val pendingDuplicateSave: PendingDuplicateCardSave? = null
)

class AiMentorViewModel(application: Application) : AndroidViewModel(application) {

    private val database = FinDataDatabase.getInstance(application)
    private val mentorRepository = AiMentorRepository(database = database)
    private val finDataRepository = FinDataRepository(
        database = database,
        assetManager = application.assets,
        labsPrefs = application.getSharedPreferences(FinDataRepository.LABS_PREFS_NAME, Context.MODE_PRIVATE),
        packsPrefs = application.getSharedPreferences(FinDataRepository.PACKS_PREFS_NAME, Context.MODE_PRIVATE)
    )

    private val localState = MutableStateFlow(MentorLocalState())

    val uiState: StateFlow<AiMentorUiState> = combine(
        mentorRepository.observeSessionMessages(DEFAULT_SESSION_ID),
        localState
    ) { entities, local ->
        val items = entities.map { entity -> entity.toChatItem() }
        AiMentorUiState(
            inputText = local.inputText,
            useGoogleGrounding = local.useGoogleGrounding,
            requestState = local.requestState,
            messages = items,
            offlineRagHits = local.offlineRagHits,
            pendingDuplicateSave = local.pendingDuplicateSave
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AiMentorUiState()
    )

    private fun MentorMessageEntity.toChatItem(): MentorChatItem {
        val parsed = mentorRepository.parseStructuredResponse(structuredResponseJson)
        val meta = mentorRepository.parseGroundingMetadata(citationsJson)
        return MentorChatItem(
            id = id,
            role = role,
            rawPrompt = rawPrompt,
            response = parsed,
            verificationTier = verificationTier ?: parsed?.verificationTier,
            citations = meta?.citations.orEmpty(),
            webSearchQueries = meta?.webSearchQueries.orEmpty(),
            searchEntryPointHtml = meta?.searchEntryPointHtml,
            sqlVerified = sqlVerified,
            savedLessonId = savedLessonId
        )
    }

    fun updateInput(text: String) {
        localState.update { it.copy(inputText = text) }
    }

    fun prefillPrompt(text: String) {
        localState.update { it.copy(inputText = text, requestState = MentorRequestState.Idle) }
    }

    fun toggleGoogleGrounding() {
        localState.update { it.copy(useGoogleGrounding = !it.useGoogleGrounding) }
    }

    fun dismissError() {
        localState.update { it.copy(requestState = MentorRequestState.Idle) }
    }

    fun clearOfflineHits() {
        localState.update { it.copy(offlineRagHits = emptyList()) }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            mentorRepository.clearSession(DEFAULT_SESSION_ID)
            localState.update {
                it.copy(
                    requestState = MentorRequestState.Idle,
                    offlineRagHits = emptyList()
                )
            }
        }
    }

    fun searchOfflineKnowledgeBase() {
        val query = localState.value.inputText.trim()
        if (query.isBlank()) return
        viewModelScope.launch {
            val hits = mentorRepository.searchOfflineRag(query)
            localState.update { it.copy(offlineRagHits = hits) }
        }
    }

    fun sendPrompt(overridePrompt: String? = null, language: AppLanguage = AppLanguage.UK) {
        val prompt = (overridePrompt ?: localState.value.inputText).trim()
        if (prompt.isBlank()) return
        val grounding = localState.value.useGoogleGrounding
        val isEn = language == AppLanguage.EN

        localState.update {
            it.copy(
                inputText = "",
                offlineRagHits = emptyList(),
                requestState = MentorRequestState.Loading(
                    if (isEn) "Preparing Gemini request..." else "Підготовка запиту до Gemini..."
                )
            )
        }

        viewModelScope.launch {
            try {
                mentorRepository.askMentor(
                    sessionId = DEFAULT_SESSION_ID,
                    rawPrompt = prompt,
                    useGoogleGrounding = grounding,
                    language = language,
                    onStatusUpdate = { status ->
                        localState.update { state ->
                            if (state.requestState is MentorRequestState.Loading) {
                                state.copy(requestState = MentorRequestState.Loading(status))
                            } else {
                                state
                            }
                        }
                    }
                )
                localState.update { it.copy(requestState = MentorRequestState.Idle) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mentor request timed out after failover", e)
                localState.update {
                    it.copy(
                        requestState = MentorRequestState.Error(
                            if (isEn) {
                                "Gemini request timed out. Check your internet connection or use \"Offline Base\"."
                            } else {
                                "Час очікування Gemini вичерпано. Перевір інтернет або скористайся кнопкою «Офлайн база»."
                            }
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mentor request failed", e)
                localState.update {
                    it.copy(
                        requestState = MentorRequestState.Error(
                            e.localizedMessage ?: if (isEn) {
                                "Firebase AI Logic request error."
                            } else {
                                "Помилка запиту до Firebase AI Logic."
                            }
                        )
                    )
                }
            }
        }
    }

    fun requestSaveAsFsrsCard(
        messageId: Long,
        card: OneTapFsrsCardDto,
        eli5: Eli5Dto,
        onSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            val duplicateTitle = finDataRepository.findSimilarLessonTitle(card.title)
            if (duplicateTitle != null) {
                localState.update {
                    it.copy(
                        pendingDuplicateSave = PendingDuplicateCardSave(
                            messageId = messageId,
                            card = card,
                            eli5 = eli5,
                            existingLessonTitle = duplicateTitle
                        )
                    )
                }
            } else {
                val savedId = finDataRepository.saveMentorCardAsFsrsLesson(messageId, card, eli5)
                onSaved(savedId)
            }
        }
    }

    fun confirmDuplicateSave(onSaved: (String) -> Unit) {
        val pending = localState.value.pendingDuplicateSave ?: return
        localState.update { it.copy(pendingDuplicateSave = null) }
        viewModelScope.launch {
            val savedId = finDataRepository.saveMentorCardAsFsrsLesson(
                messageId = pending.messageId,
                card = pending.card,
                eli5 = pending.eli5
            )
            onSaved(savedId)
        }
    }

    fun dismissDuplicateDialog() {
        localState.update { it.copy(pendingDuplicateSave = null) }
    }
}
