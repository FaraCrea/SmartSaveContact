package com.smartsave.contacts.ui.calllog

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.calllog.CallLogUiState as UiState
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.SmartScreen

@Composable
fun CallLogScreen(
    onExtracted: () -> Unit,
    onBack: () -> Unit,
    viewModel: CallLogViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) viewModel.scanNow()
        }

    LaunchedEffect(state) {
        if (state is UiState.Done) {
            onExtracted()
            viewModel.resetState()
        }
    }

    SmartScreen(title = stringResource(R.string.calllog_title), onBack = onBack) {
        BodyText(stringResource(R.string.calllog_subtitle))

        if (state is UiState.Scanning) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp))
        }

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val hasPermission =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
                        PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    viewModel.scanNow()
                } else {
                    permissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                }
            },
        ) {
            Text(stringResource(R.string.calllog_btn_scan))
        }
    }
}
