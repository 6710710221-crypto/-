package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.CaseUpdateEntity
import com.example.data.model.ReportWithUpdates
import com.example.data.model.RoadReportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoadDao {
    @Query("SELECT * FROM road_reports ORDER BY updatedAt DESC")
    fun observeAllReports(): Flow<List<RoadReportEntity>>

    @Transaction
    @Query("SELECT * FROM road_reports WHERE id = :reportId LIMIT 1")
    fun observeReportWithUpdates(reportId: Long): Flow<ReportWithUpdates?>

    @Query("SELECT * FROM road_reports WHERE id = :reportId LIMIT 1")
    suspend fun getReportById(reportId: Long): RoadReportEntity?

    @Query("SELECT * FROM road_reports WHERE syncStatus != 'SYNCED' ORDER BY createdAt ASC")
    suspend fun getUnsyncedReports(): List<RoadReportEntity>

    @Query("SELECT * FROM road_reports ORDER BY createdAt DESC")
    suspend fun getAllReportsOnce(): List<RoadReportEntity>

    @Query("SELECT COUNT(*) FROM road_reports")
    suspend fun getReportCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: RoadReportEntity): Long

    @Update
    suspend fun updateReport(report: RoadReportEntity)

    @Query("DELETE FROM road_reports WHERE id = :reportId")
    suspend fun deleteReportById(reportId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdate(update: CaseUpdateEntity): Long

    @Query(
        """
        UPDATE road_reports
        SET syncStatus = :syncStatus,
            sheetRowNumber = COALESCE(:sheetRow, sheetRowNumber),
            lastSyncError = :errorMsg
        WHERE id = :reportId
        """
    )
    suspend fun updateSyncState(
        reportId: Long,
        syncStatus: String,
        sheetRow: Int?,
        errorMsg: String
    )
}
