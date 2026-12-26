package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.model.DashboardSummary
import com.example.data.sync.GoogleSheetsSyncService
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusCompletedColor
import com.example.ui.theme.StatusUrgentColor
import com.example.util.Formatters
import com.example.util.QrCodeGenerator
import kotlinx.coroutines.launch
import java.io.File

private enum class QrTargetMode(val labelTh: String) {
    APP_ACCESS("เข้าสู่แอพ"),
    GOOGLE_SHEETS("ลิงก์ชีต"),
    QUICK_REPORT("แจ้งซ่อมด่วน")
}

@Composable
fun QrAndSheetsScreen(
    initialTab: Int,
    settings: AppSettings,
    summary: DashboardSummary,
    isSyncing: Boolean,
    isTestingConnection: Boolean,
    lastConnectionMessage: Pair<Boolean, String>?,
    onSaveQrUrl: (String) -> Unit,
    onSaveSheetsSettings: (appsScriptUrl: String, spreadsheetUrl: String, autoSync: Boolean, inspectorName: String) -> Unit,
    onTestConnection: (String) -> Unit,
    onSyncAll: () -> Unit,
    onExportCsvFile: suspend () -> File,
    onBuildCsvString: suspend () -> String,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "คิวอาโค้ด & Google Sheets",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "แชร์ QR Code เข้าแอพ และจัดเก็บข้อมูลลง Google Sheets",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("QR Code เข้าแอพ") },
                    icon = { Icon(Icons.Filled.QrCode2, contentDescription = null) },
                    modifier = Modifier.testTag("tab_qr_code")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Google Sheets") },
                    icon = { Icon(Icons.Filled.TableChart, contentDescription = null) },
                    modifier = Modifier.testTag("tab_google_sheets")
                )
            }

            if (selectedTab == 0) {
                QrCodeTabContent(
                    settings = settings,
                    onSaveQrUrl = onSaveQrUrl,
                    onShowMessage = onShowMessage
                )
            } else {
                GoogleSheetsTabContent(
                    settings = settings,
                    summary = summary,
                    isSyncing = isSyncing,
                    isTestingConnection = isTestingConnection,
                    lastConnectionMessage = lastConnectionMessage,
                    onSaveSheetsSettings = onSaveSheetsSettings,
                    onTestConnection = onTestConnection,
                    onSyncAll = onSyncAll,
                    onExportCsvFile = onExportCsvFile,
                    onBuildCsvString = onBuildCsvString,
                    onShowMessage = onShowMessage
                )
            }
        }
    }
}

