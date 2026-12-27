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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
    val title: String,
    val isInches: Boolean = false,
) {
    LENGTH("Main Length / Run (ft)"),
    WIDTH("Main Width (ft)"),
    WING_LENGTH("L-Wing Length (ft)"),
    WING_WIDTH("L-Wing Width (ft)"),
    THICKNESS("Slab Thickness (in)", isInches = true),
    HAUNCH_WIDTH("Haunch / Footing Width (in)", isInches = true),
    HAUNCH_DEPTH("Haunch / Footing Depth (in)", isInches = true),
    PIER_DIAMETER("Sonotube Diameter (in)", isInches = true),
    PIER_DEPTH("Sonotube Depth (in)", isInches = true),
    PRICE_PER_YARD("Ready-Mix $/yd³"),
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
    var activeKeypad by remember { mutableStateOf<KeypadTarget?>(null) }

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
    val initial =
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
    FeetInchFractionKeypadSheet(
        fieldTitle = target.title,
        initialFeet = initial,
        isInchesMode = target.isInches,
        onDismiss = onDismiss,
        onApplyValue = { value ->
            onUpdateInput { cur ->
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
            }
        },
    )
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
            Text("POUR SHAPE & ELEMENT", style = MaterialTheme.typography.labelLarge)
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
                label = { Text("Pour Element Label") },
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
        PourShape.RECTANGULAR_SLAB -> {
            DimensionTileRow(
                leftLabel = "Length",
                leftValue = FeetInchParser.formatFeetInches(input.lengthFt),
                leftTag = "dim_length_tile",
                onLeftClick = { onOpenKeypad(KeypadTarget.LENGTH) },
                rightLabel = "Width",
                rightValue = FeetInchParser.formatFeetInches(input.widthFt),
                rightTag = "dim_width_tile",
                onRightClick = { onOpenKeypad(KeypadTarget.WIDTH) },
            )
            DimensionTileRow(
                leftLabel = "Thickness",
                leftValue = "${FeetInchParser.formatDecimal(input.thicknessIn, 1)}\"",
                leftTag = "dim_thickness_tile",
                onLeftClick = { onOpenKeypad(KeypadTarget.THICKNESS) },
                rightLabel = "Mix Rate",
                rightValue = "$${FeetInchParser.formatDecimal(input.pricePerYardUsd, 0)}/yd³",
                rightTag = "dim_price_tile",
                onRightClick = { onOpenKeypad(KeypadTarget.PRICE_PER_YARD) },
            )
        }
        PourShape.L_SHAPED_SLAB -> {
            DimensionTileRow(
                leftLabel = "Main Length",
                leftValue = FeetInchParser.formatFeetInches(input.lengthFt),
                leftTag = "dim_length_tile",
                onLeftClick = { onOpenKeypad(KeypadTarget.LENGTH) },
                rightLabel = "Main Width",
                rightValue = FeetInchParser.formatFeetInches(input.widthFt),
                rightTag = "dim_width_tile",
                onRightClick = { onOpenKeypad(KeypadTarget.WIDTH) },
            )
            DimensionTileRow(
                leftLabel = "Wing Length",
                leftValue = FeetInchParser.formatFeetInches(input.wingLengthFt),
                leftTag = "dim_wing_length_tile",
                onLeftClick = { onOpenKeypad(KeypadTarget.WING_LENGTH) },
                rightLabel = "Wing Width",
                rightValue = FeetInchParser.formatFeetInches(input.wingWidthFt),
                rightTag = "dim_wing_width_tile",
                onRightClick = { onOpenKeypad(KeypadTarget.WING_WIDTH) },
            )
        }
        PourShape.MONOLITHIC_SLAB -> {
            DimensionTileRow(
                leftLabel = "Slab Length",
                leftValue = FeetInchParser.formatFeetInches(input.lengthFt),
                leftTag = "dim_length_tile",
                onLeftClick = { onOpenKeypad(KeypadTarget.LENGTH) },
                rightLabel = "Slab Width",
                rightValue = FeetInchParser.formatFeetInches(input.widthFt),
                rightTag = "dim_width_tile",
                onRightClick = { onOpenKeypad(KeypadTarget.WIDTH) },
            )
            val hw = FeetInchParser.formatDecimal(input.haunchWidthIn, 0)
            val hd = FeetInchParser.formatDecimal(input.haunchDepthIn, 0)
            DimensionTileRow(
                leftLabel = "Slab Depth",
                leftValue = "${FeetInchParser.formatDecimal(input.thicknessIn, 1)}\"",
                leftTag = "dim_thickness_tile",
                onLeftClick = { onOpenKeypad(KeypadTarget.THICKNESS) },
                rightLabel = "Haunch W × D",
                rightValue = "$hw\"×$hd\"",
                rightTag = "dim_haunch_tile",
                onRightClick = { onOpenKeypad(KeypadTarget.HAUNCH_DEPTH) },
            )
        }
        PourShape.STRIP_FOOTING -> {
            DimensionTileRow(
                leftLabel = "Trench Run",
                leftValue = FeetInchParser.formatFeetInches(input.lengthFt),
                leftTag = "dim_length_tile",
                onLeftClick = { onOpenKeypad(KeypadTarget.LENGTH) },
                rightLabel = "Trench Width",
                rightValue = "${FeetInchParser.formatDecimal(input.haunchWidthIn, 0)}\"",
                rightTag = "dim_haunch_width_tile",
                onRightClick = { onOpenKeypad(KeypadTarget.HAUNCH_WIDTH) },
            )
            DimensionTileRow(
                leftLabel = "Trench Depth",
                leftValue = "${FeetInchParser.formatDecimal(input.haunchDepthIn, 0)}\"",
                leftTag = "dim_haunch_depth_tile",
                onLeftClick = { onOpenKeypad(KeypadTarget.HAUNCH_DEPTH) },
                rightLabel = "Mix Rate",
                rightValue = "$${FeetInchParser.formatDecimal(input.pricePerYardUsd, 0)}/yd³",
                rightTag = "dim_price_tile",
                onRightClick = { onOpenKeypad(KeypadTarget.PRICE_PER_YARD) },
            )
        }
        PourShape.SONOTUBE_PIER -> {
            SonotubeDimensionFields(input = input, onUpdateInput = onUpdateInput, onOpenKeypad = onOpenKeypad)
        }
    }
}

