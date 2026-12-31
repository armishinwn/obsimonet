package com.armishinwn.obsimonet.engine

import com.armishinwn.obsimonet.common.ContrastLevel
import com.armishinwn.obsimonet.common.MonetScheme
import com.armishinwn.obsimonet.data.prefs.ThemeSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianCssGeneratorTest {

    private val seed = 0xFF6750A4.toInt()
    private val sampleBaseCss = """
        body:is(.theme-light, .theme-dark) { --background-primary: var(--md-surface); }
    """.trimIndent()

    @Test
    fun generatesLightAndDarkBlocksWithAllExpectedTokens() {
        val css = ObsidianCssGenerator.generateFullCss(
            baseCss = sampleBaseCss,
            seedArgb = seed,
            scheme = MonetScheme.TONAL_SPOT,
            settings = ThemeSettings(),
            paletteLabel = "Test",
            useSpec2025 = false,
        )

        assertTrue(css.contains("Generado por ObsiMonet"))
        assertTrue(css.contains("body.theme-light {"))
        assertTrue(css.contains("body.theme-dark {"))
        assertTrue(css.contains("--md-primary:"))
        assertTrue(css.contains("--md-surface-container-highest:"))
        assertTrue(css.contains("--md-primary-rgb:"))
        assertTrue(css.contains("--md-red:"))
        assertTrue(css.contains("--color-green-rgb:"))
        assertTrue(css.contains("--color-base-00:"))
        assertTrue(css.contains("--color-base-100:"))
        assertTrue(css.contains("--md-bar-bg:"))
        assertTrue(css.contains("--md-bar-accent:"))
        assertTrue(css.contains("--accent-h:"))
    }

    @Test
    fun amoledOverridesDarkSurfaceToPureBlack() {
        val css = ObsidianCssGenerator.buildPaletteCss(
            seedArgb = seed,
            scheme = MonetScheme.EXPRESSIVE,
            contrast = ContrastLevel.STANDARD.value,
            useSpec2025 = true,
            isAmoled = true,
            paletteLabel = "AMOLED",
        )

        val darkSection = css.substringAfter("body.theme-dark {")
        assertTrue(darkSection.contains("--md-surface: #000000;"))
        assertTrue(darkSection.contains("--md-background: #000000;"))
        assertTrue(darkSection.contains("--color-base-00: #000000;"))
    }

    @Test
    fun deviceSpecAutoSelects2025OnAndroid16And2021OnOlder() {
        assertFalse(MonetPaletteProvider.useSpec2025ForDevice(34)) // Android 14
        assertFalse(MonetPaletteProvider.useSpec2025ForDevice(35)) // Android 15
        assertTrue(MonetPaletteProvider.useSpec2025ForDevice(36))  // Android 16+
    }

    @Test
    fun snippetFilenameSanitizationStripsUnsafeChars() {
        assertEquals("my-theme-etc", ThemeSettings.sanitizeSnippetName("my theme/../../etc"))
        assertEquals("material-you", ThemeSettings.sanitizeSnippetName("material-you.css"))
        assertEquals("material-you", ThemeSettings.sanitizeSnippetName("   "))
    }
}
