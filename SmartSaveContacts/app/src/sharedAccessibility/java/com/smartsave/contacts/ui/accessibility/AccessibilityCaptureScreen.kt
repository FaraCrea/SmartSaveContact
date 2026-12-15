package com.smartsave.contacts.ui.accessibility

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.smartsave.contacts.R
import com.smartsave.contacts.accessibility.WhatsAppAccessibilityService
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.components.StatusPill

/**
 * Details and privacy page for Live Scan. Turning the feature on/off is done
 * from the home-screen card; this page is only the long-form explanation (the
 * disclosure Google Play expects) plus a shortcut to the system settings.
 */
@Composable
fun AccessibilityCaptureScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isEnabled by remember { mutableStateOf(isLiveScanServiceEnabled(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    isEnabled = isLiveScanServiceEnabled(context)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SmartScreen(title = stringResource(R.string.accessibility_title), onBack = onBack) {
        SoftCard {
            StatusPill(
                text = stringResource(if (isEnabled) R.string.status_active else R.string.status_inactive),
                active = isEnabled,
            )
            Text(stringResource(R.string.accessibility_desc1))
            BodyText(stringResource(R.string.accessibility_desc2).trim())
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
        ) {
            Text(stringResource(R.string.btn_open_settings_disable))
        }
    }
}

fun isLiveScanServiceEnabled(context: Context): Boolean {
    val manager = context.getSystemService(AccessibilityManager::class.java) ?: return false
    val enabledServices = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    return enabledServices.any {
        it.resolveInfo.serviceInfo.packageName == context.packageName &&
            it.resolveInfo.serviceInfo.name == WhatsAppAccessibilityService::class.java.name
    }
}
