package com.smartsave.contacts.ui.sheetssync

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard

@Composable
fun SheetsSyncScreen(
    onBack: () -> Unit,
    viewModel: SheetsSyncViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val spreadsheetId by viewModel.spreadsheetId.collectAsState()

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

    SmartScreen(title = stringResource(R.string.sheets_sync_title), onBack = onBack) {
        BodyText(stringResource(R.string.sheets_sync_desc))

        SoftCard {
            OutlinedTextField(
                value = spreadsheetId,
                onValueChange = viewModel::updateSpreadsheetId,
                label = { Text(stringResource(R.string.sheets_sync_field_id)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        when (val s = state) {
            is SheetsSyncUiState.Authorizing -> {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                BodyText(stringResource(R.string.sheets_sync_authorizing))
            }
            is SheetsSyncUiState.Syncing -> {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                BodyText(stringResource(R.string.sheets_sync_syncing))
            }
            is SheetsSyncUiState.Done ->
                Text(stringResource(R.string.sheets_sync_result, s.syncedCount, s.failedCount), color = MaterialTheme.colorScheme.primary)
            is SheetsSyncUiState.Error ->
                Text(stringResource(R.string.common_error_with_message, s.message), color = MaterialTheme.colorScheme.error)
            else -> Unit
        }

        Button(modifier = Modifier.fillMaxWidth(), onClick = { viewModel.syncPendingCandidates() }) {
            Text(stringResource(R.string.sheets_sync_btn_sync))
        }
    }
}