@Composable
private fun SonotubeDimensionFields(
    input: SlabElementInput,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
    onOpenKeypad: (KeypadTarget) -> Unit,
) {
    DimensionTileRow(
        leftLabel = "Pier Diameter",
        leftValue = "${FeetInchParser.formatDecimal(input.pierDiameterIn, 0)}\"",
        leftTag = "dim_pier_dia_tile",
        onLeftClick = { onOpenKeypad(KeypadTarget.PIER_DIAMETER) },
        rightLabel = "Pier Depth",
        rightValue = "${FeetInchParser.formatDecimal(input.pierDepthIn, 0)}\"",
        rightTag = "dim_pier_depth_tile",
        onRightClick = { onOpenKeypad(KeypadTarget.PIER_DEPTH) },
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pier Count: ${input.pierCount}", style = MaterialTheme.typography.titleSmall)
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
            Text("Bell Base", style = MaterialTheme.typography.labelLarge)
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Slump & Subgrade Waste Factor", style = MaterialTheme.typography.titleSmall)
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
                    label = { Text("${cap.toInt()} yd³ Truck") },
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
        Text("Include Rebar Mat & ASTM Splices", style = MaterialTheme.typography.titleSmall)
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
            Text("MATERIAL & BAG EQUIVALENTS", style = MaterialTheme.typography.labelLarge)
            LedgerLine("Pour Footprint", "${FeetInchParser.formatDecimal(r.areaSqFt, 1)} sq ft")
            val cuFtStr = FeetInchParser.formatDecimal(r.netCubicFeet, 1)
            val ydStr = FeetInchParser.formatDecimal(r.netCubicYards)
            LedgerLine("Net Concrete Volume", "$cuFtStr cu ft ($ydStr yd³)")
            LedgerLine("Waste Allowance", "+${FeetInchParser.formatDecimal(r.wasteCubicYards)} yd³")
            LedgerLine("80-lb / 60-lb / 40-lb Bags", "${r.bags80Lb} / ${r.bags60Lb} / ${r.bags40Lb} bags")
            if (state.clipboardInput.includeRebar) {
                LedgerLine(
                    "Rebar Stock (20 ft)",
                    "${r.rebar.stock20FtBars} bars • ${FeetInchParser.formatDecimal(r.rebar.totalWeightLbs, 0)} lbs",
                )
                LedgerLine(
                    "ASTM Lap Splices (${r.rebar.lapSpliceInches}\")",
                    "${r.rebar.lapSpliceCount} splices • ${r.rebar.chairCount} chairs",
                )
            }
            if (r.hasShortLoadFeeRisk) {
                Text(
                    text = "Notice: Final truck load is under 4.0 yd³ — check supplier short-load fee.",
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
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
