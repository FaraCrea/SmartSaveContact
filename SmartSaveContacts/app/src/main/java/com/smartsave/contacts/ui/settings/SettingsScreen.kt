package com.smartsave.contacts.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import com.smartsave.contacts.ui.components.UpdateBanner
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.smartsave.contacts.util.ShareFileHelper
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.BuildConfig
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.settings.ThemeMode
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.RadioRow
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsState()
    var language by remember { mutableStateOf(viewModel.currentLanguage()) }
    val activity = LocalContext.current as? Activity

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notice by viewModel.backupNotice.collectAsState()
    val restorePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val json =
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                viewModel.restoreFromJson(json.orEmpty())
            }
        }

    SmartScreen(title = stringResource(R.string.settings_title), onBack = onBack) {
        SectionLabel(stringResource(R.string.update_section))
        SoftCard {
            val updateState by viewModel.updateState.collectAsState()
            val autoCheck by viewModel.autoUpdateCheck.collectAsState()
            BodyText(stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.update_auto_check), modifier = Modifier.weight(1f))
                Switch(checked = autoCheck, onCheckedChange = viewModel::setAutoUpdateCheck)
            }
            UpdateBanner(
                state = updateState,
                onInstall = viewModel::installUpdate,
                onRetryInstall = viewModel::retryInstall,
                onDismiss = {},
                showInline = true,
            )
            OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = viewModel::checkUpdateNow) {
                Text(stringResource(R.string.update_check_now))
            }
        }

        SectionLabel(stringResource(R.string.backup_section))
        SoftCard {
            BodyText(stringResource(R.string.backup_desc))
            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        val json = viewModel.buildBackupJson()
                        ShareFileHelper.shareAsFile(context, json, "smartsave_backup.json", "application/json")
                    }
                },
            ) { Text(stringResource(R.string.backup_btn_export)) }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = { restorePicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            ) { Text(stringResource(R.string.backup_btn_restore)) }
            when (val n = notice) {
                is SettingsViewModel.BackupNotice.Restored ->
                    Text(stringResource(R.string.backup_restored, n.added, n.skipped), color = MaterialTheme.colorScheme.primary)
                SettingsViewModel.BackupNotice.Invalid ->
                    Text(stringResource(R.string.backup_invalid), color = MaterialTheme.colorScheme.error)
                null -> Unit
            }
        }

        SectionLabel(stringResource(R.string.settings_section_appearance))
        SoftCard {
            RadioRow(stringResource(R.string.theme_system), themeMode == ThemeMode.SYSTEM) {
                viewModel.setThemeMode(ThemeMode.SYSTEM)
            }
            RadioRow(stringResource(R.string.theme_light), themeMode == ThemeMode.LIGHT) {
                viewModel.setThemeMode(ThemeMode.LIGHT)
            }
            RadioRow(stringResource(R.string.theme_dark), themeMode == ThemeMode.DARK) {
                viewModel.setThemeMode(ThemeMode.DARK)
            }
        }

        SectionLabel(stringResource(R.string.settings_section_language))
        SoftCard {
            RadioRow(stringResource(R.string.language_indonesian), language == AppLanguage.INDONESIAN) {
                language = AppLanguage.INDONESIAN
                viewModel.setLanguage(AppLanguage.INDONESIAN)
                activity?.recreate()
            }
            RadioRow(stringResource(R.string.language_english), language == AppLanguage.ENGLISH) {
                language = AppLanguage.ENGLISH
                viewModel.setLanguage(AppLanguage.ENGLISH)
                activity?.recreate()
            }
        }

        SectionLabel(stringResource(R.string.settings_section_about))
        SoftCard {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
            BodyText(stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME))
            BodyText(stringResource(R.string.settings_about_made_by))
        }
    }
}
