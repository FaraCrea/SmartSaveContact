package com.smartsave.contacts.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.smartsave.contacts.R
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.numberengine.CandidateSourceHint
import com.smartsave.contacts.numberengine.PhoneNumberExtractor
import com.smartsave.contacts.ui.components.BannerTone
import com.smartsave.contacts.ui.components.InfoBanner
import javax.inject.Inject
import javax.inject.Singleton

/** One result model for every manual capture screen (paste, image, call log). */
sealed interface CaptureResult {
    data object Idle : CaptureResult

    data object Working : CaptureResult

    data class Found(
        val count: Int,
    ) : CaptureResult

    /** Numbers were found but every one was captured before, so nothing new was staged. */
    data class AlreadyKnown(
        val count: Int,
    ) : CaptureResult

    data object NoneFound : CaptureResult

    data object PermissionDenied : CaptureResult

    data class Error(
        val message: String,
    ) : CaptureResult
}

/**
 * Tells "nothing in this text" apart from "everything here is already known".
 * Before, both showed "no valid number found", which made users think the app
 * was broken when they pasted the same chat twice.
 */
@Singleton
class CaptureFeedback
    @Inject
    constructor(
        private val userPreferences: UserPreferences,
    ) {
        suspend fun resultFor(
            text: String,
            stagedCount: Int,
            hint: CandidateSourceHint = CandidateSourceHint.PLAIN_TEXT,
        ): CaptureResult {
            if (stagedCount > 0) return CaptureResult.Found(stagedCount)
            val detectable = PhoneNumberExtractor(userPreferences.getDefaultRegion()).extract(text, hint).size
            return if (detectable > 0) CaptureResult.AlreadyKnown(detectable) else CaptureResult.NoneFound
        }
    }

/** The banner each result shows; nothing for idle/working/found (found navigates away). */
@Composable
fun CaptureResultBanner(
    result: CaptureResult,
    noneFoundText: String,
    onOpenReview: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    deniedText: String? = null,
) {
    when (result) {
        is CaptureResult.Found ->
            InfoBanner(text = stringResource(R.string.capture_found, result.count), tone = BannerTone.Success)
        is CaptureResult.AlreadyKnown ->
            InfoBanner(
                text = stringResource(R.string.capture_already_known, result.count),
                tone = BannerTone.Info,
                actionLabel = stringResource(R.string.capture_open_review),
                onAction = onOpenReview,
            )
        CaptureResult.NoneFound -> InfoBanner(text = noneFoundText, tone = BannerTone.Warning)
        CaptureResult.PermissionDenied ->
            InfoBanner(
                text = deniedText ?: noneFoundText,
                tone = BannerTone.Error,
                actionLabel = onOpenSettings?.let { stringResource(R.string.calllog_open_settings) },
                onAction = onOpenSettings,
            )
        is CaptureResult.Error ->
            InfoBanner(text = stringResource(R.string.common_error_with_message, result.message), tone = BannerTone.Error)
        CaptureResult.Idle, CaptureResult.Working -> Unit
    }
}
