package com.northfield.slabyard.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.slabyard.R
import com.northfield.slabyard.domain.engine.FeetInchParser
import com.northfield.slabyard.domain.model.AiTakeoffDraft
import com.northfield.slabyard.domain.model.SupplierMixPreset
import com.northfield.slabyard.ui.SlabYardUiState

@Composable
fun MixPresetsAndAiScreen(
    state: SlabYardUiState,
    onPickPhotoForAi: () -> Unit,
    onRunSampleAiParse: () -> Unit,
    onApplyAiDraft: (AiTakeoffDraft) -> Unit,
    onApplyPreset: (SupplierMixPreset) -> Unit,
    onAddPreset: (supplier: String, psi: Int, pricePerYard: Double, truckCap: Double) -> Unit,
    onOpenPaywall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("mix_ai_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AiTakeoffCard(
                state = state,
                onPickPhotoForAi = onPickPhotoForAi,
                onRunSampleAiParse = onRunSampleAiParse,
                onApplyAiDraft = onApplyAiDraft,
                onOpenPaywall = onOpenPaywall,
            )
        }
        item {
            Text(stringResource(R.string.section_mix_presets), style = MaterialTheme.typography.labelLarge)
        }
        items(state.supplierPresets, key = { it.id }) { preset ->
            SupplierPresetCard(preset = preset, onApplyPreset = { onApplyPreset(preset) })
        }
        item {
            AddPresetCard(onAddPreset = onAddPreset)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiTakeoffCard(
    state: SlabYardUiState,
    onPickPhotoForAi: () -> Unit,
    onRunSampleAiParse: () -> Unit,
    onApplyAiDraft: (AiTakeoffDraft) -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.section_ai_takeoff), style = MaterialTheme.typography.labelLarge)
            Text(
                text = stringResource(R.string.ai_takeoff_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { if (state.entitlement.isPro) onPickPhotoForAi() else onOpenPaywall() },
                    enabled = !state.isAiParsing,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_pick_photo_button"),
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    val scanLabel =
                        if (state.entitlement.isPro) {
                            stringResource(R.string.action_scan_sketch)
                        } else {
                            stringResource(R.string.action_scan_sketch_pro)
                        }
                    Text(" $scanLabel")
                }
                FilledTonalButton(
                    onClick = { if (state.entitlement.isPro) onRunSampleAiParse() else onOpenPaywall() },
                    enabled = !state.isAiParsing,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_sample_takeoff_button"),
                ) {
                    Text(stringResource(R.string.action_preview_ticket))
                }
            }
            if (state.isAiParsing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.ai_extracting_status), style = MaterialTheme.typography.bodySmall)
                }
            }
            state.aiDraft?.let { draft ->
                Surface(
                    color = colors.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            draft.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSecondaryContainer,
                        )
                        Text(
                            draft.rawSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSecondaryContainer,
                        )
                        Text(
                            text = stringResource(R.string.ai_source_fmt, draft.sourceLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSecondaryContainer,
                        )
                        Button(
                            onClick = { onApplyAiDraft(draft) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("apply_ai_draft_button"),
                        ) {
                            Text(stringResource(R.string.action_load_clipboard))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplierPresetCard(
    preset: SupplierMixPreset,
    onApplyPreset: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Default.Factory, contentDescription = null, tint = colors.primary)
                    Text(preset.supplierName, style = MaterialTheme.typography.titleSmall)
                }
                val priceStr = FeetInchParser.formatDecimal(preset.pricePerYardUsd, 0)
                val capStr = FeetInchParser.formatDecimal(preset.truckCapacityYd3, 0)
                Text(
                    text = stringResource(R.string.preset_meta_fmt, preset.psiRating, priceStr, capStr),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                )
                if (preset.notes.isNotBlank()) {
                    Text(preset.notes, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            OutlinedButton(onClick = onApplyPreset, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_apply))
            }
        }
    }
}

@Composable
private fun AddPresetCard(
    onAddPreset: (supplier: String, psi: Int, pricePerYard: Double, truckCap: Double) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var supplierName by remember { mutableStateOf("") }
    var psiText by remember { mutableStateOf("4000") }
    var priceText by remember { mutableStateOf("175") }
    var capText by remember { mutableStateOf("9.0") }

    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.section_add_preset), style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
                value = supplierName,
                onValueChange = { supplierName = it },
                label = { Text(stringResource(R.string.label_batch_plant_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = psiText,
                    onValueChange = { psiText = it },
                    label = { Text(stringResource(R.string.label_psi), maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(stringResource(R.string.label_price_per_yd), maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = capText,
                onValueChange = { capText = it },
                label = { Text(stringResource(R.string.label_truck_capacity)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onAddPreset(
                        supplierName,
                        psiText.toIntOrNull() ?: 4000,
                        priceText.toDoubleOrNull() ?: 168.0,
                        capText.toDoubleOrNull() ?: 9.0,
                    )
                    supplierName = ""
                },
                enabled = supplierName.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_save_preset))
            }
        }
    }
}
