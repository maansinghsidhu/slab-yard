package com.northfield.slabyard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.northfield.slabyard.R
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.slabyard.domain.engine.FeetInchParser
import com.northfield.slabyard.domain.model.PourCalculationResult
import com.northfield.slabyard.domain.model.PourShape
import com.northfield.slabyard.domain.model.RebarSpacing
import com.northfield.slabyard.domain.model.SlabElementInput
import com.northfield.slabyard.ui.theme.JetBrainsMonoFamily
import com.northfield.slabyard.ui.theme.SafetyOrangeAccent
import kotlin.math.abs
import kotlin.math.round

@Composable
fun MonolithicSlabRebarCanvas(
    input: SlabElementInput,
    result: PourCalculationResult,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    var accumX by remember { mutableFloatStateOf(0f) }
    var accumY by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium)
                .testTag("slab_rebar_canvas_card"),
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CanvasHeaderRow(shape = input.shape)
            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .background(colors.surfaceContainerLowest, MaterialTheme.shapes.small)
                        .border(1.dp, colors.outlineVariant, MaterialTheme.shapes.small)
                        .pointerInput(input.shape, input.thicknessIn, input.haunchWidthIn, input.pierDiameterIn) {
                            detectDragGestures(
                                onDragStart = {
                                    accumX = 0f
                                    accumY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accumX += dragAmount.x
                                    accumY += dragAmount.y
                                    val stepPx = 28f
                                    if (abs(accumY) >= stepPx) {
                                        val dir = if (accumY < 0) 1.0 else -1.0
                                        accumY = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateInput { cur -> applyVerticalDrag(cur, dir) }
                                    }
                                    if (abs(accumX) >= stepPx) {
                                        val dir = if (accumX > 0) 1 else -1
                                        accumX = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateInput { cur -> applyHorizontalDrag(cur, dir) }
                                    }
                                },
                            )
                        }
                        .testTag("monolithic_rebar_canvas"),
            ) {
                renderShapeSection(
                    input = input,
                    concreteColor = colors.surfaceVariant,
                    strokeColor = colors.onSurface,
                    rebarColor = colors.secondary,
                    labelColor = colors.onSurfaceVariant,
                    textMeasurer = textMeasurer,
                )
            }
            CanvasSteppersRow(input = input, onUpdateInput = onUpdateInput)
            if (input.includeRebar) {
                val ftStr = FeetInchParser.formatDecimal(result.rebar.totalLinearFeet, 0)
                Text(
                    text =
                        stringResource(
                            R.string.canvas_rebar_summary_fmt,
                            result.rebar.stock20FtBars,
                            ftStr,
                            result.rebar.lapSpliceCount,
                            result.rebar.lapSpliceInches,
                            result.rebar.chairCount,
                            result.rebar.tieWireRolls,
                        ),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.testTag("rebar_summary_line"),
                )
            }
        }
    }
}

