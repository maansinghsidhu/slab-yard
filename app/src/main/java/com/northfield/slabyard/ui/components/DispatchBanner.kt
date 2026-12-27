package com.northfield.slabyard.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.slabyard.domain.engine.FeetInchParser
import com.northfield.slabyard.domain.model.PourCalculationResult
import com.northfield.slabyard.domain.model.SlabElementInput
import com.northfield.slabyard.ui.theme.ShortLoadAmberDark
import com.northfield.slabyard.ui.theme.ShortLoadAmberLight
import com.northfield.slabyard.ui.theme.TabularMetricLarge
import com.northfield.slabyard.ui.theme.TabularMetricMedium

@Composable
fun DispatchBanner(
    projectName: String,
    input: SlabElementInput,
    result: PourCalculationResult,
    timerRemainingSeconds: Int,
    onSaveToLedger: () -> Unit,
    onShareDispatch: () -> Unit,
    onTogglePourTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium)
                .testTag("dispatch_banner"),
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DispatchBannerHeader(projectName = projectName, input = input, result = result)
            TruckAndBagChipsRow(result = result)
            DispatchActionsRow(
                timerRemainingSeconds = timerRemainingSeconds,
                onSaveToLedger = onSaveToLedger,
                onShareDispatch = onShareDispatch,
                onTogglePourTimer = onTogglePourTimer,
            )
        }
    }
}

@Composable
private fun DispatchBannerHeader(
    projectName: String,
    input: SlabElementInput,
    result: PourCalculationResult,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = projectName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = input.name.ifBlank { input.shape.label },
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${FeetInchParser.formatDecimal(result.orderCubicYards)} yd³",
                style = TabularMetricLarge,
                color = colors.primary,
                modifier = Modifier.testTag("order_yards_value"),
            )
            val netText = FeetInchParser.formatDecimal(result.netCubicYards)
            val wasteText = FeetInchParser.formatDecimal(input.wastePercent, 0)
            Text(
                text = "Net $netText + $wasteText%",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TruckAndBagChipsRow(result: PourCalculationResult) {
    val colors = MaterialTheme.colorScheme
    val shortLoadBorder = if (isSystemInDarkTheme()) ShortLoadAmberDark else ShortLoadAmberLight
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        result.truckSplits.forEach { split ->
            val borderColor = if (split.isShortLoad) shortLoadBorder else colors.outlineVariant
            Surface(
                color = colors.surfaceContainerHigh,
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier.border(1.dp, borderColor, MaterialTheme.shapes.extraSmall),
            ) {
                Text(
                    text =
                        "T${split.truckNumber}: ${FeetInchParser.formatDecimal(split.cubicYards)} yd³" +
                            if (split.isShortLoad) " (SHORT)" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Surface(color = colors.surfaceContainerHigh, shape = MaterialTheme.shapes.extraSmall) {
            Text(
                text = "${result.bags80Lb}×80lb | ${result.bags60Lb}×60lb",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp).testTag("bag_equiv_text"),
            )
        }
        Surface(color = colors.secondaryContainer, shape = MaterialTheme.shapes.extraSmall) {
            Text(
                text = "$${FeetInchParser.formatDecimal(result.estimatedConcreteCostUsd)}",
                style = TabularMetricMedium,
                color = colors.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DispatchActionsRow(
    timerRemainingSeconds: Int,
    onSaveToLedger: () -> Unit,
    onShareDispatch: () -> Unit,
    onTogglePourTimer: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onSaveToLedger,
            modifier = Modifier.heightIn(min = 48.dp).testTag("save_to_ledger_button"),
        ) {
            Icon(Icons.Default.BookmarkAdd, contentDescription = null)
            Text(" Save Pour", style = MaterialTheme.typography.labelLarge)
        }
        FilledTonalButton(
            onClick = onShareDispatch,
            modifier = Modifier.heightIn(min = 48.dp).testTag("share_dispatch_button"),
        ) {
            Icon(Icons.Default.Share, contentDescription = null)
            Text(" Dispatch", style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
            onClick = onTogglePourTimer,
            modifier = Modifier.heightIn(min = 48.dp).testTag("pour_timer_button"),
        ) {
            Icon(Icons.Default.Timer, contentDescription = null)
            val timerText =
                if (timerRemainingSeconds > 0) {
                    val mins = timerRemainingSeconds / 60
                    val secs = timerRemainingSeconds % 60
                    " ${mins}m ${secs}s (Stop)"
                } else {
                    " Pour Timer"
                }
            Text(timerText, style = MaterialTheme.typography.labelMedium)
        }
    }
}
