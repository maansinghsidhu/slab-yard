package com.northfield.slabyard.data.local

import android.content.Context
import com.northfield.slabyard.domain.engine.ConcreteMathEngine
import com.northfield.slabyard.domain.model.PourCalculationResult
import com.northfield.slabyard.domain.model.PourLedgerEntry
import com.northfield.slabyard.domain.model.PourProject
import com.northfield.slabyard.domain.model.PourShape
import com.northfield.slabyard.domain.model.RebarBarSize
import com.northfield.slabyard.domain.model.RebarSpacing
import com.northfield.slabyard.domain.model.SlabElementInput
import com.northfield.slabyard.domain.model.SupplierMixPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class SlabYardRepository(
    context: Context,
) {
    private val db = SlabYardDatabase.getInstance(context)
    private val projectDao = db.pourProjectDao()
    private val elementDao = db.pourElementDao()
    private val presetDao = db.supplierPresetDao()
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    val projectsFlow: Flow<List<PourProject>> =
        projectDao.observeProjects().map { list -> list.map { it.toDomain() } }

    val allLedgerEntriesFlow: Flow<List<PourLedgerEntry>> =
        elementDao.observeAllElements().map { list -> list.mapNotNull { it.toDomainOrNull() } }

    val supplierPresetsFlow: Flow<List<SupplierMixPreset>> =
        presetDao.observePresets().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeededDefaults() {
        val now = System.currentTimeMillis()
        if (projectDao.countProjects() == 0) {
            val defaultProject =
                PourProject(
                    id = SlabYardUserPreferences.DEFAULT_PROJECT_ID,
                    name = "24x20 Garage Apron",
                    clientName = "J. Vance Residence",
                    siteAddress = "412 Oak Ridge Rd",
                    notes = "4000 PSI air-entrained fiber + #4 @ 16\" O.C.",
                    updatedAtEpochMs = now,
                )
            projectDao.upsertProject(defaultProject.toEntity())
            val starterInput =
                SlabElementInput(
                    id = "starter-garage-slab",
                    name = "Main Monolithic Slab",
                    shape = PourShape.MONOLITHIC_SLAB,
                    lengthFt = 24.0,
                    widthFt = 20.0,
                    thicknessIn = 5.0,
                    haunchWidthIn = 14.0,
                    haunchDepthIn = 16.0,
                    wastePercent = 8.0,
                    rebarSize = RebarBarSize.NO_4,
                    rebarSpacing = RebarSpacing.OC_16,
                    pricePerYardUsd = 168.0,
                    psiRating = 4000,
                )
            saveLedgerEntry(
                projectId = defaultProject.id,
                input = starterInput,
                result = ConcreteMathEngine.calculate(starterInput),
            )
        }
        if (presetDao.countPresets() == 0) {
            val starterPresets =
                listOf(
                    SupplierMixPreset(
                        id = "preset-3500-flatwork",
                        supplierName = "Vulcan Ready-Mix",
                        psiRating = 3500,
                        pricePerYardUsd = 154.0,
                        truckCapacityYd3 = 9.0,
                        notes = "Standard residential patio & sidewalk mix",
                    ),
                    SupplierMixPreset(
                        id = "preset-4000-structural",
                        supplierName = "CEMEX Field Pro",
                        psiRating = 4000,
                        pricePerYardUsd = 168.0,
                        truckCapacityYd3 = 9.0,
                        notes = "Air-entrained 5-7%, garage slabs & monolithic footings",
                    ),
                    SupplierMixPreset(
                        id = "preset-4500-pump",
                        supplierName = "Holcim High-Early",
                        psiRating = 4500,
                        pricePerYardUsd = 186.0,
                        truckCapacityYd3 = 10.0,
                        notes = "3/8\" pea gravel pump mix with water reducer",
                    ),
                )
            starterPresets.forEach { presetDao.upsertPreset(it.toEntity()) }
        }
    }

    suspend fun upsertProject(project: PourProject) {
        projectDao.upsertProject(project.toEntity())
    }

    suspend fun deleteProject(projectId: String) {
        projectDao.deleteProject(projectId)
    }

    suspend fun saveLedgerEntry(
        projectId: String,
        input: SlabElementInput,
        result: PourCalculationResult,
        entryId: String = UUID.randomUUID().toString(),
    ): PourLedgerEntry {
        val now = System.currentTimeMillis()
        val entry =
            PourLedgerEntry(
                id = entryId,
                projectId = projectId,
                input = input,
                result = result,
                updatedAtEpochMs = now,
            )
        elementDao.upsertElement(
            PourElementEntity(
                id = entry.id,
                projectId = projectId,
                name = input.name.ifBlank { input.shape.label },
                inputJson = json.encodeToString(input),
                resultJson = json.encodeToString(result),
                updatedAtEpochMs = now,
            ),
        )
        return entry
    }

    suspend fun deleteLedgerEntry(entryId: String) {
        elementDao.deleteElement(entryId)
    }

    suspend fun upsertSupplierPreset(preset: SupplierMixPreset) {
        presetDao.upsertPreset(preset.toEntity())
    }

    suspend fun deleteSupplierPreset(presetId: String) {
        presetDao.deletePreset(presetId)
    }

    suspend fun getAllProjectsSnapshot(): List<PourProject> = projectDao.getAllProjects().map { it.toDomain() }

    suspend fun getAllEntriesSnapshot(): List<PourLedgerEntry> =
        elementDao.getAllElements().mapNotNull { it.toDomainOrNull() }

    suspend fun getAllPresetsSnapshot(): List<SupplierMixPreset> = presetDao.getAllPresets().map { it.toDomain() }

    private fun PourProjectEntity.toDomain() =
        PourProject(
            id = id,
            name = name,
            clientName = clientName,
            siteAddress = siteAddress,
            notes = notes,
            updatedAtEpochMs = updatedAtEpochMs,
        )

    private fun PourProject.toEntity() =
        PourProjectEntity(
            id = id,
            name = name,
            clientName = clientName,
            siteAddress = siteAddress,
            notes = notes,
            updatedAtEpochMs = updatedAtEpochMs,
        )

    private fun PourElementEntity.toDomainOrNull(): PourLedgerEntry? =
        runCatching {
            val decodedInput = json.decodeFromString<SlabElementInput>(inputJson)
            val decodedResult = json.decodeFromString<PourCalculationResult>(resultJson)
            PourLedgerEntry(
                id = id,
                projectId = projectId,
                input = decodedInput,
                result = decodedResult,
                updatedAtEpochMs = updatedAtEpochMs,
            )
        }.getOrNull()

    private fun SupplierPresetEntity.toDomain() =
        SupplierMixPreset(
            id = id,
            supplierName = supplierName,
            psiRating = psiRating,
            pricePerYardUsd = pricePerYardUsd,
            truckCapacityYd3 = truckCapacityYd3,
            shortLoadFeeThresholdYd3 = shortLoadFeeThresholdYd3,
            notes = notes,
        )

    private fun SupplierMixPreset.toEntity() =
        SupplierPresetEntity(
            id = id,
            supplierName = supplierName,
            psiRating = psiRating,
            pricePerYardUsd = pricePerYardUsd,
            truckCapacityYd3 = truckCapacityYd3,
            shortLoadFeeThresholdYd3 = shortLoadFeeThresholdYd3,
            notes = notes,
        )
}
