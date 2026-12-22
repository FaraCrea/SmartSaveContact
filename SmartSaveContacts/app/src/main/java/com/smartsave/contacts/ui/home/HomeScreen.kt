package com.smartsave.contacts.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.navigation.Screen
import com.smartsave.contacts.ui.components.ActionRow
import com.smartsave.contacts.ui.components.Chip
import com.smartsave.contacts.ui.components.FeatureTile
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.components.StepRow
import com.smartsave.contacts.ui.components.UpdateBanner
import com.smartsave.contacts.ui.components.pressScale
import com.smartsave.contacts.ui.theme.SmartTheme
import java.util.Calendar

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val summary by viewModel.summary.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // Shown on the WhatsApp-notification tile so users can see at a glance whether it is on.
    var notificationOn by remember { mutableStateOf(isNotificationAccessOn(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) notificationOn = isNotificationAccessOn(context)
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HomeHero(
            summary = summary,
            onReview = { onNavigate(Screen.Review.route) },
            onSettings = { onNavigate(Screen.Settings.route) },
            onStats = { onNavigate(Screen.Stats.route) },
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            UpdateBanner(
                state = updateState,
                onInstall = viewModel::installUpdate,
                onRetryInstall = viewModel::retryInstall,
                onDismiss = viewModel::dismissUpdate,
            )

            // First run: a three-step guide so a new user knows what to do.
            if (summary.total == 0) {
                SoftCard {
                    SectionLabel(stringResource(R.string.home_welcome_title))
                    StepRow(1, stringResource(R.string.home_welcome_step_1))
                    StepRow(2, stringResource(R.string.home_welcome_step_2))
                    StepRow(3, stringResource(R.string.home_welcome_step_3))
                }
            }

            // Flavor-specific: real card in full/accessibilityOnly, nothing in commercial.
            LiveScanHomeCard(onNavigate)

            SectionLabel(stringResource(R.string.home_section_capture))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureTile(
                    icon = Icons.Filled.ContentPaste,
                    title = stringResource(R.string.home_tile_paste),
                    subtitle = stringResource(R.string.home_tile_paste_desc),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Screen.PasteText.route) },
                )
                FeatureTile(
                    icon = Icons.Filled.DocumentScanner,
                    title = stringResource(R.string.home_tile_ocr),
                    subtitle = stringResource(R.string.home_tile_ocr_desc),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Screen.Ocr.route) },
                    accent = SmartTheme.brand.info,
                    accentContainer = SmartTheme.brand.infoContainer,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureTile(
                    icon = Icons.AutoMirrored.Filled.CallMade,
                    title = stringResource(R.string.home_tile_calllog),
                    subtitle = stringResource(R.string.home_tile_calllog_desc),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Screen.CallLog.route) },
                    accent = SmartTheme.brand.warning,
                    accentContainer = SmartTheme.brand.warningContainer,
                )
                FeatureTile(
                    icon = Icons.Filled.NotificationsActive,
                    title = stringResource(R.string.home_tile_notification),
                    subtitle = stringResource(R.string.home_tile_notification_desc),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(Screen.NotificationCapture.route) },
                    accent = SmartTheme.brand.success,
                    accentContainer = SmartTheme.brand.successContainer,
                    status = stringResource(if (notificationOn) R.string.home_tile_status_on else R.string.home_tile_status_off),
                    statusActive = notificationOn,
                )
            }

            SectionLabel(stringResource(R.string.home_section_manage))
            SoftCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                MenuRow(
                    icon = Icons.AutoMirrored.Filled.FactCheck,
                    title = stringResource(R.string.home_row_review),
                    subtitle = stringResource(R.string.home_row_review_desc),
                    badge = if (summary.pending > 0) stringResource(R.string.home_badge_new, summary.pending) else null,
                    onClick = { onNavigate(Screen.Review.route) },
                )
                MenuDivider()
                MenuRow(
                    icon = Icons.Filled.History,
                    title = stringResource(R.string.home_row_history),
                    subtitle = stringResource(R.string.home_row_history_desc),
                    onClick = { onNavigate(Screen.History.route) },
                )
                MenuDivider()
                MenuRow(
                    icon = Icons.Filled.BarChart,
                    title = stringResource(R.string.home_row_stats),
                    subtitle = stringResource(R.string.home_row_stats_desc),
                    onClick = { onNavigate(Screen.Stats.route) },
                )
                MenuDivider()
                MenuRow(
                    icon = Icons.Filled.ContactPage,
                    title = stringResource(R.string.home_row_sharecard),
                    subtitle = stringResource(R.string.home_row_sharecard_desc),
                    onClick = { onNavigate(Screen.ShareCard.route) },
                )
            }

            SectionLabel(stringResource(R.string.home_section_setup))
            SoftCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                MenuRow(
                    icon = Icons.Filled.Edit,
                    title = stringResource(R.string.home_row_naming_v2),
                    subtitle = stringResource(R.string.home_row_naming_desc),
                    onClick = { onNavigate(Screen.NamingSettings.route) },
                )
                // Flavor-specific: emits its own divider + row in "full", nothing elsewhere.
                SheetsMenuEntry(onNavigate)
                MenuDivider()
                MenuRow(
                    icon = Icons.Filled.Settings,
                    title = stringResource(R.string.home_row_settings),
                    subtitle = stringResource(R.string.home_row_settings_desc_v2),
                    onClick = { onNavigate(Screen.Settings.route) },
                )
            }
        }
    }
}

