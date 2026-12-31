package com.armishinwn.obsimonet.engine

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.armishinwn.obsimonet.R
import com.armishinwn.obsimonet.common.MonetScheme
import dynamiccolor.ColorSpec.SpecVersion
import dynamiccolor.DynamicScheme
import dynamiccolor.MaterialDynamicColors
import hct.Hct
import palettes.TonalPalette
import scheme.SchemeContent
import scheme.SchemeExpressive
import scheme.SchemeFidelity
import scheme.SchemeFruitSalad
import scheme.SchemeMonochrome
import scheme.SchemeNeutral
import scheme.SchemeRainbow
import scheme.SchemeTonalSpot
import scheme.SchemeVibrant

val PALETTE_TONES = listOf(0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 95, 99, 100)

data class SystemDynamicSnapshot(
    val seedArgb: Int,
    val accent1_600: Int,
    val accent2_600: Int,
    val accent3_600: Int,
    val neutral1_500: Int,
    val lightColorScheme: ColorScheme?,
    val darkColorScheme: ColorScheme?,
)

data class PreviewSwatch(
    val surface: Color,
    val surfaceContainer: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondaryContainer: Color,
    val tertiary: Color,
    val barBg: Color,
)

data class DualModePreview(
    val light: PreviewSwatch,
    val dark: PreviewSwatch,
)

object MonetPaletteProvider {

    private val dynamicColors = MaterialDynamicColors()

    /**
     * Automatically selects the Material 3 specification matching the device's Android generation:
     * Android 16+ (API 36+) uses Spec 2025 (Material 3 Expressive); Android 8-15 uses Spec 2021.
     */
    fun useSpec2025ForDevice(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= 36

    fun readSystemSnapshot(context: Context): SystemDynamicSnapshot {
        val seedArgb = ContextCompat.getColor(context, R.color.system_accent1_500)
        val a1 = ContextCompat.getColor(context, R.color.system_accent1_600)
        val a2 = ContextCompat.getColor(context, R.color.system_accent2_600)
        val a3 = ContextCompat.getColor(context, R.color.system_accent3_600)
        val n1 = ContextCompat.getColor(context, R.color.system_neutral1_500)
        val lightScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            dynamicLightColorScheme(context)
        } else null
        val darkScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            dynamicDarkColorScheme(context)
        } else null

