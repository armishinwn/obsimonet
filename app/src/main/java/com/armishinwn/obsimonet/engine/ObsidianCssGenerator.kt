package com.armishinwn.obsimonet.engine

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import blend.Blend
import com.armishinwn.obsimonet.common.MonetScheme
import com.armishinwn.obsimonet.data.prefs.ThemeSettings
import dynamiccolor.ColorSpec.SpecVersion
import dynamiccolor.DynamicColor
import dynamiccolor.DynamicScheme
import dynamiccolor.MaterialDynamicColors
import hct.Hct
import palettes.TonalPalette
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Generates Material You (Monet) CSS variable blocks for both
 * `body.theme-light` and `body.theme-dark`, then appends `base.css`.
 */
object ObsidianCssGenerator {

    private val mdc = MaterialDynamicColors()

    private val customColors: LinkedHashMap<String, Int> = linkedMapOf(
        "red" to 0xFFD32F2F.toInt(),
        "orange" to 0xFFF57C00.toInt(),
        "yellow" to 0xFFFBC02D.toInt(),
        "green" to 0xFF388E3C.toInt(),
        "cyan" to 0xFF00ACC1.toInt(),
        "blue" to 0xFF1E88E5.toInt(),
        "purple" to 0xFF8E24AA.toInt(),
        "pink" to 0xFFD81B60.toInt(),
    )

    private val baseTonesDark: LinkedHashMap<String, Int> = linkedMapOf(
        "00" to 6, "05" to 8, "10" to 10, "20" to 12, "25" to 17, "30" to 22,
        "35" to 24, "40" to 30, "50" to 40, "60" to 60, "70" to 70, "100" to 90,
    )

    private val baseTonesLight: LinkedHashMap<String, Int> = linkedMapOf(
        "00" to 98, "05" to 97, "10" to 96, "20" to 92, "25" to 90, "30" to 87,
        "35" to 84, "40" to 78, "50" to 62, "60" to 45, "70" to 35, "100" to 10,
    )

    private val roleAccessors: List<Pair<String, (MaterialDynamicColors) -> DynamicColor>> = listOf(
        "primary" to { it.primary },
        "on-primary" to { it.onPrimary },
        "primary-container" to { it.primaryContainer },
        "on-primary-container" to { it.onPrimaryContainer },
        "secondary" to { it.secondary },
        "on-secondary" to { it.onSecondary },
        "secondary-container" to { it.secondaryContainer },
        "on-secondary-container" to { it.onSecondaryContainer },
        "tertiary" to { it.tertiary },
        "on-tertiary" to { it.onTertiary },
        "tertiary-container" to { it.tertiaryContainer },
        "on-tertiary-container" to { it.onTertiaryContainer },
        "error" to { it.error },
        "on-error" to { it.onError },
        "error-container" to { it.errorContainer },
        "on-error-container" to { it.onErrorContainer },
        "background" to { it.background },
        "on-background" to { it.onBackground },
        "surface" to { it.surface },
        "on-surface" to { it.onSurface },
        "surface-variant" to { it.surfaceVariant },
        "on-surface-variant" to { it.onSurfaceVariant },
        "surface-dim" to { it.surfaceDim },
        "surface-bright" to { it.surfaceBright },
        "surface-container-lowest" to { it.surfaceContainerLowest },
        "surface-container-low" to { it.surfaceContainerLow },
        "surface-container" to { it.surfaceContainer },
        "surface-container-high" to { it.surfaceContainerHigh },
        "surface-container-highest" to { it.surfaceContainerHighest },
        "primary-fixed" to { it.primaryFixed },
        "primary-fixed-dim" to { it.primaryFixedDim },
        "on-primary-fixed" to { it.onPrimaryFixed },
        "on-primary-fixed-variant" to { it.onPrimaryFixedVariant },
        "surface-tint" to { it.surfaceTint },
        "outline" to { it.outline },
        "outline-variant" to { it.outlineVariant },
        "shadow" to { it.shadow },
        "scrim" to { it.scrim },
        "inverse-surface" to { it.inverseSurface },
        "inverse-on-surface" to { it.inverseOnSurface },
        "inverse-primary" to { it.inversePrimary },
    )

    private val rgbRoles = listOf("primary", "secondary", "tertiary", "error", "on-surface", "shadow", "scrim")