@Composable
private fun CanvasHeaderRow(shape: PourShape) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val header =
            when (shape) {
                PourShape.SONOTUBE_PIER -> stringResource(R.string.canvas_header_sonotube)
                PourShape.STRIP_FOOTING -> stringResource(R.string.canvas_header_strip)
                PourShape.MONOLITHIC_SLAB -> stringResource(R.string.canvas_header_monolithic)
                else -> stringResource(R.string.canvas_header_generic_fmt, shape.shortTag)
            }
        Text(
            text = header,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Text(
            text = stringResource(R.string.canvas_drag_hint),
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanvasSteppersRow(
    input: SlabElementInput,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (input.shape) {
            PourShape.SONOTUBE_PIER -> SonotubeSteppers(input, onUpdateInput)
            PourShape.STRIP_FOOTING -> StripFootingSteppers(input, onUpdateInput)
            else -> SlabSteppers(input, onUpdateInput)
        }
    }
}

@Composable
private fun SonotubeSteppers(
    input: SlabElementInput,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
) {
    StepperChip(
        label = stringResource(R.string.stepper_dia_fmt, FeetInchParser.formatDecimal(input.pierDiameterIn, 0)),
        decTag = "canvas_dec_primary",
        incTag = "canvas_inc_primary",
        onDec = { onUpdateInput { cur -> cur.copy(pierDiameterIn = (cur.pierDiameterIn - 2.0).coerceIn(8.0, 36.0)) } },
        onInc = { onUpdateInput { cur -> cur.copy(pierDiameterIn = (cur.pierDiameterIn + 2.0).coerceIn(8.0, 36.0)) } },
    )
    StepperChip(
        label = stringResource(R.string.stepper_depth_fmt, FeetInchParser.formatDecimal(input.pierDepthIn, 0)),
        decTag = "canvas_dec_secondary",
        incTag = "canvas_inc_secondary",
        onDec = { onUpdateInput { cur -> cur.copy(pierDepthIn = (cur.pierDepthIn - 6.0).coerceIn(18.0, 120.0)) } },
        onInc = { onUpdateInput { cur -> cur.copy(pierDepthIn = (cur.pierDepthIn + 6.0).coerceIn(18.0, 120.0)) } },
    )
}

@Composable
private fun StripFootingSteppers(
    input: SlabElementInput,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
) {
    StepperChip(
        label = stringResource(R.string.stepper_width_fmt, FeetInchParser.formatDecimal(input.haunchWidthIn, 0)),
        decTag = "canvas_dec_primary",
        incTag = "canvas_inc_primary",
        onDec = { onUpdateInput { cur -> cur.copy(haunchWidthIn = (cur.haunchWidthIn - 2.0).coerceIn(8.0, 36.0)) } },
        onInc = { onUpdateInput { cur -> cur.copy(haunchWidthIn = (cur.haunchWidthIn + 2.0).coerceIn(8.0, 36.0)) } },
    )
    StepperChip(
        label = stringResource(R.string.stepper_depth_fmt, FeetInchParser.formatDecimal(input.haunchDepthIn, 0)),
        decTag = "canvas_dec_secondary",
        incTag = "canvas_inc_secondary",
        onDec = { onUpdateInput { cur -> cur.copy(haunchDepthIn = (cur.haunchDepthIn - 2.0).coerceIn(8.0, 48.0)) } },
        onInc = { onUpdateInput { cur -> cur.copy(haunchDepthIn = (cur.haunchDepthIn + 2.0).coerceIn(8.0, 48.0)) } },
    )
}

@Composable
private fun SlabSteppers(
    input: SlabElementInput,
    onUpdateInput: ((SlabElementInput) -> SlabElementInput) -> Unit,
) {
    StepperChip(
        label = stringResource(R.string.stepper_slab_fmt, FeetInchParser.formatDecimal(input.thicknessIn, 1)),
        decTag = "canvas_dec_primary",
        incTag = "canvas_inc_primary",
        onDec = { onUpdateInput { cur -> cur.copy(thicknessIn = (cur.thicknessIn - 0.5).coerceIn(3.5, 14.0)) } },
        onInc = { onUpdateInput { cur -> cur.copy(thicknessIn = (cur.thicknessIn + 0.5).coerceIn(3.5, 14.0)) } },
    )
    if (input.shape == PourShape.MONOLITHIC_SLAB) {
        StepperChip(
            label = stringResource(R.string.stepper_haunch_fmt, FeetInchParser.formatDecimal(input.haunchWidthIn, 0)),
            decTag = "canvas_dec_secondary",
            incTag = "canvas_inc_secondary",
            onDec = {
                onUpdateInput { cur ->
                    cur.copy(haunchWidthIn = (cur.haunchWidthIn - 2.0).coerceIn(10.0, 30.0))
                }
            },
            onInc = {
                onUpdateInput { cur ->
                    cur.copy(haunchWidthIn = (cur.haunchWidthIn + 2.0).coerceIn(10.0, 30.0))
                }
            },
        )
    }
    FilledTonalButton(
        onClick = {
            val entries = RebarSpacing.entries
            val next = entries[(entries.indexOf(input.rebarSpacing) + 1) % entries.size]
            onUpdateInput { it.copy(rebarSpacing = next) }
        },
        modifier = Modifier.heightIn(min = 48.dp).testTag("canvas_cycle_rebar_oc"),
    ) {
        val label =
            if (input.includeRebar) {
                stringResource(
                    R.string.canvas_rebar_oc_fmt,
                    input.rebarSize.code.take(2),
                    input.rebarSpacing.label,
                )
            } else {
                stringResource(R.string.canvas_rebar_off)
            }
        Text(text = label, style = MaterialTheme.typography.labelMedium)
    }
}

private fun applyVerticalDrag(
    cur: SlabElementInput,
    dir: Double,
): SlabElementInput =
    when (cur.shape) {
        PourShape.SONOTUBE_PIER ->
            cur.copy(pierDepthIn = (cur.pierDepthIn + dir * 4.0).coerceIn(24.0, 120.0))
        PourShape.STRIP_FOOTING ->
            cur.copy(haunchDepthIn = (cur.haunchDepthIn + dir * 2.0).coerceIn(8.0, 48.0))
        else -> {
            val next = round((cur.thicknessIn + dir * 0.5) * 2.0) / 2.0
            cur.copy(thicknessIn = next.coerceIn(3.5, 14.0))
        }
    }

private fun applyHorizontalDrag(
    cur: SlabElementInput,
    dir: Int,
): SlabElementInput =
    when (cur.shape) {
        PourShape.SONOTUBE_PIER ->
            cur.copy(pierDiameterIn = (cur.pierDiameterIn + dir * 2.0).coerceIn(8.0, 36.0))
        PourShape.MONOLITHIC_SLAB, PourShape.STRIP_FOOTING ->
            cur.copy(haunchWidthIn = (cur.haunchWidthIn + dir * 2.0).coerceIn(10.0, 30.0))
        else -> {
            val values = RebarSpacing.entries
            val nextIdx = (values.indexOf(cur.rebarSpacing) + dir).coerceIn(0, values.lastIndex)
            cur.copy(rebarSpacing = values[nextIdx])
        }
    }

private fun DrawScope.renderShapeSection(
    input: SlabElementInput,
    concreteColor: Color,
    strokeColor: Color,
    rebarColor: Color,
    labelColor: Color,
    textMeasurer: TextMeasurer,
) {
    when (input.shape) {
        PourShape.SONOTUBE_PIER ->
            drawSonotubeSection(input, concreteColor, strokeColor, rebarColor, labelColor, textMeasurer)
        PourShape.STRIP_FOOTING ->
            drawStripFootingSection(input, concreteColor, strokeColor, rebarColor, labelColor, textMeasurer)
        else ->
            drawSlabSection(input, concreteColor, strokeColor, rebarColor, labelColor, textMeasurer)
    }
}

@Composable
private fun StepperChip(
    label: String,
    decTag: String,
    incTag: String,
    onDec: () -> Unit,
    onInc: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
            Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        FilledTonalButton(
            onClick = onDec,
            modifier = Modifier.heightIn(min = 48.dp).testTag(decTag),
        ) {
            Text("-", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        FilledTonalButton(
            onClick = onInc,
            modifier = Modifier.heightIn(min = 48.dp).testTag(incTag),
        ) {
            Text("+", style = MaterialTheme.typography.titleMedium)
        }
    }
}

private fun DrawScope.drawSlabSection(
    input: SlabElementInput,
    concreteColor: Color,
    strokeColor: Color,
    rebarColor: Color,
    labelColor: Color,
    textMeasurer: TextMeasurer,
) {
    val left = size.width * 0.10f
    val right = size.width * 0.90f
    val topY = size.height * 0.28f
    val slabPx = ((input.thicknessIn / 12.0).toFloat() * 68f).coerceIn(24f, 64f)
    val isMono = input.shape == PourShape.MONOLITHIC_SLAB
    val haunchW = if (isMono) ((input.haunchWidthIn / 24.0).toFloat() * 76f).coerceIn(36f, 88f) else 0f
    val haunchD =
        if (isMono) {
            ((input.haunchDepthIn / 24.0).toFloat() * 100f).coerceIn(slabPx + 24f, size.height * 0.54f)
        } else {
            slabPx
        }
    val chamfer = if (isMono) minOf(22f, (haunchD - slabPx) * 0.65f) else 0f

    val path =
        Path().apply {
            moveTo(left, topY)
            lineTo(right, topY)
            if (isMono) {
                lineTo(right, topY + haunchD)
                lineTo(right - haunchW, topY + haunchD)
                lineTo(right - haunchW - chamfer, topY + slabPx)
                lineTo(left + haunchW + chamfer, topY + slabPx)
                lineTo(left + haunchW, topY + haunchD)
                lineTo(left, topY + haunchD)
            } else {
                lineTo(right, topY + slabPx)
                lineTo(left, topY + slabPx)
            }
            close()
        }

    drawPath(path = path, color = concreteColor)
    drawPath(path = path, color = strokeColor, style = Stroke(width = 3f))

    val vaporY = topY + (if (isMono) haunchD else slabPx) + 10f
    drawLine(
        color = SafetyOrangeAccent,
        start = Offset(left - 12f, vaporY),
        end = Offset(right + 12f, vaporY),
        strokeWidth = 2.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f),
    )

    if (input.includeRebar) {
        drawSlabRebarOverlay(
            input = input,
            rebarColor = rebarColor,
            bounds = SlabDrawBounds(left, right, topY, slabPx, haunchW, haunchD),
        )
    }

    val dimText =
        if (isMono) {
            val tStr = FeetInchParser.formatDecimal(input.thicknessIn, 1)
            val hwStr = FeetInchParser.formatDecimal(input.haunchWidthIn, 0)
            val hdStr = FeetInchParser.formatDecimal(input.haunchDepthIn, 0)
            "SLAB $tStr\"  |  HAUNCH $hwStr\"×$hdStr\""
        } else {
            val lStr = FeetInchParser.formatDecimal(input.lengthFt, 1)
            val wStr = FeetInchParser.formatDecimal(input.widthFt, 1)
            val tStr = FeetInchParser.formatDecimal(input.thicknessIn, 1)
            "$lStr' × $wStr' × $tStr\""
        }
    val measured =
        textMeasurer.measure(
            text = dimText,
            style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = labelColor),
        )
    drawText(textLayoutResult = measured, topLeft = Offset(left, 10f))
}

