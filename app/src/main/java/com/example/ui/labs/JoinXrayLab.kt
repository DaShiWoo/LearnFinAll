package com.example.ui.labs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.OnSky
import com.example.ui.theme.Rose400
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.Sky300
import com.example.ui.theme.Sky400
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate750
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate850
import com.example.ui.theme.Slate950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class JoinType { INNER, LEFT }

enum class RightProtection { NONE, CTE_GROUP_BY }

enum class StatusFilter { NONE, NOT_EQUAL_CANCELLED, ISNULL_NOT_EQUAL_CANCELLED }

enum class RowColorTag { SKY, EMERALD, AMBER }

data class JoinXrayConfig(
    val joinType: JoinType,
    val rightProtection: RightProtection,
    val statusFilter: StatusFilter
)

data class OrderRow(
    val orderId: Int,
    val amount: Int,
    val status: String?,
    val colorTag: RowColorTag
)

data class PaymentRow(
    val paymentId: String,
    val orderId: Int,
    val paidAmount: Int,
    val colorTag: RowColorTag
)

data class JoinResultRow(
    val rowKey: String,
    val orderId: Int,
    val orderAmount: Int,
    val status: String?,
    val paymentLabel: String?,
    val paidAmount: Int?,
    val colorTag: RowColorTag
)

data class JoinXrayResult(
    val rows: List<JoinResultRow>,
    val duplicateOrderIds: Set<Int>,
    val sumOrders: Int,
    val sumPaid: Int,
    val droppedOrdersCount: Int,
    val droppedOrderIds: List<Int>
)

data class JoinXrayMission(
    val id: String,
    val number: Int,
    val title: String,
    val xpReward: Int,
    val initialConfig: JoinXrayConfig,
    val goalDescription: String,
    val targetSummary: String,
    val expectedSumOrders: Int,
    val victoryExplanation: String,
    val isSolved: (JoinXrayResult) -> Boolean
)

val JOIN_XRAY_ORDERS: List<OrderRow> = listOf(
    OrderRow(orderId = 101, amount = 100_000, status = "PAID", colorTag = RowColorTag.SKY),
    OrderRow(orderId = 102, amount = 50_000, status = null, colorTag = RowColorTag.EMERALD),
    OrderRow(orderId = 103, amount = 30_000, status = "CANCELLED", colorTag = RowColorTag.AMBER)
)

val JOIN_XRAY_PAYMENTS: List<PaymentRow> = listOf(
    PaymentRow(paymentId = "P1", orderId = 101, paidAmount = 60_000, colorTag = RowColorTag.SKY),
    PaymentRow(paymentId = "P2", orderId = 101, paidAmount = 40_000, colorTag = RowColorTag.SKY)
)

val JOIN_XRAY_MISSIONS: List<JoinXrayMission> = listOf(
    JoinXrayMission(
        id = "lab_join_xray_m1",
        number = 1,
        title = "Знешкодь Fan-out",
        xpReward = 40,
        initialConfig = JoinXrayConfig(
            joinType = JoinType.LEFT,
            rightProtection = RightProtection.NONE,
            statusFilter = StatusFilter.NONE
        ),
        goalDescription = "Отримай усі 3 замовлення з точним SUM(Orders) = 180 000 грн, SUM(Paid) = 100 000 грн і 0 дублів.",
        targetSummary = "Ціль: 3 рядки · 180 000 грн · 0 дублів",
        expectedSumOrders = 180_000,
        victoryExplanation = "CTE із GROUP BY звів обидві оплати замовлення #101 в один рядок (100 000 грн) до JOIN, тому сума замовлень більше не подвоюється.",
        isSolved = { res ->
            res.rows.size == 3 &&
                res.sumOrders == 180_000 &&
                res.sumPaid == 100_000 &&
                res.duplicateOrderIds.isEmpty()
        }
    ),
    JoinXrayMission(
        id = "lab_join_xray_m2",
        number = 2,
        title = "Врятуй неоплачений борг",
        xpReward = 40,
        initialConfig = JoinXrayConfig(
            joinType = JoinType.INNER,
            rightProtection = RightProtection.CTE_GROUP_BY,
            statusFilter = StatusFilter.NONE
        ),
        goalDescription = "Поверни 2 загублені замовлення (#102 і #103), щоб у звіті з'явилися всі 3 замовлення на 180 000 грн.",
        targetSummary = "Ціль: 3 рядки · 180 000 грн · 0 зниклих",
        expectedSumOrders = 180_000,
        victoryExplanation = "LEFT JOIN залишає всі рядки лівої таблиці Orders і підставляє NULL замість відсутніх оплат, тому неоплачена дебіторка не зникає.",
        isSolved = { res ->
            res.rows.size == 3 &&
                res.sumOrders == 180_000 &&
                res.duplicateOrderIds.isEmpty() &&
                res.droppedOrdersCount == 0
        }
    ),
    JoinXrayMission(
        id = "lab_join_xray_m3",
        number = 3,
        title = "Пастка NULL у WHERE",
        xpReward = 50,
        initialConfig = JoinXrayConfig(
            joinType = JoinType.LEFT,
            rightProtection = RightProtection.CTE_GROUP_BY,
            statusFilter = StatusFilter.NOT_EQUAL_CANCELLED
        ),
        goalDescription = "Залиш активні замовлення (#101 PAID і #102 NULL), прибравши лише 'CANCELLED' (#103) → 2 рядки на 150 000 грн.",
        targetSummary = "Ціль: 2 рядки (#101, #102) · 150 000 грн",
        expectedSumOrders = 150_000,
        victoryExplanation = "У SQL порівняння NULL <> 'CANCELLED' повертає UNKNOWN і тихо з'їдає #102 — обгортка ISNULL(status, '') безпечно зберігає NULL у звіті.",
        isSolved = { res ->
            res.rows.size == 2 &&
                res.sumOrders == 150_000 &&
                res.duplicateOrderIds.isEmpty() &&
                res.rows.map { it.orderId }.toSet() == setOf(101, 102)
        }
    )
)

