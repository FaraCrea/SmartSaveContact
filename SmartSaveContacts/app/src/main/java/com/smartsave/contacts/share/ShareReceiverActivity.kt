package com.smartsave.contacts.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.settings.ThemeMode
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.SecondaryButton
import com.smartsave.contacts.ui.theme.SmartTheme
import javax.inject.Inject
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

    @Inject
    lateinit var userPreferences: UserPreferences

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.action != Intent.ACTION_SEND) {
            finish()
            return
        }
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        // The view model ignores a second call, so a rotation never scans the share twice.
        handleSendIntent(intent)

        setContent {
            val themeMode by userPreferences.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val darkTheme =
                when (themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            SmartSaveTheme(darkTheme = darkTheme) {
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
    val brand = SmartTheme.brand

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Brand band at the top, same look as the main app's headers.
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(brand.heroBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelLarge, color = brand.onHeroMuted)
            Text(
                stringResource(R.string.share_receiver_label),
                style = MaterialTheme.typography.headlineSmall,
                color = brand.onHero,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            when (val s = state) {
                is ShareReceiverUiState.Processing -> {
                    CircularProgressIndicator(modifier = Modifier.size(56.dp), strokeWidth = 4.dp)
                    Text(
                        stringResource(R.string.share_receiver_processing),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                }
                is ShareReceiverUiState.Done -> {
                    val (icon, tint, message) =
                        when {
                            s.foundCount > 0 ->
                                Triple(Icons.Outlined.CheckCircle, brand.success, stringResource(R.string.share_receiver_found_count, s.foundCount))
                            s.alreadyKnown > 0 ->
                                Triple(Icons.Outlined.Info, brand.info, stringResource(R.string.share_receiver_already_known, s.alreadyKnown))
                            else ->
                                Triple(Icons.Outlined.Inbox, MaterialTheme.colorScheme.outline, stringResource(R.string.share_receiver_none_found))
                        }
                    ResultIcon(icon, tint)
                    Text(
                        stringResource(R.string.share_receiver_done_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                is ShareReceiverUiState.Error -> {
                    ResultIcon(Icons.Outlined.ErrorOutline, MaterialTheme.colorScheme.error)
                    Text(
                        stringResource(R.string.common_error_with_message, s.message),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state is ShareReceiverUiState.Done) {
                PrimaryButton(
                    text = stringResource(R.string.share_receiver_btn_open_review),
                    onClick = onOpenReview,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SecondaryButton(
                text = stringResource(R.string.share_receiver_btn_close),
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ResultIcon(
    icon: ImageVector,
    tint: Color,
) {
    Box(
        modifier = Modifier.size(96.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(48.dp))
    }
}
