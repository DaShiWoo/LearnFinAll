package com.example.ui.labs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.tr
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnSky
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate750
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

const val LAB_ID_JOIN_XRAY = "join_xray"

@Composable
fun ArenaScreen(
    completedLabMissions: Set<String>,
    onOpenLab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val joinXrayMissionIds = JOIN_XRAY_MISSIONS.map { it.id }
    val joinXraySolvedCount = joinXrayMissionIds.count { it in completedLabMissions }
    val joinXrayTotalCount = joinXrayMissionIds.size

    val queryFoldingMissionIds = QUERY_FOLDING_MISSIONS.map { it.id }
    val queryFoldingSolvedCount = queryFoldingMissionIds.count { it in completedLabMissions }
    val queryFoldingTotalCount = queryFoldingMissionIds.size

    val cfoMissionIds = CFO_SIMULATOR_MISSIONS.map { it.id }
    val cfoSolvedCount = cfoMissionIds.count { it in completedLabMissions }
    val cfoTotalCount = cfoMissionIds.size

    val powerBiMissionIds = POWER_BI_STAR_DAX_MISSIONS.map { it.id }
    val powerBiSolvedCount = powerBiMissionIds.count { it in completedLabMissions }
    val powerBiTotalCount = powerBiMissionIds.size

    val detectiveMissionIds = DETECTIVE_BLITZ_MISSIONS.map { it.id }
    val detectiveSolvedCount = detectiveMissionIds.count { it in completedLabMissions }
    val detectiveTotalCount = detectiveMissionIds.size

    val wave2MissionIds = WAVE2_MASTER_MISSIONS.map { it.id }
    val wave2SolvedCount = wave2MissionIds.count { it in completedLabMissions }
    val wave2TotalCount = wave2MissionIds.size

    val totalSolvedCount = joinXraySolvedCount +
        queryFoldingSolvedCount +
        cfoSolvedCount +
        powerBiSolvedCount +
        detectiveSolvedCount +
        wave2SolvedCount
    val totalPlayableMissions = joinXrayTotalCount +
        queryFoldingTotalCount +
        cfoTotalCount +
        powerBiTotalCount +
        detectiveTotalCount +
        wave2TotalCount
    val allPlayableSolved = totalSolvedCount == totalPlayableMissions

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Slate800,
            border = BorderStroke(1.dp, Sky400.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("arena_hero_banner")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                SkyContainer.copy(alpha = 0.85f),
                                Slate800,
                                EmeraldContainer.copy(alpha = 0.55f)
                            )
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Sky400.copy(alpha = 0.16f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = tr("Арена візуальних тренажерів", "Visual Trainers Arena"),
                                tint = Sky400,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = tr("ВІЗУАЛЬНІ ТРЕНАЖЕРИ", "VISUAL SIMULATORS"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Sky300,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr("Арена FinData", "FinData Arena"),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (allPlayableSolved) EmeraldContainer else Slate850,
                        border = BorderStroke(
                            1.dp,
                            if (allPlayableSolved) Emerald500.copy(alpha = 0.65f) else Slate700
                        )
                    ) {
                        Text(
                            text = tr("$totalSolvedCount/$totalPlayableMissions місій", "$totalSolvedCount/$totalPlayableMissions missions"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (allPlayableSolved) Emerald400 else Sky300,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Text(
                    text = tr(
                        "Нуль набору коду з клавіатури — усі 6 тренажерів Арени (Хвиля 1 + Хвиля 2) відкрито! Тисни перемикачі, крути повзунки та свайпай пастки ШІ.",
                        "Zero keyboard typing — all 6 Arena simulators (Wave 1 + Wave 2) are unlocked! Toggle switches, tune sliders, and swipe through AI traps."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                // Overall Arena Mastery Header Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (allPlayableSolved) EmeraldContainer else Slate850,
                    border = BorderStroke(
                        1.dp,
                        if (allPlayableSolved) Emerald500 else Sky400.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.testTag("arena_mastery_header_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (allPlayableSolved) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = tr("Усі місії Арени пройдено", "All Arena missions completed"),
                                tint = Emerald400,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = tr(
                                "Пройдено місій Арени: $totalSolvedCount / $totalPlayableMissions",
                                "Arena Missions Cleared: $totalSolvedCount / $totalPlayableMissions"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (allPlayableSolved) Emerald400 else Sky300,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Lab #1 — PLAYABLE NOW
        PlayableLabCard(
            labTag = tr("ЛАБ #1 · ГРАТИ ЗАРАЗ", "LAB #1 · PLAY NOW"),
            techTag = "T-SQL",
            title = tr("JOIN-Рентген", "JOIN X-Ray"),
            subtitle = tr(
                "Побач очима, як JOIN множить рядки та губить NULL",
                "See visually how JOIN multiplies rows and drops NULLs"
            ),
            icon = Icons.Filled.TableChart,
            previewChips = listOf(
                Triple("#101 PAID", Sky400, SkyContainer),
                Triple("#102 NULL", Emerald400, EmeraldContainer),
                Triple("#103 CANCEL", Amber400, AmberContainer)
            ),
            solvedCount = joinXraySolvedCount,
            totalCount = joinXrayTotalCount,
            ctaLabel = tr("Запустити JOIN-Рентген (+130 XP)", "Launch JOIN X-Ray (+130 XP)"),
            cardTestTag = "arena_lab_join_xray",
            badgeTestTag = "join_xray_progress_badge",
            onClick = { onOpenLab(LAB_ID_JOIN_XRAY) }
        )

        // Lab #2 — PLAYABLE NOW
        PlayableLabCard(
            labTag = tr("ЛАБ #2 · ГРАТИ ЗАРАЗ", "LAB #2 · PLAY NOW"),
            techTag = "Power Query",
            title = tr("Труба Query Folding", "Query Folding Pipe"),
            subtitle = tr(
                "Рухай кроки Power Query, щоб зберегти зелений потік SQL і врятувати ЄДРПОУ",
                "Reorder Power Query steps to keep green SQL folding and preserve leading zeros"
            ),
            icon = Icons.Filled.AccountTree,
            previewChips = listOf(
                Triple("Native Query: ON", Emerald400, EmeraldContainer),
                Triple(tr("ЄДРПОУ 00131564", "Tax ID 00131564"), Sky400, SkyContainer),
                Triple("RangeStart", Amber400, AmberContainer)
            ),
            solvedCount = queryFoldingSolvedCount,
            totalCount = queryFoldingTotalCount,
            ctaLabel = tr("Запустити Трубу Query Folding (+135 XP)", "Launch Query Folding Pipe (+135 XP)"),
            cardTestTag = "arena_lab_query_folding",
            badgeTestTag = "query_folding_progress_badge",
            onClick = { onOpenLab(LAB_ID_QUERY_FOLDING) }
        )

        // Lab #3 — PLAYABLE NOW
        PlayableLabCard(
            labTag = tr("ЛАБ #3 · ГРАТИ ЗАРАЗ", "LAB #3 · PLAY NOW"),
            techTag = tr("Фінанси", "Finance"),
            title = tr("Пульт CFO & 3 Звіти", "CFO Desk & 3 Statements"),
            subtitle = tr(
                "Крути повзунки знижок, FIFO та CCC і розкладай ПДВ по 3 звітах",
                "Tune discount, FIFO, and CCC sliders and map VAT across 3 financial statements"
            ),
            icon = Icons.Filled.Tune,
            previewChips = listOf(
                Triple(tr("ПДВ 1/6", "VAT 1/6"), Sky400, SkyContainer),
                Triple(tr("Знижка 20%", "Discount 20%"), Amber400, AmberContainer),
                Triple("FIFO · CCC", Emerald400, EmeraldContainer)
            ),
            solvedCount = cfoSolvedCount,
            totalCount = cfoTotalCount,
            ctaLabel = tr("Запустити Пульт CFO (+180 XP)", "Launch CFO Desk (+180 XP)"),
            cardTestTag = "arena_lab_cfo_simulator",
            badgeTestTag = "cfo_simulator_progress_badge",
            onClick = { onOpenLab(LAB_ID_CFO_SIMULATOR) }
        )

        // Lab #4 — PLAYABLE NOW
        PlayableLabCard(
            labTag = tr("ЛАБ #4 · ГРАТИ ЗАРАЗ", "LAB #4 · PLAY NOW"),
            techTag = "Power BI",
            title = tr("Зірка + Окуляри DAX", "Star Schema + DAX Lens"),
            subtitle = tr(
                "Збери чисту схему 'Зірка' на канвасі та побач очима, чому Total у DAX бреше",
                "Build a clean Star Schema on canvas and see visually why DAX matrix totals lie"
            ),
            icon = Icons.Filled.Hub,
            previewChips = listOf(
                Triple(tr("1 → * Зірка", "1 → * Star"), Sky400, SkyContainer),
                Triple("SUMX Total", Emerald400, EmeraldContainer),
                Triple(tr("DIVIDE · 0,15с", "DIVIDE · 0.15s"), Amber400, AmberContainer)
            ),
            solvedCount = powerBiSolvedCount,
            totalCount = powerBiTotalCount,
            ctaLabel = tr("Запустити Зірку + DAX (+145 XP)", "Launch Star + DAX (+145 XP)"),
            cardTestTag = "arena_lab_star_schema_dax",
            badgeTestTag = "star_schema_dax_progress_badge",
            onClick = { onOpenLab(LAB_ID_POWER_BI_STAR_DAX) }
        )

        // Lab #5 — PLAYABLE NOW (All 5 Arena Labs Unlocked!)
        PlayableLabCard(
            labTag = tr("ЛАБ #5 · ГРАТИ ЗАРАЗ", "LAB #5 · PLAY NOW"),
            techTag = tr("1С / Бліц", "1C / Blitz"),
            title = tr("Дата-Детектив 1С & Свайп-Бліц", "1C Date Detective & Swipe Blitz"),
            subtitle = tr(
                "Розслідуй баги 1С/BAS у сирій базі та прожени 60-сек радар пасток ШІ",
                "Investigate raw 1C/BAS database bugs and run the 60-sec AI trap radar"
            ),
            icon = Icons.Filled.Policy,
            previewChips = listOf(
                Triple("_YearOffset", Sky400, SkyContainer),
                Triple(tr("Lookback 45д", "Lookback 45d"), Emerald400, EmeraldContainer),
                Triple(tr("60с Бліц", "60s Blitz"), Amber400, AmberContainer)
            ),
            solvedCount = detectiveSolvedCount,
            totalCount = detectiveTotalCount,
            ctaLabel = tr("Запустити Детектив 1С & Бліц (+150 XP)", "Launch 1C Detective & Blitz (+150 XP)"),
            cardTestTag = "arena_lab_date_detective_1c",
            badgeTestTag = "date_detective_1c_progress_badge",
            onClick = { onOpenLab(LAB_ID_DETECTIVE_BLITZ) }
        )

        // Lab #6 — Wave 2 Master Lab (PLAYABLE NOW)
        PlayableLabCard(
            labTag = tr("ЛАБ #6 · ХВИЛЯ 2 NEW", "LAB #6 · WAVE 2 NEW"),
            techTag = tr("SQL / CVP / LTV", "SQL / CVP / LTV"),
            title = tr("Про-Пульт Хвилі 2 (Вікна · 91 · LTV)", "Wave 2 Pro Desk (Windows · 91 · LTV)"),
            subtitle = tr(
                "Приборкай стрибок ROWS vs RANGE, спиши простій 91 рахунку за НП(С)БО 16 та очисти LTV/CAC і KEEPFILTERS",
                "Fix ROWS vs RANGE jumps, split Account 91 idle capacity under NP(S)BO 16, and audit LTV/CAC & KEEPFILTERS"
            ),
            icon = Icons.Filled.AutoAwesome,
            previewChips = listOf(
                Triple("ROWS vs RANGE", Sky400, SkyContainer),
                Triple(tr("91 → 901 Простій", "91 → 901 Idle"), Emerald400, EmeraldContainer),
                Triple("LTV · KEEPFILTERS", Amber400, AmberContainer)
            ),
            solvedCount = wave2SolvedCount,
            totalCount = wave2TotalCount,
            ctaLabel = tr("Запустити Про-Пульт Хвилі 2 (+165 XP)", "Launch Wave 2 Pro Desk (+165 XP)"),
            cardTestTag = "arena_lab_wave2_master",
            badgeTestTag = "wave2_master_progress_badge",
            onClick = { onOpenLab(LAB_ID_WAVE2_MASTER) }
        )

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun PlayableLabCard(
    labTag: String,
    techTag: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    previewChips: List<Triple<String, Color, Color>>,
    solvedCount: Int,
    totalCount: Int,
    ctaLabel: String,
    cardTestTag: String,
    badgeTestTag: String,
    onClick: () -> Unit
) {
    val allDone = solvedCount >= totalCount
    val accentColor = if (allDone) Emerald400 else Sky400
    val progressFraction = if (totalCount > 0) solvedCount.toFloat() / totalCount.toFloat() else 0f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Slate800,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldContainer
                    ) {
                        Text(
                            text = labTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = Emerald400,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SkyContainer
                    ) {
                        Text(
                            text = techTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = Sky300,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (allDone) EmeraldContainer else Slate850,
                    border = BorderStroke(1.dp, if (allDone) Emerald500 else Slate700),
                    modifier = Modifier.testTag(badgeTestTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (allDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = tr("Усі місії пройдено", "All missions completed"),
                                tint = Emerald400,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = tr("$solvedCount/$totalCount місій", "$solvedCount/$totalCount missions"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (allDone) Emerald400 else TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SkyContainer,
                    border = BorderStroke(1.dp, Sky400.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Sky400,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(26.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Mini visual preview strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                previewChips.forEach { (label, accent, container) ->
                    MiniPreviewChip(label, accent, container)
                }
            }

            // Progress bar
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (allDone) Emerald500 else Sky400,
                trackColor = Slate750,
                strokeCap = StrokeCap.Round
            )

            // CTA Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (allDone) EmeraldContainer else Sky400,
                border = if (allDone) BorderStroke(1.dp, Emerald500.copy(alpha = 0.65f)) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (allDone) {
                            tr(
                                "Зіграти ще раз (усі $totalCount місії пройдено)",
                                "Play again (all $totalCount missions cleared)"
                            )
                        } else {
                            ctaLabel
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (allDone) Emerald400 else OnSky,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (allDone) Emerald400 else OnSky,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPreviewChip(
    label: String,
    accent: Color,
    container: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = container.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
