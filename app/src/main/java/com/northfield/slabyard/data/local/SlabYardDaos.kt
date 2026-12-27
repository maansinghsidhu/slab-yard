package com.northfield.slabyard.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PourProjectDao {
    @Query("SELECT * FROM pour_projects ORDER BY updatedAtEpochMs DESC")
    fun observeProjects(): Flow<List<PourProjectEntity>>

    @Query("SELECT * FROM pour_projects ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllProjects(): List<PourProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: PourProjectEntity)

    @Query("DELETE FROM pour_projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: String)

    @Query("SELECT COUNT(*) FROM pour_projects")
    suspend fun countProjects(): Int
}

@Dao
interface PourElementDao {
    @Query("SELECT * FROM pour_elements WHERE projectId = :projectId ORDER BY updatedAtEpochMs DESC")
    fun observeElementsForProject(projectId: String): Flow<List<PourElementEntity>>

    @Query("SELECT * FROM pour_elements ORDER BY updatedAtEpochMs DESC")
    fun observeAllElements(): Flow<List<PourElementEntity>>

    @Query("SELECT * FROM pour_elements ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllElements(): List<PourElementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertElement(element: PourElementEntity)

    @Query("DELETE FROM pour_elements WHERE id = :elementId")
    suspend fun deleteElement(elementId: String)
}

@Dao
interface SupplierPresetDao {
    @Query("SELECT * FROM supplier_presets ORDER BY psiRating ASC, supplierName ASC")
    fun observePresets(): Flow<List<SupplierPresetEntity>>

    @Query("SELECT * FROM supplier_presets ORDER BY psiRating ASC, supplierName ASC")
    suspend fun getAllPresets(): List<SupplierPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(preset: SupplierPresetEntity)

    @Query("DELETE FROM supplier_presets WHERE id = :presetId")
    suspend fun deletePreset(presetId: String)

    @Query("SELECT COUNT(*) FROM supplier_presets")
    suspend fun countPresets(): Int
}
