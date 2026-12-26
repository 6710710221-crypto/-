package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.RepairStatus
import com.example.data.model.RoadReportEntity
import com.example.data.model.SyncStatus
import com.example.data.model.UrgencyLevel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.Formatters
import java.io.File

@Composable
fun StatusBadge(status: RepairStatus, modifier: Modifier = Modifier) {
    val icon: ImageVector = when (status) {
        RepairStatus.PENDING -> Icons.Filled.HourglassTop
        RepairStatus.INSPECTING -> Icons.Filled.Search
        RepairStatus.IN_PROGRESS -> Icons.Filled.Build
        RepairStatus.COMPLETED -> Icons.Filled.CheckCircle
        RepairStatus.CANCELLED -> Icons.Outlined.Cancel
    }
    Surface(
        color = status.bgColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = status.color,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.labelTh,
                style = MaterialTheme.typography.labelSmall,
                color = status.color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun UrgencyPill(urgency: UrgencyLevel, modifier: Modifier = Modifier) {
    Surface(
        color = urgency.bgColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (urgency == UrgencyLevel.CRITICAL || urgency == UrgencyLevel.HIGH) {
                Icon(
                    imageVector = if (urgency == UrgencyLevel.CRITICAL) Icons.Filled.Warning else Icons.Filled.PriorityHigh,
                    contentDescription = null,
                    tint = urgency.color,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = "เร่งด่วน: ${urgency.labelTh}",
                style = MaterialTheme.typography.labelSmall,
                color = urgency.color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SyncBadge(syncStatus: SyncStatus, modifier: Modifier = Modifier) {
    val (icon, tint) = when (syncStatus) {
        SyncStatus.SYNCED -> Icons.Filled.CloudDone to Color(0xFF059669)
        SyncStatus.SYNCING -> Icons.Filled.CloudSync to Color(0xFF2563EB)
        SyncStatus.FAILED -> Icons.Filled.CloudOff to Color(0xFFDC2626)
        SyncStatus.NOT_SYNCED -> Icons.Filled.CloudQueue to Color(0xFF64748B)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = syncStatus.labelTh,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = syncStatus.labelTh,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun WorkflowProgressBar(currentStatus: RepairStatus, modifier: Modifier = Modifier) {
    val steps = RepairStatus.workflowSteps
    val currentStep = currentStatus.stepIndex
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, step ->
                val isDone = currentStep >= index && currentStep != -1
                val isActive = currentStep == index
                val circleColor = when {
                    isDone -> step.color
                    else -> MaterialTheme.colorScheme.outline
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isActive) 28.dp else 22.dp)
                            .clip(CircleShape)
                            .background(if (isDone) circleColor else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = if (isActive) 3.dp else 1.5.dp,
                                color = if (isDone) circleColor.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (step) {
                            RepairStatus.PENDING -> "รับเรื่อง"
                            RepairStatus.INSPECTING -> "ตรวจสอบ"
                            RepairStatus.IN_PROGRESS -> "กำลังซ่อม"
                            RepairStatus.COMPLETED -> "เสร็จสิ้น"
                            RepairStatus.CANCELLED -> "ยกเลิก"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDone) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun RoadCaseCard(
    report: RoadReportEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (!report.photoPath.isNullOrBlank() && File(report.photoPath).exists()) {
                AsyncImage(
                    model = File(report.photoPath),
                    contentDescription = "ภาพถ่าย ${report.roadName}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = report.caseCode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    SyncBadge(report.syncStatusEnum)
                }

                Text(
                    text = report.roadName.ifBlank { report.damageTypeEnum.labelTh },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${report.damageTypeEnum.labelTh} • ${report.description.ifBlank { report.latestNote }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(report.statusEnum)
                    UrgencyPill(report.urgencyEnum)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = if (report.hasGps) {
                                String.format(java.util.Locale.US, "%.4f, %.4f", report.latitude, report.longitude)
                            } else {
                                "ไม่ระบุพิกัด"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = Formatters.formatDateTimeShort(report.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun DrawableAsyncImage(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}
