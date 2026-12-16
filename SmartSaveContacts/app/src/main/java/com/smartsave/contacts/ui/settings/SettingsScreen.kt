package com.smartsave.contacts.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.BuildConfig
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.settings.ThemeMode
import com.smartsave.contacts.ui.components.ActionRow
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.IconBadge
import com.smartsave.contacts.ui.components.RadioRow
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.components.SwitchRow
import com.smartsave.contacts.ui.components.UpdateBanner
import com.smartsave.contacts.util.ShareFileHelper
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsState()
    var language by remember { mutableStateOf(viewModel.currentLanguage()) }
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val notice by viewModel.backupNotice.collectAsState()

    // Backup results are shown once as a snackbar and then cleared, so an old
    // "restored" message never lingers on the screen.
    val restoredText = stringResource(R.string.backup_restored)
    val invalidText = stringResource(R.string.backup_invalid)
    val emptyText = stringResource(R.string.backup_empty)
    LaunchedEffect(notice) {
        val message =
            when (val n = notice) {
                is SettingsViewModel.BackupNotice.Restored -> String.format(restoredText, n.added, n.skipped)
                SettingsViewModel.BackupNotice.Invalid -> invalidText
                SettingsViewModel.BackupNotice.NothingToBackUp -> emptyText
                null -> null
            }
        if (message != null) {
            viewModel.consumeBackupNotice()
            snackbar.showSnackbar(message)
        }
    }

    val restorePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val json =
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            }.getOrNull()
                        }
                    viewModel.restoreFromJson(json.orEmpty())
                }
            }
        }

    SmartScreen(
        title = stringResource(R.string.settings_title),
        subtitle = stringResource(R.string.settings_header_subtitle),
        onBack = onBack,
        snackbarHostState = snackbar,
    ) {
        SectionLabel(stringResource(R.string.settings_section_appearance))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ThemeOption(Icons.Outlined.BrightnessAuto, stringResource(R.string.theme_system), themeMode == ThemeMode.SYSTEM, Modifier.weight(1f)) {
                viewModel.setThemeMode(ThemeMode.SYSTEM)
            }
            ThemeOption(Icons.Outlined.LightMode, stringResource(R.string.theme_light), themeMode == ThemeMode.LIGHT, Modifier.weight(1f)) {
                viewModel.setThemeMode(ThemeMode.LIGHT)
            }
            ThemeOption(Icons.Outlined.DarkMode, stringResource(R.string.theme_dark), themeMode == ThemeMode.DARK, Modifier.weight(1f)) {
                viewModel.setThemeMode(ThemeMode.DARK)
            }
        }

        SectionLabel(stringResource(R.string.settings_section_language))
        SoftCard {
            RadioRow(stringResource(R.string.language_indonesian), language == AppLanguage.INDONESIAN) {
                if (language != AppLanguage.INDONESIAN) {
                    language = AppLanguage.INDONESIAN
                    viewModel.setLanguage(AppLanguage.INDONESIAN)
                    activity?.recreate()
                }
            }
            RadioRow(stringResource(R.string.language_english), language == AppLanguage.ENGLISH) {
                if (language != AppLanguage.ENGLISH) {
                    language = AppLanguage.ENGLISH
                    viewModel.setLanguage(AppLanguage.ENGLISH)
                    activity?.recreate()
                }
            }
        }

        SectionLabel(stringResource(R.string.backup_section))
        SoftCard {
            BodyText(stringResource(R.string.backup_desc))
            ActionRow(
                icon = Icons.Outlined.Backup,
                title = stringResource(R.string.backup_btn_export),
                subtitle = stringResource(R.string.backup_export_desc),
                onClick = {
                    scope.launch {
                        val json = viewModel.buildBackupJson()
                        if (json != null) {
                            ShareFileHelper.shareAsFile(context, json, "smartsave_backup.json", "application/json")
                        }
                    }
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ActionRow(
                icon = Icons.Outlined.Restore,
                title = stringResource(R.string.backup_btn_restore),
                subtitle = stringResource(R.string.backup_restore_desc),
                onClick = { restorePicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            )
        }

        SectionLabel(stringResource(R.string.update_section))
        SoftCard {
            val updateState by viewModel.updateState.collectAsState()
            val autoCheck by viewModel.autoUpdateCheck.collectAsState()
            SwitchRow(
                title = stringResource(R.string.update_auto_check),
                subtitle = stringResource(R.string.update_auto_check_desc),
                checked = autoCheck,
                onCheckedChange = viewModel::setAutoUpdateCheck,
                icon = Icons.Outlined.Update,
            )
            UpdateBanner(
                state = updateState,
                onInstall = viewModel::installUpdate,
                onRetryInstall = viewModel::retryInstall,
                onDismiss = {},
                showInline = true,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ActionRow(
                icon = Icons.Outlined.SystemUpdate,
                title = stringResource(R.string.update_check_now),
                subtitle = stringResource(R.string.update_check_desc),
                onClick = viewModel::checkUpdateNow,
            )
        }

        SectionLabel(stringResource(R.string.settings_section_about))
        SoftCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(icon = Icons.Outlined.Info)
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
                    BodyText(stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME))
                    BodyText(stringResource(R.string.settings_about_made_by))
                }
            }
        }
    }
}

@Composable
private fun ThemeOption(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected; role = Role.RadioButton },
        shape = MaterialTheme.shapes.large,
        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerLowest,
        contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null)
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}
