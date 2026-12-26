package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppSettings
import com.example.data.model.DamageType
import com.example.data.model.DashboardSummary
import com.example.data.model.RepairStatus
import com.example.data.model.ReportWithUpdates
import com.example.data.model.RoadReportEntity
import com.example.data.model.SyncStatus
import com.example.data.model.UrgencyLevel
import com.example.data.repository.RoadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class RoadViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: RoadRepository = RoadRepository(application)
) : AndroidViewModel(application) {

    val allReports: StateFlow<List<RoadReportEntity>> = repository.allReports
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    val dashboardSummary: StateFlow<DashboardSummary> = allReports.map { list ->
        val pending = list.count { it.statusEnum == RepairStatus.PENDING }
        val inspecting = list.count { it.statusEnum == RepairStatus.INSPECTING }
        val inProgress = list.count { it.statusEnum == RepairStatus.IN_PROGRESS }
        val completed = list.count { it.statusEnum == RepairStatus.COMPLETED }
        val cancelled = list.count { it.statusEnum == RepairStatus.CANCELLED }
        val criticalOpen = list.count {
            it.urgencyEnum == UrgencyLevel.CRITICAL &&
                it.statusEnum != RepairStatus.COMPLETED &&
                it.statusEnum != RepairStatus.CANCELLED
        }
        val synced = list.count { it.syncStatusEnum == SyncStatus.SYNCED }
        val unsynced = list.size - synced
        val categories = list
            .groupingBy { it.damageTypeEnum }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
        val activeTotal = (list.size - cancelled).coerceAtLeast(1)
        DashboardSummary(
            totalCount = list.size,
            pendingCount = pending,
            inspectingCount = inspecting,
            inProgressCount = inProgress,
            completedCount = completed,
            cancelledCount = cancelled,
            criticalOpenCount = criticalOpen,
            syncedCount = synced,
            unsyncedCount = unsynced,
            categoryCounts = categories,
            completionRate = if (list.isEmpty() || list.size == cancelled) 0f else completed.toFloat() / activeTotal
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardSummary()
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow<RepairStatus?>(null)
    val selectedStatusFilter: StateFlow<RepairStatus?> = _selectedStatusFilter.asStateFlow()

    private val _selectedUrgencyOnly = MutableStateFlow(false)
    val selectedUrgencyOnly: StateFlow<Boolean> = _selectedUrgencyOnly.asStateFlow()

    val filteredReports: StateFlow<List<RoadReportEntity>> = combine(
        allReports,
        _searchQuery,
        _selectedStatusFilter,
        _selectedUrgencyOnly
    ) { reports, query, statusFilter, urgentOnly ->
        val q = query.trim().lowercase()
        reports.filter { report ->
            val matchStatus = statusFilter == null || report.statusEnum == statusFilter
            val matchUrgent = !urgentOnly || report.urgencyEnum.sortRank >= UrgencyLevel.HIGH.sortRank
            val matchQuery = q.isEmpty() ||
                report.caseCode.lowercase().contains(q) ||
                report.roadName.lowercase().contains(q) ||
                report.description.lowercase().contains(q) ||
                report.damageTypeEnum.labelTh.lowercase().contains(q) ||
                report.addressText.lowercase().contains(q) ||
                report.reporterName.lowercase().contains(q)
            matchStatus && matchUrgent && matchQuery
        }.sortedWith(
            compareByDescending<RoadReportEntity> {
                if (it.statusEnum == RepairStatus.COMPLETED || it.statusEnum == RepairStatus.CANCELLED) 0 else it.urgencyEnum.sortRank
            }.thenByDescending { it.updatedAt }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    private val _lastConnectionMessage = MutableStateFlow<Pair<Boolean, String>?>(null)
    val lastConnectionMessage: StateFlow<Pair<Boolean, String>?> = _lastConnectionMessage.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: Flow<String> = _snackbarEvents.asSharedFlow()

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setStatusFilter(status: RepairStatus?) {
        _selectedStatusFilter.value = status
    }

    fun toggleUrgentOnly() {
        _selectedUrgencyOnly.value = !_selectedUrgencyOnly.value
    }

    fun observeReportDetail(reportId: Long): Flow<ReportWithUpdates?> =
        repository.observeReportDetail(reportId)

    fun createCameraOutputFile(): File = repository.createCameraOutputFile()

    suspend fun importPickedPhoto(uri: Uri): String? = repository.copyUriToPrivatePhoto(uri)

    fun submitReport(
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
        photoPath: String?,
        onSuccess: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val (saved, syncRes) = repository.createReport(
                damageType = damageType,
                urgency = urgency,
                roadName = roadName,
                description = description,
                reporterName = reporterName,
                reporterPhone = reporterPhone,
                latitude = latitude,
                longitude = longitude,
                gpsAccuracyMeters = gpsAccuracyMeters,
                addressText = addressText,
                photoPath = photoPath
            )
            val msg = when {
                syncRes == null -> "บันทึกเคส ${saved.caseCode} เรียบร้อยแล้ว"
                syncRes.success -> "บันทึกเคส ${saved.caseCode} และซิงก์ Google Sheets แล้ว"
                else -> "บันทึกเคส ${saved.caseCode} ในเครื่องแล้ว (${syncRes.message})"
            }
            _snackbarEvents.emit(msg)
            onSuccess(saved.id)
        }
    }

    fun addProgressUpdate(
        reportId: Long,
        newStatus: RepairStatus,
        note: String,
        actorName: String,
        photoPath: String?
    ) {
        viewModelScope.launch {
            val syncRes = repository.addCaseProgress(
                reportId = reportId,
                newStatus = newStatus,
                note = note,
                actorName = actorName,
                photoPath = photoPath
            )
            val msg = when {
                syncRes == null -> "อัปเดตความคืบหน้าเป็น \"${newStatus.labelTh}\" แล้ว"
                syncRes.success -> "อัปเดตสถานะและซิงก์ขึ้น Google Sheets แล้ว"
                else -> "อัปเดตในเครื่องแล้ว (${syncRes.message})"
            }
            _snackbarEvents.emit(msg)
        }
    }

    fun deleteReport(reportId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteReport(reportId)
            _snackbarEvents.emit("ลบเคสเรียบร้อยแล้ว")
            onDeleted()
        }
    }

    fun syncSingleReport(reportId: Long) {
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.syncSingleReport(reportId)
            _isSyncing.value = false
            _snackbarEvents.emit(res.message)
        }
    }

    fun syncAllUnsynced() {
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.syncAllUnsynced()
            _isSyncing.value = false
            _snackbarEvents.emit(res.message)
        }
    }

    fun saveSheetsSettings(
        appsScriptUrl: String,
        spreadsheetUrl: String,
        autoSync: Boolean,
        inspectorName: String
    ) {
        viewModelScope.launch {
            repository.preferences.saveSheetsConfig(
                appsScriptUrl = appsScriptUrl,
                spreadsheetUrl = spreadsheetUrl,
                autoSync = autoSync,
                inspectorName = inspectorName
            )
            _snackbarEvents.emit("บันทึกการตั้งค่า Google Sheets แล้ว")
        }
    }

    fun saveAppQrUrl(url: String) {
        viewModelScope.launch {
            repository.preferences.saveAppQrUrl(url)
            _snackbarEvents.emit("อัปเดตลิงก์คิวอาโค้ดเรียบร้อยแล้ว")
        }
    }

    fun testSheetsConnection(url: String) {
        viewModelScope.launch {
            _isTestingConnection.value = true
            _lastConnectionMessage.value = null
            val res = repository.testSheetsConnection(url)
            _isTestingConnection.value = false
            _lastConnectionMessage.value = res.success to res.message
            _snackbarEvents.emit(res.message)
        }
    }

    suspend fun exportCsvFile(): File = repository.exportCsvToCache()

    suspend fun buildCsvString(): String = repository.buildCsvString()

    fun emitMessage(message: String) {
        viewModelScope.launch { _snackbarEvents.emit(message) }
    }
}
