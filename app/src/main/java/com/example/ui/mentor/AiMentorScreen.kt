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
import com.example.i18n.LessonLocalizer
import com.example.i18n.tr
import com.example.settings.AppLanguage
import com.example.settings.LocalAppLanguage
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

private val QUICK_PROMPTS_UK = listOf(
    "Поясни як 5-річному" to "Поясни як 5-річному правило першої події ПДВ 20% в Україні на прикладі авансу 1,2 млн грн.",
    "Розбери великий SQL" to "Розбери, чому прямий LEFT JOIN _Document142 із таблицею payments множить виручку, і перевір CTE у пісочниці ua_1c_sales.",
    "Перевір DAX-міру" to "Чому міра Бонус = IF([Продажі] > 150000, [Продажі] * 0.1, 0) дає неправильний Total у матриці Power BI?",
    "Норма ПКУ / НП(С)БО" to "Чи нараховуються курсові різниці за НП(С)БО 21 на валютний аванс (передоплату) постачальнику?",
    "Хвиля 2: ROWS vs RANGE" to "Чому SUM(amount_uah) OVER (ORDER BY txn_date) стрибає на однакових датах у SQL і як це виправити через ROWS?",
    "Хвиля 2: Unpivot & Drift" to "Чому Table.UnpivotOtherColumns та MissingField.UseNull кращі за жорсткий список місяців у Power Query?",
    "Хвиля 2: 91 рах. і LTV" to "Куди списувати постійні ЗВВ (91 рахунок) при простої цеху за НП(С)БО 16 і чому LTV рахують від маржинального доходу?"
)

