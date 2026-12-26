package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AppPreferences
import com.example.data.local.AppSettings
import com.example.data.local.RoadDao
import com.example.data.local.RoadDatabase
import com.example.data.model.CaseUpdateEntity
import com.example.data.model.DamageType
import com.example.data.model.RepairStatus
import com.example.data.model.ReportWithUpdates
import com.example.data.model.RoadReportEntity
import com.example.data.model.SyncStatus
import com.example.data.model.UrgencyLevel
import com.example.data.sync.GoogleSheetsSyncService
import com.example.data.sync.SheetSyncResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale

class RoadRepository(
    private val context: Context,
    private val dao: RoadDao = RoadDatabase.getInstance(context).roadDao(),
    val preferences: AppPreferences = AppPreferences(context),
    private val sheetsService: GoogleSheetsSyncService = GoogleSheetsSyncService()
) {
    val allReports: Flow<List<RoadReportEntity>> = dao.observeAllReports()
    val settings: Flow<AppSettings> = preferences.settingsFlow

    fun observeReportDetail(reportId: Long): Flow<ReportWithUpdates?> =
        dao.observeReportWithUpdates(reportId)

    suspend fun copyUriToPrivatePhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "road_photos").apply { mkdirs() }
            val dest = File(dir, "road_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun createCameraOutputFile(): File {
        val dir = File(context.filesDir, "road_photos").apply { mkdirs() }
        return File(dir, "cam_${System.currentTimeMillis()}.jpg")
    }

    suspend fun createReport(
        damageType: DamageType,
        urgency: UrgencyLevel,
        roadName: String,
        description: String,
        reporterName: String,
        reporterPhone: String,
        latitude: Double?,
        longitude: Double?,
        gpsAccuracyMeters: Float?,
        addressText: String,
        photoPath: String?
    ): Pair<RoadReportEntity, SheetSyncResult?> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val seq = dao.getReportCount() + 1
        val code = String.format(Locale.US, "RD-%d-%04d", year, seq)
        val entity = RoadReportEntity(
            caseCode = code,
            damageType = damageType.name,
            urgency = urgency.name,
            roadName = roadName.trim(),
            description = description.trim(),
            reporterName = reporterName.trim(),
            reporterPhone = reporterPhone.trim(),
            latitude = latitude,
            longitude = longitude,
            gpsAccuracyMeters = gpsAccuracyMeters,
            addressText = addressText.trim(),
            photoPath = photoPath,
            status = RepairStatus.PENDING.name,
            latestNote = "รับเรื่องแจ้งซ่อมเรียบร้อยแล้ว",
            syncStatus = SyncStatus.NOT_SYNCED.name,
            createdAt = now,
            updatedAt = now
        )
        val newId = dao.insertReport(entity)
        val saved = entity.copy(id = newId)
        dao.insertUpdate(
            CaseUpdateEntity(
                reportId = newId,
                status = RepairStatus.PENDING.name,
                note = "สร้างเคสแจ้งซ่อมถนนพร้อมบันทึกพิกัด${if (saved.hasGps) " GPS อัตโนมัติ" else ""}",
                actorName = reporterName.trim().ifBlank { "ผู้ตรวจสอบ" },
                photoPath = photoPath,
                timestamp = now
            )
        )

        val currentSettings = preferences.settingsFlow.first()
        val syncResult = if (currentSettings.autoSyncSheets && currentSettings.appsScriptUrl.startsWith("https://")) {
            syncSingleReport(saved.id)
        } else {
            null
        }
        saved to syncResult
    }

    suspend fun addCaseProgress(
        reportId: Long,
        newStatus: RepairStatus,
        note: String,
        actorName: String,
        photoPath: String?
    ): SheetSyncResult? = withContext(Dispatchers.IO) {
        val existing = dao.getReportById(reportId) ?: return@withContext null
        val now = System.currentTimeMillis()
        val cleanNote = note.trim().ifBlank { "อัปเดตสถานะเป็น ${newStatus.labelTh}" }
        dao.insertUpdate(
            CaseUpdateEntity(
                reportId = reportId,
                status = newStatus.name,
                note = cleanNote,
                actorName = actorName.trim().ifBlank { "เจ้าหน้าที่ซ่อมบำรุง" },
                photoPath = photoPath,
                timestamp = now
            )
        )
        val updated = existing.copy(
            status = newStatus.name,
            latestNote = cleanNote,
            syncStatus = SyncStatus.NOT_SYNCED.name,
            updatedAt = now
        )
        dao.updateReport(updated)

        val currentSettings = preferences.settingsFlow.first()
        if (currentSettings.autoSyncSheets && currentSettings.appsScriptUrl.startsWith("https://")) {
            syncSingleReport(reportId)
        } else {
            null
        }
    }

    suspend fun deleteReport(reportId: Long) = withContext(Dispatchers.IO) {
        dao.getReportById(reportId)?.photoPath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.deleteReportById(reportId)
    }

    suspend fun testSheetsConnection(webAppUrl: String): SheetSyncResult =
        sheetsService.testConnection(webAppUrl)

    suspend fun syncSingleReport(reportId: Long): SheetSyncResult = withContext(Dispatchers.IO) {
        val report = dao.getReportById(reportId)
            ?: return@withContext SheetSyncResult(false, "ไม่พบข้อมูลเคส")
        val currentSettings = preferences.settingsFlow.first()
        if (!currentSettings.appsScriptUrl.startsWith("https://")) {
            return@withContext SheetSyncResult(false, "ยังไม่ได้ตั้งค่า Google Apps Script URL")
        }
        dao.updateSyncState(reportId, SyncStatus.SYNCING.name, null, "")
        val result = sheetsService.upsertReport(currentSettings.appsScriptUrl, report)
        if (result.success) {
            dao.updateSyncState(reportId, SyncStatus.SYNCED.name, result.rowNumber, "")
            preferences.updateLastSyncedAt(System.currentTimeMillis())
        } else {
            dao.updateSyncState(reportId, SyncStatus.FAILED.name, null, result.message)
        }
        result
    }

    suspend fun syncAllUnsynced(): SheetSyncResult = withContext(Dispatchers.IO) {
        val currentSettings = preferences.settingsFlow.first()
        if (!currentSettings.appsScriptUrl.startsWith("https://")) {
            return@withContext SheetSyncResult(false, "กรุณาตั้งค่า Google Apps Script URL ก่อนซิงก์")
        }
        val unsynced = dao.getUnsyncedReports()
        if (unsynced.isEmpty()) {
            return@withContext SheetSyncResult(true, "ข้อมูลทั้งหมดซิงก์กับ Google Sheets ล่าสุดแล้ว")
        }
        var successCount = 0
        var failCount = 0
        unsynced.forEach { report ->
            val res = syncSingleReport(report.id)
            if (res.success) successCount++ else failCount++
        }
        if (failCount == 0) {
            SheetSyncResult(true, "ซิงก์สำเร็จทั้งหมด $successCount เคส")
        } else {
            SheetSyncResult(false, "ซิงก์สำเร็จ $successCount เคส / ไม่สำเร็จ $failCount เคส")
        }
    }

    suspend fun exportCsvToCache(): File = withContext(Dispatchers.IO) {
        val reports = dao.getAllReportsOnce()
        val csv = sheetsService.buildCsvContent(reports)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "road_reports_${System.currentTimeMillis()}.csv")
        file.writeText(csv, Charsets.UTF_8)
        file
    }

    suspend fun buildCsvString(): String = withContext(Dispatchers.IO) {
        val reports = dao.getAllReportsOnce()
        sheetsService.buildCsvContent(reports)
    }
}
