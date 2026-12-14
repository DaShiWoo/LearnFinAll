package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ImportResult
import com.example.data.model.Lesson
import com.example.data.model.LessonProgress
import com.example.data.model.LessonStatus
import com.example.data.seed.SeedLessons
import com.example.i18n.LessonLocalizer
import com.example.i18n.tr
import com.example.settings.AppLanguage
import com.example.settings.LocalAppLanguage
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnSky
import com.example.ui.theme.Rose400
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class WaveMeta(
    val waveNumber: Int,
    val titleUk: String,
    val titleEn: String,
    val subtitleUk: String,
    val subtitleEn: String,
    val emptyHintUk: String,
    val emptyHintEn: String
)

private val waveMetas = listOf(
    WaveMeta(
        waveNumber = 1,
        titleUk = "Хвиля 1: Швидка користь",
        titleEn = "Wave 1: Quick Wins",
        subtitleUk = "Найчастіші пастки в SQL, Power Query, Power BI та P&L",
        subtitleEn = "Most frequent traps in SQL, Power Query, Power BI & P&L",
        emptyHintUk = "Базові уроки Хвилі 1 завантажуються автоматично.",
        emptyHintEn = "Core Wave 1 lessons load automatically."
    ),
    WaveMeta(
        waveNumber = 2,
        titleUk = "Хвиля 2: Моделі та облік",
        titleEn = "Wave 2: Data Models & Accounting",
        subtitleUk = "Unpivot, DAX CALCULATE, віконні функції SQL, CVP, ОСВ та рахунок 91",
        subtitleEn = "Unpivot, DAX CALCULATE, SQL Window Functions, CVP, OSV & Account 91",
        emptyHintUk = "Додай пакети уроків Хвилі 2 через кнопку «Імпорт JSON» вище.",
        emptyHintEn = "Add Wave 2 lesson packs via the Import JSON button above."
    ),
    WaveMeta(
        waveNumber = 3,
        titleUk = "Хвиля 3: Глибина та архітектура",
        titleEn = "Wave 3: Depth & Architecture",
        subtitleUk = "DWH, індекси MS SQL, оптимізація та архітектура корпоративних даних",
        subtitleEn = "DWH, MS SQL indexing, optimization & enterprise data architecture",
        emptyHintUk = "Розширюй базу власними JSON-пакетами для просунутих тем архітектури.",
        emptyHintEn = "Expand your library with custom JSON packs for advanced architecture topics."
    )
)

