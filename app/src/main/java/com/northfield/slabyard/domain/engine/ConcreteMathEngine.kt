package com.northfield.slabyard.domain.engine

import com.northfield.slabyard.domain.model.PourCalculationResult
import com.northfield.slabyard.domain.model.PourShape
import com.northfield.slabyard.domain.model.PremixBagSize
import com.northfield.slabyard.domain.model.RebarTakeoffResult
import com.northfield.slabyard.domain.model.SlabElementInput
import com.northfield.slabyard.domain.model.TruckLoadSplit
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

object ConcreteMathEngine {
    private const val CUBIC_FEET_PER_YARD = 27.0
    private const val INCHES_PER_FOOT = 12.0
    private const val STOCK_BAR_LENGTH_FT = 20.0
    private const val SLAB_EDGE_CLEARANCE_FT = 0.5
    private const val SHORT_LOAD_THRESHOLD_YD3 = 4.0
    private const val INTERSECTIONS_PER_TIE_ROLL = 150.0
    private const val MIN_INTERSECTIONS_CHAIRS = 4

    fun calculate(input: SlabElementInput): PourCalculationResult {
        val safeWaste = input.wastePercent.coerceIn(0.0, 25.0)
        val safeCapacity = input.truckCapacityYd3.coerceIn(5.0, 12.0)
        val (areaSqFt, netCuFt) = computeAreaAndNetCubicFeet(input)
        val netYd3 = netCuFt / CUBIC_FEET_PER_YARD
        val orderYd3 = netYd3 * (1.0 + safeWaste / 100.0)
        val wasteYd3 = orderYd3 - netYd3
        val orderCuFt = orderYd3 * CUBIC_FEET_PER_YARD

        val splits = computeTruckSplits(orderYd3, safeCapacity)
        val rebar = computeRebar(input)
        val estCost = round2(orderYd3 * input.pricePerYardUsd.coerceAtLeast(0.0))

        return PourCalculationResult(
            areaSqFt = round2(areaSqFt),
            netCubicFeet = round2(netCuFt),
            netCubicYards = round2(netYd3),
            wasteCubicYards = round2(wasteYd3),
            orderCubicYards = round2(orderYd3),
            bags40Lb = if (orderCuFt > 0.0) ceil(orderCuFt / PremixBagSize.BAG_40.yieldCuFt).toInt() else 0,
            bags60Lb = if (orderCuFt > 0.0) ceil(orderCuFt / PremixBagSize.BAG_60.yieldCuFt).toInt() else 0,
            bags80Lb = if (orderCuFt > 0.0) ceil(orderCuFt / PremixBagSize.BAG_80.yieldCuFt).toInt() else 0,
            truckSplits = splits,
            hasShortLoadFeeRisk = splits.any { it.isShortLoad },
            rebar = rebar,
            estimatedConcreteCostUsd = estCost,
        )
    }

    private fun computeAreaAndNetCubicFeet(input: SlabElementInput): Pair<Double, Double> {
        val l = input.lengthFt.coerceAtLeast(0.0)
        val w = input.widthFt.coerceAtLeast(0.0)
        val tFt = input.thicknessIn.coerceAtLeast(0.0) / INCHES_PER_FOOT

        return when (input.shape) {
            PourShape.RECTANGULAR_SLAB -> {
                val area = l * w
                area to (area * tFt)
            }
            PourShape.L_SHAPED_SLAB -> {
                val wl = input.wingLengthFt.coerceAtLeast(0.0)
                val ww = input.wingWidthFt.coerceAtLeast(0.0)
                val area = (l * w) + (wl * ww)
                area to (area * tFt)
            }
            PourShape.MONOLITHIC_SLAB -> {
                val area = l * w
                val slabCuFt = area * tFt
                val hwFt = input.haunchWidthIn.coerceAtLeast(0.0) / INCHES_PER_FOOT
                val hdFt = input.haunchDepthIn.coerceAtLeast(0.0) / INCHES_PER_FOOT
                val extraDepthFt = max(0.0, hdFt - tFt)
                val perimeterFt = if (l > 0.0 && w > 0.0) 2.0 * (l + w) else 0.0
                val effectivePerimeterFt = max(0.0, perimeterFt - 4.0 * hwFt)
                val haunchCuFt = effectivePerimeterFt * hwFt * extraDepthFt
                val chamferFt = min(extraDepthFt, hwFt * 0.5)
                val chamferCuFt = 0.5 * effectivePerimeterFt * chamferFt * chamferFt
                area to (slabCuFt + haunchCuFt + chamferCuFt)
            }
            PourShape.STRIP_FOOTING -> {
                val fwFt = input.haunchWidthIn.coerceAtLeast(0.0) / INCHES_PER_FOOT
                val fdFt = input.haunchDepthIn.coerceAtLeast(0.0) / INCHES_PER_FOOT
                val area = l * fwFt
                area to (area * fdFt)
            }
            PourShape.SONOTUBE_PIER -> {
                val count = input.pierCount.coerceAtLeast(1)
                val rFt = (input.pierDiameterIn.coerceAtLeast(0.0) / 2.0) / INCHES_PER_FOOT
                val totalDepthFt = input.pierDepthIn.coerceAtLeast(0.0) / INCHES_PER_FOOT
                val area = count * PI * rFt * rFt
                val singlePierCuFt =
                    if (input.hasBellBase && totalDepthFt > 0.0) {
                        val bellH = min(totalDepthFt, input.bellHeightIn.coerceAtLeast(1.0) / INCHES_PER_FOOT)
                        val shaftH = max(0.0, totalDepthFt - bellH)
                        val bellR = rFt * input.bellMultiplier.coerceIn(1.1, 3.0)
                        val shaftVol = PI * rFt * rFt * shaftH
                        val bellVol = (PI * bellH / 3.0) * (bellR * bellR + bellR * rFt + rFt * rFt)
                        shaftVol + bellVol
                    } else {
                        PI * rFt * rFt * totalDepthFt
                    }
                area to (count * singlePierCuFt)
            }
        }
    }

