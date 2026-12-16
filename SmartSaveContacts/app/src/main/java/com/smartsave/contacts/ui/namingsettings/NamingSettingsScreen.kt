package com.smartsave.contacts.ui.namingsettings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.naming.ContactNamer
import com.smartsave.contacts.domain.naming.NameSuffixStyle
import com.smartsave.contacts.ui.components.BannerTone
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.BottomActionBar
import com.smartsave.contacts.ui.components.Chip
import com.smartsave.contacts.ui.components.InfoBanner
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.RadioRow
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.components.SwitchRow
import com.smartsave.contacts.ui.theme.SmartTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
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
    // Flush any pending text edit before leaving the screen.
    val leave = {
        viewModel.save()
        onBack()
    }
    BackHandler(onBack = leave)

    SmartScreen(
        title = stringResource(R.string.naming_settings_title),
        subtitle = stringResource(R.string.naming_header_subtitle),
        onBack = leave,
        bottomBar = {
            BottomActionBar {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = if (state.saved) SmartTheme.brand.success else MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        stringResource(if (state.saved) R.string.naming_autosaved else R.string.naming_saving),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PrimaryButton(
                    text = stringResource(R.string.naming_settings_btn_save),
                    icon = Icons.Outlined.Save,
                    onClick = { viewModel.save() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        BodyText(stringResource(R.string.naming_settings_subtitle))

        SectionLabel(stringResource(R.string.naming_section_name))
        SoftCard {
            OutlinedTextField(
                value = state.prefix,
                onValueChange = viewModel::updatePrefix,
                label = { Text(stringResource(R.string.naming_settings_prefix_label)) },
                leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(R.string.naming_settings_style_label).trim().trimEnd(':'),
                style = MaterialTheme.typography.titleSmall,
            )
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

            val previews =
                (0..2).map { index ->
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
                stringResource(R.string.naming_preview_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                previews.forEach { name ->
                    Chip(
                        text = name,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        SectionLabel(stringResource(R.string.naming_section_export))
        SoftCard {
            OutlinedTextField(
                value = state.exportFileBaseName,
                onValueChange = viewModel::updateExportFileBaseName,
                label = { Text(stringResource(R.string.naming_settings_export_filename_label)) },
                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionLabel(stringResource(R.string.label_section))
        SoftCard {
            SwitchRow(
                title = stringResource(R.string.label_switch_title),
                subtitle = stringResource(R.string.label_switch_desc),
                checked = state.labelEnabled,
                onCheckedChange = viewModel::updateLabelEnabled,
                icon = Icons.Outlined.Label,
            )
            if (state.labelEnabled) {
                OutlinedTextField(
                    value = state.label,
                    onValueChange = viewModel::updateLabel,
                    label = { Text(stringResource(R.string.label_field)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SectionLabel(stringResource(R.string.autosave_section))
        SoftCard {
            SwitchRow(
                title = stringResource(R.string.autosave_switch_title),
                subtitle = stringResource(R.string.autosave_switch_desc),
                checked = state.autoSaveEnabled,
                icon = Icons.Outlined.AutoMode,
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
            if (state.autoSaveEnabled) {
                Text(
                    stringResource(R.string.autosave_min_confidence, state.autoSaveMinConfidence),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = state.autoSaveMinConfidence.toFloat(),
                    onValueChange = { viewModel.updateAutoSaveMinConfidence(it.roundToInt()) },
                    onValueChangeFinished = viewModel::commitSliders,
                    valueRange = 50f..100f,
                    steps = 9,
                )
                Text(
                    stringResource(R.string.autosave_daily_limit, state.autoSaveDailyLimit),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = state.autoSaveDailyLimit.toFloat(),
                    onValueChange = { viewModel.updateAutoSaveDailyLimit(it.roundToInt()) },
                    onValueChangeFinished = viewModel::commitSliders,
                    valueRange = 10f..500f,
                    steps = 48,
                )
                InfoBanner(text = stringResource(R.string.autosave_note), tone = BannerTone.Info)
            }
        }
    }
}