@Composable
fun LibraryImportScreen(
    lessons: List<Lesson>,
    progressMap: Map<String, LessonProgress>,
    showImportDialog: Boolean,
    lastImportResult: ImportResult?,
    onOpenLesson: (String) -> Unit,
    onOpenImportDialog: () -> Unit,
    onDismissImportDialog: () -> Unit,
    onImportJsonText: (String) -> Unit,
    onPickJsonFile: () -> Unit,
    onExportProgressFile: () -> Unit,
    onCopyBackupToClipboard: () -> Unit,
    modifier: Modifier = Modifier,
    isWave2AutoUnlocked: Boolean = false
) {
    val expandedModules = remember { mutableStateMapOf<String, Boolean>() }
    val lang = LocalAppLanguage.current

    val totalLessons = lessons.size
    val masteredCount = lessons.count { progressMap[it.id]?.status == LessonStatus.MASTERED }
    val overallProgress = if (totalLessons > 0) masteredCount.toFloat() / totalLessons else 0f
    val wave2LessonsAll = lessons.filter { it.wave == 2 }
    val wave2Mastered = wave2LessonsAll.count {
        val s = progressMap[it.id]?.status
        s == LessonStatus.MASTERED || s == LessonStatus.REVIEW
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Overview & Import / Export Controls Card
        item(key = "library_controls") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = tr("Твоя база знань", "Your Knowledge Library"),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = tr(
                                    "Засвоєно $masteredCount з $totalLessons уроків",
                                    "Mastered $masteredCount of $totalLessons lessons"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldContainer
                        ) {
                            Text(
                                text = "${(overallProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = Emerald400,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { overallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = Emerald500,
                        trackColor = Slate700,
                        strokeCap = StrokeCap.Round
                    )

                    if (wave2LessonsAll.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SkyContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wave2_summary_badge")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr(
                                        "Хвиля 2 · $wave2Mastered / ${wave2LessonsAll.size}",
                                        "Wave 2 · $wave2Mastered / ${wave2LessonsAll.size}"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Sky300,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isWave2AutoUnlocked) {
                                        tr("У черзі дня", "In daily queue")
                                    } else {
                                        tr("Після Боса Хвилі 1", "After Wave 1 Boss")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isWave2AutoUnlocked) Emerald400 else TextSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenImportDialog,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Sky400,
                                contentColor = OnSky
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("open_import_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Upload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Імпорт JSON", "Import JSON"),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = onExportProgressFile,
                            border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald400),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("export_progress_json_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Експорт JSON", "Export JSON"),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = tr(
                                "Швидко скопіювати бекап прогресу в буфер",
                                "Quickly copy progress backup to clipboard"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = Sky300,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onCopyBackupToClipboard)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("copy_backup_clipboard_button")
                        )
                    }
                }
            }
        }

        // Grouped Waves
        waveMetas.forEach { wave ->
            val waveLessons = lessons.filter { it.wave == wave.waveNumber }
            item(key = "wave_section_${wave.waveNumber}") {
                WaveSectionCard(
                    wave = wave,
                    waveLessons = waveLessons,
                    progressMap = progressMap,
                    expandedModules = expandedModules,
                    isWave2AutoUnlocked = isWave2AutoUnlocked,
                    lang = lang,
                    onOpenLesson = onOpenLesson,
                    onOpenImport = onOpenImportDialog
                )
            }
        }
    }

    if (showImportDialog) {
        JsonImportDialog(
            lastError = lastImportResult?.errorMessage,
            onDismiss = onDismissImportDialog,
            onImportText = onImportJsonText,
            onPickFile = onPickJsonFile
        )
    }
}

