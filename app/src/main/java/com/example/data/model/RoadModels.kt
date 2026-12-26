package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.ui.theme.StatusCompletedBg
import com.example.ui.theme.StatusCompletedColor
import com.example.ui.theme.StatusInProgressBg
import com.example.ui.theme.StatusInProgressColor
import com.example.ui.theme.StatusInspectingBg
import com.example.ui.theme.StatusInspectingColor
import com.example.ui.theme.StatusMutedBg
import com.example.ui.theme.StatusMutedColor
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingColor
import com.example.ui.theme.StatusUrgentBg
import com.example.ui.theme.StatusUrgentColor

enum class DamageType(val labelTh: String) {
    POTHOLE("หลุมบ่อ"),
    CRACK("ผิวถนนแตกร้าว"),
    SUBSIDENCE("ถนนทรุดตัว"),
    FLOODING("น้ำท่วมขัง/ระบายน้ำ"),
    MANHOLE("ฝาท่อชำรุด"),
    CURB("ขอบทาง/ทางเท้า"),
    SIGNAGE("ป้าย/เส้นจราจร"),
    OTHER("อื่นๆ");

    companion object {
        fun fromNameSafe(raw: String): DamageType =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class UrgencyLevel(val labelTh: String, val color: Color, val bgColor: Color, val sortRank: Int) {
    CRITICAL("วิกฤต", StatusUrgentColor, StatusUrgentBg, 4),
    HIGH("สูง", Color(0xFFEA580C), Color(0xFFFFEDD5), 3),
    MEDIUM("ปานกลาง", StatusPendingColor, StatusPendingBg, 2),
    LOW("ต่ำ", StatusCompletedColor, StatusCompletedBg, 1);

    companion object {
        fun fromNameSafe(raw: String): UrgencyLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class RepairStatus(
    val labelTh: String,
    val stepIndex: Int,
    val color: Color,
    val bgColor: Color
) {
    PENDING("รอตรวจสอบ", 0, StatusPendingColor, StatusPendingBg),
    INSPECTING("กำลังตรวจสอบพื้นที่", 1, StatusInspectingColor, StatusInspectingBg),
    IN_PROGRESS("กำลังซ่อมแซม", 2, StatusInProgressColor, StatusInProgressBg),
    COMPLETED("ซ่อมเสร็จสิ้น", 3, StatusCompletedColor, StatusCompletedBg),
    CANCELLED("ยกเลิก", -1, StatusMutedColor, StatusMutedBg);

    companion object {
        fun fromNameSafe(raw: String): RepairStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING

        val workflowSteps: List<RepairStatus> = listOf(PENDING, INSPECTING, IN_PROGRESS, COMPLETED)
    }
}

enum class SyncStatus(val labelTh: String) {
    NOT_SYNCED("รอซิงก์"),
    SYNCING("กำลังซิงก์"),
    SYNCED("ซิงก์แล้ว"),
    FAILED("ซิงก์ไม่สำเร็จ");

    companion object {
        fun fromNameSafe(raw: String): SyncStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_SYNCED
    }
}

@Entity(tableName = "road_reports")
data class RoadReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val caseCode: String,
    val damageType: String,
    val urgency: String,
    val roadName: String,
    val description: String,
    val reporterName: String = "",
    val reporterPhone: String = "",
    val latitude: Double?,
    val longitude: Double?,
    val gpsAccuracyMeters: Float? = null,
    val addressText: String = "",
    val photoPath: String? = null,
    val status: String = RepairStatus.PENDING.name,
    val latestNote: String = "",
    val syncStatus: String = SyncStatus.NOT_SYNCED.name,
    val sheetRowNumber: Int? = null,
    val lastSyncError: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val damageTypeEnum: DamageType get() = DamageType.fromNameSafe(damageType)
    val urgencyEnum: UrgencyLevel get() = UrgencyLevel.fromNameSafe(urgency)
    val statusEnum: RepairStatus get() = RepairStatus.fromNameSafe(status)
    val syncStatusEnum: SyncStatus get() = SyncStatus.fromNameSafe(syncStatus)
    val hasGps: Boolean get() = latitude != null && longitude != null
}

@Entity(
    tableName = "case_updates",
    foreignKeys = [
        ForeignKey(
            entity = RoadReportEntity::class,
            parentColumns = ["id"],
            childColumns = ["reportId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("reportId")]
)
data class CaseUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val reportId: Long,
    val status: String,
    val note: String,
    val actorName: String = "",
    val photoPath: String? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    val statusEnum: RepairStatus get() = RepairStatus.fromNameSafe(status)
}

data class ReportWithUpdates(
    @Embedded val report: RoadReportEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "reportId"
    )
    val updates: List<CaseUpdateEntity>
)

data class DashboardSummary(
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val inspectingCount: Int = 0,
    val inProgressCount: Int = 0,
    val completedCount: Int = 0,
    val cancelledCount: Int = 0,
    val criticalOpenCount: Int = 0,
    val syncedCount: Int = 0,
    val unsyncedCount: Int = 0,
    val categoryCounts: List<Pair<DamageType, Int>> = emptyList(),
    val completionRate: Float = 0f
)
