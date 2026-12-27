package com.northfield.slabyard.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "pour_projects")
data class PourProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val clientName: String,
    val siteAddress: String,
    val notes: String,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "pour_elements",
    foreignKeys = [
        ForeignKey(
            entity = PourProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["projectId"])],
)
data class PourElementEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val inputJson: String,
    val resultJson: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "supplier_presets")
data class SupplierPresetEntity(
    @PrimaryKey val id: String,
    val supplierName: String,
    val psiRating: Int,
    val pricePerYardUsd: Double,
    val truckCapacityYd3: Double,
    val shortLoadFeeThresholdYd3: Double,
    val notes: String,
)