private data class SlabDrawBounds(
    val left: Float,
    val right: Float,
    val topY: Float,
    val slabPx: Float,
    val haunchW: Float,
    val haunchD: Float,
)

private fun DrawScope.drawSlabRebarOverlay(
    input: SlabElementInput,
    rebarColor: Color,
    bounds: SlabDrawBounds,
) {
    val barY = bounds.topY + bounds.slabPx * 0.5f
    drawLine(
        color = rebarColor,
        start = Offset(bounds.left + 14f, barY),
        end = Offset(bounds.right - 14f, barY),
        strokeWidth = 3f,
    )
    val dotCount =
        when (input.rebarSpacing) {
            RebarSpacing.OC_12 -> 9
            RebarSpacing.OC_16 -> 7
            RebarSpacing.OC_18 -> 6
            RebarSpacing.OC_24 -> 5
        }
    val span = (bounds.right - 28f) - (bounds.left + 28f)
    for (i in 0 until dotCount) {
        val cx = bounds.left + 28f + (span * i / (dotCount - 1).coerceAtLeast(1))
        drawCircle(color = rebarColor, radius = 4.5f, center = Offset(cx, barY))
    }
    if (input.shape == PourShape.MONOLITHIC_SLAB) {
        val footY = bounds.topY + bounds.haunchD - 14f
        drawCircle(color = rebarColor, radius = 5.5f, center = Offset(bounds.left + 18f, footY))
        drawCircle(
            color = rebarColor,
            radius = 5.5f,
            center = Offset(bounds.left + bounds.haunchW - 14f, footY),
        )
        drawCircle(color = rebarColor, radius = 5.5f, center = Offset(bounds.right - 18f, footY))
        drawCircle(
            color = rebarColor,
            radius = 5.5f,
            center = Offset(bounds.right - bounds.haunchW + 14f, footY),
        )
    }
}

