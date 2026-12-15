package com.smartsave.contacts.ui.ocr

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.smartsave.contacts.ui.ocr.OcrUiState as UiState

@Composable
fun OcrScreen(
    onExtracted: () -> Unit,
    onBack: () -> Unit,
    viewModel: OcrViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    val pickImage =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            uri?.let { viewModel.processImage(it) }
        }

    LaunchedEffect(state) {
        if (state is UiState.Success) {
            onExtracted()
            viewModel.resetState()
        }
    }

    SmartScreen(title = stringResource(R.string.ocr_title), onBack = onBack) {
        BodyText(stringResource(R.string.ocr_subtitle))

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        ) {
            Text(stringResource(R.string.ocr_btn_pick_image))
        }

        when (val s = state) {
            is UiState.Processing -> {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                BodyText(stringResource(R.string.ocr_processing))
            }
            is UiState.NoneFound -> Text(stringResource(R.string.ocr_none_found), color = MaterialTheme.colorScheme.error)
            is UiState.Error ->
                Text(stringResource(R.string.common_error_with_message, s.message), color = MaterialTheme.colorScheme.error)
            else -> Unit
        }
    }
}
