package com.smartsave.contacts.ui.sharecard

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.components.BannerTone
import com.smartsave.contacts.ui.components.BodyText
import com.smartsave.contacts.ui.components.HeroCard
import com.smartsave.contacts.ui.components.InfoBanner
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.SecondaryButton
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SmartScreen
import com.smartsave.contacts.ui.components.SoftCard
import com.smartsave.contacts.ui.theme.SmartTheme
import com.smartsave.contacts.util.QrCodeGenerator
import com.smartsave.contacts.util.ShareFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ShareCardScreen(
    onBack: () -> Unit,
    viewModel: ShareCardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    val defaultName = stringResource(R.string.sharecard_default_name)

    SmartScreen(
        title = stringResource(R.string.sharecard_title),
        subtitle = stringResource(R.string.sharecard_header_subtitle),
        onBack = onBack,
    ) {
        // Live business-card preview.
        SectionLabel(stringResource(R.string.sharecard_preview_label))
        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val initials =
                    state.name.trim().split(" ").filter { it.isNotBlank() }.take(2)
                        .joinToString("") { it.first().uppercase() }
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(SmartTheme.brand.goldBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    if (initials.isBlank()) {
                        Icon(Icons.Outlined.Person, contentDescription = null, tint = Color(0xFF3A2600))
                    } else {
                        Text(initials, style = MaterialTheme.typography.titleLarge, color = Color(0xFF3A2600), fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        state.name.ifBlank { stringResource(R.string.sharecard_name_placeholder) },
                        style = MaterialTheme.typography.titleLarge,
                        color = SmartTheme.brand.onHero,
                        maxLines = 1,
                    )
                    Text(
                        state.previewNumber ?: state.number.ifBlank { stringResource(R.string.sharecard_number_placeholder) },
                        style = MaterialTheme.typography.bodyLarge,
                        color = SmartTheme.brand.onHeroMuted,
                        maxLines = 1,
                    )
                }
                Icon(Icons.Outlined.Badge, contentDescription = null, tint = SmartTheme.brand.gold)
            }
        }
        BodyText(stringResource(R.string.sharecard_subtitle))

        SoftCard {
            OutlinedTextField(
                value = state.name,
                onValueChange = {
                    viewModel.updateName(it)
                    qrBitmap = null
                },
                label = { Text(stringResource(R.string.sharecard_field_name)) },
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.number,
                onValueChange = {
                    viewModel.updateNumber(it)
                    qrBitmap = null
                },
                label = { Text(stringResource(R.string.sharecard_field_number)) },
                leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                singleLine = true,
                isError = state.invalidNumber,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.invalidNumber) {
                InfoBanner(text = stringResource(R.string.sharecard_invalid_number), tone = BannerTone.Warning)
            }
            SecondaryButton(
                text = stringResource(if (state.saved) R.string.common_saved_notice else R.string.common_save),
                onClick = { viewModel.save() },
                icon = Icons.Outlined.Save,
                enabled = !state.saved,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PrimaryButton(
            text = stringResource(R.string.sharecard_btn_share),
            icon = Icons.Outlined.Share,
            loading = busy,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    busy = true
                    val vcf = viewModel.buildOwnVcf(defaultName)
                    busy = false
                    if (vcf != null) {
                        ShareFileHelper.shareAsFile(context, vcf, "kontak_saya.vcf", "text/x-vcard")
                    }
                }
            },
        )

        SecondaryButton(
            text = stringResource(if (qrBitmap == null) R.string.sharecard_btn_show_qr else R.string.sharecard_hide_qr),
            icon = Icons.Outlined.QrCode2,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (qrBitmap != null) {
                    qrBitmap = null
                } else {
                    scope.launch {
                        val vcf = viewModel.buildOwnVcf(defaultName)
                        if (vcf != null) {
                            qrBitmap = withContext(Dispatchers.Default) { QrCodeGenerator.generate(vcf) }
                        }
                    }
                }
            },
        )

        AnimatedVisibility(visible = qrBitmap != null) {
            qrBitmap?.let { bitmap ->
                SoftCard {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.sharecard_qr_content_description),
                            modifier = Modifier.padding(12.dp).size(240.dp),
                        )
                    }
                    Text(
                        stringResource(R.string.sharecard_qr_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
