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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.slabyard.R
import com.northfield.slabyard.domain.engine.FeetInchParser
import com.northfield.slabyard.domain.model.PourLedgerEntry
import com.northfield.slabyard.ui.SlabYardUiState
import com.northfield.slabyard.ui.theme.TabularMetricLarge
import com.northfield.slabyard.ui.theme.TabularMetricMedium

@Composable
fun BidLedgerScreen(
    state: SlabYardUiState,
    onSelectProject: (String) -> Unit,
    onCreateProject: (name: String, client: String, address: String) -> Unit,
    onLoadEntry: (PourLedgerEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportBackupJson: () -> Unit,
    onGenerateProPdfBid: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showNewProjectDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    val projectEntries = state.projectLedgerEntries
    val pendingDeleteEntry = projectEntries.firstOrNull { it.id == pendingDeleteEntryId }
    val colors = MaterialTheme.colorScheme

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("bid_ledger_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ActiveJobSummaryCard(
                state = state,
                projectEntries = projectEntries,
                onShowNewProject = { showNewProjectDialog = true },
                onSelectProject = onSelectProject,
                onGenerateProPdfBid = onGenerateProPdfBid,
                onExportCsv = onExportCsv,
                onExportBackupJson = onExportBackupJson,
            )
        }

        if (projectEntries.isEmpty()) {
            item {
                Surface(
                    color = colors.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.ledger_empty_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.ledger_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(projectEntries, key = { it.id }) { entry ->
                LedgerEntryCard(
                    entry = entry,
                    onLoadEntry = { onLoadEntry(entry) },
                    onRequestDelete = { pendingDeleteEntryId = entry.id },
                )
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onCreate = onCreateProject,
        )
    }
    pendingDeleteEntry?.let { target ->
        DeleteEntryDialog(
            entry = target,
            onDismiss = { pendingDeleteEntryId = null },
            onConfirmDelete = {
                onDeleteEntry(target.id)
                pendingDeleteEntryId = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveJobSummaryCard(
    state: SlabYardUiState,
    projectEntries: List<PourLedgerEntry>,
    onShowNewProject: () -> Unit,
    onSelectProject: (String) -> Unit,
    onGenerateProPdfBid: () -> Unit,
    onExportCsv: () -> Unit,
    onExportBackupJson: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val totalYards = projectEntries.sumOf { it.result.orderCubicYards }
    val totalCost = projectEntries.sumOf { it.result.estimatedConcreteCostUsd }
    val totalBars = projectEntries.sumOf { it.result.rebar.stock20FtBars }

    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.section_active_job_ledger), style = MaterialTheme.typography.labelLarge)
                FilledTonalButton(
                    onClick = onShowNewProject,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("new_project_button"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(" ${stringResource(R.string.action_new_job)}")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.projects.forEach { project ->
                    FilterChip(
                        selected = project.id == state.activeProject.id,
                        onClick = { onSelectProject(project.id) },
                        label = { Text(project.name) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(
                        stringResource(R.string.ledger_total_order),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.banner_order_yards_fmt, FeetInchParser.formatDecimal(totalYards)),
                        style = TabularMetricLarge,
                        color = colors.primary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(R.string.ledger_rebar_material),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        "$totalBars bars • $${FeetInchParser.formatDecimal(totalCost)}",
                        style = TabularMetricMedium,
                        color = colors.onSurface,
                    )
                }
            }
            ActiveJobExportActions(
                isPro = state.entitlement.isPro,
                onGenerateProPdfBid = onGenerateProPdfBid,
                onExportCsv = onExportCsv,
                onExportBackupJson = onExportBackupJson,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveJobExportActions(
    isPro: Boolean,
    onGenerateProPdfBid: () -> Unit,
    onExportCsv: () -> Unit,
    onExportBackupJson: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onGenerateProPdfBid,
            modifier = Modifier.heightIn(min = 48.dp).testTag("generate_pdf_bid_button"),
        ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
            val pdfLabel =
                if (isPro) {
                    stringResource(R.string.ledger_export_pdf_bid)
                } else {
                    stringResource(R.string.ledger_pdf_bid_pro)
                }
            Text(" $pdfLabel")
        }
        FilledTonalButton(
            onClick = onExportCsv,
            modifier = Modifier.heightIn(min = 48.dp).testTag("export_csv_button"),
        ) {
            Icon(Icons.Default.Share, contentDescription = null)
            Text(" ${stringResource(R.string.ledger_export_csv)}")
        }
        OutlinedButton(
            onClick = onExportBackupJson,
            modifier = Modifier.heightIn(min = 48.dp).testTag("export_json_button"),
        ) {
            Text(stringResource(R.string.ledger_export_json))
        }
    }
}

@Composable
private fun LedgerEntryCard(
    entry: PourLedgerEntry,
    onLoadEntry: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier =
            Modifier
                .fillMaxWidth()
                .border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium)
                .testTag("ledger_entry_${entry.id}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(entry.input.name, style = MaterialTheme.typography.titleMedium)
                    val ydStr = FeetInchParser.formatDecimal(entry.result.orderCubicYards)
                    Text(
                        "${entry.input.shape.label} • ${entry.input.psiRating} PSI • $ydStr yd³",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                    )
                }
                IconButton(onClick = onRequestDelete, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_pour_entry),
                    )
                }
            }
            val costStr = FeetInchParser.formatDecimal(entry.result.estimatedConcreteCostUsd)
            Text(
                text =
                    stringResource(
                        R.string.ledger_entry_stats_fmt,
                        entry.result.truckSplits.size,
                        entry.result.bags80Lb,
                        entry.result.rebar.stock20FtBars,
                        costStr,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            OutlinedButton(onClick = onLoadEntry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_load_calculator))
            }
        }
    }
}

@Composable
private fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, client: String, address: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var client by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_new_project_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.label_job_name)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text(stringResource(R.string.label_client_name)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(stringResource(R.string.label_site_address)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(name, client, address)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.action_create)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun DeleteEntryDialog(
    entry: PourLedgerEntry,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_delete_title)) },
        text = { Text(stringResource(R.string.dialog_delete_message_fmt, entry.input.name)) },
        confirmButton = {
            Button(onClick = onConfirmDelete) { Text(stringResource(R.string.action_delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_keep)) }
        },
    )
}
