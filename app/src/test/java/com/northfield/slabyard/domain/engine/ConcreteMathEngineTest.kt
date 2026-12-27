package com.northfield.slabyard.domain.engine

import com.northfield.slabyard.domain.model.PourShape
import com.northfield.slabyard.domain.model.RebarBarSize
import com.northfield.slabyard.domain.model.RebarSpacing
import com.northfield.slabyard.domain.model.SlabElementInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class ConcreteMathEngineTest {
    @Test
    fun rectangularSlabVolumeAndBagsMatchExactFormula() {
        val input =
            SlabElementInput(
                shape = PourShape.RECTANGULAR_SLAB,
                lengthFt = 20.0,
                widthFt = 10.0,
                thicknessIn = 6.0,
                wastePercent = 0.0,
                truckCapacityYd3 = 9.0,
                pricePerYardUsd = 150.0,
            )
        val result = ConcreteMathEngine.calculate(input)

        // 20 * 10 * 0.5 ft = 100 cu ft = 3.7037 yd3 -> 3.70 yd3
        assertEquals(200.0, result.areaSqFt, 0.01)
        assertEquals(100.0, result.netCubicFeet, 0.01)
        assertEquals(3.70, result.netCubicYards, 0.01)
        assertEquals(3.70, result.orderCubicYards, 0.01)
        assertEquals(167, result.bags80Lb)
        assertEquals(223, result.bags60Lb)
        assertEquals(334, result.bags40Lb)
        assertEquals(1, result.truckSplits.size)
        assertTrue(result.hasShortLoadFeeRisk)
    }

    @Test
    fun monolithicHaunchAddsPerimeterVolumeAndSplices() {
        val rect =
            SlabElementInput(
                shape = PourShape.RECTANGULAR_SLAB,
                lengthFt = 24.0,
                widthFt = 20.0,
                thicknessIn = 4.0,
                wastePercent = 10.0,
                rebarSize = RebarBarSize.NO_4,
                rebarSpacing = RebarSpacing.OC_16,
            )
        val mono =
            rect.copy(
                shape = PourShape.MONOLITHIC_SLAB,
                haunchWidthIn = 14.0,
                haunchDepthIn = 16.0,
            )
        val rectRes = ConcreteMathEngine.calculate(rect)
        val monoRes = ConcreteMathEngine.calculate(mono)

        assertTrue(monoRes.netCubicYards > rectRes.netCubicYards)
        assertTrue(monoRes.rebar.totalLinearFeet > rectRes.rebar.totalLinearFeet)
        assertTrue(monoRes.rebar.lapSpliceCount > 0)
        assertEquals(20, monoRes.rebar.lapSpliceInches)
        assertFalse(monoRes.truckSplits.isEmpty())
    }

    @Test
    fun lShapedSlabCombinesMainAndWingAreas() {
        val input =
            SlabElementInput(
                shape = PourShape.L_SHAPED_SLAB,
                lengthFt = 20.0,
                widthFt = 10.0,
                wingLengthFt = 10.0,
                wingWidthFt = 10.0,
                thicknessIn = 4.0,
                wastePercent = 0.0,
            )
        val result = ConcreteMathEngine.calculate(input)
        assertEquals(300.0, result.areaSqFt, 0.01)
        assertEquals(100.0, result.netCubicFeet, 0.01)
    }

    @Test
    fun sonotubePierWithBellBaseExceedsStraightCylinder() {
        val straight =
            SlabElementInput(
                shape = PourShape.SONOTUBE_PIER,
                pierDiameterIn = 12.0,
                pierDepthIn = 48.0,
                pierCount = 4,
                hasBellBase = false,
                wastePercent = 0.0,
            )
        val belled = straight.copy(hasBellBase = true, bellMultiplier = 2.0, bellHeightIn = 12.0)

        val straightRes = ConcreteMathEngine.calculate(straight)
        val belledRes = ConcreteMathEngine.calculate(belled)

        // 4 piers * pi * 0.5^2 * 4 ft = 4 * pi cu ft = 12.566 cu ft
        assertEquals(4.0 * PI, straightRes.netCubicFeet, 0.05)
        assertTrue(belledRes.netCubicFeet > straightRes.netCubicFeet)
        assertEquals(4 * 2, belledRes.rebar.chairCount)
    }

    @Test
    fun truckSplitsDivideByCapacityCleanly() {
        val splits = ConcreteMathEngine.computeTruckSplits(orderCubicYards = 20.5, truckCapacityYd3 = 9.0)
        assertEquals(3, splits.size)
        assertEquals(9.0, splits[0].cubicYards, 0.01)
        assertEquals(9.0, splits[1].cubicYards, 0.01)
        assertEquals(2.5, splits[2].cubicYards, 0.01)
        assertTrue(splits[2].isShortLoad)
        assertFalse(splits[0].isShortLoad)
    }

    @Test
    fun zeroDimensionsProduceSafeZeroOutput() {
        val input =
            SlabElementInput(
                shape = PourShape.RECTANGULAR_SLAB,
                lengthFt = 0.0,
                widthFt = 0.0,
                thicknessIn = 0.0,
            )
        val result = ConcreteMathEngine.calculate(input)
        assertEquals(0.0, result.orderCubicYards, 0.001)
        assertEquals(0, result.bags80Lb)
        assertTrue(result.truckSplits.isEmpty())
    }
}
