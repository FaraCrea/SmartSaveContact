package com.smartsave.contacts.share

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.usecase.ExtractAndStageCandidatesUseCase
import com.smartsave.contacts.numberengine.CandidateSourceHint
import com.smartsave.contacts.ui.common.CaptureFeedback
import com.smartsave.contacts.ui.common.CaptureResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

sealed interface ShareReceiverUiState {
    data object Processing : ShareReceiverUiState

    data class Done(
        val foundCount: Int,
        /** Numbers that were in the shared content but already known (list or Contacts). */
        val alreadyKnown: Int = 0,
    ) : ShareReceiverUiState

    data class Error(
        val message: String,
    ) : ShareReceiverUiState
}

@HiltViewModel
class ShareReceiverViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val extractAndStage: ExtractAndStageCandidatesUseCase,
        private val feedback: CaptureFeedback,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<ShareReceiverUiState>(ShareReceiverUiState.Processing)
        val uiState: StateFlow<ShareReceiverUiState> = _uiState.asStateFlow()

        /** Guards against processing the same share twice (e.g. after rotation). */
        private var started = false

        fun processSharedText(text: String) {
            if (started) return
            started = true
            viewModelScope.launch {
                try {
                    val found = extractAndStage(text, CaptureSource.SHARE_INTENT, CandidateSourceHint.PLAIN_TEXT)
                    _uiState.value = doneState(text, found.size, CandidateSourceHint.PLAIN_TEXT)
                } catch (e: Exception) {
                    _uiState.value = ShareReceiverUiState.Error(e.message ?: context.getString(R.string.error_generic_image))
                }
            }
        }

        fun processSharedImage(uri: Uri) {
            if (started) return
            started = true
            viewModelScope.launch {
                // Created per share and always closed: ML Kit holds native memory.
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                try {
                    val image = InputImage.fromFilePath(context, uri)
                    val visionText = recognizer.process(image).await()
                    val found =
                        extractAndStage(visionText.text, CaptureSource.SHARE_INTENT, CandidateSourceHint.OCR_IMAGE)
                    _uiState.value = doneState(visionText.text, found.size, CandidateSourceHint.OCR_IMAGE)
                } catch (e: Exception) {
                    _uiState.value =
                        ShareReceiverUiState.Error(e.message ?: context.getString(R.string.error_generic_image))
                } finally {
                    recognizer.close()
                }
            }
        }

        private suspend fun doneState(
            text: String,
            staged: Int,
            hint: CandidateSourceHint,
        ): ShareReceiverUiState.Done =
            when (val r = feedback.resultFor(text, staged, hint)) {
                is CaptureResult.AlreadyKnown -> ShareReceiverUiState.Done(foundCount = 0, alreadyKnown = r.count)
                else -> ShareReceiverUiState.Done(foundCount = staged)
            }
    }