fun evaluateJoinXray(config: JoinXrayConfig): JoinXrayResult {
    val rightRows: List<PaymentRow> = when (config.rightProtection) {
        RightProtection.NONE -> JOIN_XRAY_PAYMENTS
        RightProtection.CTE_GROUP_BY -> JOIN_XRAY_PAYMENTS
            .groupBy { it.orderId }
            .map { (orderId, list) ->
                PaymentRow(
                    paymentId = "Σ (${list.size} опл.)",
                    orderId = orderId,
                    paidAmount = list.sumOf { it.paidAmount },
                    colorTag = list.first().colorTag
                )
            }
    }

    val joinedRows = mutableListOf<JoinResultRow>()
    for (order in JOIN_XRAY_ORDERS) {
        val matches = rightRows.filter { it.orderId == order.orderId }
        if (matches.isNotEmpty()) {
            matches.forEachIndexed { idx, payment ->
                joinedRows += JoinResultRow(
                    rowKey = "${order.orderId}_${payment.paymentId}_$idx",
                    orderId = order.orderId,
                    orderAmount = order.amount,
                    status = order.status,
                    paymentLabel = payment.paymentId,
                    paidAmount = payment.paidAmount,
                    colorTag = order.colorTag
                )
            }
        } else if (config.joinType == JoinType.LEFT) {
            joinedRows += JoinResultRow(
                rowKey = "${order.orderId}_null",
                orderId = order.orderId,
                orderAmount = order.amount,
                status = order.status,
                paymentLabel = null,
                paidAmount = null,
                colorTag = order.colorTag
            )
        }
    }

    val filteredRows = when (config.statusFilter) {
        StatusFilter.NONE -> joinedRows
        StatusFilter.NOT_EQUAL_CANCELLED -> joinedRows.filter { row ->
            // True SQL 3-valued logic: NULL <> 'CANCELLED' evaluates to UNKNOWN (dropped!)
            row.status != null && row.status != "CANCELLED"
        }
        StatusFilter.ISNULL_NOT_EQUAL_CANCELLED -> joinedRows.filter { row ->
            (row.status ?: "") != "CANCELLED"
        }
    }

    val orderCounts = filteredRows.groupingBy { it.orderId }.eachCount()
    val duplicateIds = orderCounts.filterValues { it > 1 }.keys
    val survivingIds = filteredRows.map { it.orderId }.toSet()
    val droppedIds = JOIN_XRAY_ORDERS.map { it.orderId }.filterNot { it in survivingIds }

    return JoinXrayResult(
        rows = filteredRows,
        duplicateOrderIds = duplicateIds,
        sumOrders = filteredRows.sumOf { it.orderAmount },
        sumPaid = filteredRows.sumOf { it.paidAmount ?: 0 },
        droppedOrdersCount = droppedIds.size,
        droppedOrderIds = droppedIds
    )
}

