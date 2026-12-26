package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.model.DashboardSummary
import com.example.data.model.RepairStatus
import com.example.data.model.RoadReportEntity
import com.example.data.model.UrgencyLevel
import com.example.ui.components.CategoryBreakdownChart
import com.example.ui.components.DrawableAsyncImage
import com.example.ui.components.RepairStatusDonutChart
import com.example.ui.components.RoadCaseCard
import com.example.ui.theme.AmberBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusCompletedColor
import com.example.ui.theme.StatusInProgressColor
import com.example.ui.theme.StatusPendingColor
import com.example.ui.theme.StatusUrgentColor
import com.example.util.Formatters

@Composable
fun DashboardScreen(
    summary: DashboardSummary,
    reports: List<RoadReportEntity>,
    settings: AppSettings,
    isSyncing: Boolean,
    onNavigateToReport: () -> Unit,
    onNavigateToCases: () -> Unit,
    onNavigateToQr: () -> Unit,
    onNavigateToSheets: () -> Unit,
    onSyncAll: () -> Unit,
    onOpenCaseDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val urgentOpenCases = reports
        .filter {
            (it.urgencyEnum == UrgencyLevel.CRITICAL || it.urgencyEnum == UrgencyLevel.HIGH) &&
                it.statusEnum != RepairStatus.COMPLETED &&
                it.statusEnum != RepairStatus.CANCELLED
        }
        .sortedByDescending { it.urgencyEnum.sortRank }
        .take(3)

    val recentCases = reports.sortedByDescending { it.updatedAt }.take(4)
    val sheetsConfigured = settings.appsScriptUrl.startsWith("https://")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(206.dp)
                    ) {
                        DrawableAsyncImage(
                            resId = R.drawable.img_road_hero,
                            contentDescription = "ภาพพื้นหลังถนน",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xE8082C3A),
                                            Color(0xB80E4D64),
                                            Color(0x380E4D64)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = AmberBright.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(AmberBright)
                                            )
                                            Text(
                                                text = "แดชบอร์ดเรียลไทม์",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "ระบบตรวจสอบถนนชำรุด",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "ถ่ายภาพ • ระบุ GPS อัตโนมัติ • ติดตามการซ่อม",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }

                                Surface(
                                    onClick = onNavigateToQr,
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.testTag("dashboard_qr_shortcut")
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.QrCode2,
                                            contentDescription = "คิวอาโค้ดเข้าสู่แอพ",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = onNavigateToReport,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberBright,
                                        contentColor = Color(0xFF0F172A)
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("dashboard_report_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddAPhoto,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("แจ้งซ่อมทันที", fontWeight = FontWeight.Bold)
                                }

                                Surface(
                                    onClick = onNavigateToSheets,
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.18f),
                                    modifier = Modifier.testTag("dashboard_sheets_chip")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (sheetsConfigured) Icons.Filled.CloudDone else Icons.Filled.TableChart,
                                            contentDescription = null,
                                            tint = if (sheetsConfigured) Color(0xFF6EE7B7) else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (sheetsConfigured) "Sheets พร้อม" else "ต่อ Sheets",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // KPI Grid (2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiStatCard(
                            title = "เคสทั้งหมด",
                            value = "${summary.totalCount}",
                            subtitle = if (summary.criticalOpenCount > 0) "วิกฤต ${summary.criticalOpenCount} เคส" else "บันทึกในเครื่อง",
                            icon = Icons.Filled.TableChart,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiStatCard(
                            title = "รอตรวจสอบ",
                            value = "${summary.pendingCount + summary.inspectingCount}",
                            subtitle = "ตรวจสอบอยู่ ${summary.inspectingCount}",
                            icon = Icons.Filled.HourglassTop,
                            accentColor = StatusPendingColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiStatCard(
                            title = "กำลังซ่อมแซม",
                            value = "${summary.inProgressCount}",
                            subtitle = "ดำเนินงานภาคสนาม",
                            icon = Icons.Filled.Build,
                            accentColor = StatusInProgressColor,
                            modifier = Modifier.weight(1f)
                        )
                        KpiStatCard(
                            title = "ซ่อมเสร็จสิ้น",
                            value = "${summary.completedCount}",
                            subtitle = "สำเร็จ ${(summary.completionRate * 100).toInt()}%",
                            icon = Icons.Filled.CheckCircle,
                            accentColor = StatusCompletedColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Google Sheets Live Sync Banner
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (sheetsConfigured) Color(0xFFD1FAE5)
                                        else MaterialTheme.colorScheme.secondaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudSync,
                                    contentDescription = null,
                                    tint = if (sheetsConfigured) StatusCompletedColor else MaterialTheme.colorScheme.secondary
                                )
                            }
                            Column {
                                Text(
                                    text = if (sheetsConfigured) "ซิงก์ข้อมูลกับ Google Sheets" else "เชื่อมต่อ Google Sheets เพื่อสำรองข้อมูล",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (sheetsConfigured) {
                                        val last = if (settings.lastSyncedAtMillis > 0) {
                                            Formatters.formatDateTimeShort(settings.lastSyncedAtMillis)
                                        } else "ยังไม่เคยซิงก์"
                                        "ซิงก์แล้ว ${summary.syncedCount}/${summary.totalCount} • ล่าสุด $last"
                                    } else {
                                        "บันทึกในเครื่องอัตโนมัติ หรือส่งออกไฟล์ CSV ได้ทันที"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (sheetsConfigured) {
                            OutlinedButton(
                                onClick = onSyncAll,
                                enabled = !isSyncing,
                                modifier = Modifier.testTag("dashboard_sync_button")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text("ซิงก์")
                                }
                            }
                        } else {
                            TextButton(
                                onClick = onNavigateToSheets,
                                modifier = Modifier.testTag("dashboard_setup_sheets_button")
                            ) {
                                Text("ตั้งค่า")
                            }
                        }
                    }
                }
            }

            // Donut Status Chart Card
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
                        Text(
                            text = "สัดส่วนสถานะการซ่อมแซม",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        RepairStatusDonutChart(summary = summary)
                    }
                }
            }

            // Category Bar Chart
            if (summary.categoryCounts.isNotEmpty()) {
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
                            Text(
                                text = "ประเภทความชำรุดที่พบบ่อย",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            CategoryBreakdownChart(categories = summary.categoryCounts)
                        }
                    }
                }
            }

            // Urgent Cases Alert
            if (urgentOpenCases.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = StatusUrgentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "เคสเร่งด่วนที่ต้องดำเนินการ",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                items(urgentOpenCases, key = { "urgent_${it.id}" }) { report ->
                    RoadCaseCard(
                        report = report,
                        onClick = { onOpenCaseDetail(report.id) }
                    )
                }
            }

            // Recent Cases OR Empty State
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "รายการล่าสุด",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (reports.isNotEmpty()) {
                        TextButton(
                            onClick = onNavigateToCases,
                            modifier = Modifier.testTag("dashboard_view_all_cases")
                        ) {
                            Text("ดูทั้งหมด")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (recentCases.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DrawableAsyncImage(
                                resId = R.drawable.img_empty_road,
                                contentDescription = "ยังไม่มีรายการแจ้งซ่อมถนน",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(
                                text = "ยังไม่มีเคสแจ้งซ่อมถนน",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "เริ่มต้นด้วยการถ่ายภาพจุดที่ชำรุด แอพจะระบุพิกัด GPS อัตโนมัติและแสดงสถานะบนแดชบอร์ดทันที",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onNavigateToReport,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("empty_state_report_button")
                            ) {
                                Icon(Icons.Filled.AddAPhoto, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ถ่ายภาพและแจ้งซ่อมเคสแรก")
                            }
                        }
                    }
                }
            } else {
                items(recentCases, key = { "recent_${it.id}" }) { report ->
                    RoadCaseCard(
                        report = report,
                        onClick = { onOpenCaseDetail(report.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
            shape = RoundedCornerShape(18.dp)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
        }
    }
}
