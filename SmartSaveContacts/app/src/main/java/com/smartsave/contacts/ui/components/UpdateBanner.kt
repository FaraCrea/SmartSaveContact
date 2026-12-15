package com.smartsave.contacts.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartsave.contacts.R
import com.smartsave.contacts.update.UpdateInfo
import com.smartsave.contacts.update.UpdateState

/**
 * Shows the self-update status. On the home screen it only appears when there is
 * something to act on; with [showInline] (Settings) it also reports "checking" and
 * "up to date" so the manual check always gives visible feedback.
 */
@Composable
fun UpdateBanner(
    state: UpdateState,
    onInstall: (UpdateInfo) -> Unit,
    onRetryInstall: () -> Unit,
    onDismiss: () -> Unit,
    showInline: Boolean = false,
) {
    when (state) {
        is UpdateState.Available ->
            SoftCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    stringResource(R.string.update_available, state.info.versionName),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                if (state.info.notes.isNotBlank()) {
                    Text(
                        state.info.notes.take(300),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(modifier = Modifier.weight(1f), onClick = { onInstall(state.info) }) {
                        Text(stringResource(R.string.update_btn_install))
                    }
                    if (!showInline) {
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_dismiss)) }
                    }
                }
            }

        is UpdateState.Downloading ->
            SoftCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Text(stringResource(R.string.update_downloading, state.percent), style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(progress = { state.percent / 100f }, modifier = Modifier.fillMaxWidth())
            }

        is UpdateState.NeedsInstallPermission ->
            SoftCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Text(stringResource(R.string.update_need_permission), style = MaterialTheme.typography.bodyMedium)
                Button(modifier = Modifier.fillMaxWidth(), onClick = onRetryInstall) {
                    Text(stringResource(R.string.update_btn_continue))
                }
            }

        is UpdateState.Error ->
            if (showInline) {
                Text(stringResource(R.string.update_error, state.message), color = MaterialTheme.colorScheme.error)
            }

        UpdateState.Checking -> if (showInline) BodyText(stringResource(R.string.update_checking))
        UpdateState.UpToDate -> if (showInline) BodyText(stringResource(R.string.update_up_to_date))
        UpdateState.Idle -> Unit
    }
}
