package com.smartsave.contacts.ui.ocr

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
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
import java.io.File
import javax.inject.Inject

@HiltViewModel
class OcrViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val extractAndStage: ExtractAndStageCandidatesUseCase,
        private val feedback: CaptureFeedback,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<CaptureResult>(CaptureResult.Idle)
        val uiState: StateFlow<CaptureResult> = _uiState.asStateFlow()

        // Created on first use and closed in onCleared: the recognizer holds a native
        // model in memory, which used to stay loaded after leaving the screen.
        private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
        private var recognizerUsed = false

        /** A fresh cache file for the camera to write into; old shots are removed first. */
        fun newCameraUri(): Uri {
            val dir = File(context.cacheDir, "ocr").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "shot_${System.currentTimeMillis()}.jpg")
            return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }

        fun processImage(uri: Uri) {
            if (_uiState.value == CaptureResult.Working) return
            viewModelScope.launch {
                _uiState.value = CaptureResult.Working
                _uiState.value =
                    try {
                        val image = InputImage.fromFilePath(context, uri)
                        recognizerUsed = true
                        val visionText = recognizer.process(image).await()
                        val found = extractAndStage(visionText.text, CaptureSource.OCR_IMAGE, CandidateSourceHint.OCR_IMAGE)
                        feedback.resultFor(visionText.text, found.size, CandidateSourceHint.OCR_IMAGE)
                    } catch (e: Exception) {
                        CaptureResult.Error(e.message ?: context.getString(R.string.error_generic_image))
                    }
            }
        }

        fun resetState() {
            _uiState.value = CaptureResult.Idle
        }

        override fun onCleared() {
            if (recognizerUsed) runCatching { recognizer.close() }
            File(context.cacheDir, "ocr").listFiles()?.forEach { it.delete() }
            super.onCleared()
        }
    }
