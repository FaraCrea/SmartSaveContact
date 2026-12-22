package com.smartsave.contacts.ui.ocr

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.common.CaptureResult
import com.smartsave.contacts.ui.common.CaptureResultBanner
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.HeroCard
import com.smartsave.contacts.ui.components.InfoBanner
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.SecondaryButton
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.theme.SmartTheme

@Composable
fun OcrScreen(
    onExtracted: () -> Unit,
    onBack: () -> Unit,
    viewModel: OcrViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val cameraMissing = stringResource(R.string.ocr_camera_missing)
    // Kept across rotation: the camera app may recreate this screen before returning.
    var pendingShot by rememberSaveable { mutableStateOf<String?>(null) }

    val pickImage =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            uri?.let { viewModel.processImage(it) }
        }
    val takePicture =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            val shot = pendingShot
            pendingShot = null
            if (saved && shot != null) viewModel.processImage(Uri.parse(shot))
        }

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
            onExtracted()
            viewModel.resetState()
        }
    }

    val working = state == CaptureResult.Working

    SmartScreen(
        title = stringResource(R.string.ocr_title),
        subtitle = stringResource(R.string.ocr_header_subtitle),
        onBack = onBack,
    ) {
        HeroCard {
            Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = SmartTheme.brand.gold, modifier = Modifier.size(36.dp))
            Text(stringResource(R.string.ocr_hero_title), style = MaterialTheme.typography.titleLarge, color = SmartTheme.brand.onHero)
            Text(stringResource(R.string.ocr_hero_desc), style = MaterialTheme.typography.bodyMedium, color = SmartTheme.brand.onHeroMuted)
        }

        PrimaryButton(
            text = stringResource(R.string.ocr_btn_camera),
            icon = Icons.Filled.PhotoCamera,
            enabled = !working,
            onClick = {
                val uri = viewModel.newCameraUri()
                pendingShot = uri.toString()
                try {
                    takePicture.launch(uri)
                } catch (e: ActivityNotFoundException) {
                    pendingShot = null
                    Toast.makeText(context, cameraMissing, Toast.LENGTH_SHORT).show()
                }
            },
        )
        SecondaryButton(
            text = stringResource(R.string.ocr_btn_gallery),
            icon = Icons.Filled.PhotoLibrary,
            enabled = !working,
            onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        )

        if (working) {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    }
                    BodyText(stringResource(R.string.ocr_processing))
                }
            }
        }

        CaptureResultBanner(
            result = state,
            noneFoundText = stringResource(R.string.ocr_none_found),
            onOpenReview = onExtracted,
        )

        InfoBanner(text = stringResource(R.string.ocr_tip))
        BodyText(stringResource(R.string.ocr_subtitle))
    }
}