    fun computeTruckSplits(
        orderCubicYards: Double,
        truckCapacityYd3: Double,
    ): List<TruckLoadSplit> {
        if (orderCubicYards <= 0.01) return emptyList()
        val splits = mutableListOf<TruckLoadSplit>()
        var remaining = orderCubicYards
        var index = 1
        while (remaining > 0.01) {
            val load = round2(min(remaining, truckCapacityYd3))
            splits.add(
                TruckLoadSplit(
                    truckNumber = index,
                    cubicYards = load,
                    isShortLoad = load < SHORT_LOAD_THRESHOLD_YD3,
                ),
            )
            remaining = round2(remaining - load)
            index++
        }
        return splits
    }

    private fun computeRebar(input: SlabElementInput): RebarTakeoffResult {
        if (!input.includeRebar) {
            return RebarTakeoffResult(0, 0, 0, input.rebarSize.astmLapSpliceIn, 0.0, 0, 0.0, 0, 0)
        }
        val lapIn = input.rebarSize.astmLapSpliceIn
        val lapFt = lapIn / INCHES_PER_FOOT
        val spacingFt = input.rebarSpacing.inches / INCHES_PER_FOOT

        return when (input.shape) {
            PourShape.STRIP_FOOTING -> {
                val runFt = input.lengthFt.coerceAtLeast(0.0)
                val longRuns = 2
                val splicesPerRun = countSplices(runFt, lapFt)
                val tieCount = if (runFt > 0.0) floor(runFt / 2.0).toInt() + 1 else 0
                val tiePerimFt = ((input.haunchWidthIn + input.haunchDepthIn) * 2.0) / INCHES_PER_FOOT
                val totalFt = (longRuns * runFt) + (longRuns * splicesPerRun * lapFt) + (tieCount * tiePerimFt)
                val intersections = longRuns * tieCount
                buildTakeoffResult(
                    lengthRuns = longRuns,
                    widthRuns = tieCount,
                    lapSpliceCount = longRuns * splicesPerRun,
                    lapIn = lapIn,
                    totalFt = totalFt,
                    intersections = intersections,
                    chairCount = if (runFt > 0.0) ceil(runFt / 4.0).toInt().coerceAtLeast(2) else 0,
                    lbsPerFoot = input.rebarSize.lbsPerFoot,
                )
            }
            PourShape.SONOTUBE_PIER -> {
                val count = input.pierCount.coerceAtLeast(1)
                val vertBarsPerPier = 4
                val barLenFt = max(0.5, (input.pierDepthIn - 4.0) / INCHES_PER_FOOT)
                val hoopsPerPier = max(2, floor(input.pierDepthIn / 12.0).toInt())
                val hoopCircumferenceFt = (PI * max(2.0, input.pierDiameterIn - 4.0)) / INCHES_PER_FOOT
                val totalFt = count * ((vertBarsPerPier * barLenFt) + (hoopsPerPier * hoopCircumferenceFt))
                val intersections = count * vertBarsPerPier * hoopsPerPier
                buildTakeoffResult(
                    lengthRuns = count * vertBarsPerPier,
                    widthRuns = count * hoopsPerPier,
                    lapSpliceCount = 0,
                    lapIn = lapIn,
                    totalFt = totalFt,
                    intersections = intersections,
                    chairCount = count * 2,
                    lbsPerFoot = input.rebarSize.lbsPerFoot,
                )
            }
            else -> computeSlabGridRebar(input, spacingFt, lapFt, lapIn)
        }
    }

