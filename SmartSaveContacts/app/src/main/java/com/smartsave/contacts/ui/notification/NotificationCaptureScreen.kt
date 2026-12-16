package com.smartsave.contacts.ui.notification

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.components.BannerTone
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.HeroCard
import com.smartsave.contacts.ui.components.IconBadge
import com.smartsave.contacts.ui.components.InfoBanner
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.SecondaryButton
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.components.StatusPill
import com.smartsave.contacts.ui.components.StepRow
import com.smartsave.contacts.ui.theme.SmartTheme

@Composable
fun NotificationCaptureScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isEnabled by remember { mutableStateOf(isNotificationAccessEnabled(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    isEnabled = isNotificationAccessEnabled(context)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openSettings = {
        try {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    SmartScreen(
        title = stringResource(R.string.notification_title),
        subtitle = stringResource(R.string.notification_header_subtitle),
        onBack = onBack,
    ) {
        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(
                    icon = Icons.Outlined.NotificationsActive,
                    containerColor = SmartTheme.brand.onHero.copy(alpha = 0.16f),
                    contentColor = SmartTheme.brand.onHero,
                )
                Spacer(Modifier.weight(1f))
                StatusPill(
                    text = stringResource(if (isEnabled) R.string.status_active else R.string.status_inactive),
                    active = isEnabled,
                )
            }
            Text(
                stringResource(R.string.notification_desc1),
                style = MaterialTheme.typography.bodyLarge,
                color = SmartTheme.brand.onHero,
            )
        }

        if (isEnabled) {
            InfoBanner(text = stringResource(R.string.notification_active_desc), tone = BannerTone.Success)
        } else {
            SoftCard {
                StepRow(1, stringResource(R.string.notification_step_1))
                StepRow(2, stringResource(R.string.notification_step_2))
                StepRow(3, stringResource(R.string.notification_step_3))
            }
        }

        SectionLabel(stringResource(R.string.notification_what_title))
        SoftCard {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(
                    icon = Icons.Outlined.Shield,
                    containerColor = SmartTheme.brand.infoContainer,
                    contentColor = SmartTheme.brand.info,
                    size = 36,
                )
                BodyText(stringResource(R.string.notification_desc2).trim())
            }
        }

        if (isEnabled) {
            SecondaryButton(
                text = stringResource(R.string.btn_open_settings_disable),
                onClick = openSettings,
                icon = Icons.Outlined.Settings,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            PrimaryButton(
                text = stringResource(R.string.btn_understand_enable),
                onClick = openSettings,
                icon = Icons.Outlined.Settings,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun isNotificationAccessEnabled(context: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
