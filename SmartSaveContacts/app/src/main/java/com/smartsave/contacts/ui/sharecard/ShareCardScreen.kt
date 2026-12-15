package com.smartsave.contacts.ui.sharecard

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.util.QrCodeGenerator
import com.smartsave.contacts.util.ShareFileHelper
import kotlinx.coroutines.launch

@Composable
fun ShareCardScreen(
    onBack: () -> Unit,
    viewModel: ShareCardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }

    SmartScreen(title = stringResource(R.string.sharecard_title), onBack = onBack) {
        BodyText(stringResource(R.string.sharecard_subtitle))

        SoftCard {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::updateName,
                label = { Text(stringResource(R.string.sharecard_field_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.number,
                onValueChange = viewModel::updateNumber,
                label = { Text(stringResource(R.string.sharecard_field_number)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(modifier = Modifier.fillMaxWidth(), onClick = { viewModel.save() }) {
                Text(stringResource(R.string.common_save))
            }
            if (state.saved) {
                Text(stringResource(R.string.common_saved_notice), color = MaterialTheme.colorScheme.primary)
            }
        }

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    val vcf = viewModel.buildOwnVcf()
                    if (vcf != null) {
                        ShareFileHelper.shareAsFile(context, vcf, "kontak_saya.vcf", "text/x-vcard")
                    }
                }
            },
        ) { Text(stringResource(R.string.sharecard_btn_share)) }

        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    val vcf = viewModel.buildOwnVcf()
                    if (vcf != null) {
                        qrBitmap = QrCodeGenerator.generate(vcf)
                    }
                }
            },
        ) { Text(stringResource(R.string.sharecard_btn_show_qr)) }

        qrBitmap?.let { bitmap ->
            SoftCard {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.sharecard_qr_content_description),
                    modifier = Modifier.size(240.dp).align(Alignment.CenterHorizontally),
                )
                BodyText(stringResource(R.string.sharecard_qr_hint))
            }
        }
    }
}
