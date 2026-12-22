package com.smartsave.contacts.ui.pastetext

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.common.CaptureResult
import com.smartsave.contacts.ui.common.CaptureResultBanner
import com.smartsave.contacts.ui.components.BottomActionBar
import com.smartsave.contacts.ui.components.InfoBanner
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.components.StepRow

@Composable
fun PasteTextScreen(
    onExtracted: () -> Unit,
    onBack: () -> Unit,
    viewModel: PasteTextViewModel = hiltViewModel(),
) {
    var text by rememberSaveable { mutableStateOf("") }
    val state by viewModel.uiState.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val clipboardEmpty = stringResource(R.string.paste_clipboard_empty)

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
            text = ""
            onExtracted()
            viewModel.resetState()
        }
    }

    SmartScreen(
        title = stringResource(R.string.paste_title),
        subtitle = stringResource(R.string.paste_header_subtitle),
        onBack = onBack,
        bottomBar = {
            BottomActionBar {
                PrimaryButton(
                    text = stringResource(R.string.paste_btn_find),
                    icon = Icons.Filled.Search,
                    onClick = { viewModel.extract(text) },
                    enabled = text.isNotBlank(),
                    loading = state == CaptureResult.Working,
                )
            }
        },
    ) {
        SoftCard {
            SectionLabel(stringResource(R.string.capture_how_title))
            StepRow(1, stringResource(R.string.paste_step_1))
            StepRow(2, stringResource(R.string.paste_step_2))
            StepRow(3, stringResource(R.string.paste_step_3))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AssistChip(
                onClick = {
                    val clip = clipboard.getText()?.text.orEmpty()
                    if (clip.isBlank()) {
                        Toast.makeText(context, clipboardEmpty, Toast.LENGTH_SHORT).show()
                    } else {
                        text = if (text.isBlank()) clip else text + "\n" + clip
                        viewModel.resetState()
                    }
                },
                label = { Text(stringResource(R.string.paste_btn_clipboard)) },
                leadingIcon = { Icon(Icons.Filled.ContentPaste, contentDescription = null) },
            )
            if (text.isNotEmpty()) {
                TextButton(onClick = {
                    text = ""
                    viewModel.resetState()
                }) { Text(stringResource(R.string.paste_btn_clear)) }
            }
        }

        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                if (state != CaptureResult.Idle && state != CaptureResult.Working) viewModel.resetState()
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
            label = { Text(stringResource(R.string.paste_field_label)) },
            supportingText = { Text(stringResource(R.string.paste_char_count, text.length)) },
            shape = MaterialTheme.shapes.medium,
        )

        CaptureResultBanner(
            result = state,
            noneFoundText = stringResource(R.string.paste_none_found),
            onOpenReview = onExtracted,
        )

        InfoBanner(text = stringResource(R.string.capture_privacy))
    }
}

