package com.smartsave.contacts.ui.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.smartsave.contacts.R
import com.smartsave.contacts.navigation.Screen
import com.smartsave.contacts.ui.accessibility.isLiveScanServiceEnabled
import com.smartsave.contacts.ui.components.IconBadge
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.components.StatusPill

/**
 * The flagship feature, front and center on the home screen: one switch.
 *
 * Android does not allow an app to grant itself accessibility access, so the
 * very first activation has to pass through system Settings (after a short
 * disclosure dialog). From then on this switch pauses/resumes scanning
 * instantly, in-app, with no trip to Settings.
 */
@Composable
fun LiveScanHomeCard(
    onNavigate: (String) -> Unit,
    viewModel: LiveScanViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scanEnabled by viewModel.scanEnabled.collectAsState()
    var serviceGranted by remember { mutableStateOf(isLiveScanServiceEnabled(context)) }
    var showDisclosure by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) serviceGranted = isLiveScanServiceEnabled(context)
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openAccessibilitySettings() {
        try {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: android.content.ActivityNotFoundException) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    // Settings must open only AFTER the notification-permission dialog resolves:
    // launching both at once lets Settings steal focus and dismiss the dialog.
    val notificationPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { openAccessibilitySettings() }

    fun beginGrantFlow() {
        val needsNotificationPermission =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        if (needsNotificationPermission) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAccessibilitySettings()
        }
    }

    val running = serviceGranted && scanEnabled
    val stateText =
        when {
            !serviceGranted -> R.string.livescan_state_off
            scanEnabled -> R.string.livescan_state_on
            else -> R.string.livescan_state_paused
        }

    val badgeText =
        when {
            !serviceGranted -> R.string.livescan_badge_off
            scanEnabled -> R.string.livescan_badge_on
            else -> R.string.livescan_badge_paused
        }

    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(
                icon = Icons.Filled.Visibility,
                containerColor = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (running) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 48,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.livescan_title), style = MaterialTheme.typography.titleMedium)
                StatusPill(text = stringResource(badgeText), active = running)
            }
            Switch(
                checked = running,
                onCheckedChange = { wantOn ->
                    if (!serviceGranted) {
                        if (wantOn) showDisclosure = true
                    } else {
                        viewModel.setScanEnabled(wantOn)
                    }
                },
            )
        }
        Text(
            stringResource(stateText),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when {
            !serviceGranted ->
                PrimaryButton(
                    text = stringResource(R.string.livescan_btn_enable),
                    onClick = { showDisclosure = true },
                    icon = Icons.Filled.PowerSettingsNew,
                )
            // Paused: offer the obvious next step instead of a greyed-out button.
            !scanEnabled ->
                PrimaryButton(
                    text = stringResource(R.string.livescan_btn_resume),
                    onClick = { viewModel.setScanEnabled(true) },
                    icon = Icons.Filled.PlayArrow,
                )
            else ->
                PrimaryButton(
                    text = stringResource(R.string.livescan_btn_open_whatsapp),
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    onClick = {
                        val pm = context.packageManager
                        val launch =
                            pm.getLaunchIntentForPackage("com.whatsapp") ?: pm.getLaunchIntentForPackage("com.whatsapp.w4b")
                        if (launch != null) {
                            context.startActivity(launch)
                        } else {
                            Toast.makeText(context, R.string.livescan_whatsapp_missing, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
        }
        // The privacy page is reachable before turning the feature on, not only after.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { onNavigate(Screen.AccessibilityCapture.route) }) {
                Text(stringResource(R.string.livescan_btn_details))
            }
            if (serviceGranted) {
                TextButton(onClick = { openAccessibilitySettings() }) {
                    Text(stringResource(R.string.livescan_btn_system_settings), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showDisclosure) {
        AlertDialog(
            onDismissRequest = { showDisclosure = false },
            title = { Text(stringResource(R.string.livescan_dialog_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.livescan_dialog_body))
                }
            },
            confirmButton = {
                Button(onClick = {
                    showDisclosure = false
                    beginGrantFlow()
                }) { Text(stringResource(R.string.livescan_dialog_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showDisclosure = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}
