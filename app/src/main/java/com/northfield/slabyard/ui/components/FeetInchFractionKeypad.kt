package com.northfield.slabyard.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.northfield.slabyard.R
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.slabyard.domain.engine.FeetInchParser
import com.northfield.slabyard.ui.theme.TabularMetricLarge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeetInchFractionKeypadSheet(
    fieldTitle: String,
    initialFeet: Double,
    isInchesMode: Boolean = false,
    onDismiss: () -> Unit,
    onApplyValue: (Double) -> Unit,
) {
    var buffer by remember(fieldTitle, initialFeet) {
        mutableStateOf(
            FeetInchParser.formatDecimal(initialFeet, if (isInchesMode) 1 else 2),
        )
    }

    val parsed =
        remember(buffer, isInchesMode) {
            if (isInchesMode) {
                buffer.toDoubleOrNull()?.takeIf { it >= 0.0 && it.isFinite() }
                    ?: FeetInchParser.parseToDecimalFeet(buffer)?.let { it * 12.0 }
            } else {
                FeetInchParser.parseToDecimalFeet(buffer)
            }
        }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { testTagsAsResourceId = true }
                    .testTag("feet_inch_keypad_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = fieldTitle, style = MaterialTheme.typography.titleMedium)
            KeypadDisplayBox(buffer = buffer, parsed = parsed, isInchesMode = isInchesMode)
            KeypadGrid(onKeyPress = { key -> buffer = applyKeyToBuffer(buffer, key) })
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.keypad_cancel))
                }
                Button(
                    onClick = {
                        parsed?.let {
                            onApplyValue(it)
                            onDismiss()
                        }
                    },
                    enabled = parsed != null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("keypad_apply_button"),
                ) {
                    Text(stringResource(R.string.keypad_apply))
                }
            }
        }
    }
}

@Composable
private fun KeypadDisplayBox(
    buffer: String,
    parsed: Double?,
    isInchesMode: Boolean,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                .padding(12.dp),
    ) {
        Text(
            text = buffer.ifEmpty { "0" },
            style = TabularMetricLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("keypad_display"),
        )
        val previewText =
            if (parsed != null) {
                if (isInchesMode) {
                    stringResource(R.string.keypad_preview_in_fmt, FeetInchParser.formatDecimal(parsed, 2))
                } else {
                    val dec = FeetInchParser.formatDecimal(parsed, 2)
                    val frac = FeetInchParser.formatFeetInches(parsed)
                    stringResource(R.string.keypad_preview_ft_fmt, dec, frac)
                }
            } else {
                stringResource(R.string.keypad_hint)
            }
        val previewColor =
            if (parsed != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
        Text(text = previewText, style = MaterialTheme.typography.labelMedium, color = previewColor)
    }
}

@Composable
private fun KeypadGrid(onKeyPress: (String) -> Unit) {
    val rows =
        listOf(
            listOf("7", "8", "9", "'"),
            listOf("4", "5", "6", "\""),
            listOf("1", "2", "3", "-"),
            listOf(".", "0", "/", "DEL"),
        )
    rows.forEach { keys ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            keys.forEach { key ->
                FilledTonalButton(
                    onClick = { onKeyPress(key) },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("keypad_key_$key"),
                ) {
                    Text(text = key, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
            }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("1/4", "1/2", "3/4", "CLR").forEach { token ->
            OutlinedButton(
                onClick = { onKeyPress(token) },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(text = token, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

private fun applyKeyToBuffer(
    current: String,
    key: String,
): String =
    when (key) {
        "DEL" -> if (current.isNotEmpty()) current.dropLast(1) else ""
        "CLR" -> ""
        else -> current + key
    }