private val QUICK_PROMPTS_EN = listOf(
    "Explain like I'm 5" to "Explain like I'm 5 the Ukrainian 20% VAT first-event rule using a 1.2M UAH advance payment example.",
    "Dissect complex SQL" to "Explain why a direct LEFT JOIN between _Document142 and payments multiplies revenue, and verify the CTE in sandbox ua_1c_sales.",
    "Audit a DAX measure" to "Why does Bonus = IF([Sales] > 150000, [Sales] * 0.1, 0) produce the wrong Total row in a Power BI matrix?",
    "Tax / IFRS / NP(S)BO" to "Are FX exchange differences under NP(S)BO 21 accrued on a foreign-currency prepayment (advance) to a supplier?",
    "Wave 2: ROWS vs RANGE" to "Why does SUM(amount_uah) OVER (ORDER BY txn_date) jump on duplicate dates in SQL and how does ROWS fix it?",
    "Wave 2: Unpivot & Drift" to "Why are Table.UnpivotOtherColumns and MissingField.UseNull safer than hardcoded month lists in Power Query?",
    "Wave 2: Acct 91 & LTV" to "Where do unallocated fixed overheads (Account 91) go during plant idle capacity under NP(S)BO 16, and why must LTV use Contribution Margin?"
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
    val lang = LocalAppLanguage.current
    val quickPrompts = if (lang == AppLanguage.EN) QUICK_PROMPTS_EN else QUICK_PROMPTS_UK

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
                    contentDescription = tr("ШІ-Ментор", "AI Mentor"),
                    tint = Sky400,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = tr("Верифікований ШІ-Ментор", "Verified AI Mentor"),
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
                            contentDescription = tr("Очистити чат", "Clear chat"),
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
            quickPrompts.forEachIndexed { idx, (label, prompt) ->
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
                        contentDescription = tr("Помилка", "Error"),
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
                            text = tr("ЛОКАЛЬНА БАЗА ЗНАНЬ (OFFLINE FTS5)", "LOCAL KNOWLEDGE BASE (OFFLINE FTS5)"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { mentorViewModel.clearOfflineHits() }) {
                            Text(tr("Сховати", "Hide"), color = TextMuted)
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
                                    text = "${LessonLocalizer.localizedTitle(hit.lessonId, hit.title, lang)} (${LessonLocalizer.localizedModule(hit.module, lang)})",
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
                            text = tr(
                                "Запитай про SQL, 1С/BAS, DAX, Power Query або ПКУ",
                                "Ask about SQL, 1C/BAS, DAX, Power Query, or Tax/IFRS"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(
                                "Ментор звіряється з локальною базою FTS5, опціонально перевіряє норми через Google Search Grounding, запускає SQL у локальній SQLite-пісочниці й дає кнопку збереження в FSRS за 1 тап.",
                                "The Mentor checks the local FTS5 knowledge base, optionally verifies regulations via Google Search Grounding, runs SQL in the offline SQLite sandbox, and lets you save a 1-tap FSRS card."
                            ),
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
                            val savedMsg = tr(
                                "Картку збережено у FSRS (+10 XP) та проіндексовано!",
                                "Card saved to FSRS (+10 XP) and indexed!"
                            )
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
                                        onShowMessage(savedMsg)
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
                        text = tr(
                            "Встав SQL/DAX або задай питання українською...",
                            "Paste SQL/DAX or ask a question in English..."
                        ),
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
                        contentDescription = tr("Офлайн база", "Offline Base"),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(tr("Офлайн база", "Offline Base"), style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = { mentorViewModel.sendPrompt(language = lang) },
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
                        contentDescription = tr("Надіслати ментору", "Send to Mentor"),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr("Запитати Gemini", "Ask Gemini"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Duplicate confirmation dialog for 1-Tap FSRS Save
    uiState.pendingDuplicateSave?.let { pending ->
        val dupSavedMsg = tr("Картку збережено у FSRS (+10 XP)!", "Card saved to FSRS (+10 XP)!")
        AlertDialog(
            onDismissRequest = { mentorViewModel.dismissDuplicateDialog() },
            containerColor = Slate800,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text(tr("Схожа картка вже є в базі", "Similar card already exists")) },
            text = {
                Text(
                    tr(
                        "У базі вже знайдено близьку картку: «${pending.existingLessonTitle}». Все одно зберегти нову FSRS-картку «${pending.card.title}»?",
                        "A similar card already exists: \"${pending.existingLessonTitle}\". Save new FSRS card \"${pending.card.title}\" anyway?"
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mentorViewModel.confirmDuplicateSave {
                            onShowMessage(dupSavedMsg)
                        }
                    },
                    modifier = Modifier.testTag("mentor_confirm_duplicate_save")
                ) {
                    Text(tr("Зберегти все одно", "Save anyway"), color = Sky400)
                }
            },
            dismissButton = {
                TextButton(onClick = { mentorViewModel.dismissDuplicateDialog() }) {
                    Text(tr("Скасувати", "Cancel"), color = TextMuted)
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
            Triple(tr("Перевірено: База + SQLite ✅", "Verified: KB + SQLite ✅"), EmeraldContainer, Emerald400)
        VerificationTiers.VERIFIED_LOCAL_RAG ->
            Triple(tr("База FinData ✅", "FinData KB ✅"), EmeraldContainer, Emerald400)
        VerificationTiers.VERIFIED_SEARCH_GROUNDED ->
            Triple("Google Search Grounded 🌐", SkyContainer, Sky300)
        VerificationTiers.INSUFFICIENT_CONTEXT ->
            Triple(tr("Потрібен контекст ❓", "Need Context ❓"), AmberContainer, Amber400)
        else ->
            Triple(tr("Загальні знання ⚠️", "General Knowledge ⚠️"), AmberContainer, Amber400)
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
                        text = tr("Уточнення: ${resp.missingContextQuestion}", "Clarification: ${resp.missingContextQuestion}"),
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
                listOf(
                    tr("Як 5-річному", "ELI5"),
                    tr("Аналітик", "Analyst"),
                    "CFO"
                ).forEachIndexed { idx, tabTitle ->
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
                                        text = tr("Правило: ${resp.eli5.oneRule}", "Rule: ${resp.eli5.oneRule}"),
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
                                "bug" -> Triple(RoseContainer, Rose300, tr("БАГ", "BUG"))
                                "warn" -> Triple(AmberContainer, Amber400, tr("УВАГА", "WARN"))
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
                                language = tr("Виправлений код (T-SQL / DAX / M)", "Fixed code (T-SQL / DAX / M)"),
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
                                text = tr("Джерела та цитати (${item.citations.size})", "Sources & citations (${item.citations.size})"),
                                style = MaterialTheme.typography.labelMedium,
                                color = Sky300,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (sourcesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = tr("Розгорнути джерела", "Toggle sources"),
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
                                    text = tr(
                                        "Пошукові запити Google: ${item.webSearchQueries.joinToString(" · ")}",
                                        "Google search queries: ${item.webSearchQueries.joinToString(" · ")}"
                                    ),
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
                            contentDescription = tr("Збережено у FSRS", "Saved to FSRS"),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Збережено в FSRS ✅ (Відкрити картку)", "Saved to FSRS ✅ (Open Card)"))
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
                            contentDescription = tr("Зберегти у FSRS", "Save to FSRS"),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("+ У FSRS-картку (1 тап · +10 XP)", "+ Save FSRS Card (1 tap · +10 XP)"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
