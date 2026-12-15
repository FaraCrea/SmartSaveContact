package com.smartsave.contacts.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.navigation.Screen
import com.smartsave.contacts.ui.components.IconBadge
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.components.UpdateBanner

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val pending by viewModel.pendingCount.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.home_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        UpdateBanner(
            state = updateState,
            onInstall = viewModel::installUpdate,
            onRetryInstall = viewModel::retryInstall,
            onDismiss = viewModel::dismissUpdate,
        )

        // Flavor-specific: real card in full/accessibilityOnly, nothing in commercial.
        LiveScanHomeCard(onNavigate)

        PendingCard(pending = pending, onReview = { onNavigate(Screen.Review.route) })

        SectionLabel(stringResource(R.string.home_section_capture))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CaptureTile(
                icon = Icons.Filled.ContentPaste,
                label = stringResource(R.string.home_tile_paste),
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(Screen.PasteText.route) },
            )
            CaptureTile(
                icon = Icons.Filled.DocumentScanner,
                label = stringResource(R.string.home_tile_ocr),
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(Screen.Ocr.route) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CaptureTile(
                icon = Icons.AutoMirrored.Filled.CallMade,
                label = stringResource(R.string.home_tile_calllog),
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(Screen.CallLog.route) },
            )
            CaptureTile(
                icon = Icons.Filled.NotificationsActive,
                label = stringResource(R.string.home_tile_notification),
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(Screen.NotificationCapture.route) },
            )
        }

        SectionLabel(stringResource(R.string.home_section_more))
        SoftCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)) {
            MenuRow(
                icon = Icons.Filled.ContactPage,
                title = stringResource(R.string.home_row_sharecard),
                subtitle = stringResource(R.string.home_row_sharecard_desc),
                onClick = { onNavigate(Screen.ShareCard.route) },
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            MenuRow(
                icon = Icons.Filled.BarChart,
                title = stringResource(R.string.home_row_stats),
                subtitle = stringResource(R.string.home_row_stats_desc),
                onClick = { onNavigate(Screen.Stats.route) },
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            MenuRow(
                icon = Icons.Filled.Edit,
                title = stringResource(R.string.home_row_naming),
                subtitle = stringResource(R.string.home_row_naming_desc),
                onClick = { onNavigate(Screen.NamingSettings.route) },
            )
            SheetsMenuEntry(onNavigate)
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            MenuRow(
                icon = Icons.Filled.Settings,
                title = stringResource(R.string.home_row_settings),
                subtitle = stringResource(R.string.home_row_settings_desc),
                onClick = { onNavigate(Screen.Settings.route) },
            )
        }
    }
}

@Composable
private fun PendingCard(
    pending: Int,
    onReview: () -> Unit,
) {
    val hasPending = pending > 0
    SoftCard(
        containerColor =
            if (hasPending) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(
                icon = Icons.Filled.Inbox,
                containerColor =
                    if (hasPending) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor =
                    if (hasPending) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (hasPending) {
                        stringResource(R.string.home_pending_title, pending)
                    } else {
                        stringResource(R.string.home_pending_empty_title)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hasPending) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
                )
                if (!hasPending) {
                    Text(
                        stringResource(R.string.home_pending_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (hasPending) {
            Button(onClick = onReview, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.home_action_review))
            }
        }
    }
}

@Composable
private fun CaptureTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconBadge(icon = icon)
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}

/** One tappable row in a list card: badge, title + optional subtitle, chevron. */
@Composable
fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconBadge(icon = icon, size = 40)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
