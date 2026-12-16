package com.smartsave.contacts.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.CaptureStats
import com.smartsave.contacts.ui.components.EmptyState
import com.smartsave.contacts.ui.components.HeroCard
import com.smartsave.contacts.ui.components.MetricTile
import com.smartsave.contacts.ui.components.ProportionBar
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.theme.SmartTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    onBack: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val loaded by viewModel.stats.collectAsState()

    SmartScreen(
        title = stringResource(R.string.stats_title),
        subtitle = stringResource(R.string.stats_header_subtitle),
        onBack = onBack,
    ) {
        val stats = loaded ?: return@SmartScreen
        if (stats.total == 0) {
            EmptyState(
                icon = Icons.Outlined.BarChart,
                title = stringResource(R.string.stats_empty_title),
                message = stringResource(R.string.stats_empty),
            )
            return@SmartScreen
        }

        val brand = SmartTheme.brand
        val rate = stats.saved * 100 / stats.total
        HeroCard {
            Text(stringResource(R.string.stats_save_rate), style = MaterialTheme.typography.labelLarge, color = brand.onHeroMuted)
            Text("$rate%", style = MaterialTheme.typography.displaySmall, color = brand.gold, fontWeight = FontWeight.Bold)
            ProportionBar(fraction = rate / 100f, color = brand.gold)
            Text(
                stringResource(R.string.stats_save_rate_desc, stats.saved, stats.total),
                style = MaterialTheme.typography.bodyMedium,
                color = brand.onHero,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile(stats.total.toString(), stringResource(R.string.stats_total), Modifier.weight(1f), icon = Icons.Outlined.Inbox)
            MetricTile(
                stats.saved.toString(),
                stringResource(R.string.stats_saved),
                Modifier.weight(1f),
                icon = Icons.Outlined.CheckCircle,
                accent = brand.success,
            )
            MetricTile(
                stats.pending.toString(),
                stringResource(R.string.stats_pending),
                Modifier.weight(1f),
                icon = Icons.Outlined.HourglassTop,
                accent = brand.warning,
            )
        }

        SectionLabel(stringResource(R.string.stats_last7))
        SoftCard {
            Text(
                stringResource(R.string.stats_week_total, stats.last7Days.sumOf { it.count }),
                style = MaterialTheme.typography.titleMedium,
            )
            WeekBars(stats.last7Days)
        }

        SectionLabel(stringResource(R.string.stats_by_source))
        SoftCard {
            val max = (stats.bySource.values.maxOrNull() ?: 1).coerceAtLeast(1)
            stats.bySource.entries.sortedByDescending { it.value }.forEach { (source, count) ->
                ShareRow(sourceName(source), count, count.toFloat() / max, MaterialTheme.colorScheme.primary)
            }
        }

        SectionLabel(stringResource(R.string.stats_by_status))
        SoftCard {
            val max = (stats.byStatus.values.maxOrNull() ?: 1).coerceAtLeast(1)
            stats.byStatus.entries.sortedByDescending { it.value }.forEach { (status, count) ->
                ShareRow(statusName(status), count, count.toFloat() / max, statusColor(status))
            }
        }
    }
}

@Composable
private fun WeekBars(days: List<CaptureStats.DayCount>) {
    val max = (days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val format = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val lastIndex = days.lastIndex
    Row(
        modifier = Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEachIndexed { index, day ->
            val isToday = index == lastIndex
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
            ) {
                Text(
                    day.count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (day.count == 0) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height((90f * day.count / max).dp.coerceAtLeast(4.dp))
                            .background(
                                if (isToday) SmartTheme.brand.goldBrush else SmartTheme.brand.ctaBrush,
                                RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp),
                            ),
                )
                Text(
                    format.format(Date(day.dayStartMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    color = if (isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun ShareRow(
    label: String,
    count: Int,
    fraction: Float,
    color: Color,
) {
    Column(modifier = Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(count.toString(), style = MaterialTheme.typography.labelLarge)
        }
        ProportionBar(fraction = fraction, color = color)
    }
}

@Composable
private fun statusColor(status: CandidateStatus): Color =
    when (status) {
        CandidateStatus.PENDING -> SmartTheme.brand.warning
        CandidateStatus.SAVED -> SmartTheme.brand.success
        CandidateStatus.DISMISSED -> MaterialTheme.colorScheme.outline
        CandidateStatus.EXPORTED -> SmartTheme.brand.info
    }

@Composable
private fun sourceName(source: CaptureSource): String =
    stringResource(
        when (source) {
            CaptureSource.MANUAL_PASTE -> R.string.source_manual_paste
            CaptureSource.SHARE_INTENT -> R.string.source_share_intent
            CaptureSource.OCR_IMAGE -> R.string.source_ocr_image
            CaptureSource.CALL_LOG -> R.string.source_call_log
            CaptureSource.NOTIFICATION -> R.string.source_notification
            CaptureSource.ACCESSIBILITY -> R.string.source_accessibility
            CaptureSource.CHROME_EXTENSION -> R.string.source_chrome_extension
        },
    )

@Composable
private fun statusName(status: CandidateStatus): String =
    stringResource(
        when (status) {
            CandidateStatus.PENDING -> R.string.stats_status_pending
            CandidateStatus.SAVED -> R.string.stats_status_saved
            CandidateStatus.DISMISSED -> R.string.stats_status_dismissed
            CandidateStatus.EXPORTED -> R.string.stats_status_exported
        },
    )
