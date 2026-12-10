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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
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

private data class UpcomingLabSpec(
    val id: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val tag: String,
    val icon: ImageVector
)

private val UPCOMING_LABS = listOf(
    UpcomingLabSpec(
        id = "query_folding_pipe",
        number = 2,
        title = "Труба Query Folding",
        subtitle = "Переставляй кроки Power Query й бач, який крок ламає SQL-згортання.",
        tag = "Power Query",
        icon = Icons.Filled.AccountTree
    ),
    UpcomingLabSpec(
        id = "cfo_3_statements",
        number = 3,
        title = "Пульт CFO & 3 Звіти",
        subtitle = "Крути відстрочку, запаси й CAPEX — відстежуй міст між P&L та Cash Flow.",
        tag = "Фінанси",
        icon = Icons.Filled.Tune
    ),
    UpcomingLabSpec(
        id = "star_schema_dax",
        number = 4,
        title = "Зірка + Окуляри DAX",
        subtitle = "Просвіти контекст фільтрації, зв'язки 1 → * та пастки Many-to-Many.",
        tag = "Power BI",
        icon = Icons.Filled.Hub
    ),
    UpcomingLabSpec(
        id = "date_detective_1c",
        number = 5,
        title = "Дата-Детектив 1С & Бліц",
        subtitle = "Лови зсув +2000 років у вигрузках 1С/BAS, ПДВ за першою подією та дублікати.",
        tag = "1С / Аудит",
        icon = Icons.Filled.Policy
    )
)

@Composable
fun ArenaScreen(
    completedLabMissions: Set<String>,
    onOpenLab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val joinXrayMissionIds = JOIN_XRAY_MISSIONS.map { it.id }
    val joinXraySolvedCount = joinXrayMissionIds.count { it in completedLabMissions }
    val joinXrayTotalCount = joinXrayMissionIds.size
    val allJoinXraySolved = joinXraySolvedCount == joinXrayTotalCount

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
                                contentDescription = "Арена візуальних тренажерів",
                                tint = Sky400,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "ВІЗУАЛЬНІ ТРЕНАЖЕРИ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Sky300,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Арена FinData",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (allJoinXraySolved) EmeraldContainer else Slate850,
                        border = BorderStroke(
                            1.dp,
                            if (allJoinXraySolved) Emerald500.copy(alpha = 0.65f) else Slate700
                        )
                    ) {
                        Text(
                            text = "$joinXraySolvedCount/$joinXrayTotalCount місій",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (allJoinXraySolved) Emerald400 else Sky300,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Text(
                    text = "Нуль набору коду з клавіатури — натискай перемикачі й бач очима, як SQL та фінансові правила змінюють цифри у звіті.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Lab #1 — PLAYABLE NOW
        PlayableJoinXrayLabCard(
            solvedCount = joinXraySolvedCount,
            totalCount = joinXrayTotalCount,
            onClick = { onOpenLab(LAB_ID_JOIN_XRAY) }
        )

        // Roadmap Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ДАЛІ НА АРЕНІ",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "4 симулятори в розробці",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        // Labs 2-5 Locked Preview Cards
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            UPCOMING_LABS.forEach { lab ->
                LockedLabPreviewCard(lab = lab)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun PlayableJoinXrayLabCard(
    solvedCount: Int,
    totalCount: Int,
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
            .testTag("arena_lab_join_xray")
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
                            text = "ЛАБ #1 · ГРАТИ ЗАРАЗ",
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
                            text = "T-SQL",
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
                    modifier = Modifier.testTag("join_xray_progress_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (allDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Усі місії пройдено",
                                tint = Emerald400,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "$solvedCount/$totalCount місій",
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
                        imageVector = Icons.Filled.TableChart,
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
                        text = "JOIN-Рентген",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Побач очима, як JOIN множить рядки та губить NULL",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Mini visual data preview strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniPreviewChip("#101 PAID", Sky400, SkyContainer)
                MiniPreviewChip("#102 NULL", Emerald400, EmeraldContainer)
                MiniPreviewChip("#103 CANCEL", Amber400, AmberContainer)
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
                        text = if (allDone) "Зіграти ще раз (усі 3 місії пройдено)" else "Запустити JOIN-Рентген (+130 XP)",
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

@Composable
private fun LockedLabPreviewCard(
    lab: UpcomingLabSpec
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate850.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Slate700.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("arena_lab_locked_${lab.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Slate700)
            ) {
                Icon(
                    imageVector = lab.icon,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Лаб #${lab.number} · ${lab.tag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AmberContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Скоро",
                                tint = Amber400,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Скоро",
                                style = MaterialTheme.typography.labelSmall,
                                color = Amber400,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Text(
                    text = lab.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary
                )
                Text(
                    text = lab.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }
}
