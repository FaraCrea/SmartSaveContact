package com.smartsave.contacts.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
            SoftCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBadge(
                        icon = Icons.Filled.SystemUpdate,
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                        size = 40,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.update_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            stringResource(R.string.update_available, state.info.versionName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
                if (state.info.notes.isNotBlank()) {
                    Text(
                        state.info.notes.take(300),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrimaryButton(
                        text = stringResource(R.string.update_btn_install),
                        onClick = { onInstall(state.info) },
                        icon = Icons.Filled.Download,
                        modifier = Modifier.weight(1f),
                    )
                    if (!showInline) {
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_dismiss)) }
                    }
                }
            }

        is UpdateState.Downloading ->
            SoftCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                Text(
                    stringResource(R.string.update_downloading, state.percent),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                LinearProgressIndicator(progress = { state.percent / 100f }, modifier = Modifier.fillMaxWidth())
            }

        is UpdateState.NeedsInstallPermission ->
            SoftCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                Text(
                    stringResource(R.string.update_need_permission),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                PrimaryButton(text = stringResource(R.string.update_btn_continue), onClick = onRetryInstall)
            }

        is UpdateState.Error ->
            if (showInline) {
                InfoBanner(text = stringResource(R.string.update_error, state.message), tone = BannerTone.Error)
            }

        UpdateState.Checking -> if (showInline) BodyText(stringResource(R.string.update_checking))
        UpdateState.UpToDate ->
            if (showInline) InfoBanner(text = stringResource(R.string.update_up_to_date), tone = BannerTone.Success)
        UpdateState.Idle -> Unit
    }
}
