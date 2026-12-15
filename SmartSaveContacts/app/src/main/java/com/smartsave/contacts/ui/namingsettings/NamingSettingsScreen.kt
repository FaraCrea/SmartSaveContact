package com.smartsave.contacts.ui.namingsettings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.naming.ContactNamer
import com.smartsave.contacts.domain.naming.NameSuffixStyle
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.RadioRow
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard

@Composable
fun NamingSettingsScreen(
    onBack: () -> Unit,
    viewModel: NamingSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    // Auto-save writes contacts from the background, so the permission must be
    // granted up front, here, while the user is looking at the screen.
    val writePermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.updateAutoSaveEnabled(granted)
        }

    SmartScreen(title = stringResource(R.string.naming_settings_title), onBack = onBack) {
        BodyText(stringResource(R.string.naming_settings_subtitle))

        SoftCard {
            OutlinedTextField(
                value = state.prefix,
                onValueChange = viewModel::updatePrefix,
                label = { Text(stringResource(R.string.naming_settings_prefix_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            SectionLabel(stringResource(R.string.naming_settings_style_label).trim())
            RadioRow(
                label = stringResource(R.string.naming_style_last_digits),
                selected = state.suffixStyle == NameSuffixStyle.LAST_DIGITS,
                onSelect = { viewModel.updateSuffixStyle(NameSuffixStyle.LAST_DIGITS) },
            )
            RadioRow(
                label = stringResource(R.string.naming_style_number),
                selected = state.suffixStyle == NameSuffixStyle.NUMBER,
                onSelect = { viewModel.updateSuffixStyle(NameSuffixStyle.NUMBER) },
            )
            RadioRow(
                label = stringResource(R.string.naming_style_letter),
                selected = state.suffixStyle == NameSuffixStyle.LETTER,
                onSelect = { viewModel.updateSuffixStyle(NameSuffixStyle.LETTER) },
            )

            val preview =
                (0..2).joinToString(", ") { index ->
                    ContactNamer.buildName(
                        prefix = state.prefix,
                        style = state.suffixStyle,
                        indexInBatch = index,
                        totalInBatch = 3,
                        e164 = "+628123456789$index",
                        suggestedName = null,
                    )
                }
            Text(
                stringResource(R.string.naming_settings_example, preview),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        SoftCard {
            OutlinedTextField(
                value = state.exportFileBaseName,
                onValueChange = viewModel::updateExportFileBaseName,
                label = { Text(stringResource(R.string.naming_settings_export_filename_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionLabel(stringResource(R.string.label_section))
        SoftCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.label_switch_title), style = MaterialTheme.typography.titleMedium)
                    BodyText(stringResource(R.string.label_switch_desc))
                }
                Switch(checked = state.labelEnabled, onCheckedChange = viewModel::updateLabelEnabled)
            }
            if (state.labelEnabled) {
                OutlinedTextField(
                    value = state.label,
                    onValueChange = viewModel::updateLabel,
                    label = { Text(stringResource(R.string.label_field)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SectionLabel(stringResource(R.string.autosave_section))
        SoftCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.autosave_switch_title), style = MaterialTheme.typography.titleMedium)
                    BodyText(stringResource(R.string.autosave_switch_desc))
                }
                Switch(
                    checked = state.autoSaveEnabled,
                    onCheckedChange = { wantOn ->
                        val granted =
                            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) ==
                                PackageManager.PERMISSION_GRANTED
                        if (wantOn && !granted) {
                            writePermission.launch(Manifest.permission.WRITE_CONTACTS)
                        } else {
                            viewModel.updateAutoSaveEnabled(wantOn)
                        }
                    },
                )
            }
            if (state.autoSaveEnabled) {
                Text(
                    stringResource(R.string.autosave_min_confidence, state.autoSaveMinConfidence),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = state.autoSaveMinConfidence.toFloat(),
                    onValueChange = { viewModel.updateAutoSaveMinConfidence(it.toInt()) },
                    valueRange = 50f..100f,
                    steps = 9,
                )
                Text(
                    stringResource(R.string.autosave_daily_limit, state.autoSaveDailyLimit),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = state.autoSaveDailyLimit.toFloat(),
                    onValueChange = { viewModel.updateAutoSaveDailyLimit(it.toInt()) },
                    valueRange = 10f..500f,
                    steps = 48,
                )
                BodyText(stringResource(R.string.autosave_note))
            }
        }

        Button(modifier = Modifier.fillMaxWidth(), onClick = { viewModel.save() }) {
            Text(stringResource(R.string.naming_settings_btn_save))
        }
        if (state.saved) {
            Text(stringResource(R.string.common_saved_notice), color = MaterialTheme.colorScheme.primary)
        }
    }
}
