package com.northfield.slabyard.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PourProject(
    val id: String,
    val name: String,
    val clientName: String = "",
    val siteAddress: String = "",
    val notes: String = "",
    val updatedAtEpochMs: Long,
)

@Serializable
data class PourLedgerEntry(
    val id: String,
    val projectId: String,
    val input: SlabElementInput,
    val result: PourCalculationResult,
    val updatedAtEpochMs: Long,
)

@Serializable
data class SupplierMixPreset(
    val id: String,
    val supplierName: String,
    val psiRating: Int,
    val pricePerYardUsd: Double,
    val truckCapacityYd3: Double,
    val shortLoadFeeThresholdYd3: Double = 4.0,
    val notes: String = "",
)

@Serializable
data class AiTakeoffDraft(
    val title: String,
    val shape: PourShape,
    val lengthFt: Double,
    val widthFt: Double,
    val thicknessIn: Double,
    val haunchWidthIn: Double,
    val haunchDepthIn: Double,
    val pierDiameterIn: Double,
    val pierDepthIn: Double,
    val pierCount: Int,
    val rebarSize: RebarBarSize,
    val rebarSpacing: RebarSpacing,
    val pricePerYardUsd: Double,
    val psiRating: Int,
    val sourceLabel: String,
    val rawSummary: String,
)

enum class AppTab(val label: String) {
    TAKEOFF("Takeoff"),
    LEDGER("Bid Ledger"),
    MIX_AI("Mix & AI"),
    SYNC_PRO("Sync & Pro"),
}

enum class ProPlanTier(val productId: String, val displayName: String, val fallbackPrice: String) {
    MONTHLY("slabyard_pro_monthly", "Pro Monthly", "$4.99/mo"),
    YEARLY("slabyard_pro_yearly", "Pro Annual", "$34.99/yr"),
    LIFETIME("slabyard_pro_lifetime", "Pro Lifetime", "$59.99"),
}