    fun generateFullCss(
        context: Context,
        seedArgb: Int,
        scheme: MonetScheme,
        settings: ThemeSettings,
        paletteLabel: String,
        systemSnapshot: SystemDynamicSnapshot? = null,
        useSpec2025: Boolean = MonetPaletteProvider.useSpec2025ForDevice(),
    ): String {
        val baseCss = context.assets.open("base.css").bufferedReader(Charsets.UTF_8).use { it.readText() }
        return generateFullCss(
            baseCss = baseCss,
            seedArgb = seedArgb,
            scheme = scheme,
            settings = settings,
            paletteLabel = paletteLabel,
            systemSnapshot = systemSnapshot,
            useSpec2025 = useSpec2025,
        )
    }

    fun generateFullCss(
        baseCss: String,
        seedArgb: Int,
        scheme: MonetScheme,
        settings: ThemeSettings,
        paletteLabel: String,
        systemSnapshot: SystemDynamicSnapshot? = null,
        useSpec2025: Boolean = false,
    ): String {
        val paletteBlock = buildPaletteCss(
            seedArgb = seedArgb,
            scheme = scheme,
            contrast = settings.contrastLevel.value,
            useSpec2025 = useSpec2025,
            isAmoled = settings.isAmoled,
            paletteLabel = paletteLabel,
            systemSnapshot = systemSnapshot,
        )
        return "$paletteBlock\n$baseCss"
    }

    fun buildPaletteCss(
        seedArgb: Int,
        scheme: MonetScheme,
        contrast: Double,
        useSpec2025: Boolean,
        isAmoled: Boolean,
        paletteLabel: String,
        systemSnapshot: SystemDynamicSnapshot? = null,
    ): String {
        val spec = if (useSpec2025) SpecVersion.SPEC_2025 else SpecVersion.SPEC_2021
        val specName = if (useSpec2025) "2025" else "2021"
        val useDirectSystem = systemSnapshot != null &&
            systemSnapshot.lightColorScheme != null &&
            systemSnapshot.darkColorScheme != null &&
            contrast == 0.0

        val blocks = mutableListOf<String>()

        for (dark in listOf(false, true)) {
            val dynamicScheme = MonetPaletteProvider.buildScheme(seedArgb, scheme, dark, contrast, spec)
            val variables = linkedMapOf<String, String>()

            val roleArgbs = if (useDirectSystem) {
                val composeScheme = if (dark) systemSnapshot!!.darkColorScheme!! else systemSnapshot!!.lightColorScheme!!
                rolesFromComposeScheme(composeScheme, dynamicScheme)
            } else {
                rolesFromDynamicScheme(dynamicScheme)
            }

            if (dark && isAmoled) {
                applyAmoledOverrides(roleArgbs, dynamicScheme.neutralPalette)
            }

            for ((roleKebab, argb) in roleArgbs) {
                variables["--md-$roleKebab"] = toHex(argb)
            }
            for (roleKebab in rgbRoles) {
                val argb = roleArgbs[roleKebab] ?: 0xFF000000.toInt()
                variables["--md-$roleKebab-rgb"] = toRgbTriplet(argb)
            }

            variables.putAll(customVars(seedArgb, dark))

            val neutralPalette = if (useDirectSystem) {
                TonalPalette.fromInt(systemSnapshot!!.neutral1_500)
            } else {
                dynamicScheme.neutralPalette
            }
            variables.putAll(baseScaleVars(neutralPalette, dark, isAmoled))
            variables.putAll(barVars(seedArgb, scheme, dark, contrast, dynamicScheme))

            val primaryArgb = roleArgbs["primary"] ?: seedArgb
            variables.putAll(accentVars(primaryArgb))

            val selector = if (dark) "body.theme-dark" else "body.theme-light"
            val comment = if (dark) "/* ---- Paleta oscura ---- */" else "/* ---- Paleta clara ---- */"
            blocks.add(comment)
            blocks.add(renderBlock(selector, variables))
        }

        val amoledTag = if (isAmoled) " · AMOLED" else ""
        val header = buildString {
            appendLine("/* ==========================================================")
            appendLine("   MATERIAL YOU (Monet) PARA OBSIDIAN")
            appendLine("   Generado por ObsiMonet")
            appendLine("   Paleta: $paletteLabel · Semilla: ${toHex(seedArgb)} · variante: ${scheme.slug} · contraste: $contrast · spec: $specName$amoledTag")
            appendLine("   NO edites este bloque a mano: regenera desde ObsiMonet.")
            appendLine("   ========================================================== */")
        }

        return header + "\n" + blocks.joinToString("\n\n") + "\n"
    }

