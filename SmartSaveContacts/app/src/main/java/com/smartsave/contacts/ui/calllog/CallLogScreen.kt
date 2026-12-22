package com.smartsave.contacts.ui.calllog

import android.widget.Toast
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.common.CaptureResult
import com.smartsave.contacts.ui.common.CaptureResultBanner
import com.smartsave.contacts.ui.components.HeroCard
import com.smartsave.contacts.ui.components.InfoBanner
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.theme.SmartTheme

@Composable
fun CallLogScreen(
    onExtracted: () -> Unit,
    onBack: () -> Unit,
    viewModel: CallLogViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) viewModel.scanNow() else viewModel.permissionDenied()
        }

    val foundContext = LocalContext.current
    LaunchedEffect(state) {
        val found = state
        if (found is CaptureResult.Found) {
            // Say what happened before jumping to Review, so the user isn't left guessing.
            Toast.makeText(
                foundContext,
                foundContext.resources.getString(R.string.capture_found_toast, found.count),
                Toast.LENGTH_SHORT,
            ).show()
            onExtracted()
            viewModel.resetState()
        }
    }

    SmartScreen(
        title = stringResource(R.string.calllog_title),
        subtitle = stringResource(R.string.calllog_header_subtitle),
        onBack = onBack,
    ) {
        HeroCard {
            Icon(Icons.AutoMirrored.Filled.CallMade, contentDescription = null, tint = SmartTheme.brand.gold, modifier = Modifier.size(36.dp))
            Text(stringResource(R.string.calllog_title), style = MaterialTheme.typography.titleLarge, color = SmartTheme.brand.onHero)
            Text(stringResource(R.string.calllog_hero_desc), style = MaterialTheme.typography.bodyMedium, color = SmartTheme.brand.onHeroMuted)
        }

        PrimaryButton(
            text = if (state == CaptureResult.Working) stringResource(R.string.calllog_scanning) else stringResource(R.string.calllog_btn_scan),
            icon = Icons.Filled.Search,
            loading = state == CaptureResult.Working,
            onClick = {
                val hasPermission =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
                        PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    viewModel.scanNow()
                } else {
                    permissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                }
            },
        )

        CaptureResultBanner(
            result = state,
            noneFoundText = stringResource(R.string.calllog_none_found),
            onOpenReview = onExtracted,
            deniedText = stringResource(R.string.calllog_denied),
            onOpenSettings = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                    )
                }
            },
        )

        InfoBanner(text = stringResource(R.string.capture_privacy))
    }
}