fun generateJoinXraySql(config: JoinXrayConfig): String {
    val joinKeyword = if (config.joinType == JoinType.LEFT) "LEFT JOIN" else "INNER JOIN"
    val whereClause = when (config.statusFilter) {
        StatusFilter.NONE -> ""
        StatusFilter.NOT_EQUAL_CANCELLED -> "\nWHERE o.status <> 'CANCELLED'"
        StatusFilter.ISNULL_NOT_EQUAL_CANCELLED -> "\nWHERE ISNULL(o.status, '') <> 'CANCELLED'"
    }

    return when (config.rightProtection) {
        RightProtection.NONE -> buildString {
            append("SELECT o.order_id, o.amount, o.status, p.paid_amount\n")
            append("FROM dbo.Orders o\n")
            append("$joinKeyword dbo.Payments p\n")
            append("    ON o.order_id = p.order_id")
            append(whereClause)
            append(";")
        }
        RightProtection.CTE_GROUP_BY -> buildString {
            append("WITH payments_agg AS (\n")
            append("    SELECT order_id, SUM(paid_amount) AS paid_amount\n")
            append("    FROM dbo.Payments\n")
            append("    GROUP BY order_id\n")
            append(")\n")
            append("SELECT o.order_id, o.amount, o.status, p.paid_amount\n")
            append("FROM dbo.Orders o\n")
            append("$joinKeyword payments_agg p\n")
            append("    ON o.order_id = p.order_id")
            append(whereClause)
            append(";")
        }
    }
}

private fun formatUah(amount: Int): String {
    val digits = amount.toString()
    val formatted = buildString {
        digits.reversed().forEachIndexed { index, ch ->
            if (index > 0 && index % 3 == 0) append(' ')
            append(ch)
        }
    }.reversed()
    return "$formatted грн"
}

private fun RowColorTag.accentColor(): Color = when (this) {
    RowColorTag.SKY -> Sky400
    RowColorTag.EMERALD -> Emerald400
    RowColorTag.AMBER -> Amber400
}

private fun RowColorTag.containerColor(): Color = when (this) {
    RowColorTag.SKY -> SkyContainer
    RowColorTag.EMERALD -> EmeraldContainer
    RowColorTag.AMBER -> AmberContainer
}

