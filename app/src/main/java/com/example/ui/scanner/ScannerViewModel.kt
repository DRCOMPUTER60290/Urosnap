package com.example.ui.scanner

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiAiService
import com.example.ai.ImageSanitizer
import com.example.ai.ScanAnalysisResult
import com.example.ai.ScannedMeasurementRow
import com.example.data.MictionRepository
import com.example.data.ScanDocumentType
import com.example.data.VoidingEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "ScannerViewModel"

sealed interface ScannerUiState {
    data object Ready : ScannerUiState
    data object Analyzing : ScannerUiState
    data class Review(
        val result: ScanAnalysisResult,
        val graduatedConfirmed: Boolean = false,
        val photoDeleted: Boolean = true
    ) : ScannerUiState
    data class Error(val message: String, val photoDeleted: Boolean = true) : ScannerUiState
    data class Saved(val count: Int) : ScannerUiState
}

class ScannerViewModel(
    private val aiService: GeminiAiService,
    private val repository: MictionRepository
) : ViewModel() {

    private val _selectedType = MutableStateFlow(ScanDocumentType.VOIDING_SHEET)
    val selectedType: StateFlow<ScanDocumentType> = _selectedType.asStateFlow()

    private val _uiState = MutableStateFlow<ScannerUiState>(ScannerUiState.Ready)
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    fun selectDocumentType(type: ScanDocumentType) {
        _selectedType.value = type
    }

    fun reset() {
        _uiState.value = ScannerUiState.Ready
    }

    fun analyzeUri(context: Context, uri: Uri, tempFileToDelete: File? = null) {
        viewModelScope.launch {
            _uiState.value = ScannerUiState.Analyzing
            var photoDeleted = false
            try {
                val cleanBitmap = withContext(Dispatchers.IO) {
                    ImageSanitizer.decodeAndStripMetadata(context, uri)
                }
                // Delete camera temp file right after reading into memory (never retained on disk!)
                ImageSanitizer.deleteTempFileSafely(tempFileToDelete)
                photoDeleted = true

                val result = try {
                    aiService.analyzeDocumentPhoto(cleanBitmap, _selectedType.value)
                } finally {
                    if (!cleanBitmap.isRecycled) cleanBitmap.recycle()
                }

                if (result.rows.isEmpty()) {
                    _uiState.value = ScannerUiState.Error(
                        message = result.generalWarning
                            ?: "Aucune mesure lisible n’a été détectée sur cette photo. Essayez un cadrage plus net ou utilisez la saisie manuelle.",
                        photoDeleted = true
                    )
                } else {
                    _uiState.value = ScannerUiState.Review(
                        result = result,
                        graduatedConfirmed = !result.isGraduatedContainer,
                        photoDeleted = true
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini photo analysis timed out", e)
                _uiState.value = ScannerUiState.Error(
                    "L’analyse a expiré. Vérifiez votre connexion Internet puis réessayez.",
                    photoDeleted = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini photo analysis failed", e)
                _uiState.value = ScannerUiState.Error(
                    e.localizedMessage
                        ?: "Impossible d’analyser la photo avec Gemini. Vérifiez votre connexion Internet.",
                    photoDeleted = true
                )
            } finally {
                if (!photoDeleted) {
                    ImageSanitizer.deleteTempFileSafely(tempFileToDelete)
                }
            }
        }
    }

    fun updateRow(rowId: String, transform: (ScannedMeasurementRow) -> ScannedMeasurementRow) {
        val current = _uiState.value as? ScannerUiState.Review ?: return
        val updatedRows = current.result.rows.map { row ->
            if (row.rowId == rowId) transform(row) else row
        }
        _uiState.value = current.copy(result = current.result.copy(rows = updatedRows))
    }

    fun setGraduatedConfirmed(confirmed: Boolean) {
        val current = _uiState.value as? ScannerUiState.Review ?: return
        _uiState.value = current.copy(graduatedConfirmed = confirmed)
    }

    fun saveSelectedRows(onSaved: (Int) -> Unit) {
        val current = _uiState.value as? ScannerUiState.Review ?: return
        val chosen = current.result.rows.filter { it.selected }
        if (chosen.isEmpty()) return
        if (current.result.isGraduatedContainer && !current.graduatedConfirmed) return

        viewModelScope.launch {
            val entries: List<VoidingEntry> = chosen.map { it.toVoidingEntry() }
            repository.insertEntries(entries)
            _uiState.value = ScannerUiState.Saved(entries.size)
            onSaved(entries.size)
        }
    }
}
