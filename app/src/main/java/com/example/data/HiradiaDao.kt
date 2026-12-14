package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HiradiaDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT id, title, discipline, sectionCount, documentCount, updatedAt, LENGTH(CAST(payloadJson AS BLOB)) AS payloadBytes FROM projects ORDER BY updatedAt DESC")
    fun observeProjectSummaries(): Flow<List<ProjectSummaryTuple>>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(entity: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)

    @Query("SELECT * FROM export_records ORDER BY createdAt DESC")
    fun observeExports(): Flow<List<ExportRecordEntity>>

    @Query("SELECT * FROM export_records WHERE projectId = :projectId")
    suspend fun getExportsByProjectId(projectId: String): List<ExportRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExport(record: ExportRecordEntity)

    @Query("DELETE FROM export_records WHERE id = :recordId")
    suspend fun deleteExportById(recordId: String)

    @Query("DELETE FROM export_records WHERE projectId = :projectId")
    suspend fun deleteExportsByProjectId(projectId: String)
}