@Composable
fun JoinXrayLabScreen(
    completedLabMissions: Set<String>,
    onMissionSolved: (missionId: String, xp: Int) -> Unit,
    onCopyCode: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedMissionIndex by remember {
        val firstUnsolved = JOIN_XRAY_MISSIONS.indexOfFirst { it.id !in completedLabMissions }
        mutableIntStateOf(if (firstUnsolved >= 0) firstUnsolved else 0)
    }

    val currentMission = JOIN_XRAY_MISSIONS[selectedMissionIndex]
    var config by remember(currentMission.id) { mutableStateOf(currentMission.initialConfig) }
    var sqlExpanded by remember { mutableStateOf(false) }

    val result = remember(config) { evaluateJoinXray(config) }
    val isVictory = remember(currentMission.id, result) { currentMission.isSolved(result) }
    val alreadyCompletedBefore = currentMission.id in completedLabMissions
    val generatedSql = remember(config) { generateJoinXraySql(config) }

    LaunchedEffect(currentMission.id, isVictory) {
        if (isVictory) {
            onMissionSolved(currentMission.id, currentMission.xpReward)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Back & Lab Title Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onBack)
                    .testTag("join_xray_back_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Повернутися на Арену",
                        tint = Sky400,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Арена",
                        style = MaterialTheme.typography.labelLarge,
                        color = Sky300
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "JOIN-Рентген",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${JOIN_XRAY_MISSIONS.count { it.id in completedLabMissions }}/${JOIN_XRAY_MISSIONS.size} місій пройдено",
                    style = MaterialTheme.typography.labelSmall,
                    color = Emerald400
                )
            }
        }

        // Top Mission Level Pills (1 / 2 / 3 with checkmarks)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            JOIN_XRAY_MISSIONS.forEachIndexed { idx, mission ->
                val isSelected = idx == selectedMissionIndex
                val isDone = mission.id in completedLabMissions
                val borderColor = when {
                    isSelected -> Sky400
                    isDone -> Emerald500.copy(alpha = 0.6f)
                    else -> Slate700
                }
                val bgColor = when {
                    isSelected -> SkyContainer
                    isDone -> EmeraldContainer.copy(alpha = 0.6f)
                    else -> Slate800
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedMissionIndex = idx }
                        .testTag("join_xray_mission_pill_${mission.number}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Місія ${mission.number} пройдена",
                                tint = Emerald400,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = "Місія ${mission.number}",
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                isSelected -> Sky300
                                isDone -> Emerald400
                                else -> TextSecondary
                            },
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Active Mission Brief Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Slate800,
            border = BorderStroke(1.dp, if (isVictory) Emerald500.copy(alpha = 0.7f) else Slate700),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("join_xray_mission_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Місія ${currentMission.number}: ${currentMission.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (alreadyCompletedBefore) EmeraldContainer else AmberContainer
                    ) {
                        Text(
                            text = if (alreadyCompletedBefore) "Пройдено" else "+${currentMission.xpReward} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (alreadyCompletedBefore) Emerald400 else Amber400,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = currentMission.goalDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Side-by-Side Source Tables: Orders (Left) & Payments (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrdersSourceMiniCard(
                modifier = Modifier.weight(1.15f)
            )
            PaymentsSourceMiniCard(
                isAggregated = config.rightProtection == RightProtection.CTE_GROUP_BY,
                modifier = Modifier.weight(0.85f)
            )
        }

        // SQL Constructor Chips (3 compact rows, zero typing)
        SqlConstructorPanel(
            config = config,
            onConfigChange = { config = it }
        )

        // Live Diagnostic Pill Bar
        DiagnosticPillBar(
            result = result,
            expectedSumOrders = currentMission.expectedSumOrders,
            isVictory = isVictory
        )

        // Live Animated Result Table
        AnimatedResultTableCard(
            config = config,
            result = result
        )

        // Instant Victory Banner
        AnimatedVisibility(visible = isVictory) {
            VictoryBannerCard(
                mission = currentMission,
                hasNextMission = selectedMissionIndex < JOIN_XRAY_MISSIONS.lastIndex,
                onNextMission = {
                    if (selectedMissionIndex < JOIN_XRAY_MISSIONS.lastIndex) {
                        selectedMissionIndex += 1
                    } else {
                        onBack()
                    }
                }
            )
        }

        // Collapsible Live T-SQL Preview Card
        LiveSqlPreviewCard(
            sql = generatedSql,
            expanded = sqlExpanded,
            onToggleExpand = { sqlExpanded = !sqlExpanded },
            onCopyCode = { onCopyCode(generatedSql) }
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun OrdersSourceMiniCard(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Slate800,
        border = BorderStroke(1.dp, Slate700),
        modifier = modifier.testTag("source_orders_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Orders (Ліва)",
                    style = MaterialTheme.typography.labelMedium,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "3 ряд.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            JOIN_XRAY_ORDERS.forEach { order ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    OrderIdPill(orderId = order.orderId, colorTag = order.colorTag)
                    Text(
                        text = "${order.amount / 1000}k",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    StatusBadge(status = order.status)
                }
            }
        }
    }
}

