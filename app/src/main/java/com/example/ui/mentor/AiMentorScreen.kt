package com.example.ui.mentor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.mentor.VerificationTiers
import com.example.ui.components.CodeSnippetBox
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.Emerald400
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnSky
import com.example.ui.theme.Rose300
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val QUICK_PROMPTS = listOf(
    "Поясни як 5-річному" to "Поясни як 5-річному правило першої події ПДВ 20% в Україні на прикладі авансу 1,2 млн грн.",
    "Розбери великий SQL" to "Розбери, чому прямий LEFT JOIN _Document142 із таблицею payments множить виручку, і перевір CTE у пісочниці ua_1c_sales.",
    "Перевір DAX-міру" to "Чому міра Бонус = IF([Продажі] > 150000, [Продажі] * 0.1, 0) дає неправильний Total у матриці Power BI?",
    "Норма ПКУ / НП(С)БО" to "Чи нараховуються курсові різниці за НП(С)БО 21 на валютний аванс (передоплату) постачальнику?"
)

@Composable
fun AiMentorScreen(
    pendingPrefillPrompt: String?,
    onPrefillConsumed: () -> Unit,
    onCopyCode: (String) -> Unit,
    onOpenLessonById: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    mentorViewModel: AiMentorViewModel = viewModel()
) {
    val uiState by mentorViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(pendingPrefillPrompt) {
        if (!pendingPrefillPrompt.isNullOrBlank()) {
            mentorViewModel.prefillPrompt(pendingPrefillPrompt)
            onPrefillConsumed()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header strip: Mentor identity + Grounding Toggle + Clear button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "ШІ-Ментор",
                    tint = Sky400,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Верифікований ШІ-Ментор",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (uiState.useGoogleGrounding) EmeraldContainer else Slate800,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.useGoogleGrounding) Emerald400 else Slate500
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { mentorViewModel.toggleGoogleGrounding() }
                        .testTag("mentor_google_grounding_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = "Google Grounding",
                            tint = if (uiState.useGoogleGrounding) Emerald400 else TextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (uiState.useGoogleGrounding) "Google ON" else "Google",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.useGoogleGrounding) Emerald400 else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (uiState.messages.isNotEmpty()) {
                    IconButton(
                        onClick = { mentorViewModel.clearChatHistory() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mentor_clear_chat_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Очистити чат",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Quick-prompt chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_PROMPTS.forEachIndexed { idx, (label, prompt) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate800,
                    border = BorderStroke(1.dp, Slate500.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { mentorViewModel.updateInput(prompt) }
                        .testTag("mentor_quick_chip_$idx")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Sky300,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Real error banner (never swallows Firebase AI or App Check errors)
        val reqState = uiState.requestState
        if (reqState is MentorRequestState.Error) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RoseContainer,
                border = BorderStroke(1.dp, Rose300.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mentor_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = "Помилка",
                        tint = Rose300,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = reqState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Rose300
                        )
                    }
                    TextButton(onClick = { mentorViewModel.dismissError() }) {
                        Text("OK", color = TextPrimary)
                    }
                }
            }
        }

        // Loading / Streaming status pill
        if (reqState is MentorRequestState.Loading) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SkyContainer.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, Sky400.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mentor_loading_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = Sky400,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = reqState.statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = Sky300
                    )
                }
            }
        }

        // Explicit Offline Local FTS5 RAG hits (when user taps "Офлайн база")
        if (uiState.offlineRagHits.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Emerald400.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ЛОКАЛЬНА БАЗА ЗНАНЬ (OFFLINE FTS5)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { mentorViewModel.clearOfflineHits() }) {
                            Text("Сховати", color = TextMuted)
                        }
                    }
                    uiState.offlineRagHits.forEach { hit ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Slate850,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenLessonById(hit.lessonId) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${hit.title} (${hit.module})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Sky300
                                )
                                Text(
                                    text = hit.snippet.take(150),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Conversation feed
        Box(modifier = Modifier.weight(1f)) {
            if (uiState.messages.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Slate800,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Запитай про SQL, 1С/BAS, DAX, Power Query або ПКУ",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ментор звіряється з локальною базою FTS5, опціонально перевіряє норми через Google Search Grounding, запускає SQL у локальній SQLite-пісочниці й дає кнопку збереження в FSRS за 1 тап.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(uiState.messages, key = { it.id }) { item ->
                        if (item.role == "user") {
                            UserPromptBubble(text = item.rawPrompt)
                        } else {
                            MentorAnswerCard(
                                item = item,
                                onCopyCode = onCopyCode,
                                onOpenLessonById = onOpenLessonById,
                                onSaveFsrsCard = {
                                    val resp = item.response ?: return@MentorAnswerCard
                                    mentorViewModel.requestSaveAsFsrsCard(
                                        messageId = item.id,
                                        card = resp.oneTapFsrsCard,
                                        eli5 = resp.eli5
                                    ) {
                                        onShowMessage("Картку збережено у FSRS (+10 XP) та проіндексовано!")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Bottom Input Composer
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = uiState.inputText,
                onValueChange = mentorViewModel::updateInput,
                placeholder = {
                    Text(
                        text = "Встав SQL/DAX або задай питання українською...",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Slate950,
                    unfocusedContainerColor = Slate950,
                    focusedBorderColor = Sky400,
                    unfocusedBorderColor = Slate500,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mentor_prompt_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { mentorViewModel.searchOfflineKnowledgeBase() },
                    enabled = uiState.inputText.isNotBlank(),
                    border = BorderStroke(1.dp, Slate500),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mentor_offline_rag_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Офлайн база",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Офлайн база", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = { mentorViewModel.sendPrompt() },
                    enabled = uiState.inputText.isNotBlank() && reqState !is MentorRequestState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = Sky400, contentColor = OnSky),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("mentor_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Надіслати ментору",
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Запитати Gemini",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Duplicate confirmation dialog for 1-Tap FSRS Save
    uiState.pendingDuplicateSave?.let { pending ->
        AlertDialog(
            onDismissRequest = { mentorViewModel.dismissDuplicateDialog() },
            containerColor = Slate800,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Схожа картка вже є в базі") },
            text = {
                Text(
                    "У базі вже знайдено близьку картку: «${pending.existingLessonTitle}». Все одно зберегти нову FSRS-картку «${pending.card.title}»?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mentorViewModel.confirmDuplicateSave {
                            onShowMessage("Картку збережено у FSRS (+10 XP)!")
                        }
                    },
                    modifier = Modifier.testTag("mentor_confirm_duplicate_save")
                ) {
                    Text("Зберегти все одно", color = Sky400)
                }
            },
            dismissButton = {
                TextButton(onClick = { mentorViewModel.dismissDuplicateDialog() }) {
                    Text("Скасувати", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun UserPromptBubble(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SkyContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Sky400.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun MentorAnswerCard(
    item: MentorChatItem,
    onCopyCode: (String) -> Unit,
    onOpenLessonById: (String) -> Unit,
    onSaveFsrsCard: () -> Unit
) {
    val resp = item.response ?: return
    var activeDepthTab by remember(item.id) { mutableIntStateOf(0) } // 0=ELI5, 1=Analyst, 2=CFO
    var sourcesExpanded by remember(item.id) { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    val (tierLabel, tierBg, tierColor) = when (item.verificationTier) {
        VerificationTiers.VERIFIED_LOCAL_AND_SANDBOX ->
            Triple("Перевірено: База + SQLite ✅", EmeraldContainer, Emerald400)
        VerificationTiers.VERIFIED_LOCAL_RAG ->
            Triple("База FinData ✅", EmeraldContainer, Emerald400)
        VerificationTiers.VERIFIED_SEARCH_GROUNDED ->
            Triple("Google Search Grounded 🌐", SkyContainer, Sky300)
        VerificationTiers.INSUFFICIENT_CONTEXT ->
            Triple("Потрібен контекст ❓", AmberContainer, Amber400)
        else ->
            Triple("Загальні знання ⚠️", AmberContainer, Amber400)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate800,
        border = BorderStroke(1.dp, Slate700),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mentor_answer_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Verification tier badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tierBg,
                    border = BorderStroke(1.dp, tierColor.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = tierColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tierLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = tierColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Concise TL;DR
            if (resp.tldr.isNotBlank()) {
                Text(
                    text = resp.tldr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }

            if (resp.missingContextQuestion.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AmberContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Уточнення: ${resp.missingContextQuestion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Amber400,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // 3 Depth Tabs: ELI5 (default) | Analyst | CFO
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Як 5-річному", "Аналітик", "CFO").forEachIndexed { idx, tabTitle ->
                    val selected = activeDepthTab == idx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) SkyContainer else Slate850,
                        border = BorderStroke(1.dp, if (selected) Sky400 else Slate500.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeDepthTab = idx }
                            .testTag("mentor_depth_tab_${item.id}_$idx")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Sky300 else TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            when (activeDepthTab) {
                0 -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Emerald400.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (resp.eli5.analogyTitle.isNotBlank()) {
                                Text(
                                    text = resp.eli5.analogyTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Emerald400,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = resp.eli5.story,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            if (resp.eli5.oneRule.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EmeraldContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "Правило: ${resp.eli5.oneRule}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        resp.analystBreakdown.forEach { step ->
                            val (sBg, sText, sTag) = when (step.status.lowercase()) {
                                "bug" -> Triple(RoseContainer, Rose300, "БАГ")
                                "warn" -> Triple(AmberContainer, Amber400, "УВАГА")
                                else -> Triple(EmeraldContainer, Emerald400, "OK")
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Slate850,
                                border = BorderStroke(1.dp, sText.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = step.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(shape = RoundedCornerShape(6.dp), color = sBg) {
                                            Text(
                                                text = sTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = sText,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = step.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (resp.cfoImpact.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Slate850,
                                border = BorderStroke(1.dp, Amber400.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = resp.cfoImpact,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        if (resp.fixedTsql.isNotBlank()) {
                            CodeSnippetBox(
                                code = resp.fixedTsql,
                                language = "Виправлений код (T-SQL / DAX / M)",
                                onCopyClick = onCopyCode
                            )
                        }
                    }
                }
            }

            // Collapsible Citations & Google Search Grounding Attribution
            if (item.citations.isNotEmpty() || item.webSearchQueries.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Slate850,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sourcesExpanded = !sourcesExpanded }
                                .testTag("mentor_sources_toggle_${item.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Джерела та цитати (${item.citations.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = Sky300,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (sourcesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Розгорнути джерела",
                                tint = Sky400,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (sourcesExpanded) {
                            item.citations.forEach { citation ->
                                val isWeb = citation.uri.startsWith("http://") || citation.uri.startsWith("https://")
                                val isLesson = citation.uri.startsWith("findata://lesson/")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = isWeb || isLesson) {
                                            if (isWeb) {
                                                runCatching { uriHandler.openUri(citation.uri) }
                                            } else if (isLesson) {
                                                onOpenLessonById(citation.uri.removePrefix("findata://lesson/"))
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.OpenInNew,
                                        contentDescription = null,
                                        tint = if (isWeb) Sky400 else Emerald400,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = citation.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isWeb) Sky300 else TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            // Compliant Google Search Grounding query chips (searchEntryPoint attribution)
                            if (item.webSearchQueries.isNotEmpty()) {
                                Text(
                                    text = "Пошукові запити Google: ${item.webSearchQueries.joinToString(" · ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }

            // 1-Tap FSRS Card Saver Button
            if (resp.oneTapFsrsCard.title.isNotBlank()) {
                val alreadySaved = !item.savedLessonId.isNullOrBlank()
                if (alreadySaved) {
                    OutlinedButton(
                        onClick = { onOpenLessonById(item.savedLessonId!!) },
                        border = BorderStroke(1.dp, Emerald400),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald400),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("mentor_saved_fsrs_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Збережено у FSRS",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Збережено в FSRS ✅ (Відкрити картку)")
                    }
                } else {
                    Button(
                        onClick = onSaveFsrsCard,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldContainer,
                            contentColor = Emerald400
                        ),
                        border = BorderStroke(1.dp, Emerald400.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("mentor_save_fsrs_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircleOutline,
                            contentDescription = "Зберегти у FSRS",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "+ У FSRS-картку (1 тап · +10 XP)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
