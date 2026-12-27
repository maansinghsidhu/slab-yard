package com.northfield.slabyard.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.slabyard.R
import com.northfield.slabyard.domain.engine.FeetInchParser
import com.northfield.slabyard.domain.model.PourShape
import com.northfield.slabyard.domain.model.RebarBarSize
import com.northfield.slabyard.domain.model.RebarSpacing
import com.northfield.slabyard.domain.model.SlabElementInput
import com.northfield.slabyard.ui.SlabYardUiState
import com.northfield.slabyard.ui.components.DispatchBanner
import com.northfield.slabyard.ui.components.FeetInchFractionKeypadSheet
import com.northfield.slabyard.ui.components.MonolithicSlabRebarCanvas
import com.northfield.slabyard.ui.theme.TabularMetricMedium
import kotlin.math.roundToInt

private enum class KeypadTarget(
    val titleRes: Int,
    val isInches: Boolean = false,
) {
    LENGTH(R.string.keypad_title_length),
    WIDTH(R.string.keypad_title_width),
    WING_LENGTH(R.string.keypad_title_wing_length),
    WING_WIDTH(R.string.keypad_title_wing_width),
    THICKNESS(R.string.keypad_title_thickness, isInches = true),
    HAUNCH_WIDTH(R.string.keypad_title_haunch_width, isInches = true),
    HAUNCH_DEPTH(R.string.keypad_title_haunch_depth, isInches = true),
    PIER_DIAMETER(R.string.keypad_title_pier_diameter, isInches = true),
    PIER_DEPTH(R.string.keypad_title_pier_depth, isInches = true),
    PRICE_PER_YARD(R.string.keypad_title_price),
}

@Composable
fun CalculatorWorkspaceScreen(
    state: SlabYardUiState,
    onSelectShape: (PourShape) -> Unit,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
    onSaveToLedger: () -> Unit,
    onShareDispatch: () -> Unit,
    onTogglePourTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeKeypad by rememberSaveable { mutableStateOf<KeypadTarget?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize().testTag("calculator_workspace")) {
        if (maxWidth >= 600.dp) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier = Modifier.weight(0.54f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GeometryControlsSection(
                        input = state.clipboardInput,
                        onSelectShape = onSelectShape,
                        onUpdateInput = onUpdateInput,
                        onOpenKeypad = { activeKeypad = it },
                    )
                }
                Column(
                    modifier = Modifier.weight(0.46f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DispatchBanner(
                        projectName = state.activeProject.name,
                        input = state.clipboardInput,
                        result = state.calculation,
                        timerRemainingSeconds = state.pourTimerRemainingSeconds,
                        onSaveToLedger = onSaveToLedger,
                        onShareDispatch = onShareDispatch,
                        onTogglePourTimer = onTogglePourTimer,
                    )
                    MonolithicSlabRebarCanvas(
                        input = state.clipboardInput,
                        result = state.calculation,
                        onUpdateInput = onUpdateInput,
                    )
                    TakeoffBreakdownCard(state = state)
                }
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DispatchBanner(
                    projectName = state.activeProject.name,
                    input = state.clipboardInput,
                    result = state.calculation,
                    timerRemainingSeconds = state.pourTimerRemainingSeconds,
                    onSaveToLedger = onSaveToLedger,
                    onShareDispatch = onShareDispatch,
                    onTogglePourTimer = onTogglePourTimer,
                )
                MonolithicSlabRebarCanvas(
                    input = state.clipboardInput,
                    result = state.calculation,
                    onUpdateInput = onUpdateInput,
                )
                GeometryControlsSection(
                    input = state.clipboardInput,
                    onSelectShape = onSelectShape,
                    onUpdateInput = onUpdateInput,
                    onOpenKeypad = { activeKeypad = it },
                )
                TakeoffBreakdownCard(state = state)
            }
        }
    }

    activeKeypad?.let { target ->
        KeypadHost(
            target = target,
            input = state.clipboardInput,
            onDismiss = { activeKeypad = null },
            onUpdateInput = onUpdateInput,
        )
    }
}