@Composable
private fun PaymentsSourceMiniCard(
    isAggregated: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Slate800,
        border = BorderStroke(
            1.dp,
            if (isAggregated) Emerald500.copy(alpha = 0.6f) else Slate700
        ),
        modifier = modifier.testTag("source_payments_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAggregated) "CTE (Права)" else "Payments",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isAggregated) Emerald400 else Sky300,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isAggregated) "1 ряд." else "2 ряд.",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isAggregated) Emerald400 else TextMuted
                )
            }

            if (isAggregated) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    OrderIdPill(orderId = 101, colorTag = RowColorTag.SKY)
                    Text(
                        text = "Σ 100k",
                        style = MaterialTheme.typography.labelSmall,
                        color = Emerald400,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "GROUP BY звів P1+P2",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            } else {
                JOIN_XRAY_PAYMENTS.forEach { payment ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = payment.paymentId,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            fontWeight = FontWeight.Bold
                        )
                        OrderIdPill(orderId = payment.orderId, colorTag = payment.colorTag)
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "${payment.paidAmount / 1000}k",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderIdPill(
    orderId: Int,
    colorTag: RowColorTag
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = colorTag.containerColor(),
        border = BorderStroke(1.dp, colorTag.accentColor().copy(alpha = 0.55f))
    ) {
        Text(
            text = "#$orderId",
            style = MaterialTheme.typography.labelSmall,
            color = colorTag.accentColor(),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun StatusBadge(status: String?) {
    val isNull = status == null
    val bg = when {
        isNull -> AmberContainer
        status == "PAID" -> EmeraldContainer.copy(alpha = 0.7f)
        else -> Slate750
    }
    val fg = when {
        isNull -> Amber400
        status == "PAID" -> Emerald400
        else -> TextMuted
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = if (isNull) BorderStroke(1.dp, Amber400.copy(alpha = 0.5f)) else null
    ) {
        Text(
            text = status ?: "NULL",
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = if (isNull) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SqlConstructorPanel(
    config: JoinXrayConfig,
    onConfigChange: (JoinXrayConfig) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate800,
        border = BorderStroke(1.dp, Slate700),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "КОНСТРУКТОР SQL (НАТИСКАЙ ПЕРЕМИКАЧІ)",
                style = MaterialTheme.typography.labelSmall,
                color = Sky300,
                fontWeight = FontWeight.Bold
            )

            // Row 1: Тип JOIN
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "1. Тип JOIN",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConstructorChip(
                        label = "INNER JOIN",
                        selected = config.joinType == JoinType.INNER,
                        accent = Sky400,
                        container = SkyContainer,
                        onClick = { onConfigChange(config.copy(joinType = JoinType.INNER)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_join_inner")
                    )
                    ConstructorChip(
                        label = "LEFT JOIN",
                        selected = config.joinType == JoinType.LEFT,
                        accent = Sky400,
                        container = SkyContainer,
                        onClick = { onConfigChange(config.copy(joinType = JoinType.LEFT)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_join_left")
                    )
                }
            }

            // Row 2: Захист справа
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "2. Захист справа",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConstructorChip(
                        label = "Без CTE",
                        selected = config.rightProtection == RightProtection.NONE,
                        accent = Emerald400,
                        container = EmeraldContainer,
                        onClick = { onConfigChange(config.copy(rightProtection = RightProtection.NONE)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_cte_none")
                    )
                    ConstructorChip(
                        label = "+ CTE GROUP BY",
                        selected = config.rightProtection == RightProtection.CTE_GROUP_BY,
                        accent = Emerald400,
                        container = EmeraldContainer,
                        onClick = { onConfigChange(config.copy(rightProtection = RightProtection.CTE_GROUP_BY)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_cte_group_by")
                    )
                }
            }

            // Row 3: Фільтр статусу
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "3. Фільтр статусу (WHERE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConstructorChip(
                        label = "Без фільтра",
                        selected = config.statusFilter == StatusFilter.NONE,
                        accent = Amber400,
                        container = AmberContainer,
                        onClick = { onConfigChange(config.copy(statusFilter = StatusFilter.NONE)) },
                        modifier = Modifier.testTag("chip_filter_none")
                    )
                    ConstructorChip(
                        label = "status <> 'CANCELLED'",
                        selected = config.statusFilter == StatusFilter.NOT_EQUAL_CANCELLED,
                        accent = Amber400,
                        container = AmberContainer,
                        onClick = { onConfigChange(config.copy(statusFilter = StatusFilter.NOT_EQUAL_CANCELLED)) },
                        modifier = Modifier.testTag("chip_filter_not_cancelled")
                    )
                    ConstructorChip(
                        label = "ISNULL(status,'') <> 'CANCELLED'",
                        selected = config.statusFilter == StatusFilter.ISNULL_NOT_EQUAL_CANCELLED,
                        accent = Amber400,
                        container = AmberContainer,
                        onClick = { onConfigChange(config.copy(statusFilter = StatusFilter.ISNULL_NOT_EQUAL_CANCELLED)) },
                        modifier = Modifier.testTag("chip_filter_isnull_not_cancelled")
                    )
                }
            }
        }
    }
}

@Composable
private fun ConstructorChip(
    label: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) container else Slate850,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else Slate700
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) accent else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DiagnosticPillBar(
    result: JoinXrayResult,
    expectedSumOrders: Int,
    isVictory: Boolean
) {
    val sumMatches = isVictory || (result.sumOrders == expectedSumOrders && result.duplicateOrderIds.isEmpty())
    val sumAccent = if (sumMatches) Emerald400 else Rose400
    val sumContainer = if (sumMatches) EmeraldContainer else RoseContainer

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Slate850,
        border = BorderStroke(1.dp, sumAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("join_xray_diagnostic_bar")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Рядків: ${result.rows.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = sumContainer,
                    border = BorderStroke(1.dp, sumAccent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "SUM(Orders): ${formatUah(result.sumOrders)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = sumAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("join_xray_sum_orders_pill")
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SUM(Paid): ${formatUah(result.sumPaid)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky300
                )
                Text(
                    text = "Зникло через фільтр/JOIN: ${result.droppedOrdersCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (result.droppedOrdersCount > 0 && !isVictory) Amber400 else TextMuted,
                    fontWeight = if (result.droppedOrdersCount > 0 && !isVictory) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.testTag("join_xray_dropped_count")
                )
            }
        }
    }
}

@Composable
private fun AnimatedResultTableCard(
    config: JoinXrayConfig,
    result: JoinXrayResult
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate800,
        border = BorderStroke(1.dp, Slate700),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("join_xray_result_table")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "РЕЗУЛЬТАТ ЗАПИТУ НАЖИВО",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )
                if (result.duplicateOrderIds.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = "Виявлено Fan-out дублювання",
                            tint = Rose400,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "FAN-OUT!",
                            style = MaterialTheme.typography.labelSmall,
                            color = Rose400,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Table Column Headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Order",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.weight(0.85f)
                )
                Text(
                    text = "Orders грн",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.weight(1.05f)
                )
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.weight(0.95f)
                )
                Text(
                    text = "Paid грн",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedContent(
                targetState = Pair(config, result),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "join_xray_result_rows"
            ) { (_, currentRes) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (currentRes.rows.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Slate850,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "0 рядків — усі замовлення відсіялись",
                                style = MaterialTheme.typography.bodySmall,
                                color = Rose400,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        currentRes.rows.forEach { row ->
                            val isDuplicate = row.orderId in currentRes.duplicateOrderIds
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDuplicate) RoseContainer.copy(alpha = 0.85f) else Slate850,
                                border = BorderStroke(
                                    width = if (isDuplicate) 1.5.dp else 1.dp,
                                    color = if (isDuplicate) Rose400 else Slate700.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("result_row_${row.rowKey}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.weight(0.85f)) {
                                            OrderIdPill(orderId = row.orderId, colorTag = row.colorTag)
                                        }
                                        Text(
                                            text = "${row.orderAmount / 1000} 000",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDuplicate) Rose400 else TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1.05f)
                                        )
                                        Box(modifier = Modifier.weight(0.95f)) {
                                            StatusBadge(status = row.status)
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (row.paidAmount == null) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = AmberContainer,
                                                    border = BorderStroke(1.dp, Amber400.copy(alpha = 0.65f))
                                                ) {
                                                    Text(
                                                        text = "NULL",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Amber400,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = "${row.paidAmount / 1000} 000",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Emerald400,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    if (isDuplicate) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Rose400.copy(alpha = 0.2f),
                                                border = BorderStroke(1.dp, Rose400)
                                            ) {
                                                Text(
                                                    text = "×2 ДУБЛЬ!",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Rose400,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = "Платіж ${row.paymentLabel} розмножив замовлення #${row.orderId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Rose400
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (currentRes.droppedOrderIds.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Slate950,
                            border = BorderStroke(1.dp, Slate700.copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Поза звітом зараз: ${currentRes.droppedOrderIds.joinToString(", ") { "#$it" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryBannerCard(
    mission: JoinXrayMission,
    hasNextMission: Boolean,
    onNextMission: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EmeraldContainer,
        border = BorderStroke(1.5.dp, Emerald500),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("join_xray_victory_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Місію виконано",
                    tint = Emerald400,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Точно в ціль! Місія ${mission.number} пройдена",
                    style = MaterialTheme.typography.titleMedium,
                    color = Emerald400,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = mission.victoryExplanation,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )

            Button(
                onClick = onNextMission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Emerald500,
                    contentColor = OnEmerald
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("join_xray_next_mission_button")
            ) {
                Text(
                    text = if (hasNextMission) "Наступна місія" else "Повернутись на Арену",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveSqlPreviewCard(
    sql: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCopyCode: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Slate950,
        border = BorderStroke(1.dp, Slate700),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("join_xray_sql_preview")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = Sky400,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Живий T-SQL запит",
                        style = MaterialTheme.typography.labelLarge,
                        color = Sky300
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SkyContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCopyCode)
                            .testTag("join_xray_copy_sql_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Копіювати SQL",
                                tint = Sky400,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Копіювати",
                                style = MaterialTheme.typography.labelSmall,
                                color = Sky400
                            )
                        }
                    }

                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Згорнути SQL" else "Розгорнути SQL",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                ) {
                    Text(
                        text = sql,
                        style = CodeTextStyle,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