private fun DrawScope.drawStripFootingSection(
    input: SlabElementInput,
    concreteColor: Color,
    strokeColor: Color,
    rebarColor: Color,
    labelColor: Color,
    textMeasurer: TextMeasurer,
) {
    val wPx = ((input.haunchWidthIn / 30.0).toFloat() * size.width * 0.45f).coerceIn(72f, size.width * 0.52f)
    val hPx = ((input.haunchDepthIn / 36.0).toFloat() * size.height * 0.54f).coerceIn(48f, size.height * 0.58f)
    val left = (size.width - wPx) / 2f
    val top = size.height * 0.28f

    drawRect(color = concreteColor, topLeft = Offset(left, top), size = Size(wPx, hPx))
    drawRect(color = strokeColor, topLeft = Offset(left, top), size = Size(wPx, hPx), style = Stroke(width = 3f))

    if (input.includeRebar) {
        val barY = top + hPx - 16f
        drawLine(
            color = rebarColor,
            start = Offset(left + 14f, barY),
            end = Offset(left + wPx - 14f, barY),
            strokeWidth = 3f,
        )
        drawCircle(color = rebarColor, radius = 6f, center = Offset(left + 20f, barY))
        drawCircle(color = rebarColor, radius = 6f, center = Offset(left + wPx - 20f, barY))
    }

    val fwStr = FeetInchParser.formatDecimal(input.haunchWidthIn, 0)
    val fdStr = FeetInchParser.formatDecimal(input.haunchDepthIn, 0)
    val runStr = FeetInchParser.formatDecimal(input.lengthFt, 1)
    val measured =
        textMeasurer.measure(
            text = "TRENCH $fwStr\"W × $fdStr\"D • RUN $runStr'",
            style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = labelColor),
        )
    drawText(measured, topLeft = Offset(16f, 10f))
}

