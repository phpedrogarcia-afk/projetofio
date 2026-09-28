package com.projetofio.app.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Pure functions calculating WCAG 2.1 relative luminance and contrast ratio.
 *
 * Guarantees that theme color pairs strictly uphold WCAG AA requirements:
 * - Normal text: >= 4.5:1
 * - Large text & UI components: >= 3.0:1
 */
internal object ColorContrast {

    /**
     * Calculates the WCAG 2.1 relative luminance of a color.
     * Normalized between 0.0 (darkest black) and 1.0 (lightest white).
     */
    fun relativeLuminance(color: Color): Double {
        fun componentLuminance(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.04045) {
                c / 12.92
            } else {
                ((c + 0.055) / 1.055).pow(2.4)
            }
        }

        val r = componentLuminance(color.red)
        val g = componentLuminance(color.green)
        val b = componentLuminance(color.blue)

        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /**
     * Calculates the contrast ratio between two colors.
     * Returns a value between 1.0 (no contrast) and 21.0 (maximum black/white contrast).
     */
    fun contrastRatio(colorA: Color, colorB: Color): Double {
        val lumA = relativeLuminance(colorA)
        val lumB = relativeLuminance(colorB)
        val lighter = max(lumA, lumB)
        val darker = min(lumA, lumB)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Verifies if contrast ratio meets WCAG AA for normal body text (>= 4.5:1).
     */
    fun meetsWcagAaNormalText(foreground: Color, background: Color): Boolean =
        contrastRatio(foreground, background) >= 4.5

    /**
     * Verifies if contrast ratio meets WCAG AA for large text or UI controls (>= 3.0:1).
     */
    fun meetsWcagAaLargeTextOrUi(foreground: Color, background: Color): Boolean =
        contrastRatio(foreground, background) >= 3.0
}
