package com.armishinwn.obsimonet.presentation.main_screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.armishinwn.obsimonet.AppContainer
import com.armishinwn.obsimonet.R
import com.armishinwn.obsimonet.common.Constants
import com.armishinwn.obsimonet.common.ContrastLevel
import com.armishinwn.obsimonet.common.MonetScheme
import com.armishinwn.obsimonet.data.local.PaletteEntity
import com.armishinwn.obsimonet.data.local.PaletteRepository
import com.armishinwn.obsimonet.data.prefs.ObsiMonetPreferences
import com.armishinwn.obsimonet.data.prefs.ThemeSettings
import com.armishinwn.obsimonet.engine.MonetPaletteProvider
import com.armishinwn.obsimonet.engine.ObsidianCssGenerator
import com.armishinwn.obsimonet.engine.SystemDynamicSnapshot
import com.armishinwn.obsimonet.presentation.main_screen.components.ThemeSyncStatus
import com.armishinwn.obsimonet.vault.VaultManager
import com.armishinwn.obsimonet.vault.VaultOperationResult
import com.armishinwn.obsimonet.vault.VaultState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class ShareCss(val intent: Intent) : UiEvent
    data object PromptSelectVault : UiEvent
}

class MainScreenViewModel(
    private val preferences: ObsiMonetPreferences,
    private val paletteRepository: PaletteRepository,
    private val vaultManager: VaultManager,
) : ViewModel() {

    val settings: StateFlow<ThemeSettings> = preferences.settings
    val selectedPaletteId: StateFlow<Int> = preferences.selectedPaletteId

    val allPalettes: StateFlow<List<PaletteEntity>> = paletteRepository.getAllPalettes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _vaultState = MutableStateFlow<VaultState>(VaultState.NotSelected)
    val vaultState: StateFlow<VaultState> = _vaultState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        refreshVaultState()
    }

    fun refreshVaultState() {
        viewModelScope.launch {
            val s = settings.value
            _vaultState.value = vaultManager.inspectVault(
                uriString = preferences.vaultUri.value,
                snippetBaseName = s.snippetBaseName,
                snippetFileName = s.snippetFileName,
            )
        }
    }

    fun onVaultSelected(uri: Uri) {
        viewModelScope.launch {
            val previousUri = preferences.vaultUri.value
            if (previousUri != null && previousUri != uri.toString()) {
                vaultManager.releasePermission(Uri.parse(previousUri))
            }
            vaultManager.persistPermission(uri)
            preferences.setVaultUri(uri.toString())
            refreshVaultState()
        }
    }

    fun disconnectVault() {
        viewModelScope.launch {
            preferences.vaultUri.value?.let { vaultManager.releasePermission(Uri.parse(it)) }
            preferences.setVaultUri(null)
            _vaultState.value = VaultState.NotSelected
        }
    }

    fun selectPalette(id: Int) {
        preferences.setSelectedPaletteId(id)
    }

    fun deletePalette(palette: PaletteEntity) {
        viewModelScope.launch {
            paletteRepository.delete(palette)
            if (selectedPaletteId.value == palette.id) {
                preferences.setSelectedPaletteId(Constants.SYSTEM_PALETTE_ID)
            }
        }
    }

    fun setAmoled(enabled: Boolean) = preferences.setAmoled(enabled)
    fun setContrastLevel(level: ContrastLevel) = preferences.setContrastLevel(level)

    fun setSnippetName(rawName: String) {
        preferences.setSnippetName(rawName)
        refreshVaultState()
    }

    fun computeExpectedCss(
        context: Context,
        systemSnapshot: SystemDynamicSnapshot,
        selectedCustomPalette: PaletteEntity?,
        currentSettings: ThemeSettings,
    ): String {
        val isSystem = selectedCustomPalette == null
        val seedArgb = selectedCustomPalette?.argbColor ?: systemSnapshot.seedArgb
        val scheme = selectedCustomPalette?.let { MonetScheme.fromName(it.scheme) }
            ?: MonetScheme.TONAL_SPOT
        val label = selectedCustomPalette?.name ?: context.getString(R.string.palette_card_system_label)

        return ObsidianCssGenerator.generateFullCss(
            context = context,
            seedArgb = seedArgb,
            scheme = scheme,
            settings = currentSettings,
            paletteLabel = label,
            systemSnapshot = if (isSystem) systemSnapshot else null,
        )
    }

    fun computeSyncStatus(vault: VaultState, expectedCss: String?): ThemeSyncStatus {
        if (vault !is VaultState.Ready) return ThemeSyncStatus.NO_VAULT
        if (!vault.snippetInstalled || vault.installedCssContent == null) return ThemeSyncStatus.NOT_INJECTED
        if (expectedCss == null || vault.installedCssContent != expectedCss) return ThemeSyncStatus.OUTDATED
        return if (vault.isSnippetActive) ThemeSyncStatus.UP_TO_DATE else ThemeSyncStatus.NEEDS_ACTIVATION
    }

    fun injectIntoVault(context: Context) {
        val currentVault = _vaultState.value
        if (currentVault !is VaultState.Ready) {
            viewModelScope.launch { _events.emit(UiEvent.PromptSelectVault) }
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            try {
                val css = generateCurrentCssAsync(context)
                val fileName = settings.value.snippetFileName
                when (val result = vaultManager.injectSnippet(currentVault.uri, fileName, css)) {
                    is VaultOperationResult.Success -> {
                        refreshVaultState()
                        _events.emit(
                            UiEvent.ShowMessage(
                                context.getString(R.string.theme_inject_success, result.snippetFileName, result.vaultName)
                            )
                        )
                    }
                    is VaultOperationResult.Failure -> {
                        _events.emit(
                            UiEvent.ShowMessage(
                                context.getString(R.string.theme_inject_error, result.reason)
                            )
                        )
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun activateSnippetInVault(context: Context) {
        val currentVault = _vaultState.value
        if (currentVault !is VaultState.Ready) {
            viewModelScope.launch { _events.emit(UiEvent.PromptSelectVault) }
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            try {
                val currentSettings = settings.value
                // Make sure the latest CSS is written before activating it in appearance.json
                val css = generateCurrentCssAsync(context)
                if (currentVault.installedCssContent != css) {
                    val injectRes = vaultManager.injectSnippet(
                        uri = currentVault.uri,
                        snippetFileName = currentSettings.snippetFileName,
                        cssContent = css,
                    )
                    if (injectRes is VaultOperationResult.Failure) {
                        _events.emit(
                            UiEvent.ShowMessage(
                                context.getString(R.string.theme_inject_error, injectRes.reason)
                            )
                        )
                        return@launch
                    }
                }

                when (
                    val res = vaultManager.activateSnippetExclusive(
                        uri = currentVault.uri,
                        snippetBaseName = currentSettings.snippetBaseName,
                        snippetFileName = currentSettings.snippetFileName,
                    )
                ) {
                    is VaultOperationResult.Success -> {
                        refreshVaultState()
                        _events.emit(
                            UiEvent.ShowMessage(
                                context.getString(R.string.theme_activate_success, res.snippetFileName, res.vaultName)
                            )
                        )
                    }
                    is VaultOperationResult.Failure -> {
                        _events.emit(
                            UiEvent.ShowMessage(
                                context.getString(R.string.theme_activate_error, res.reason)
                            )
                        )
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportCss(context: Context) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val css = generateCurrentCssAsync(context)
                val intent = withContext(Dispatchers.IO) {
                    vaultManager.createExportShareIntent(settings.value.snippetFileName, css)
                }
                _events.emit(UiEvent.ShareCss(intent))
            } catch (e: Exception) {
                _events.emit(
                    UiEvent.ShowMessage(
                        context.getString(R.string.theme_inject_error, e.localizedMessage ?: "error")
                    )
                )
            } finally {
                _isBusy.value = false
            }
        }
    }

    private suspend fun generateCurrentCssAsync(context: Context): String =
        withContext(Dispatchers.Default) {
            val selectedCustom = allPalettes.value.find { it.id == selectedPaletteId.value }
            val systemSnapshot = MonetPaletteProvider.readSystemSnapshot(context)
            computeExpectedCss(context, systemSnapshot, selectedCustom, settings.value)
        }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainScreenViewModel(
                preferences = container.preferences,
                paletteRepository = container.paletteRepository,
                vaultManager = container.vaultManager,
            ) as T
        }
    }
}
