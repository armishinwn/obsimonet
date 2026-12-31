package com.armishinwn.obsimonet.presentation.image_palette

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.armishinwn.obsimonet.AppContainer
import com.armishinwn.obsimonet.common.MonetScheme
import com.armishinwn.obsimonet.data.local.PaletteEntity
import com.armishinwn.obsimonet.data.local.PaletteRepository
import com.armishinwn.obsimonet.data.prefs.ObsiMonetPreferences
import com.armishinwn.obsimonet.engine.ImageColorExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ImagePaletteUiState {
    data object Idle : ImagePaletteUiState
    data object Loading : ImagePaletteUiState
    data object ColorsReady : ImagePaletteUiState
    data class Error(val message: String) : ImagePaletteUiState
}

class ImagePaletteViewModel(
    private val paletteId: Int,
    private val extractor: ImageColorExtractor,
    private val paletteRepository: PaletteRepository,
    private val preferences: ObsiMonetPreferences,
) : ViewModel() {

    val isEditMode: Boolean = paletteId != -1

    private val _uiState = MutableStateFlow<ImagePaletteUiState>(ImagePaletteUiState.Idle)
    val uiState: StateFlow<ImagePaletteUiState> = _uiState.asStateFlow()

    private val _imageBitmap = MutableStateFlow<Bitmap?>(null)
    val imageBitmap: StateFlow<Bitmap?> = _imageBitmap.asStateFlow()

    private val _extractedColors = MutableStateFlow<List<Int>>(emptyList())
    val extractedColors: StateFlow<List<Int>> = _extractedColors.asStateFlow()

    private val _selectedColorIndex = MutableStateFlow<Int?>(null)
    val selectedColorIndex: StateFlow<Int?> = _selectedColorIndex.asStateFlow()

    private val _manualColor = MutableStateFlow<Int?>(null)
    val manualColor: StateFlow<Int?> = _manualColor.asStateFlow()

    private val _selectedScheme = MutableStateFlow(MonetScheme.TONAL_SPOT)
    val selectedScheme: StateFlow<MonetScheme> = _selectedScheme.asStateFlow()

    private val _initialName = MutableStateFlow<String?>(null)
    val initialName: StateFlow<String?> = _initialName.asStateFlow()

    init {
        if (isEditMode) {
            viewModelScope.launch {
                val existing = paletteRepository.getById(paletteId)
                if (existing != null) {
                    _manualColor.value = existing.argbColor
                    _selectedScheme.value = MonetScheme.fromName(existing.scheme)
                    _initialName.value = existing.name
                    _uiState.value = ImagePaletteUiState.ColorsReady
                }
            }
        }
    }

    fun processImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = ImagePaletteUiState.Loading
            _manualColor.value = null
            try {
                val (bitmap, colors) = extractor.extractColors(uri)
                _imageBitmap.value = bitmap
                _extractedColors.value = colors
                _selectedColorIndex.value = if (colors.isNotEmpty()) 0 else null
                _uiState.value = ImagePaletteUiState.ColorsReady
            } catch (e: Exception) {
                _uiState.value = ImagePaletteUiState.Error(e.localizedMessage ?: "Error")
            }
        }
    }

    fun selectColor(index: Int) {
        _selectedColorIndex.value = index
    }

    fun setManualColor(argb: Int) {
        _imageBitmap.value = null
        _extractedColors.value = emptyList()
        _selectedColorIndex.value = null
        _manualColor.value = argb
        _uiState.value = ImagePaletteUiState.ColorsReady
    }

    fun setScheme(scheme: MonetScheme) {
        _selectedScheme.value = scheme
    }

    fun reset() {
        _imageBitmap.value = null
        _extractedColors.value = emptyList()
        _selectedColorIndex.value = null
        _manualColor.value = null
        _uiState.value = ImagePaletteUiState.Idle
    }

    fun savePalette(name: String, onSaved: () -> Unit) {
        val argb = _manualColor.value
            ?: _selectedColorIndex.value?.let { _extractedColors.value.getOrNull(it) }
            ?: return

        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch
            if (isEditMode) {
                paletteRepository.update(
                    PaletteEntity(
                        id = paletteId,
                        name = trimmed,
                        argbColor = argb,
                        scheme = _selectedScheme.value.name,
                    )
                )
            } else {
                val newId = paletteRepository.insert(
                    PaletteEntity(
                        name = trimmed,
                        argbColor = argb,
                        scheme = _selectedScheme.value.name,
                    )
                ).toInt()
                preferences.setSelectedPaletteId(newId)
            }
            onSaved()
        }
    }

    class Factory(
        private val container: AppContainer,
        private val paletteId: Int,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ImagePaletteViewModel(
                paletteId = paletteId,
                extractor = container.imageColorExtractor,
                paletteRepository = container.paletteRepository,
                preferences = container.preferences,
            ) as T
        }
    }
}