@Composable
private fun WaveSectionCard(
    wave: WaveMeta,
    waveLessons: List<Lesson>,
    progressMap: Map<String, LessonProgress>,
    expandedModules: MutableMap<String, Boolean>,
    isWave2AutoUnlocked: Boolean,
    lang: AppLanguage,
    onOpenLesson: (String) -> Unit,
    onOpenImport: () -> Unit
) {
    val modulesGrouped = waveLessons.groupBy { it.module }
    val waveCompleted = waveLessons.count { progressMap[it.id]?.status == LessonStatus.MASTERED }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(wave.titleUk, wave.titleEn),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = tr(wave.subtitleUk, wave.subtitleEn),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                if (wave.waveNumber == 2 && waveLessons.isNotEmpty() && !isWave2AutoUnlocked) {
                    Text(
                        text = tr(
                            "Доступно в авто-черзі після Боса Хвилі 1 (або відкрий вручну)",
                            "Auto-unlocks after Wave 1 Boss (or open manually anytime)"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky300,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
            if (waveLessons.isNotEmpty()) {
                Text(
                    text = "$waveCompleted/${waveLessons.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Emerald400,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        if (waveLessons.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Slate800.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tr(wave.emptyHintUk, wave.emptyHintEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    TextButton(
                        onClick = onOpenImport,
                        modifier = Modifier.testTag("wave_${wave.waveNumber}_import_btn")
                    ) {
                        Text(tr("Додати", "Add"), color = Sky400)
                    }
                }
            }
        } else {
            modulesGrouped.forEach { (moduleName, moduleLessons) ->
                val moduleKey = "${wave.waveNumber}_$moduleName"
                val isExpanded = expandedModules[moduleKey] ?: (wave.waveNumber <= 2)
                val moduleDone = moduleLessons.count { progressMap[it.id]?.status == LessonStatus.MASTERED }
                val moduleFraction = moduleDone.toFloat() / moduleLessons.size.coerceAtLeast(1)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Slate800,
                    border = BorderStroke(1.dp, Slate700),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedModules[moduleKey] = !isExpanded }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("module_header_$moduleKey"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = LessonLocalizer.localizedModule(moduleName, lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$moduleDone/${moduleLessons.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (moduleDone == moduleLessons.size) Emerald400 else Sky300
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { moduleFraction },
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (moduleDone == moduleLessons.size) Emerald500 else Sky400,
                                    trackColor = Slate700,
                                    strokeCap = StrokeCap.Round
                                )
                            }

                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (isExpanded) tr("Згорнути модуль", "Collapse module") else tr("Розгорнути модуль", "Expand module"),
                                tint = TextMuted
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                moduleLessons.forEach { lesson ->
                                    HorizontalDivider(color = Slate700.copy(alpha = 0.6f))
                                    LessonLibraryRow(
                                        lesson = lesson,
                                        status = progressMap[lesson.id]?.status ?: LessonStatus.NEW,
                                        lang = lang,
                                        onClick = { onOpenLesson(lesson.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonLibraryRow(
    lesson: Lesson,
    status: LessonStatus,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("library_lesson_${lesson.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = LessonLocalizer.localizedTitle(lesson, lang),
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (lesson.fatigueFriendly && lesson.cognitiveLoad <= 2) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bedtime,
                            contentDescription = tr("Підходить для режиму втоми", "Suitable for low-energy mode"),
                            tint = Emerald400,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tr("2 хв", "2 min"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400
                        )
                    }
                }
                if (lesson.isCustom) {
                    Text(
                        text = tr("Імпортовано", "Imported"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Sky300
                    )
                }
            }
        }

        val (badgeText, badgeBg, badgeFg, badgeIcon) = when (status) {
            LessonStatus.MASTERED -> Quad(tr("Засвоєно", "Mastered"), EmeraldContainer, Emerald400, Icons.Filled.CheckCircle)
            LessonStatus.REVIEW -> Quad(tr("Повторити", "Review"), AmberContainer, Amber400, Icons.Filled.Replay)
            LessonStatus.NEW -> Quad(tr("Новий", "New"), Slate850, TextSecondary, null)
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = badgeBg,
            border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (badgeIcon != null) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeFg
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun JsonImportDialog(
    lastError: String?,
    onDismiss: () -> Unit,
    onImportText: (String) -> Unit,
    onPickFile: () -> Unit
) {
    var jsonInput by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Slate800,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = tr("Імпорт уроків або бекапу (JSON)", "Import Lessons or Backup (JSON)"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = tr(
                        "Завантаж .json файл або встав масив нових уроків у поле нижче.",
                        "Load a .json file or paste an array of new lessons below."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickFile,
                        border = BorderStroke(1.dp, Sky400.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Sky400),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_json_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("Файл .json", ".json File"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { jsonInput = SeedLessons.sampleImportJson },
                        border = BorderStroke(1.dp, Slate700),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fill_sample_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(tr("Приклад", "Sample"), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .testTag("import_json_text_field"),
                    placeholder = {
                        Text(
                            text = "[ { \"id\": \"dax_006\", \"title\": \"...\", ... } ]",
                            style = CodeTextStyle,
                            color = TextMuted
                        )
                    },
                    textStyle = CodeTextStyle.copy(color = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Slate950,
                        unfocusedContainerColor = Slate950,
                        focusedBorderColor = Sky400,
                        unfocusedBorderColor = Slate700,
                        cursorColor = Sky400
                    )
                )

                if (!lastError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RoseContainer,
                        border = BorderStroke(1.dp, Rose400.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = lastError,
                            style = MaterialTheme.typography.bodySmall,
                            color = Rose400,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("import_dialog_cancel")
            ) {
                Text(tr("Скасувати", "Cancel"), color = TextMuted)
            }
        },
        confirmButton = {
            Button(
                onClick = { onImportText(jsonInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Sky400,
                    contentColor = OnSky
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("import_dialog_confirm")
            ) {
                Text(tr("Імпортувати", "Import"))
            }
        }
    )
}
