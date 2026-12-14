package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Lesson
import com.example.i18n.LessonLocalizer
import com.example.i18n.tr
import com.example.settings.LocalAppLanguage
import com.example.ui.components.AiRedFlagCard
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AiAuditContent(
    searchQuery: String,
    selectedTag: String?,
    availableTags: List<String>,
    filteredLessons: List<Lesson>,
    checkedRedFlags: Set<String>,
    onSearchQueryChange: (String) -> Unit,
    onSelectTag: (String?) -> Unit,
    onToggleRedFlag: (String) -> Unit,
    onCopyPrompt: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    showHeaderBanner: Boolean = true,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showHeaderBanner) {
            item(key = "audit_header") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Slate800,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SkyContainer
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = tr("Швидкий аудит ШІ", "Quick AI Audit"),
                                tint = Sky400,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr("Швидкий аудит перед відправкою", "Pre-Flight AI Audit"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = tr(
                                    "Перевір SQL, DAX, Power Query чи P&L від ШІ за 30 секунд і скопіюй промпт для рев'ю.",
                                    "Audit AI-generated SQL, DAX, Power Query or P&L in 30 seconds and copy a review prompt."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        item(key = "audit_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audit_search_input"),
                placeholder = {
                    Text(
                        text = tr(
                            "Пошук: JOIN, DAX, Power Query, P&L, маржа...",
                            "Search: JOIN, DAX, Power Query, P&L, margin..."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = tr("Пошук", "Search"),
                        tint = TextMuted
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("audit_clear_search")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = tr("Очистити пошук", "Clear search"),
                                tint = TextMuted
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Slate800,
                    unfocusedContainerColor = Slate800,
                    focusedBorderColor = Sky400,
                    unfocusedBorderColor = Slate700,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Sky400
                )
            )
        }

        item(key = "audit_tags") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item(key = "tag_all") {
                    FilterChip(
                        selected = selectedTag == null,
                        onClick = { onSelectTag(null) },
                        label = { Text(tr("Усі", "All"), style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Slate800,
                            labelColor = TextSecondary,
                            selectedContainerColor = SkyContainer,
                            selectedLabelColor = Sky300
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedTag == null,
                            borderColor = Slate700,
                            selectedBorderColor = Sky400
                        ),
                        modifier = Modifier.testTag("audit_tag_all")
                    )
                }
                items(availableTags, key = { "tag_$it" }) { tag ->
                    val isSelected = selectedTag == tag
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectTag(tag) },
                        label = { Text(LessonLocalizer.localizedTag(tag, lang), style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Slate800,
                            labelColor = TextSecondary,
                            selectedContainerColor = SkyContainer,
                            selectedLabelColor = Sky300
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = Slate700,
                            selectedBorderColor = Sky400
                        ),
                        modifier = Modifier.testTag("audit_tag_$tag")
                    )
                }
            }
        }

        item(key = "audit_count") {
            Text(
                text = tr("Знайдено чеклістів: ${filteredLessons.size}", "Checklists found: ${filteredLessons.size}"),
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
        }

        if (filteredLessons.isEmpty()) {
            item(key = "audit_empty") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Slate800,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("Нічого не знайдено за цим запитом", "No checklists match this query"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = tr("Спробуй інший тег або скинь фільтр пошуку.", "Try another tag or clear the search filter."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                        TextButton(
                            onClick = {
                                onSearchQueryChange("")
                                onSelectTag(null)
                            },
                            modifier = Modifier.testTag("audit_reset_filters")
                        ) {
                            Text(tr("Скинути фільтри", "Reset Filters"), color = Sky400)
                        }
                    }
                }
            }
        } else {
            items(filteredLessons, key = { "audit_card_${it.id}" }) { lesson ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Slate800,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Slate850,
                                border = BorderStroke(1.dp, Slate700)
                            ) {
                                Text(
                                    text = LessonLocalizer.localizedModule(lesson.module, lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Sky300,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenLesson(lesson.id) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("audit_open_lesson_${lesson.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = tr("Картка", "Lesson"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Sky400
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = tr("Відкрити урок", "Open lesson"),
                                    tint = Sky400,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Text(
                            text = LessonLocalizer.localizedTitle(lesson, lang),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )

                        AiRedFlagCard(
                            lessonId = lesson.id,
                            audit = lesson.aiAgentAudit,
                            checkedFlags = checkedRedFlags,
                            onToggleFlag = onToggleRedFlag,
                            onCopyPrompt = onCopyPrompt,
                            compactMode = false
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
