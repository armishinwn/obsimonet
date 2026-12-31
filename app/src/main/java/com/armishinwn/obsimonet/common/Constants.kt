package com.armishinwn.obsimonet.common

import androidx.annotation.StringRes
import com.armishinwn.obsimonet.R

object Constants {
    const val PREFS_NAME = "obsimonet_prefs"
    const val KEY_VAULT_URI = "vault_uri"
    const val KEY_SELECTED_PALETTE_ID = "selected_palette_id"
    const val KEY_AMOLED_MODE = "amoled_mode"
    const val KEY_CONTRAST_LEVEL = "contrast_level"
    const val KEY_SNIPPET_NAME = "snippet_name"

    const val SYSTEM_PALETTE_ID = -1
    const val DEFAULT_SNIPPET_NAME = "material-you"
    const val URL_GITHUB = "https://github.com/armishinwn/obsimonet"
}

enum class MonetScheme(
    val slug: String,
    @param:StringRes val labelRes: Int,
) {
    TONAL_SPOT("tonal_spot", R.string.scheme_name_tonal_spot),
    EXPRESSIVE("expressive", R.string.scheme_name_expressive),
    VIBRANT("vibrant", R.string.scheme_name_vibrant),
    FIDELITY("fidelity", R.string.scheme_name_fidelity),
    CONTENT("content", R.string.scheme_name_content),
    NEUTRAL("neutral", R.string.scheme_name_neutral),
    MONOCHROME("monochrome", R.string.scheme_name_monochrome),
    RAINBOW("rainbow", R.string.scheme_name_rainbow),
    FRUIT_SALAD("fruit_salad", R.string.scheme_name_fruit_salad);

    companion object {
        fun fromName(name: String?): MonetScheme =
            entries.firstOrNull { it.name == name } ?: TONAL_SPOT
    }
}

enum class ContrastLevel(
    val value: Double,
    @param:StringRes val labelRes: Int,
) {
    STANDARD(0.0, R.string.settings_contrast_standard),
    MEDIUM(0.5, R.string.settings_contrast_medium),
    HIGH(1.0, R.string.settings_contrast_high);

    companion object {
        fun fromName(name: String?): ContrastLevel =
            entries.firstOrNull { it.name == name } ?: STANDARD
    }
}
