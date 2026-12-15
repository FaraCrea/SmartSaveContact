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
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<ShareReceiverUiState>(ShareReceiverUiState.Processing)
        val uiState: StateFlow<ShareReceiverUiState> = _uiState.asStateFlow()

        fun processSharedText(text: String) {
            viewModelScope.launch {
                val found = extractAndStage(text, CaptureSource.SHARE_INTENT, CandidateSourceHint.PLAIN_TEXT)
                _uiState.value = ShareReceiverUiState.Done(found.size)
            }
        }

        fun processSharedImage(uri: Uri) {
            viewModelScope.launch {
                try {
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    val image = InputImage.fromFilePath(context, uri)
                    val visionText = recognizer.process(image).await()
                    val found =
                        extractAndStage(visionText.text, CaptureSource.SHARE_INTENT, CandidateSourceHint.OCR_IMAGE)
                    _uiState.value = ShareReceiverUiState.Done(found.size)
                } catch (e: Exception) {
                    _uiState.value =
                        ShareReceiverUiState.Error(e.message ?: context.getString(R.string.error_generic_image))
                }
            }
        }
    }