@Composable
private fun QrCodeTabContent(
    settings: AppSettings,
    onSaveQrUrl: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by rememberSaveable { mutableStateOf(QrTargetMode.APP_ACCESS) }
    var editableAppUrl by rememberSaveable(settings.appQrUrl) { mutableStateOf(settings.appQrUrl) }

    val qrTargetValue = when (mode) {
        QrTargetMode.APP_ACCESS -> editableAppUrl.trim().ifBlank { settings.appQrUrl }
        QrTargetMode.GOOGLE_SHEETS -> settings.spreadsheetUrl.trim().ifBlank { editableAppUrl.trim() }
        QrTargetMode.QUICK_REPORT -> "roadinspect://report"
    }

    val qrBitmap = remember(qrTargetValue) {
        QrCodeGenerator.encodeToBitmap(
            content = qrTargetValue,
            sizePx = 800,
            foregroundColor = android.graphics.Color.parseColor("#0E4D64"),
            backgroundColor = android.graphics.Color.WHITE
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QrTargetMode.entries.forEach { target ->
                    FilterChip(
                        selected = mode == target,
                        onClick = { mode = target },
                        label = { Text(target.labelTh) },
                        modifier = Modifier.testTag("qr_mode_${target.name.lowercase()}")
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = when (mode) {
                            QrTargetMode.APP_ACCESS -> "สแกนเพื่อเข้าสู่แอพตรวจถนน"
                            QrTargetMode.GOOGLE_SHEETS -> "สแกนเพื่อเปิดตาราง Google Sheets"
                            QrTargetMode.QUICK_REPORT -> "สแกนเพื่อเปิดหน้าแจ้งซ่อมด่วน"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    if (mode == QrTargetMode.GOOGLE_SHEETS && settings.spreadsheetUrl.isBlank()) {
                        Text(
                            text = "ยังไม่ได้ใส่ลิงก์ Google Sheets — ตอนนี้แสดงลิงก์เข้าแอพแทน สามารถไปตั้งค่าได้ที่แท็บ Google Sheets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 2.dp,
                        modifier = Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(20.dp)
                        )
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "คิวอาโค้ด $qrTargetValue",
                                modifier = Modifier
                                    .size(248.dp)
                                    .padding(12.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(248.dp)
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "ข้อความยาวเกินไปสำหรับการสร้าง QR Code (แนะนำไม่เกิน 200 ตัวอักษร)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = qrTargetValue,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (qrBitmap != null) {
                                    val saved = Formatters.saveBitmapToGallery(
                                        context,
                                        qrBitmap,
                                        "roadinspect_qr_${System.currentTimeMillis()}"
                                    )
                                    onShowMessage(
                                        if (saved) "บันทึกรูป QR Code ลงแกลเลอรีแล้ว"
                                        else "ไม่สามารถบันทึกรูปได้"
                                    )
                                }
                            },
                            enabled = qrBitmap != null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_qr_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("บันทึกรูป")
                        }

                        OutlinedButton(
                            onClick = {
                                if (qrBitmap != null) {
                                    Formatters.shareQrBitmap(
                                        context = context,
                                        bitmap = qrBitmap,
                                        filename = "roadinspect_app_qr",
                                        title = "แชร์ QR Code แอพตรวจถนน",
                                        text = "สแกนเพื่อเข้าสู่ระบบตรวจสอบถนนชำรุด\n$qrTargetValue"
                                    )
                                }
                            },
                            enabled = qrBitmap != null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_qr_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("แชร์")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                Formatters.copyToClipboard(context, "ลิงก์แอพตรวจถนน", qrTargetValue)
                                onShowMessage("คัดลอกลิงก์แล้ว")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("คัดลอกลิงก์")
                        }
                        if (qrTargetValue.startsWith("https://")) {
                            OutlinedButton(
                                onClick = { Formatters.openUrl(context, qrTargetValue) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("เปิดลิงก์")
                            }
                        }
                    }
                }
            }
        }

        if (mode == QrTargetMode.APP_ACCESS) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("ปรับแต่งลิงก์เข้าสู่แอพ", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = editableAppUrl,
                            onValueChange = { editableAppUrl = it },
                            label = { Text("URL ของแอพ") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_qr_url_input")
                        )
                        Button(
                            onClick = { onSaveQrUrl(editableAppUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("save_qr_url_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("บันทึกลิงก์ QR")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleSheetsTabContent(
    settings: AppSettings,
    summary: DashboardSummary,
    isSyncing: Boolean,
    isTestingConnection: Boolean,
    lastConnectionMessage: Pair<Boolean, String>?,
    onSaveSheetsSettings: (String, String, Boolean, String) -> Unit,
    onTestConnection: (String) -> Unit,
    onSyncAll: () -> Unit,
    onExportCsvFile: suspend () -> File,
    onBuildCsvString: suspend () -> String,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var appsScriptUrl by rememberSaveable(settings.appsScriptUrl) { mutableStateOf(settings.appsScriptUrl) }
    var spreadsheetUrl by rememberSaveable(settings.spreadsheetUrl) { mutableStateOf(settings.spreadsheetUrl) }
    var inspectorName by rememberSaveable(settings.defaultInspectorName) { mutableStateOf(settings.defaultInspectorName) }
    var autoSync by rememberSaveable(settings.autoSyncSheets) { mutableStateOf(settings.autoSyncSheets) }
    var showScriptDialog by remember { mutableStateOf(false) }

    // SAF zero-permission CSV save launcher
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = onBuildCsvString()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onShowMessage("บันทึกไฟล์ CSV สำหรับนำเข้า Google Sheets แล้ว")
                }.onFailure {
                    onShowMessage("บันทึกไฟล์ไม่สำเร็จ")
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sync Status Overview Card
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("สถานะการซิงก์ Google Sheets", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "ซิงก์แล้ว ${summary.syncedCount} เคส • รอซิงก์ ${summary.unsyncedCount} เคส",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSyncAll,
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_all_sheets_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ซิงก์ข้อมูลทั้งหมด")
                        }

                        if (settings.spreadsheetUrl.startsWith("https://")) {
                            OutlinedButton(
                                onClick = { Formatters.openUrl(context, settings.spreadsheetUrl) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("เปิดชีต")
                            }
                        }
                    }
                }
            }
        }

        // Apps Script Setup Card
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ตั้งค่าเชื่อมต่อ Google Apps Script", style = MaterialTheme.typography.titleMedium)
                        TextButton(
                            onClick = { showScriptDialog = true },
                            modifier = Modifier.testTag("show_apps_script_button")
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ดูโค้ด")
                        }
                    }

                    Text(
                        text = "สร้างไฟล์ Google Sheets -> เมนู ส่วนขยาย (Extensions) -> Apps Script -> วางโค้ด -> Deploy เป็น Web App (เลือกสิทธิ์ Anyone) แล้วนำ URL มาวางด้านล่าง",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = appsScriptUrl,
                        onValueChange = { appsScriptUrl = it },
                        label = { Text("Apps Script Web App URL (https://script.google.com/...)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_script_url_input")
                    )

                    OutlinedTextField(
                        value = spreadsheetUrl,
                        onValueChange = { spreadsheetUrl = it },
                        label = { Text("ลิงก์หน้าตาราง Google Sheets (สำหรับเปิดดู/สร้าง QR)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spreadsheet_url_input")
                    )

                    OutlinedTextField(
                        value = inspectorName,
                        onValueChange = { inspectorName = it },
                        label = { Text("ชื่อผู้ตรวจสอบเริ่มต้น") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ซิงก์อัตโนมัติ", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "ส่งข้อมูลไป Google Sheets ทุกครั้งที่แจ้งซ่อมหรืออัปเดตเคส",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoSync,
                            onCheckedChange = { autoSync = it },
                            modifier = Modifier.testTag("auto_sync_switch")
                        )
                    }

                    if (lastConnectionMessage != null) {
                        val (ok, msg) = lastConnectionMessage
                        Surface(
                            color = if (ok) Color(0xFFD1FAE5) else Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (ok) StatusCompletedColor else StatusUrgentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ok) Color(0xFF065F46) else Color(0xFF991B1B)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onTestConnection(appsScriptUrl) },
                            enabled = !isTestingConnection && appsScriptUrl.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_sheets_connection_button")
                        ) {
                            if (isTestingConnection) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Text("ทดสอบเชื่อมต่อ")
                            }
                        }
                        Button(
                            onClick = {
                                onSaveSheetsSettings(appsScriptUrl, spreadsheetUrl, autoSync, inspectorName)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_sheets_settings_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("บันทึก")
                        }
                    }
                }
            }
        }

        // CSV Export Card (Instant Google Sheets Import)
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
                    Text("ส่งออกไฟล์ CSV (รองรับภาษาไทย)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "สามารถนำเข้า Google Sheets หรือเปิดด้วย Excel ได้ทันที ข้อมูลภาษาไทยไม่เพี้ยน (UTF-8 BOM)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val file = onExportCsvFile()
                                    Formatters.shareFile(
                                        context,
                                        file,
                                        "text/csv",
                                        "ส่งออกข้อมูลตรวจสอบถนนไปยัง Google Sheets"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_csv_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("แชร์ CSV")
                        }
                        Button(
                            onClick = {
                                createCsvLauncher.launch("road_reports_${System.currentTimeMillis()}.csv")
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_csv_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("บันทึก CSV")
                        }
                    }
                }
            }
        }
    }

    if (showScriptDialog) {
        AlertDialog(
            onDismissRequest = { showScriptDialog = false },
            title = { Text("โค้ด Google Apps Script พร้อมใช้งาน") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "คัดลอกโค้ดนี้ไปวางใน Extensions -> Apps Script ของไฟล์ Google Sheets จากนั้นกด Deploy -> New deployment -> Web app (Who has access: Anyone)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        LazyColumn(contentPadding = PaddingValues(10.dp)) {
                            item {
                                Text(
                                    text = GoogleSheetsSyncService.APPS_SCRIPT_TEMPLATE,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        Formatters.copyToClipboard(
                            context,
                            "Google Apps Script",
                            GoogleSheetsSyncService.APPS_SCRIPT_TEMPLATE
                        )
                        onShowMessage("คัดลอกโค้ด Apps Script เรียบร้อยแล้ว")
                        showScriptDialog = false
                    }
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("คัดลอกโค้ด")
                }
            },
            dismissButton = {
                TextButton(onClick = { showScriptDialog = false }) {
                    Text("ปิด")
                }
            }
        )
    }
}