    private fun computeSlabGridRebar(
        input: SlabElementInput,
        spacingFt: Double,
        lapFt: Double,
        lapIn: Int,
    ): RebarTakeoffResult {
        val effL = max(0.0, input.lengthFt - SLAB_EDGE_CLEARANCE_FT)
        val effW = max(0.0, input.widthFt - SLAB_EDGE_CLEARANCE_FT)
        val lRuns = if (effL > 0.0 && effW > 0.0) floor(effW / spacingFt).toInt() + 1 else 0
        val wRuns = if (effL > 0.0 && effW > 0.0) floor(effL / spacingFt).toInt() + 1 else 0

        var totalFt = (lRuns * effL) + (wRuns * effW)
        var splices = (lRuns * countSplices(effL, lapFt)) + (wRuns * countSplices(effW, lapFt))
        var intersections = lRuns * wRuns
        var totalLRuns = lRuns
        var totalWRuns = wRuns

        if (input.shape == PourShape.L_SHAPED_SLAB) {
            val wingL = max(0.0, input.wingLengthFt - SLAB_EDGE_CLEARANCE_FT)
            val wingW = max(0.0, input.wingWidthFt - SLAB_EDGE_CLEARANCE_FT)
            val wlRuns = if (wingL > 0.0 && wingW > 0.0) floor(wingW / spacingFt).toInt() + 1 else 0
            val wwRuns = if (wingL > 0.0 && wingW > 0.0) floor(wingL / spacingFt).toInt() + 1 else 0
            totalFt += (wlRuns * wingL) + (wwRuns * wingW)
            splices += (wlRuns * countSplices(wingL, lapFt)) + (wwRuns * countSplices(wingW, lapFt))
            intersections += wlRuns * wwRuns
            totalLRuns += wlRuns
            totalWRuns += wwRuns
        }

        if (input.shape == PourShape.MONOLITHIC_SLAB && input.lengthFt > 0.0 && input.widthFt > 0.0) {
            val perimeterFt = 2.0 * (input.lengthFt + input.widthFt)
            val haunchBars = 2
            totalFt += haunchBars * perimeterFt
            splices += haunchBars * countSplices(perimeterFt / 2.0, lapFt)
        }

        totalFt += splices * lapFt
        val chairs =
            if (intersections > 0) {
                max(MIN_INTERSECTIONS_CHAIRS, ceil(intersections / 2.0).toInt())
            } else {
                0
            }

        return buildTakeoffResult(
            lengthRuns = totalLRuns,
            widthRuns = totalWRuns,
            lapSpliceCount = splices,
            lapIn = lapIn,
            totalFt = totalFt,
            intersections = intersections,
            chairCount = chairs,
            lbsPerFoot = input.rebarSize.lbsPerFoot,
        )
    }

    private fun buildTakeoffResult(
        lengthRuns: Int,
        widthRuns: Int,
        lapSpliceCount: Int,
        lapIn: Int,
        totalFt: Double,
        intersections: Int,
        chairCount: Int,
        lbsPerFoot: Double,
    ): RebarTakeoffResult {
        val roundedFt = round2(totalFt)
        val stockBars = if (roundedFt > 0.0) ceil(roundedFt / STOCK_BAR_LENGTH_FT).toInt() else 0
        val wireRolls = if (intersections > 0) ceil(intersections / INTERSECTIONS_PER_TIE_ROLL).toInt() else 0
        return RebarTakeoffResult(
            lengthWiseRuns = lengthRuns,
            widthWiseRuns = widthRuns,
            lapSpliceCount = lapSpliceCount,
            lapSpliceInches = lapIn,
            totalLinearFeet = roundedFt,
            stock20FtBars = stockBars,
            totalWeightLbs = round2(roundedFt * lbsPerFoot),
            chairCount = chairCount,
            tieWireRolls = wireRolls,
        )
    }

    private fun countSplices(runFt: Double, lapFt: Double): Int {
        if (runFt <= STOCK_BAR_LENGTH_FT) return 0
        val effectiveAdvance = max(1.0, STOCK_BAR_LENGTH_FT - lapFt)
        return floor((runFt - 0.01) / effectiveAdvance).toInt().coerceAtLeast(1)
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0
}
