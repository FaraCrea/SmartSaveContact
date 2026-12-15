package com.smartsave.contacts.sync

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.smartsave.contacts.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

sealed interface SheetsAuthResult {
    data class Authorized(
        val accessToken: String,
    ) : SheetsAuthResult

    data class NeedsConsent(
        val intentSender: android.content.IntentSender,
    ) : SheetsAuthResult

    data class Failed(
        val message: String,
    ) : SheetsAuthResult
}

/**
 * Requests OAuth authorization for the Sheets API scope using the current,
 * non-deprecated `AuthorizationClient` (the classic GoogleSignInClient API is
 * officially deprecated as of 2026). NOT independently verifiable without a
 * real Google Cloud OAuth setup — see fitur-diferensiasi-riset-lanjutan.md
 * section C.4 and the setup note in Sheets sync screen.
 */
@Singleton
class SheetsAuthManager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val authorizationClient by lazy { Identity.getAuthorizationClient(context) }

        suspend fun requestAuthorization(): SheetsAuthResult =
            suspendCancellableCoroutine { continuation ->
                val request =
                    AuthorizationRequest
                        .builder()
                        .setRequestedScopes(listOf(Scope(SHEETS_SCOPE)))
                        .build()

                authorizationClient
                    .authorize(request)
                    .addOnSuccessListener { result ->
                        val token = result.accessToken
                        val pendingIntent = result.pendingIntent
                        when {
                            token != null -> continuation.resume(SheetsAuthResult.Authorized(token))
                            pendingIntent != null ->
                                continuation.resume(SheetsAuthResult.NeedsConsent(pendingIntent.intentSender))
                            else ->
                                continuation.resume(
                                    SheetsAuthResult.Failed(context.getString(R.string.sheets_error_no_token_or_consent)),
                                )
                        }
                    }.addOnFailureListener { exception ->
                        val message =
                            if (exception is ApiException) {
                                "ApiException(${exception.statusCode}): ${exception.message}"
                            } else {
                                exception.message ?: context.getString(R.string.sheets_error_authorization_failed)
                            }
                        continuation.resume(SheetsAuthResult.Failed(message))
                    }
            }

        fun handleConsentResult(data: Intent?): SheetsAuthResult =
            try {
                val result = authorizationClient.getAuthorizationResultFromIntent(data)
                val token = result.accessToken
                if (token != null) {
                    SheetsAuthResult.Authorized(token)
                } else {
                    SheetsAuthResult.Failed(context.getString(R.string.sheets_error_consent_empty_token))
                }
            } catch (e: ApiException) {
                SheetsAuthResult.Failed("ApiException(${e.statusCode}): ${e.message}")
            }

        companion object {
            const val SHEETS_SCOPE = "https://www.googleapis.com/auth/spreadsheets"
        }
    }