        return SystemDynamicSnapshot(
            seedArgb = seedArgb,
            accent1_600 = a1,
            accent2_600 = a2,
            accent3_600 = a3,
            neutral1_500 = n1,
            lightColorScheme = lightScheme,
            darkColorScheme = darkScheme,
        )
    }

    fun buildScheme(
        seedArgb: Int,
        scheme: MonetScheme = MonetScheme.TONAL_SPOT,
        isDark: Boolean = false,
        contrastLevel: Double = 0.0,
        specVersion: SpecVersion = SpecVersion.SPEC_2021,
    ): DynamicScheme {
        val hct = Hct.fromInt(seedArgb)
        return when (scheme) {
            MonetScheme.TONAL_SPOT -> SchemeTonalSpot(hct, isDark, contrastLevel, specVersion)
            MonetScheme.EXPRESSIVE -> SchemeExpressive(hct, isDark, contrastLevel, specVersion)
            MonetScheme.VIBRANT -> SchemeVibrant(hct, isDark, contrastLevel, specVersion)
            MonetScheme.FIDELITY -> SchemeFidelity(hct, isDark, contrastLevel, specVersion)
            MonetScheme.CONTENT -> SchemeContent(hct, isDark, contrastLevel, specVersion)
            MonetScheme.NEUTRAL -> SchemeNeutral(hct, isDark, contrastLevel, specVersion)
            MonetScheme.MONOCHROME -> SchemeMonochrome(hct, isDark, contrastLevel, specVersion)
            MonetScheme.RAINBOW -> SchemeRainbow(hct, isDark, contrastLevel, specVersion)
            MonetScheme.FRUIT_SALAD -> SchemeFruitSalad(hct, isDark, contrastLevel, specVersion)
        }
    }

    fun paletteExampleTriple(
        seedArgb: Int,
        scheme: MonetScheme = MonetScheme.TONAL_SPOT,
    ): Triple<Color, Color, Color> {
        val s = buildScheme(seedArgb, scheme)
        return Triple(
            Color(s.primaryPalette.tone(40)),
            Color(s.secondaryPalette.tone(40)),
            Color(s.tertiaryPalette.tone(40)),
        )
    }

    fun getTonalPalettes(
        seedArgb: Int,
        scheme: MonetScheme = MonetScheme.TONAL_SPOT,
    ): List<Pair<String, TonalPalette>> {
        val s = buildScheme(seedArgb, scheme)
        return listOf(
            "a1" to s.primaryPalette,
            "a2" to s.secondaryPalette,
            "a3" to s.tertiaryPalette,
            "n1" to s.neutralPalette,
            "n2" to s.neutralVariantPalette,
        )
    }

    fun buildDualPreview(
        seedArgb: Int,
        scheme: MonetScheme,
        contrastLevel: Double,
        isAmoled: Boolean,
        systemSnapshot: SystemDynamicSnapshot? = null,
        useSpec2025: Boolean = useSpec2025ForDevice(),
    ): DualModePreview {
        val spec = if (useSpec2025) SpecVersion.SPEC_2025 else SpecVersion.SPEC_2021
        val useDirectSystem = systemSnapshot != null &&
            systemSnapshot.lightColorScheme != null &&
            systemSnapshot.darkColorScheme != null &&
            contrastLevel == 0.0

        val lightBarScheme = safeScheme2025(seedArgb, scheme, false, contrastLevel)
        val darkBarScheme = safeScheme2025(seedArgb, scheme, true, contrastLevel)

        val lightSwatch = if (useDirectSystem) {
            val cs = systemSnapshot!!.lightColorScheme!!
            PreviewSwatch(
                surface = cs.surface,
                surfaceContainer = cs.surfaceContainer,
                primary = cs.primary,
                onPrimary = cs.onPrimary,
                secondaryContainer = cs.secondaryContainer,
                tertiary = cs.tertiary,
                barBg = Color(dynamicColors.primaryContainer.getArgb(lightBarScheme)),
            )
        } else {
            val s = buildScheme(seedArgb, scheme, false, contrastLevel, spec)
            PreviewSwatch(
                surface = Color(dynamicColors.surface.getArgb(s)),
                surfaceContainer = Color(dynamicColors.surfaceContainer.getArgb(s)),
                primary = Color(dynamicColors.primary.getArgb(s)),
                onPrimary = Color(dynamicColors.onPrimary.getArgb(s)),
                secondaryContainer = Color(dynamicColors.secondaryContainer.getArgb(s)),
                tertiary = Color(dynamicColors.tertiary.getArgb(s)),
                barBg = Color(dynamicColors.primaryContainer.getArgb(lightBarScheme)),
            )
        }

        val darkSwatch = if (useDirectSystem) {
            val cs = systemSnapshot!!.darkColorScheme!!
            PreviewSwatch(
                surface = if (isAmoled) Color.Black else cs.surface,
                surfaceContainer = if (isAmoled) Color(0xFF101012) else cs.surfaceContainer,
                primary = cs.primary,
                onPrimary = cs.onPrimary,
                secondaryContainer = cs.secondaryContainer,
                tertiary = cs.tertiary,
                barBg = Color(dynamicColors.primaryContainer.getArgb(darkBarScheme)),
            )
        } else {
            val s = buildScheme(seedArgb, scheme, true, contrastLevel, spec)
            PreviewSwatch(
                surface = if (isAmoled) Color.Black else Color(dynamicColors.surface.getArgb(s)),
                surfaceContainer = if (isAmoled) Color(0xFF101012) else Color(dynamicColors.surfaceContainer.getArgb(s)),
                primary = Color(dynamicColors.primary.getArgb(s)),
                onPrimary = Color(dynamicColors.onPrimary.getArgb(s)),
                secondaryContainer = Color(dynamicColors.secondaryContainer.getArgb(s)),
                tertiary = Color(dynamicColors.tertiary.getArgb(s)),
                barBg = Color(dynamicColors.primaryContainer.getArgb(darkBarScheme)),
            )
        }

        return DualModePreview(light = lightSwatch, dark = darkSwatch)
    }

    internal fun safeScheme2025(
        seedArgb: Int,
        scheme: MonetScheme,
        isDark: Boolean,
        contrastLevel: Double,
    ): DynamicScheme = try {
        buildScheme(seedArgb, scheme, isDark, contrastLevel, SpecVersion.SPEC_2025)
    } catch (_: Exception) {
        buildScheme(seedArgb, scheme, isDark, contrastLevel, SpecVersion.SPEC_2021)
    }
}