    private fun rolesFromDynamicScheme(scheme: DynamicScheme): LinkedHashMap<String, Int> {
        val out = linkedMapOf<String, Int>()
        for ((kebab, getter) in roleAccessors) {
            out[kebab] = getter(mdc).getHct(scheme).toInt()
        }
        return out
    }

    private fun rolesFromComposeScheme(
        cs: ColorScheme,
        fallbackScheme: DynamicScheme,
    ): LinkedHashMap<String, Int> {
        val out = linkedMapOf<String, Int>()
        out["primary"] = cs.primary.toArgb()
        out["on-primary"] = cs.onPrimary.toArgb()
        out["primary-container"] = cs.primaryContainer.toArgb()
        out["on-primary-container"] = cs.onPrimaryContainer.toArgb()
        out["secondary"] = cs.secondary.toArgb()
        out["on-secondary"] = cs.onSecondary.toArgb()
        out["secondary-container"] = cs.secondaryContainer.toArgb()
        out["on-secondary-container"] = cs.onSecondaryContainer.toArgb()
        out["tertiary"] = cs.tertiary.toArgb()
        out["on-tertiary"] = cs.onTertiary.toArgb()
        out["tertiary-container"] = cs.tertiaryContainer.toArgb()
        out["on-tertiary-container"] = cs.onTertiaryContainer.toArgb()
        out["error"] = cs.error.toArgb()
        out["on-error"] = cs.onError.toArgb()
        out["error-container"] = cs.errorContainer.toArgb()
        out["on-error-container"] = cs.onErrorContainer.toArgb()
        out["background"] = cs.background.toArgb()
        out["on-background"] = cs.onBackground.toArgb()
        out["surface"] = cs.surface.toArgb()
        out["on-surface"] = cs.onSurface.toArgb()
        out["surface-variant"] = cs.surfaceVariant.toArgb()
        out["on-surface-variant"] = cs.onSurfaceVariant.toArgb()
        out["surface-dim"] = cs.surfaceDim.toArgb()
        out["surface-bright"] = cs.surfaceBright.toArgb()
        out["surface-container-lowest"] = cs.surfaceContainerLowest.toArgb()
        out["surface-container-low"] = cs.surfaceContainerLow.toArgb()
        out["surface-container"] = cs.surfaceContainer.toArgb()
        out["surface-container-high"] = cs.surfaceContainerHigh.toArgb()
        out["surface-container-highest"] = cs.surfaceContainerHighest.toArgb()
        out["primary-fixed"] = mdc.primaryFixed.getHct(fallbackScheme).toInt()
        out["primary-fixed-dim"] = mdc.primaryFixedDim.getHct(fallbackScheme).toInt()
        out["on-primary-fixed"] = mdc.onPrimaryFixed.getHct(fallbackScheme).toInt()
        out["on-primary-fixed-variant"] = mdc.onPrimaryFixedVariant.getHct(fallbackScheme).toInt()
        out["surface-tint"] = cs.surfaceTint.toArgb()
        out["outline"] = cs.outline.toArgb()
        out["outline-variant"] = cs.outlineVariant.toArgb()
        out["shadow"] = 0xFF000000.toInt()
        out["scrim"] = cs.scrim.toArgb()
        out["inverse-surface"] = cs.inverseSurface.toArgb()
        out["inverse-on-surface"] = cs.inverseOnSurface.toArgb()
        out["inverse-primary"] = cs.inversePrimary.toArgb()
        return out
    }

    private fun applyAmoledOverrides(
        roles: LinkedHashMap<String, Int>,
        neutralPalette: TonalPalette,
    ) {
        roles["background"] = 0xFF000000.toInt()
        roles["surface"] = 0xFF000000.toInt()
        roles["surface-dim"] = 0xFF000000.toInt()
        roles["surface-container-lowest"] = 0xFF000000.toInt()
        roles["surface-container-low"] = neutralPalette.tone(4)
        roles["surface-container"] = neutralPalette.tone(8)
        roles["surface-container-high"] = neutralPalette.tone(12)
        roles["surface-container-highest"] = neutralPalette.tone(17)
    }