private fun DrawScope.drawSonotubeSection(
    input: SlabElementInput,
    concreteColor: Color,
    strokeColor: Color,
    rebarColor: Color,
    labelColor: Color,
    textMeasurer: TextMeasurer,
) {
    val shaftW = ((input.pierDiameterIn / 36.0).toFloat() * size.width * 0.36f).coerceIn(44f, size.width * 0.42f)
    val totalH = ((input.pierDepthIn / 96.0).toFloat() * size.height * 0.60f).coerceIn(64f, size.height * 0.62f)
    val cx = size.width / 2f
    val top = size.height * 0.28f
    val bottom = top + totalH

    val path =
        Path().apply {
            moveTo(cx - shaftW / 2f, top)
            lineTo(cx + shaftW / 2f, top)
            if (input.hasBellBase) {
                val bellTop = bottom - totalH * 0.28f
                val bellW = shaftW * 1.65f
                lineTo(cx + shaftW / 2f, bellTop)
                lineTo(cx + bellW / 2f, bottom)
                lineTo(cx - bellW / 2f, bottom)
                lineTo(cx - shaftW / 2f, bellTop)
            } else {
                lineTo(cx + shaftW / 2f, bottom)
                lineTo(cx - shaftW / 2f, bottom)
            }
            close()
        }
    drawPath(path, concreteColor)
    drawPath(path, strokeColor, style = Stroke(width = 3f))

    if (input.includeRebar) {
        val barOffset = shaftW * 0.28f
        drawLine(
            color = rebarColor,
            start = Offset(cx - barOffset, top + 10f),
            end = Offset(cx - barOffset, bottom - 10f),
            strokeWidth = 3f,
        )
        drawLine(
            color = rebarColor,
            start = Offset(cx + barOffset, top + 10f),
            end = Offset(cx + barOffset, bottom - 10f),
            strokeWidth = 3f,
        )
        for (i in 1..3) {
            val hoopY = top + (totalH * i / 4f)
            drawLine(
                color = SafetyOrangeAccent,
                start = Offset(cx - barOffset - 4f, hoopY),
                end = Offset(cx + barOffset + 4f, hoopY),
                strokeWidth = 2f,
            )
        }
    }

    val bellLabel = if (input.hasBellBase) " + BELL" else ""
    val diaStr = FeetInchParser.formatDecimal(input.pierDiameterIn, 0)
    val depthStr = FeetInchParser.formatDecimal(input.pierDepthIn, 0)
    val measured =
        textMeasurer.measure(
            text = "${input.pierCount}x Ø$diaStr\" × $depthStr\"$bellLabel",
            style = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = labelColor),
        )
    drawText(measured, topLeft = Offset(16f, 10f))
}