/** Divider between menu rows, aligned with the row text (also used by flavor menu entries). */
@Composable
fun MenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

@Composable
private fun greeting(): String {
    // Read once per composition; the greeting does not need to tick.
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    return stringResource(
        when (hour) {
            in 4..10 -> R.string.home_greeting_morning
            in 11..14 -> R.string.home_greeting_afternoon
            in 15..18 -> R.string.home_greeting_evening
            else -> R.string.home_greeting_night
        },
    )
}

/** The dashboard header: greeting, the pending number front and centre, and today's figures. */
@Composable
private fun HomeHero(
    summary: HomeSummary,
    onReview: () -> Unit,
    onSettings: () -> Unit,
    onStats: () -> Unit,
) {
    val brand = SmartTheme.brand
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(brand.heroBrush)
                .statusBarsPadding()
                .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(greeting(), style = MaterialTheme.typography.bodyMedium, color = brand.onHeroMuted)
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, color = brand.onHero)
            }
            IconButton(
                onClick = onSettings,
                colors =
                    IconButtonDefaults.iconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = brand.onHero,
                    ),
            ) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.home_settings_cd))
            }
        }

        Column(modifier = Modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (summary.pending > 0) {
                Text(summary.pending.toString(), style = MaterialTheme.typography.displaySmall, color = brand.gold)
                Text(
                    stringResource(R.string.home_hero_pending_label),
                    style = MaterialTheme.typography.bodyLarge,
                    color = brand.onHero,
                )
            } else {
                val isNew = summary.total == 0
                Text(
                    stringResource(if (isNew) R.string.home_hero_new_title else R.string.home_hero_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = brand.onHero,
                )
                Text(
                    stringResource(if (isNew) R.string.home_hero_new_desc else R.string.home_hero_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = brand.onHeroMuted,
                )
            }
        }

        if (summary.pending > 0) {
            GoldButton(text = stringResource(R.string.home_hero_cta), onClick = onReview)
        }

        Row(
            modifier =
                Modifier
                    .padding(end = 8.dp)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(onClickLabel = stringResource(R.string.home_metrics_cd), role = Role.Button, onClick = onStats)
                    .padding(vertical = 10.dp),
        ) {
            HeroMetric(summary.today.toString(), stringResource(R.string.home_metric_today), Modifier.weight(1f))
            HeroMetric(summary.saved.toString(), stringResource(R.string.home_metric_saved), Modifier.weight(1f))
            HeroMetric(summary.total.toString(), stringResource(R.string.home_metric_total), Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeroMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val brand = SmartTheme.brand
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = brand.onHero, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = brand.onHeroMuted, maxLines = 1)
    }
}

@Composable
private fun GoldButton(
    text: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier =
            Modifier
                .padding(end = 8.dp)
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .pressScale(interaction)
                .clip(MaterialTheme.shapes.medium)
                .background(SmartTheme.brand.goldBrush)
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    role = Role.Button,
                    onClick = onClick,
                ).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = Color(0xFF2B1A00))
        Spacer(Modifier.size(8.dp))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFF2B1A00), modifier = Modifier.size(18.dp))
    }
}

/** One tappable row in a list card: badge, title + optional subtitle, chevron. */
@Composable
fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    onClick: () -> Unit,
) {
    ActionRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        trailing =
            if (badge != null) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Chip(
                            badge,
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            content = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Box(Modifier.size(4.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
    )
}

private fun isNotificationAccessOn(context: android.content.Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