    private fun customVars(seedArgb: Int, dark: Boolean): LinkedHashMap<String, String> {
        val out = linkedMapOf<String, String>()
        val fgTone = if (dark) 80.0 else 40.0
        val containerTone = if (dark) 30.0 else 90.0
        val onContainerTone = if (dark) 90.0 else 10.0

        for ((name, base) in customColors) {
            val harmonized = Hct.fromInt(Blend.harmonize(base, seedArgb))
            val chroma = max(harmonized.chroma, 48.0)
            val fg = Hct.from(harmonized.hue, chroma, fgTone).toInt()
            val container = Hct.from(harmonized.hue, chroma * 0.6, containerTone).toInt()
            val onContainer = Hct.from(harmonized.hue, chroma * 0.6, onContainerTone).toInt()

            out["--md-$name"] = toHex(fg)
            out["--md-$name-container"] = toHex(container)
            out["--md-on-$name-container"] = toHex(onContainer)
            out["--color-$name-rgb"] = toRgbTriplet(fg)
            out["--color-$name"] = "rgb(var(--color-$name-rgb))"
        }
        return out
    }

    private fun baseScaleVars(
        neutralPalette: TonalPalette,
        dark: Boolean,
        isAmoled: Boolean,
    ): LinkedHashMap<String, String> {
        val tones = if (dark) baseTonesDark else baseTonesLight
        val out = linkedMapOf<String, String>()
        for ((key, tone) in tones) {
            val argb = if (dark && isAmoled && (key == "00" || key == "05")) {
                0xFF000000.toInt()
            } else {
                neutralPalette.tone(tone)
            }
            out["--color-base-$key"] = toHex(argb)
        }
        return out
    }

    private fun barVars(
        seedArgb: Int,
        scheme: MonetScheme,
        dark: Boolean,
        contrast: Double,
        fallbackScheme: DynamicScheme,
    ): LinkedHashMap<String, String> {
        val s2025 = try {
            MonetPaletteProvider.buildScheme(seedArgb, scheme, dark, contrast, SpecVersion.SPEC_2025)
        } catch (_: Exception) {
            fallbackScheme
        }
        return linkedMapOf(
            "--md-bar-bg" to toHex(mdc.primaryContainer.getHct(s2025).toInt()),
            "--md-bar-fg" to toHex(mdc.onPrimaryContainer.getHct(s2025).toInt()),
            "--md-bar-accent" to toHex(mdc.primary.getHct(s2025).toInt()),
            "--md-bar-on-accent" to toHex(mdc.onPrimary.getHct(s2025).toInt()),
        )
    }

    internal fun accentVars(primaryArgb: Int): LinkedHashMap<String, String> {
        val r = ((primaryArgb shr 16) and 0xFF) / 255.0
        val g = ((primaryArgb shr 8) and 0xFF) / 255.0
        val b = (primaryArgb and 0xFF) / 255.0

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val l = (maxC + minC) / 2.0
        val d = maxC - minC

        val h: Double
        val s: Double
        if (d == 0.0) {
            h = 0.0
            s = 0.0
        } else {
            s = if (l <= 0.5) d / (maxC + minC) else d / (2.0 - maxC - minC)
            val rawH = when (maxC) {
                r -> ((g - b) / d) + (if (g < b) 6.0 else 0.0)
                g -> ((b - r) / d) + 2.0
                else -> ((r - g) / d) + 4.0
            }
            h = (rawH / 6.0) % 1.0
        }

        return linkedMapOf(
            "--accent-h" to "${(h * 360.0).roundToInt()}",
            "--accent-s" to "${(s * 100.0).roundToInt()}%",
            "--accent-l" to "${(l * 100.0).roundToInt()}%",
        )
    }

    private fun renderBlock(selector: String, variables: Map<String, String>): String {
        val sb = StringBuilder()
        sb.append(selector).append(" {\n")
        for ((k, v) in variables) {
            sb.append("  ").append(k).append(": ").append(v).append(";\n")
        }
        sb.append("}")
        return sb.toString()
    }

    fun toHex(argb: Int): String = String.format("#%06x", argb and 0xFFFFFF)

    fun toRgbTriplet(argb: Int): String =
        "${(argb shr 16) and 0xFF}, ${(argb shr 8) and 0xFF}, ${argb and 0xFF}"
}
