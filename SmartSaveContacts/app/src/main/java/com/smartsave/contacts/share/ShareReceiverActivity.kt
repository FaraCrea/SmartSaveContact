package com.smartsave.contacts.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartsave.contacts.MainActivity
import com.smartsave.contacts.R
import com.smartsave.contacts.ui.theme.SmartSaveTheme
import com.smartsave.contacts.util.AppLocale
import dagger.hilt.android.AndroidEntryPoint

const val EXTRA_OPEN_REVIEW = "com.smartsave.contacts.EXTRA_OPEN_REVIEW"

/**
 * Entry point for Android's Share sheet — e.g. long-press a WhatsApp message
 * or an image and choose "Simpan ke SmartSave". Zero special permissions.
 */
@AndroidEntryPoint
class ShareReceiverActivity : ComponentActivity() {
    private val viewModel: ShareReceiverViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        when (intent?.action) {
            Intent.ACTION_SEND -> handleSendIntent(intent)
            else -> finish()
        }

        setContent {
            SmartSaveTheme {
                ShareReceiverContent(
                    viewModel = viewModel,
                    onOpenReview = {
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .putExtra(EXTRA_OPEN_REVIEW, true)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        )
                        finish()
                    },
                    onClose = { finish() },
                )
            }
        }
    }

    private fun handleSendIntent(intent: Intent) {
        when {
            intent.type == "text/plain" -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                viewModel.processSharedText(text)
            }
            intent.type?.startsWith("image/") == true -> {
                val uri =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_STREAM)
                    }
                if (uri != null) {
                    viewModel.processSharedImage(uri)
                } else {
                    finish()
                }
            }
            else -> finish()
        }
    }
}

@Composable
private fun ShareReceiverContent(
    viewModel: ShareReceiverViewModel,
    onOpenReview: () -> Unit,
    onClose: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp)) {
            when (val s = state) {
                is ShareReceiverUiState.Processing -> Text(stringResource(R.string.share_receiver_processing))
                is ShareReceiverUiState.Done -> {
                    Text(
                        if (s.foundCount > 0) {
                            stringResource(R.string.share_receiver_found_count, s.foundCount)
                        } else {
                            stringResource(R.string.share_receiver_none_found)
                        },
                    )
                    Button(modifier = Modifier.padding(top = 12.dp), onClick = onOpenReview) {
                        Text(stringResource(R.string.share_receiver_btn_open_review))
                    }
                }
                is ShareReceiverUiState.Error -> Text(stringResource(R.string.common_error_with_message, s.message))
            }
            Button(modifier = Modifier.padding(top = 8.dp), onClick = onClose) {
                Text(stringResource(R.string.share_receiver_btn_close))
            }
        }
    }
}
