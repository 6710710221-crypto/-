package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DamageType
import com.example.data.model.DashboardSummary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusCompletedColor
import com.example.ui.theme.StatusInProgressColor
import com.example.ui.theme.StatusInspectingColor
import com.example.ui.theme.StatusPendingColor

@Composable
fun RepairStatusDonutChart(
    summary: DashboardSummary,
    modifier: Modifier = Modifier
) {
    val activeTotal = (summary.pendingCount + summary.inspectingCount + summary.inProgressCount + summary.completedCount)
        .coerceAtLeast(0)
    val animatedRate by animateFloatAsState(
        targetValue = summary.completionRate,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "completionRate"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val segments = listOf(
        Triple("ซ่อมเสร็จสิ้น", summary.completedCount, StatusCompletedColor),
        Triple("กำลังซ่อมแซม", summary.inProgressCount, StatusInProgressColor),
        Triple("กำลังตรวจสอบ", summary.inspectingCount, StatusInspectingColor),
        Triple("รอตรวจสอบ", summary.pendingCount, StatusPendingColor)
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier.size(136.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(136.dp)) {
                val strokeWidth = 18.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                if (activeTotal > 0) {
                    var startAngle = -90f
                    segments.forEach { (_, count, color) ->
                        if (count > 0) {
                            val sweep = (count.toFloat() / activeTotal) * 360f
                            val gap = if (segments.count { it.second > 0 } > 1) 3f else 0f
                            drawArc(
                                color = color,
                                startAngle = startAngle + gap / 2f,
                                sweepAngle = (sweep - gap).coerceAtLeast(2f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${(animatedRate * 100).toInt()}%",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "ซ่อมเสร็จแล้ว",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            segments.forEach { (label, count, color) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownChart(
    categories: List<Pair<DamageType, Int>>,
    modifier: Modifier = Modifier
) {
    val maxCount = (categories.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val barPalette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        StatusInProgressColor,
        StatusInspectingColor,
        StatusCompletedColor
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        categories.take(5).forEachIndexed { idx, (type, count) ->
            val targetFraction = count.toFloat() / maxCount
            val animFraction by animateFloatAsState(
                targetValue = targetFraction,
                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                label = "bar_$idx"
            )
            val color: Color = barPalette[idx % barPalette.size]
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = type.labelTh,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$count เคส",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animFraction.coerceIn(0.03f, 1f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(color)
                    )
                }
            }
        }
    }
}