@Composable
private fun KeypadHost(
    target: KeypadTarget,
    input: SlabElementInput,
    onDismiss: () -> Unit,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
) {
    val initial = initialValueForTarget(target, input)
    FeetInchFractionKeypadSheet(
        fieldTitle = stringResource(target.titleRes),
        initialFeet = initial,
        isInchesMode = target.isInches,
        onDismiss = onDismiss,
        onApplyValue = { value ->
            onUpdateInput { cur -> applyValueForTarget(target, cur, value) }
        },
    )
}

private fun initialValueForTarget(
    target: KeypadTarget,
    input: SlabElementInput,
): Double =
    when (target) {
        KeypadTarget.LENGTH -> input.lengthFt
        KeypadTarget.WIDTH -> input.widthFt
        KeypadTarget.WING_LENGTH -> input.wingLengthFt
        KeypadTarget.WING_WIDTH -> input.wingWidthFt
        KeypadTarget.THICKNESS -> input.thicknessIn
        KeypadTarget.HAUNCH_WIDTH -> input.haunchWidthIn
        KeypadTarget.HAUNCH_DEPTH -> input.haunchDepthIn
        KeypadTarget.PIER_DIAMETER -> input.pierDiameterIn
        KeypadTarget.PIER_DEPTH -> input.pierDepthIn
        KeypadTarget.PRICE_PER_YARD -> input.pricePerYardUsd
    }

