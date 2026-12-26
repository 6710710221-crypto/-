package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.model.RepairStatus
import com.example.data.model.ReportWithUpdates
import com.example.ui.components.CameraCaptureModal
import com.example.ui.components.StatusBadge
import com.example.ui.components.SyncBadge
import com.example.ui.components.UrgencyPill
import com.example.ui.components.WorkflowProgressBar
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.Formatters
import com.example.util.QrCodeGenerator
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CaseDetailScreen(
    detail: ReportWithUpdates?,
    defaultActorName: String,
    isSyncing: Boolean,
    sheetsConfigured: Boolean,
    createCameraFile: () -> File,
    onImportPickedPhoto: suspend (Uri) -> String?,
    onAddProgress: (RepairStatus, String, String, String?) -> Unit,
    onSyncReport: () -> Unit,
    onDeleteReport: () -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showUpdateSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCaseQrDialog by remember { mutableStateOf(false) }

    val report = detail?.report

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = report?.caseCode ?: "รายละเอียดเคส",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "กลับ")
                    }
                },
                actions = {
                    if (report != null) {
                        IconButton(
                            onClick = { showCaseQrDialog = true },
                            modifier = Modifier.testTag("detail_qr_button")
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = "คิวอาโค้ดเคสนี้")
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("detail_delete_button")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "ลบเคส")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (report != null) {
                FloatingActionButton(
                    onClick = { showUpdateSheet = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("detail_update_progress_fab")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "อัปเดตความคืบหน้า")
                }
            }
        }
    ) { padding ->
        if (report == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val sortedUpdates = remember(detail.updates) {
            detail.updates.sortedByDescending { it.timestamp }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Photo
                if (!report.photoPath.isNullOrBlank() && File(report.photoPath).exists()) {
                    item {
                        AsyncImage(
                            model = File(report.photoPath),
                            contentDescription = "ภาพถ่ายหลักฐาน ${report.roadName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .clip(RoundedCornerShape(22.dp))
                        )
                    }
                }

                // Header Summary Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusBadge(report.statusEnum)
                                UrgencyPill(report.urgencyEnum)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = report.damageTypeEnum.labelTh,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = report.roadName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (report.description.isNotBlank()) {
                                Text(
                                    text = report.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "แจ้งเมื่อ ${Formatters.formatDateTimeThai(report.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                SyncBadge(report.syncStatusEnum)
                            }

                            if (sheetsConfigured) {
                                OutlinedButton(
                                    onClick = onSyncReport,
                                    enabled = !isSyncing,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("detail_sync_sheet_button")
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    } else {
                                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (report.sheetRowNumber != null) {
                                            "อัปเดตข้อมูลไปยัง Google Sheets (แถว ${report.sheetRowNumber})"
                                        } else {
                                            "ส่งเคสนี้ไปยัง Google Sheets"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Step Tracker Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ขั้นตอนการดำเนินการ",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                TextButton(
                                    onClick = { showUpdateSheet = true },
                                    modifier = Modifier.testTag("detail_update_button")
                                ) {
                                    Text("อัปเดตสถานะ")
                                }
                            }
                            WorkflowProgressBar(currentStatus = report.statusEnum)
                        }
                    }
                }

                // GPS Coordinate Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("พิกัดสถานที่ (GPS)", style = MaterialTheme.typography.titleMedium)
                            }

                            Text(
                                text = Formatters.formatCoords(report.latitude, report.longitude),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (report.gpsAccuracyMeters != null) {
                                Text(
                                    text = "ความแม่นยำขณะบันทึก ±${"%.1f".format(report.gpsAccuracyMeters)} เมตร",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (report.addressText.isNotBlank()) {
                                Text(
                                    text = report.addressText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (report.hasGps) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            Formatters.openInGoogleMaps(
                                                context,
                                                report.latitude!!,
                                                report.longitude!!,
                                                "${report.caseCode} ${report.roadName}"
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("detail_open_map_button")
                                    ) {
                                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("เปิด Google Maps")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            Formatters.copyToClipboard(
                                                context,
                                                "พิกัด GPS",
                                                "${report.latitude}, ${report.longitude}"
                                            )
                                            onShowMessage("คัดลอกพิกัด GPS แล้ว")
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("detail_copy_gps_button")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Reporter info (if provided)
                if (report.reporterName.isNotBlank() || report.reporterPhone.isNotBlank()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (report.reporterName.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Text(report.reporterName, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                if (report.reporterPhone.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Text(
                                            report.reporterPhone,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Timeline Log Header
                item {
                    Text(
                        text = "ประวัติความคืบหน้า (${sortedUpdates.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                itemsIndexed(sortedUpdates, key = { _, item -> item.id }) { idx, update ->
                    val statusEnum = update.statusEnum
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(statusEnum.color)
                                    )
                                    Text(
                                        text = statusEnum.labelTh,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = statusEnum.color
                                    )
                                    if (idx == 0) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = "ล่าสุด",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = Formatters.formatDateTimeShort(update.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = update.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (update.actorName.isNotBlank()) {
                                Text(
                                    text = "โดย ${update.actorName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!update.photoPath.isNullOrBlank() && File(update.photoPath).exists()) {
                                AsyncImage(
                                    model = File(update.photoPath),
                                    contentDescription = "ภาพถ่ายความคืบหน้า",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUpdateSheet && report != null) {
        var selectedStatus by remember { mutableStateOf(report.statusEnum) }
        var note by remember { mutableStateOf("") }
        var actor by remember { mutableStateOf(defaultActorName) }
        var updatePhotoPath by remember { mutableStateOf<String?>(null) }
        var openCamera by remember { mutableStateOf(false) }

        val pickLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch { updatePhotoPath = onImportPickedPhoto(uri) }
            }
        }
        val camPermLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) openCamera = true
        }

        if (openCamera) {
            val outFile = remember { createCameraFile() }
            CameraCaptureModal(
                outputFile = outFile,
                onPhotoCaptured = { path ->
                    updatePhotoPath = path
                    openCamera = false
                },
                onPickFromGallery = {
                    pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onDismiss = { openCamera = false }
            )
        }

        ModalBottomSheet(onDismissRequest = { showUpdateSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("อัปเดตความคืบหน้าเคส ${report.caseCode}", style = MaterialTheme.typography.titleLarge)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RepairStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.labelTh) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("บันทึกความคืบหน้า / หมายเหตุช่าง") },
                    placeholder = { Text("เช่น ทีมช่างเข้าซ่อมปะผุยางมะตอยเรียบร้อยแล้ว") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = actor,
                    onValueChange = { actor = it },
                    label = { Text("ผู้บันทึก / ชื่อเจ้าหน้าที่") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!updatePhotoPath.isNullOrBlank() && File(updatePhotoPath!!).exists()) {
                    AsyncImage(
                        model = File(updatePhotoPath!!),
                        contentDescription = "ภาพถ่ายความคืบหน้าที่แนบ",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) openCamera = true
                            else camPermLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ถ่ายภาพซ่อม")
                    }
                    OutlinedButton(
                        onClick = {
                            pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("เลือกรูป")
                    }
                }

                Button(
                    onClick = {
                        onAddProgress(selectedStatus, note, actor, updatePhotoPath)
                        showUpdateSheet = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_progress_update_button")
                ) {
                    Text("บันทึกความคืบหน้า", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDeleteDialog && report != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("ยืนยันการลบเคส") },
            text = { Text("ต้องการลบเคส ${report.caseCode} (${report.roadName}) และประวัติทั้งหมดหรือไม่?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteReport()
                    }
                ) {
                    Text("ลบเคส", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("ยกเลิก")
                }
            }
        )
    }

    if (showCaseQrDialog && report != null) {
        val qrContent = remember(report) {
            if (report.hasGps) {
                Formatters.formatMapsUrl(report.latitude!!, report.longitude!!)
            } else {
                "roadinspect://case/${report.id}"
            }
        }
        val qrBitmap = remember(qrContent) {
            QrCodeGenerator.encodeToBitmap(qrContent, sizePx = 640)
        }
        AlertDialog(
            onDismissRequest = { showCaseQrDialog = false },
            title = { Text("QR Code เคส ${report.caseCode}") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Code สำหรับเคส ${report.caseCode}",
                            modifier = Modifier
                                .size(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(8.dp)
                        )
                    }
                    Text(
                        text = if (report.hasGps) "สแกนเพื่อเปิดตำแหน่งพิกัดบน Google Maps" else "สแกนเพื่อเปิดเคสในแอพตรวจถนน",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = qrContent,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                if (qrBitmap != null) {
                    TextButton(
                        onClick = {
                            Formatters.shareQrBitmap(
                                context = context,
                                bitmap = qrBitmap,
                                filename = "qr_${report.caseCode}",
                                title = "แชร์ QR Code ${report.caseCode}",
                                text = "เคส ${report.caseCode}: ${report.roadName}\n$qrContent"
                            )
                        }
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("แชร์")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCaseQrDialog = false }) {
                    Text("ปิด")
                }
            }
        )
    }
}
