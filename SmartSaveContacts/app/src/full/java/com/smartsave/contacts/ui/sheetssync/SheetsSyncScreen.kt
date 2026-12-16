package com.smartsave.contacts.ui.sheetssync

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.components.BannerTone
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.HeroCard
import com.smartsave.contacts.ui.components.IconBadge
import com.smartsave.contacts.ui.components.InfoBanner
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.theme.SmartTheme

@Composable
fun SheetsSyncScreen(
    onBack: () -> Unit,
    viewModel: SheetsSyncViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val spreadsheetId by viewModel.spreadsheetId.collectAsState()
    val pendingCount by viewModel.pendingCount.collectAsState()
    val clipboard = LocalClipboardManager.current

    val consentLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            viewModel.onConsentResult(result.data)
        }

    LaunchedEffect(state) {
        val current = state
        if (current is SheetsSyncUiState.NeedsConsent) {
            consentLauncher.launch(IntentSenderRequest.Builder(current.intentSender).build())
        }
    }

    val busy = state is SheetsSyncUiState.Authorizing || state is SheetsSyncUiState.Syncing || state is SheetsSyncUiState.NeedsConsent

    SmartScreen(
        title = stringResource(R.string.sheets_sync_title),
        subtitle = stringResource(R.string.sheets_header_subtitle),
        onBack = onBack,
    ) {
        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(
                    icon = Icons.Outlined.TableChart,
                    containerColor = SmartTheme.brand.onHero.copy(alpha = 0.16f),
                    contentColor = SmartTheme.brand.onHero,
                )
                Text(
                    stringResource(R.string.sheets_pending_count, pendingCount),
                    style = MaterialTheme.typography.titleMedium,
                    color = SmartTheme.brand.onHero,
                )
            }
        }
        BodyText(stringResource(R.string.sheets_sync_desc))

        SoftCard {
            OutlinedTextField(
                value = spreadsheetId,
                onValueChange = viewModel::updateSpreadsheetId,
                label = { Text(stringResource(R.string.sheets_sync_field_id)) },
                supportingText = { Text(stringResource(R.string.sheets_id_hint)) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                trailingIcon = {
                    IconButton(onClick = {
                        clipboard.getText()?.text?.let { viewModel.updateSpreadsheetId(it.trim()) }
                    }) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = stringResource(R.string.paste_btn_clipboard))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        when (val s = state) {
            is SheetsSyncUiState.Authorizing ->
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                        BodyText(stringResource(R.string.sheets_sync_authorizing))
                    }
                }
            is SheetsSyncUiState.Syncing ->
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                        BodyText(stringResource(R.string.sheets_sync_syncing))
                    }
                }
            is SheetsSyncUiState.Done ->
                if (s.syncedCount == 0 && s.failedCount == 0) {
                    InfoBanner(text = stringResource(R.string.sheets_nothing_pending), tone = BannerTone.Info)
                } else {
                    InfoBanner(
                        text = stringResource(R.string.sheets_sync_result, s.syncedCount, s.failedCount),
                        tone = if (s.failedCount == 0) BannerTone.Success else BannerTone.Warning,
                    )
                }
            is SheetsSyncUiState.Error ->
                InfoBanner(text = stringResource(R.string.common_error_with_message, s.message), tone = BannerTone.Error)
            else -> Unit
        }

        PrimaryButton(
            text = stringResource(R.string.sheets_sync_btn_sync),
            icon = Icons.Outlined.CloudUpload,
            loading = busy,
            enabled = !busy,
            onClick = { viewModel.syncPendingCandidates() },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
