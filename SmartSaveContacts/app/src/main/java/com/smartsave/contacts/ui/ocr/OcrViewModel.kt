package com.smartsave.contacts.ui.ocr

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

sealed interface OcrUiState {
    data object Idle : OcrUiState

    data object Processing : OcrUiState

    data class Success(
        val foundCount: Int,
    ) : OcrUiState

    data object NoneFound : OcrUiState

    data class Error(
        val message: String,
    ) : OcrUiState
}

@HiltViewModel
class OcrViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val extractAndStage: ExtractAndStageCandidatesUseCase,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<OcrUiState>(OcrUiState.Idle)
        val uiState: StateFlow<OcrUiState> = _uiState.asStateFlow()

        private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        fun processImage(uri: Uri) {
            viewModelScope.launch {
                _uiState.value = OcrUiState.Processing
                try {
                    val image = InputImage.fromFilePath(context, uri)
                    val visionText = recognizer.process(image).await()
                    val found = extractAndStage(visionText.text, CaptureSource.OCR_IMAGE, CandidateSourceHint.OCR_IMAGE)
                    _uiState.value =
                        if (found.isEmpty()) OcrUiState.NoneFound else OcrUiState.Success(found.size)
                } catch (e: Exception) {
                    _uiState.value = OcrUiState.Error(e.message ?: context.getString(R.string.error_generic_image))
                }
            }
        }

        fun resetState() {
            _uiState.value = OcrUiState.Idle
        }
    }
