package com.northfield.slabyard.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class PourShape(val label: String, val shortTag: String) {
    RECTANGULAR_SLAB("Rect Slab", "SLAB"),
    L_SHAPED_SLAB("L-Shape Slab", "L-SLAB"),
    MONOLITHIC_SLAB("Monolithic Haunch", "MONO"),
    STRIP_FOOTING("Strip Footing", "FOOTING"),
    SONOTUBE_PIER("Sonotube Pier", "PIER"),
}

@Serializable
enum class RebarBarSize(
    val code: String,
    val diameterIn: Double,
    val lbsPerFoot: Double,
    val astmLapSpliceIn: Int,
) {
    NO_3("#3 (3/8\")", 0.375, 0.376, 15),
    NO_4("#4 (1/2\")", 0.500, 0.668, 20),
    NO_5("#5 (5/8\")", 0.625, 1.043, 25),
}

@Serializable
enum class RebarSpacing(val inches: Int, val label: String) {
    OC_12(12, "12\" O.C."),
    OC_16(16, "16\" O.C."),
    OC_18(18, "18\" O.C."),
    OC_24(24, "24\" O.C."),
}

@Serializable
enum class PremixBagSize(val pounds: Int, val yieldCuFt: Double, val label: String) {
    BAG_40(40, 0.30, "40 lb"),
    BAG_60(60, 0.45, "60 lb"),
    BAG_80(80, 0.60, "80 lb"),
}

@Serializable
data class SlabElementInput(
    val id: String = "active-element",
    val name: String = "Garage Apron Slab",
    val shape: PourShape = PourShape.MONOLITHIC_SLAB,
    val lengthFt: Double = 24.0,
    val widthFt: Double = 20.0,
    val wingLengthFt: Double = 10.0,
    val wingWidthFt: Double = 8.0,
    val thicknessIn: Double = 5.0,
    val haunchWidthIn: Double = 14.0,
    val haunchDepthIn: Double = 16.0,
    val pierDiameterIn: Double = 12.0,
    val pierDepthIn: Double = 48.0,
    val pierCount: Int = 6,
    val hasBellBase: Boolean = false,
    val bellMultiplier: Double = 1.8,
    val bellHeightIn: Double = 12.0,
    val wastePercent: Double = 8.0,
    val truckCapacityYd3: Double = 9.0,
    val rebarSize: RebarBarSize = RebarBarSize.NO_4,
    val rebarSpacing: RebarSpacing = RebarSpacing.OC_16,
    val includeRebar: Boolean = true,
    val pricePerYardUsd: Double = 168.0,
    val psiRating: Int = 4000,
)

@Serializable
data class TruckLoadSplit(
    val truckNumber: Int,
    val cubicYards: Double,
    val isShortLoad: Boolean,
)

@Serializable
data class RebarTakeoffResult(
    val lengthWiseRuns: Int,
    val widthWiseRuns: Int,
    val lapSpliceCount: Int,
    val lapSpliceInches: Int,
    val totalLinearFeet: Double,
    val stock20FtBars: Int,
    val totalWeightLbs: Double,
    val chairCount: Int,
    val tieWireRolls: Int,
)

@Serializable
data class PourCalculationResult(
    val areaSqFt: Double,
    val netCubicFeet: Double,
    val netCubicYards: Double,
    val wasteCubicYards: Double,
    val orderCubicYards: Double,
    val bags40Lb: Int,
    val bags60Lb: Int,
    val bags80Lb: Int,
    val truckSplits: List<TruckLoadSplit>,
    val hasShortLoadFeeRisk: Boolean,
    val rebar: RebarTakeoffResult,
    val estimatedConcreteCostUsd: Double,
)
