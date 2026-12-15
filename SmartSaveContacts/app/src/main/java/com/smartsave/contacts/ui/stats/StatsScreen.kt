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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.CaptureStats
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    onBack: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val stats by viewModel.stats.collectAsState()

    SmartScreen(title = stringResource(R.string.stats_title), onBack = onBack) {
        if (stats.total == 0) {
            SoftCard { BodyText(stringResource(R.string.stats_empty)) }
            return@SmartScreen
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(stringResource(R.string.stats_total), stats.total, Modifier.weight(1f))
            StatTile(stringResource(R.string.stats_saved), stats.saved, Modifier.weight(1f))
            StatTile(stringResource(R.string.stats_pending), stats.pending, Modifier.weight(1f))
        }

        SectionLabel(stringResource(R.string.stats_last7))
        SoftCard { WeekBars(stats.last7Days) }

        SectionLabel(stringResource(R.string.stats_by_source))
        SoftCard {
            val max = (stats.bySource.values.maxOrNull() ?: 1).coerceAtLeast(1)
            stats.bySource.entries.sortedByDescending { it.value }.forEach { (source, count) ->
                ShareRow(sourceName(source), count, count.toFloat() / max)
            }
        }

        SectionLabel(stringResource(R.string.stats_by_status))
        SoftCard {
            val max = (stats.byStatus.values.maxOrNull() ?: 1).coerceAtLeast(1)
            stats.byStatus.entries.sortedByDescending { it.value }.forEach { (status, count) ->
                ShareRow(statusName(status), count, count.toFloat() / max)
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier = modifier, containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun WeekBars(days: List<CaptureStats.DayCount>) {
    val max = (days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val format = SimpleDateFormat("EEE", Locale.getDefault())
    Row(
        modifier = Modifier.fillMaxWidth().height(140.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEach { day ->
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(day.count.toString(), style = MaterialTheme.typography.labelMedium)
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height((80f * day.count / max).dp.coerceAtLeast(4.dp))
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp)),
                )
                Text(
                    format.format(Date(day.dayStartMillis)),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(count.toString(), style = MaterialTheme.typography.labelLarge)
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(8.dp),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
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
