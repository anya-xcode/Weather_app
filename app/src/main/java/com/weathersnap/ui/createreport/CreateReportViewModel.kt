package com.weathersnap.ui.createreport

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.weathersnap.domain.model.Report
import com.weathersnap.domain.model.WeatherInfo
import com.weathersnap.domain.repository.ReportRepository
import com.weathersnap.util.ImageCompressor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject

/**
 * Developer Judgment Challenge: Draft Recovery
 *
 * This ViewModel uses SavedStateHandle to persist in-progress report data
 * (notes, image paths, compression sizes) across configuration changes and
 * process death. The weather snapshot is passed via navigation argument and
 * also persisted in SavedStateHandle, ensuring the exact weather data from
 * selection time is preserved — never re-fetched or silently changed.
 *
 * Temporary image files are cleaned up when the report is saved or explicitly
 * discarded (navigating back without saving).
 */
data class CreateReportUiState(
    val weatherInfo: WeatherInfo? = null,
    val notes: String = "",
    val originalImagePath: String? = null,
    val compressedImagePath: String? = null,
    val originalImageSize: Long = 0,
    val compressedImageSize: Long = 0,
    val isSaving: Boolean = false,
    val isCompressing: Boolean = false,
    val saveSuccess: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class CreateReportViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val reportRepository: ReportRepository,
    private val imageCompressor: ImageCompressor,
    private val application: Application
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateReportUiState())
    val uiState: StateFlow<CreateReportUiState> = _uiState.asStateFlow()

    private val gson = Gson()

    // Keys for SavedStateHandle persistence
    private companion object {
        const val KEY_NOTES = "draft_notes"
        const val KEY_ORIGINAL_PATH = "draft_original_path"
        const val KEY_COMPRESSED_PATH = "draft_compressed_path"
        const val KEY_ORIGINAL_SIZE = "draft_original_size"
        const val KEY_COMPRESSED_SIZE = "draft_compressed_size"
        const val KEY_WEATHER_JSON = "draft_weather_json"
    }

    init {
        // Restore weather info from nav argument or saved state
        val weatherJson = savedStateHandle.get<String>(KEY_WEATHER_JSON)
            ?: savedStateHandle.get<String>("weatherJson")?.let { encoded ->
                URLDecoder.decode(encoded, StandardCharsets.UTF_8.toString()).also { decoded ->
                    // Persist decoded weather in saved state for process death recovery
                    savedStateHandle[KEY_WEATHER_JSON] = decoded
                }
            }

        val weatherInfo = weatherJson?.let {
            try {
                gson.fromJson(it, WeatherInfo::class.java)
            } catch (_: Exception) {
                null
            }
        }

        // Restore draft state
        val savedNotes = savedStateHandle.get<String>(KEY_NOTES) ?: ""
        val savedOriginalPath = savedStateHandle.get<String>(KEY_ORIGINAL_PATH)
        val savedCompressedPath = savedStateHandle.get<String>(KEY_COMPRESSED_PATH)
        val savedOriginalSize = savedStateHandle.get<Long>(KEY_ORIGINAL_SIZE) ?: 0L
        val savedCompressedSize = savedStateHandle.get<Long>(KEY_COMPRESSED_SIZE) ?: 0L

        _uiState.update {
            it.copy(
                weatherInfo = weatherInfo,
                notes = savedNotes,
                originalImagePath = savedOriginalPath,
                compressedImagePath = savedCompressedPath,
                originalImageSize = savedOriginalSize,
                compressedImageSize = savedCompressedSize
            )
        }
    }

    fun onNotesChange(notes: String) {
        _uiState.update { it.copy(notes = notes) }
        savedStateHandle[KEY_NOTES] = notes
    }

    fun onImageCaptured(imagePath: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCompressing = true) }

            try {
                val result = withContext(Dispatchers.IO) {
                    imageCompressor.compressImage(
                        context = application,
                        originalPath = imagePath
                    )
                }

                // Save to SavedStateHandle for draft recovery
                savedStateHandle[KEY_ORIGINAL_PATH] = imagePath
                savedStateHandle[KEY_COMPRESSED_PATH] = result.compressedPath
                savedStateHandle[KEY_ORIGINAL_SIZE] = result.originalSize
                savedStateHandle[KEY_COMPRESSED_SIZE] = result.compressedSize

                _uiState.update {
                    it.copy(
                        originalImagePath = imagePath,
                        compressedImagePath = result.compressedPath,
                        originalImageSize = result.originalSize,
                        compressedImageSize = result.compressedSize,
                        isCompressing = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCompressing = false,
                        errorMessage = "Image compression failed: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        val weather = state.weatherInfo ?: return

        if (state.compressedImagePath.isNullOrBlank()) {
            _uiState.update { it.copy(errorMessage = "Please capture a photo first") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }

            try {
                val report = Report(
                    cityName = weather.cityName,
                    temperature = weather.temperature,
                    condition = weather.condition,
                    humidity = weather.humidity,
                    windSpeed = weather.windSpeed,
                    pressure = weather.pressure,
                    imagePath = state.compressedImagePath,
                    originalImageSize = state.originalImageSize,
                    compressedImageSize = state.compressedImageSize,
                    notes = state.notes,
                    timestamp = System.currentTimeMillis()
                )

                withContext(Dispatchers.IO) {
                    reportRepository.saveReport(report)
                }

                // Clean up original (uncompressed) temp file after saving
                withContext(Dispatchers.IO) {
                    state.originalImagePath?.let { imageCompressor.deleteTempFile(it) }
                }

                // Clear draft from SavedStateHandle
                clearDraft()

                _uiState.update { it.copy(isSaving = false, saveSuccess = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = "Failed to save report: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun clearDraft() {
        savedStateHandle.remove<String>(KEY_NOTES)
        savedStateHandle.remove<String>(KEY_ORIGINAL_PATH)
        savedStateHandle.remove<String>(KEY_COMPRESSED_PATH)
        savedStateHandle.remove<Long>(KEY_ORIGINAL_SIZE)
        savedStateHandle.remove<Long>(KEY_COMPRESSED_SIZE)
        savedStateHandle.remove<String>(KEY_WEATHER_JSON)
    }

    /**
     * Clean up temporary files if user navigates away without saving.
     */
    fun cleanupOnDiscard() {
        val state = _uiState.value
        if (!state.saveSuccess) {
            viewModelScope.launch(Dispatchers.IO) {
                imageCompressor.deleteTempFile(state.originalImagePath)
                imageCompressor.deleteTempFile(state.compressedImagePath)
            }
            clearDraft()
        }
    }
}
