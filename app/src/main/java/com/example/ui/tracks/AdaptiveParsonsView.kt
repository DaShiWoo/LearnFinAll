package com.example.ui.tracks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.tr
import com.example.settings.AppLanguage
import com.example.settings.LocalAppLanguage
import com.example.ui.theme.Amber400
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CodeTextStyle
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

private data class PlacedParsonsBlock(
    val block: ParsonsBlock,
    val indent: Int = 0
)

@Composable
fun AdaptiveParsonsView(
    spec: AdaptiveParsonsSpec,
    onCompleted: (attempts: Int, hintsUsed: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var bankBlocks by remember(spec.instruction) { mutableStateOf(spec.initialShuffledBlocks) }
    var placedBlocks by remember(spec.instruction) { mutableStateOf<List<PlacedParsonsBlock>>(emptyList()) }
    var failedAttempts by remember(spec.instruction) { mutableIntStateOf(0) }
    var hintsUsed by remember(spec.instruction) { mutableIntStateOf(0) }
    var feedbackMessage by remember(spec.instruction) { mutableStateOf<String?>(null) }
    var solved by remember(spec.instruction) { mutableStateOf(false) }
    val isEn = LocalAppLanguage.current == AppLanguage.EN

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = spec.instruction,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
        )

        // Solution Zone (2D ordered + indented blocks)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Slate950,
            border = BorderStroke(
                1.dp,
                if (solved) Emerald400 else Slate500.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("parsons_solution_zone")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr(
                        "ТВІЙ ЗАПИТ (${placedBlocks.size} / ${spec.expectedOrderIds.size} блоків)",
                        "YOUR QUERY (${placedBlocks.size} / ${spec.expectedOrderIds.size} blocks)"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Sky300,
                    fontWeight = FontWeight.Bold
                )

                if (placedBlocks.isEmpty()) {
                    Text(
                        text = tr(
                            "Додай потрібні рядки з банку нижче, вистав порядок (↑/↓) і відступи (←/→).",
                            "Add the needed lines from the bank below, set their order (↑/↓) and indentation (←/→)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                placedBlocks.forEachIndexed { idx, placed ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Slate850,
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (placed.indent * 18).dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = placed.block.text,
                                style = CodeTextStyle,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val copy = placedBlocks.toMutableList()
                                            val item = copy.removeAt(idx)
                                            copy.add(idx - 1, item)
                                            placedBlocks = copy
                                        }
                                    },
                                    enabled = idx > 0 && !solved,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowUpward,
                                        contentDescription = "Вгору",
                                        tint = if (idx > 0) Sky400 else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < placedBlocks.lastIndex) {
                                            val copy = placedBlocks.toMutableList()
                                            val item = copy.removeAt(idx)
                                            copy.add(idx + 1, item)
                                            placedBlocks = copy
                                        }
                                    },
                                    enabled = idx < placedBlocks.lastIndex && !solved,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDownward,
                                        contentDescription = "Вниз",
                                        tint = if (idx < placedBlocks.lastIndex) Sky400 else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val copy = placedBlocks.toMutableList()
                                        copy[idx] = placed.copy(indent = (placed.indent - 1).coerceAtLeast(0))
                                        placedBlocks = copy
                                    },
                                    enabled = placed.indent > 0 && !solved,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.FormatIndentDecrease,
                                        contentDescription = "Зменшити відступ",
                                        tint = if (placed.indent > 0) Amber400 else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val copy = placedBlocks.toMutableList()
                                        copy[idx] = placed.copy(indent = (placed.indent + 1).coerceAtMost(2))
                                        placedBlocks = copy
                                    },
                                    enabled = placed.indent < 2 && !solved,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.FormatIndentIncrease,
                                        contentDescription = "Збільшити відступ",
                                        tint = if (placed.indent < 2) Amber400 else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        placedBlocks = placedBlocks.filterIndexed { i, _ -> i != idx }
                                        bankBlocks = bankBlocks + placed.block
                                    },
                                    enabled = !solved,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Повернути в банк",
                                        tint = Rose300,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bank of available blocks (including distractors)
        if (!solved && bankBlocks.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Slate800,
                border = BorderStroke(1.dp, Slate700),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = tr(
                            "БАНК БЛОКІВ (серед них є пастки-дистрактори!)",
                            "BLOCK BANK (contains distractor traps!)"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber400,
                        fontWeight = FontWeight.Bold
                    )
                    bankBlocks.forEach { block ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Slate850,
                            border = BorderStroke(1.dp, Slate500.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = block.text,
                                    style = CodeTextStyle,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        bankBlocks = bankBlocks.filterNot { it.id == block.id }
                                        placedBlocks = placedBlocks + PlacedParsonsBlock(block, indent = 0)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("parsons_add_${block.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Додати блок",
                                        tint = Sky400
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Feedback Banner
        if (feedbackMessage != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (solved) EmeraldContainer else RoseContainer,
                border = BorderStroke(1.dp, if (solved) Emerald400 else Rose300.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (solved) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Вирішено",
                            tint = Emerald400,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = feedbackMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (solved) Emerald400 else Rose300
                    )
                }
            }
        }

        // Adaptive Help button unlocked after 2 failed attempts (removes 1 distractor or fixes 1 indent)
        if (!solved && failedAttempts >= 2) {
            OutlinedButton(
                onClick = {
                    hintsUsed += 1
                    val distractorInPlaced = placedBlocks.firstOrNull { it.block.isDistractor }
                    val distractorInBank = bankBlocks.firstOrNull { it.isDistractor }
                    when {
                        distractorInPlaced != null -> {
                            placedBlocks = placedBlocks.filterNot { it.block.id == distractorInPlaced.block.id }
                            feedbackMessage = if (isEn) {
                                "Adaptive help: removed trap block (${distractorInPlaced.block.hint})"
                            } else {
                                "Адаптивна допомога: прибрали блок-пастку (${distractorInPlaced.block.hint})"
                            }
                        }
                        distractorInBank != null -> {
                            bankBlocks = bankBlocks.filterNot { it.id == distractorInBank.id }
                            feedbackMessage = if (isEn) {
                                "Adaptive help: removed distractor from bank (${distractorInBank.hint})"
                            } else {
                                "Адаптивна допомога: прибрали зайвий дистрактор із банку (${distractorInBank.hint})"
                            }
                        }
                        else -> {
                            placedBlocks = placedBlocks.map { placed ->
                                val targetIndent = spec.expectedIndentById[placed.block.id] ?: 0
                                placed.copy(indent = targetIndent)
                            }
                            feedbackMessage = if (isEn) {
                                "Adaptive help: aligned indentation for valid blocks!"
                            } else {
                                "Адаптивна допомога: вирівняли відступи для правильних блоків!"
                            }
                        }
                    }
                },
                border = BorderStroke(1.dp, Amber400),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Amber400),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("parsons_adaptive_help_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = tr("Адаптивна допомога", "Adaptive help"),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    tr(
                        "Спростити задачу (прибрати пастку / вирівняти відступ)",
                        "Simplify task (remove trap / align indent)"
                    )
                )
            }
        }

        // Verify button
        if (!solved) {
            Button(
                onClick = {
                    val distractorUsed = placedBlocks.firstOrNull { it.block.isDistractor }
                    val idsMatch = placedBlocks.map { it.block.id } == spec.expectedOrderIds
                    val indentsMatch = placedBlocks.all { placed ->
                        (spec.expectedIndentById[placed.block.id] ?: 0) == placed.indent
                    }
                    when {
                        distractorUsed != null -> {
                            failedAttempts += 1
                            feedbackMessage = if (isEn) {
                                "Trap block detected: ${distractorUsed.block.hint.ifBlank { "remove extra line" }}"
                            } else {
                                "У запиті є блок-пастка: ${distractorUsed.block.hint.ifBlank { "прибери зайвий рядок" }}"
                            }
                        }
                        !idsMatch -> {
                            failedAttempts += 1
                            feedbackMessage = if (isEn) {
                                "Order or selection doesn't match yet (${spec.expectedOrderIds.size} valid lines needed in logical CTE -> SELECT -> FROM -> LEFT JOIN order)."
                            } else {
                                "Порядок або склад блоків ще не збігається (потрібно ${spec.expectedOrderIds.size} правильних рядків у логічному порядку CTE -> SELECT -> FROM -> LEFT JOIN)."
                            }
                        }
                        !indentsMatch -> {
                            failedAttempts += 1
                            feedbackMessage = if (isEn) {
                                "Order is right! Now check the 2D indentation (→) for the inner SELECT inside WITH (...)."
                            } else {
                                "Порядок правильний! Але перевір 2D-відступ (→) для внутрішнього SELECT всередині WITH (...)."
                            }
                        }
                        else -> {
                            solved = true
                            feedbackMessage = spec.successExplanation
                            onCompleted(failedAttempts + 1, hintsUsed)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Sky400, contentColor = OnSky),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("parsons_check_button")
            ) {
                Text(
                    text = tr("Перевірити конструкцію", "Check Query"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
