package com.armishinwn.obsimonet.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.armishinwn.obsimonet.common.Constants
import com.armishinwn.obsimonet.common.ContrastLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ThemeSettings(
    val isAmoled: Boolean = false,
    val contrastLevel: ContrastLevel = ContrastLevel.STANDARD,
    val snippetName: String = Constants.DEFAULT_SNIPPET_NAME,
) {
    val snippetBaseName: String
        get() = sanitizeSnippetName(snippetName)

    val snippetFileName: String
        get() = "$snippetBaseName.css"

    companion object {
        fun sanitizeSnippetName(raw: String): String {
            val cleaned = raw
                .trim()
                .removeSuffix(".css")
                .replace(Regex("[^a-zA-Z0-9_-]"), "-")
                .replace(Regex("-+"), "-")
                .trim('-')
            return cleaned.ifBlank { Constants.DEFAULT_SNIPPET_NAME }
        }
    }
}

class ObsiMonetPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)

    private val _vaultUri = MutableStateFlow(prefs.getString(Constants.KEY_VAULT_URI, null))
    val vaultUri: StateFlow<String?> = _vaultUri.asStateFlow()

    private val _selectedPaletteId = MutableStateFlow(
        prefs.getInt(Constants.KEY_SELECTED_PALETTE_ID, Constants.SYSTEM_PALETTE_ID)
    )
    val selectedPaletteId: StateFlow<Int> = _selectedPaletteId.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<ThemeSettings> = _settings.asStateFlow()

    private fun loadSettings(): ThemeSettings = ThemeSettings(
        isAmoled = prefs.getBoolean(Constants.KEY_AMOLED_MODE, false),
        contrastLevel = ContrastLevel.fromName(prefs.getString(Constants.KEY_CONTRAST_LEVEL, null)),
        snippetName = prefs.getString(Constants.KEY_SNIPPET_NAME, Constants.DEFAULT_SNIPPET_NAME)
            ?: Constants.DEFAULT_SNIPPET_NAME,
    )

    fun setVaultUri(uri: String?) {
        _vaultUri.value = uri
        prefs.edit {
            if (uri == null) remove(Constants.KEY_VAULT_URI) else putString(Constants.KEY_VAULT_URI, uri)
        }
    }

    fun setSelectedPaletteId(id: Int) {
        _selectedPaletteId.value = id
        prefs.edit { putInt(Constants.KEY_SELECTED_PALETTE_ID, id) }
    }

    fun setAmoled(enabled: Boolean) {
        _settings.value = _settings.value.copy(isAmoled = enabled)
        prefs.edit { putBoolean(Constants.KEY_AMOLED_MODE, enabled) }
    }

    fun setContrastLevel(level: ContrastLevel) {
        _settings.value = _settings.value.copy(contrastLevel = level)
        prefs.edit { putString(Constants.KEY_CONTRAST_LEVEL, level.name) }
    }

    fun setSnippetName(rawName: String) {
        val clean = ThemeSettings.sanitizeSnippetName(rawName)
        _settings.value = _settings.value.copy(snippetName = clean)
        prefs.edit { putString(Constants.KEY_SNIPPET_NAME, clean) }
    }
}