private fun applyValueForTarget(
    target: KeypadTarget,
    cur: SlabElementInput,
    value: Double,
): SlabElementInput =
    when (target) {
        KeypadTarget.LENGTH -> cur.copy(lengthFt = value.coerceIn(0.5, 500.0))
        KeypadTarget.WIDTH -> cur.copy(widthFt = value.coerceIn(0.5, 500.0))
        KeypadTarget.WING_LENGTH -> cur.copy(wingLengthFt = value.coerceIn(0.5, 500.0))
        KeypadTarget.WING_WIDTH -> cur.copy(wingWidthFt = value.coerceIn(0.5, 500.0))
        KeypadTarget.THICKNESS -> cur.copy(thicknessIn = value.coerceIn(2.0, 36.0))
        KeypadTarget.HAUNCH_WIDTH -> cur.copy(haunchWidthIn = value.coerceIn(6.0, 48.0))
        KeypadTarget.HAUNCH_DEPTH -> cur.copy(haunchDepthIn = value.coerceIn(6.0, 72.0))
        KeypadTarget.PIER_DIAMETER -> cur.copy(pierDiameterIn = value.coerceIn(6.0, 60.0))
        KeypadTarget.PIER_DEPTH -> cur.copy(pierDepthIn = value.coerceIn(12.0, 240.0))
        KeypadTarget.PRICE_PER_YARD -> cur.copy(pricePerYardUsd = value.coerceIn(0.0, 1000.0))
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeometryControlsSection(
    input: SlabElementInput,
    onSelectShape: (PourShape) -> Unit,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
    onOpenKeypad: (KeypadTarget) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.section_pour_shape), style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PourShape.entries.forEach { shape ->
                    FilterChip(
                        selected = input.shape == shape,
                        onClick = { onSelectShape(shape) },
                        label = { Text(shape.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("shape_${shape.name}"),
                    )
                }
            }
            OutlinedTextField(
                value = input.name,
                onValueChange = { text -> onUpdateInput { it.copy(name = text.take(50)) } },
                label = { Text(stringResource(R.string.label_pour_element_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("element_name_field"),
            )
            ShapeDimensionFields(input = input, onUpdateInput = onUpdateInput, onOpenKeypad = onOpenKeypad)
            HorizontalDivider(color = colors.outlineVariant)
            WasteAndTruckControls(input = input, onUpdateInput = onUpdateInput)
            HorizontalDivider(color = colors.outlineVariant)
            RebarSelectionControls(input = input, onUpdateInput = onUpdateInput)
        }
    }
}

@Composable
private fun ShapeDimensionFields(
    input: SlabElementInput,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
    onOpenKeypad: (KeypadTarget) -> Unit,
) {
    when (input.shape) {
        PourShape.RECTANGULAR_SLAB, PourShape.L_SHAPED_SLAB, PourShape.MONOLITHIC_SLAB ->
            SlabDimensionFields(input = input, onOpenKeypad = onOpenKeypad)
        PourShape.STRIP_FOOTING ->
            StripFootingDimensionFields(input = input, onOpenKeypad = onOpenKeypad)
        PourShape.SONOTUBE_PIER ->
            SonotubeDimensionFields(input = input, onUpdateInput = onUpdateInput, onOpenKeypad = onOpenKeypad)
    }
}

@Composable
private fun SlabDimensionFields(
    input: SlabElementInput,
    onOpenKeypad: (KeypadTarget) -> Unit,
) {
    DimensionTileRow(
        leftLabel = stringResource(R.string.tile_slab_length),
        leftValue = FeetInchParser.formatFeetInches(input.lengthFt),
        leftTag = "dim_length_tile",
        onLeftClick = { onOpenKeypad(KeypadTarget.LENGTH) },
        rightLabel = stringResource(R.string.tile_slab_width),
        rightValue = FeetInchParser.formatFeetInches(input.widthFt),
        rightTag = "dim_width_tile",
        onRightClick = { onOpenKeypad(KeypadTarget.WIDTH) },
    )
    if (input.shape == PourShape.L_SHAPED_SLAB) {
        DimensionTileRow(
            leftLabel = stringResource(R.string.tile_wing_length),
            leftValue = FeetInchParser.formatFeetInches(input.wingLengthFt),
            leftTag = "dim_wing_length_tile",
            onLeftClick = { onOpenKeypad(KeypadTarget.WING_LENGTH) },
            rightLabel = stringResource(R.string.tile_wing_width),
            rightValue = FeetInchParser.formatFeetInches(input.wingWidthFt),
            rightTag = "dim_wing_width_tile",
            onRightClick = { onOpenKeypad(KeypadTarget.WING_WIDTH) },
        )
    }
    if (input.shape == PourShape.MONOLITHIC_SLAB) {
        val hw = FeetInchParser.formatDecimal(input.haunchWidthIn, 0)
        val hd = FeetInchParser.formatDecimal(input.haunchDepthIn, 0)
        DimensionTileRow(
            leftLabel = stringResource(R.string.tile_slab_depth),
            leftValue = "${FeetInchParser.formatDecimal(input.thicknessIn, 1)}\"",
            leftTag = "dim_thickness_tile",
            onLeftClick = { onOpenKeypad(KeypadTarget.THICKNESS) },
            rightLabel = stringResource(R.string.tile_haunch_wd),
            rightValue = "$hw\"×$hd\"",
            rightTag = "dim_haunch_tile",
            onRightClick = { onOpenKeypad(KeypadTarget.HAUNCH_DEPTH) },
        )
    } else {
        DimensionTileRow(
            leftLabel = stringResource(R.string.tile_thickness),
            leftValue = "${FeetInchParser.formatDecimal(input.thicknessIn, 1)}\"",
            leftTag = "dim_thickness_tile",
            onLeftClick = { onOpenKeypad(KeypadTarget.THICKNESS) },
            rightLabel = stringResource(R.string.tile_mix_rate),
            rightValue = "$${FeetInchParser.formatDecimal(input.pricePerYardUsd, 0)}/yd³",
            rightTag = "dim_price_tile",
            onRightClick = { onOpenKeypad(KeypadTarget.PRICE_PER_YARD) },
        )
    }
}

@Composable
private fun StripFootingDimensionFields(
    input: SlabElementInput,
    onOpenKeypad: (KeypadTarget) -> Unit,
) {
    DimensionTileRow(
        leftLabel = stringResource(R.string.tile_trench_run),
        leftValue = FeetInchParser.formatFeetInches(input.lengthFt),
        leftTag = "dim_length_tile",
        onLeftClick = { onOpenKeypad(KeypadTarget.LENGTH) },
        rightLabel = stringResource(R.string.tile_trench_width),
        rightValue = "${FeetInchParser.formatDecimal(input.haunchWidthIn, 0)}\"",
        rightTag = "dim_haunch_width_tile",
        onRightClick = { onOpenKeypad(KeypadTarget.HAUNCH_WIDTH) },
    )
    DimensionTileRow(
        leftLabel = stringResource(R.string.tile_trench_depth),
        leftValue = "${FeetInchParser.formatDecimal(input.haunchDepthIn, 0)}\"",
        leftTag = "dim_haunch_depth_tile",
        onLeftClick = { onOpenKeypad(KeypadTarget.HAUNCH_DEPTH) },
        rightLabel = stringResource(R.string.tile_mix_rate),
        rightValue = "$${FeetInchParser.formatDecimal(input.pricePerYardUsd, 0)}/yd³",
        rightTag = "dim_price_tile",
        onRightClick = { onOpenKeypad(KeypadTarget.PRICE_PER_YARD) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SonotubeDimensionFields(
    input: SlabElementInput,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
    onOpenKeypad: (KeypadTarget) -> Unit,
) {
    DimensionTileRow(
        leftLabel = stringResource(R.string.tile_pier_diameter),
        leftValue = "${FeetInchParser.formatDecimal(input.pierDiameterIn, 0)}\"",
        leftTag = "dim_pier_dia_tile",
        onLeftClick = { onOpenKeypad(KeypadTarget.PIER_DIAMETER) },
        rightLabel = stringResource(R.string.tile_pier_depth),
        rightValue = "${FeetInchParser.formatDecimal(input.pierDepthIn, 0)}\"",
        rightTag = "dim_pier_depth_tile",
        onRightClick = { onOpenKeypad(KeypadTarget.PIER_DEPTH) },
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.label_pier_count_fmt, input.pierCount),
                style = MaterialTheme.typography.titleSmall,
            )
            FilterChip(
                selected = false,
                onClick = { onUpdateInput { it.copy(pierCount = (it.pierCount - 1).coerceAtLeast(1)) } },
                label = { Text("-1") },
                modifier = Modifier.heightIn(min = 48.dp).testTag("pier_count_dec"),
            )
            FilterChip(
                selected = false,
                onClick = { onUpdateInput { it.copy(pierCount = (it.pierCount + 1).coerceAtMost(200)) } },
                label = { Text("+1") },
                modifier = Modifier.heightIn(min = 48.dp).testTag("pier_count_inc"),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.label_bell_base), style = MaterialTheme.typography.labelLarge)
            Switch(
                checked = input.hasBellBase,
                onCheckedChange = { checked -> onUpdateInput { it.copy(hasBellBase = checked) } },
                modifier = Modifier.padding(start = 6.dp).testTag("sonotube_bell_toggle"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WasteAndTruckControls(
    input: SlabElementInput,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.label_waste_factor),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Text(
                text = "${FeetInchParser.formatDecimal(input.wastePercent, 0)}%",
                style = TabularMetricMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = input.wastePercent.toFloat(),
            onValueChange = { raw -> onUpdateInput { it.copy(wastePercent = raw.roundToInt().toDouble()) } },
            valueRange = 0f..15f,
            steps = 14,
            modifier = Modifier.testTag("waste_slider"),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(9.0, 10.0).forEach { cap ->
                FilterChip(
                    selected = input.truckCapacityYd3 == cap,
                    onClick = { onUpdateInput { it.copy(truckCapacityYd3 = cap) } },
                    label = { Text(stringResource(R.string.chip_truck_cap_fmt, cap.toInt())) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RebarSelectionControls(
    input: SlabElementInput,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.label_include_rebar),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Switch(
            checked = input.includeRebar,
            onCheckedChange = { checked -> onUpdateInput { it.copy(includeRebar = checked) } },
            modifier = Modifier.testTag("rebar_include_toggle"),
        )
    }
    if (input.includeRebar) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RebarBarSize.entries.forEach { size ->
                FilterChip(
                    selected = input.rebarSize == size,
                    onClick = { onUpdateInput { it.copy(rebarSize = size) } },
                    label = { Text(size.code) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("rebar_size_${size.name}"),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RebarSpacing.entries.forEach { spacing ->
                FilterChip(
                    selected = input.rebarSpacing == spacing,
                    onClick = { onUpdateInput { it.copy(rebarSpacing = spacing) } },
                    label = { Text(spacing.label) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("rebar_spacing_${spacing.inches}"),
                )
            }
        }
    }
}

@Composable
private fun DimensionTileRow(
    leftLabel: String,
    leftValue: String,
    leftTag: String,
    onLeftClick: () -> Unit,
    rightLabel: String,
    rightValue: String,
    rightTag: String,
    onRightClick: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DimensionTile(leftLabel, leftValue, onLeftClick, Modifier.weight(1f).testTag(leftTag))
        DimensionTile(rightLabel, rightValue, onRightClick, Modifier.weight(1f).testTag(rightTag))
    }
}

@Composable
private fun DimensionTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.small,
        modifier =
            modifier
                .heightIn(min = 56.dp)
                .border(1.dp, colors.outlineVariant, MaterialTheme.shapes.small)
                .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Text(text = value, style = TabularMetricMedium, color = colors.onSurface)
        }
    }
}

@Composable
private fun TakeoffBreakdownCard(state: SlabYardUiState) {
    val colors = MaterialTheme.colorScheme
    val r = state.calculation
    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.section_material_bags), style = MaterialTheme.typography.labelLarge)
            LedgerLine(
                stringResource(R.string.ledger_pour_footprint),
                stringResource(R.string.ledger_sq_ft_fmt, FeetInchParser.formatDecimal(r.areaSqFt, 1)),
            )
            val cuFtStr = FeetInchParser.formatDecimal(r.netCubicFeet, 1)
            val ydStr = FeetInchParser.formatDecimal(r.netCubicYards)
            LedgerLine(
                stringResource(R.string.ledger_net_volume),
                stringResource(R.string.ledger_cu_ft_yd_fmt, cuFtStr, ydStr),
            )
            LedgerLine(
                stringResource(R.string.ledger_waste_allowance),
                "+${stringResource(R.string.banner_order_yards_fmt, FeetInchParser.formatDecimal(r.wasteCubicYards))}",
            )
            LedgerLine(
                stringResource(R.string.ledger_bag_sizes),
                stringResource(R.string.ledger_bags_triplet_fmt, r.bags80Lb, r.bags60Lb, r.bags40Lb),
            )
            if (state.clipboardInput.includeRebar) {
                LedgerLine(
                    stringResource(R.string.ledger_rebar_stock),
                    stringResource(
                        R.string.ledger_rebar_stock_val_fmt,
                        r.rebar.stock20FtBars,
                        FeetInchParser.formatDecimal(r.rebar.totalWeightLbs, 0),
                    ),
                )
                LedgerLine(
                    stringResource(R.string.ledger_astm_splices_fmt, r.rebar.lapSpliceInches),
                    stringResource(
                        R.string.ledger_astm_splices_val_fmt,
                        r.rebar.lapSpliceCount,
                        r.rebar.chairCount,
                    ),
                )
            }
            if (r.hasShortLoadFeeRisk) {
                Text(
                    text = stringResource(R.string.warning_short_load_fee),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }
        }
    }
}

@Composable
private fun LedgerLine(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
