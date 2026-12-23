package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PaymentReceiptEntity
import com.example.data.ReceiptStatus
import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.util.FormatUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyReceiptBucket(
    val dayStartMs: Long,
    val dayLabel: String,
    val pendingCount: Int,
    val approvedCount: Int,
    val rejectedCount: Int,
    val confirmedDtAmount: Long,
)

data class ReceiptDashboardSummary(
    val pendingCount: Int,
    val approvedCount: Int,
    val rejectedCount: Int,
    val totalConfirmedDt: Long,
    val dailyBuckets: List<DailyReceiptBucket>,
)

object ReceiptAnalyticsHelper {

    fun summarize(
        receipts: List<PaymentReceiptEntity>,
        referenceNowMs: Long = System.currentTimeMillis(),
        daysWindow: Int = 7,
        locale: Locale = AppLanguage.localeFor(AppI18n.currentLanguage),
    ): ReceiptDashboardSummary {
        val pendingCount = receipts.count { it.status == ReceiptStatus.PENDING }
        val approvedReceipts = receipts.filter { it.status == ReceiptStatus.APPROVED }
        val approvedCount = approvedReceipts.size
        val rejectedCount = receipts.count { it.status == ReceiptStatus.REJECTED }
        val totalConfirmedDt = approvedReceipts.sumOf { it.amountKz.coerceAtLeast(0L) }

        val cal = Calendar.getInstance().apply {
            timeInMillis = referenceNowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val dayMs = 24L * 60L * 60L * 1000L
        val fmt = SimpleDateFormat("dd/MM", locale)

        val windowCount = daysWindow.coerceAtLeast(1)
        val firstDayStart = todayStart - ((windowCount - 1).toLong() * dayMs)

        val buckets = (0 until windowCount).map { offset ->
            val start = firstDayStart + (offset.toLong() * dayMs)
            val end = start + dayMs
            val dayReceipts = receipts.filter { r ->
                val ts = r.reviewedAt?.takeIf { r.status != ReceiptStatus.PENDING } ?: r.createdAt
                ts in start until end
            }
            DailyReceiptBucket(
                dayStartMs = start,
                dayLabel = fmt.format(Date(start)),
                pendingCount = dayReceipts.count { it.status == ReceiptStatus.PENDING },
                approvedCount = dayReceipts.count { it.status == ReceiptStatus.APPROVED },
                rejectedCount = dayReceipts.count { it.status == ReceiptStatus.REJECTED },
                confirmedDtAmount = dayReceipts
                    .filter { it.status == ReceiptStatus.APPROVED }
                    .sumOf { it.amountKz.coerceAtLeast(0L) },
            )
        }

        return ReceiptDashboardSummary(
            pendingCount = pendingCount,
            approvedCount = approvedCount,
            rejectedCount = rejectedCount,
            totalConfirmedDt = totalConfirmedDt,
            dailyBuckets = buckets,
        )
    }
}

private val PendingColor = Color(0xFFD98218)
private val ApprovedColor = Color(0xFF2E7D32)
private val RejectedColor = Color(0xFFC62828)

@Composable
fun AdminReceiptsDashboard(
    receipts: List<PaymentReceiptEntity>,
    modifier: Modifier = Modifier,
) {
    val currentLanguage = LocalAppLanguage.current
    val summary = remember(receipts, currentLanguage) {
        ReceiptAnalyticsHelper.summarize(receipts, locale = AppLanguage.localeFor(currentLanguage))
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .testTag("admin_receipts_dashboard"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = tr("Dashboard Financeiro & Carregamentos"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            // Financial KPI Banner: Total Confirmed Value
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = ApprovedColor.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Valor Total Entrado (Confirmados)"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ApprovedColor,
                        )
                        Text(
                            text = FormatUtils.formatDt(summary.totalConfirmedDt),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ApprovedColor,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ApprovedColor.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = if (summary.approvedCount == 1) {
                                trFormat("%d confirmado", summary.approvedCount)
                            } else {
                                trFormat("%d confirmados", summary.approvedCount)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ApprovedColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            // Status Totals Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DashboardStatusPill(
                    label = tr("Pendentes"),
                    count = summary.pendingCount,
                    color = PendingColor,
                    modifier = Modifier.weight(1f),
                )
                DashboardStatusPill(
                    label = tr("Confirmados"),
                    count = summary.approvedCount,
                    color = ApprovedColor,
                    modifier = Modifier.weight(1f),
                )
                DashboardStatusPill(
                    label = tr("Rejeitados"),
                    count = summary.rejectedCount,
                    color = RejectedColor,
                    modifier = Modifier.weight(1f),
                )
            }

            // Chart 1: Volume of Pendentes, Confirmados & Rejeitados over last 7 days
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = tr("Volume de Comprovativos (Últimos 7 dias)"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                ReceiptVolumeBarChart(
                    buckets = summary.dailyBuckets,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .testTag("admin_volume_chart"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    summary.dailyBuckets.forEach { bucket ->
                        Text(
                            text = bucket.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ChartLegendDot(label = tr("Pendentes"), color = PendingColor)
                    ChartLegendDot(label = tr("Confirmados"), color = ApprovedColor)
                    ChartLegendDot(label = tr("Rejeitados"), color = RejectedColor)
                }
            }

            // Chart 2: Confirmed DT Revenue Inflow Over Time
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                        contentDescription = null,
                        tint = ApprovedColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = tr("Valor Confirmado por Dia (DT / Kz)"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
                ConfirmedValueTrendChart(
                    buckets = summary.dailyBuckets,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .testTag("admin_revenue_chart"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    summary.dailyBuckets.forEach { bucket ->
                        Text(
                            text = if (bucket.confirmedDtAmount > 0L) "${bucket.confirmedDtAmount}" else "0",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bucket.confirmedDtAmount > 0L) ApprovedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatusPill(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = color.copy(alpha = 0.10f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChartLegendDot(
    label: String,
    color: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReceiptVolumeBarChart(
    buckets: List<DailyReceiptBucket>,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val maxCount = remember(buckets) {
        buckets.maxOfOrNull { maxOf(it.pendingCount, it.approvedCount, it.rejectedCount) }?.coerceAtLeast(1) ?: 1
    }

    Canvas(modifier = modifier) {
        if (buckets.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val topPad = 8.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val chartH = (h - topPad - bottomPad).coerceAtLeast(10f)

        // Horizontal grid lines
        for (step in 0..3) {
            val y = topPad + (chartH * step / 3f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val groupWidth = w / buckets.size.toFloat()
        val barWidth = (groupWidth * 0.22f).coerceIn(4.dp.toPx(), 16.dp.toPx())
        val gap = (barWidth * 0.25f).coerceAtLeast(1.5.dp.toPx())
        val totalGroupBarsWidth = (barWidth * 3f) + (gap * 2f)

        buckets.forEachIndexed { idx, bucket ->
            val groupStart = (idx * groupWidth) + ((groupWidth - totalGroupBarsWidth) / 2f)
            val countsAndColors = listOf(
                bucket.pendingCount to PendingColor,
                bucket.approvedCount to ApprovedColor,
                bucket.rejectedCount to RejectedColor,
            )
            countsAndColors.forEachIndexed { barIdx, (cnt, barColor) ->
                val x = groupStart + (barIdx * (barWidth + gap))
                val fraction = cnt.toFloat() / maxCount.toFloat()
                val barH = if (cnt > 0) (chartH * fraction).coerceAtLeast(4.dp.toPx()) else 2.dp.toPx()
                val y = topPad + chartH - barH
                drawRoundRect(
                    color = if (cnt > 0) barColor else barColor.copy(alpha = 0.18f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun ConfirmedValueTrendChart(
    buckets: List<DailyReceiptBucket>,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val maxDt = remember(buckets) {
        buckets.maxOfOrNull { it.confirmedDtAmount }?.coerceAtLeast(100L) ?: 100L
    }

    Canvas(modifier = modifier) {
        if (buckets.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val topPad = 10.dp.toPx()
        val bottomPad = 8.dp.toPx()
        val chartH = (h - topPad - bottomPad).coerceAtLeast(10f)

        for (step in 0..2) {
            val y = topPad + (chartH * step / 2f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val slotW = w / buckets.size.toFloat()
        val barW = (slotW * 0.42f).coerceIn(8.dp.toPx(), 24.dp.toPx())
        val linePath = Path()
        val points = mutableListOf<Offset>()

        buckets.forEachIndexed { idx, bucket ->
            val cx = (idx * slotW) + (slotW / 2f)
            val ratio = (bucket.confirmedDtAmount.toFloat() / maxDt.toFloat()).coerceIn(0f, 1f)
            val barH = if (bucket.confirmedDtAmount > 0L) (chartH * ratio).coerceAtLeast(4.dp.toPx()) else 0f
            val yTop = topPad + chartH - (chartH * ratio)

            if (barH > 0f) {
                drawRoundRect(
                    color = ApprovedColor.copy(alpha = 0.22f),
                    topLeft = Offset(cx - (barW / 2f), topPad + chartH - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            }

            val pt = Offset(cx, yTop)
            points.add(pt)
            if (idx == 0) linePath.moveTo(pt.x, pt.y) else linePath.lineTo(pt.x, pt.y)
        }

        drawPath(
            path = linePath,
            color = ApprovedColor,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )

        points.forEachIndexed { idx, pt ->
            val hasValue = buckets[idx].confirmedDtAmount > 0L
            drawCircle(
                color = if (hasValue) ApprovedColor else gridColor,
                radius = if (hasValue) 4.dp.toPx() else 2.5.dp.toPx(),
                center = pt,
            )
        }
    }
}
