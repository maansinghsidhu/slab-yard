package com.northfield.slabyard.domain.engine

import kotlin.math.floor
import kotlin.math.roundToInt

object FeetInchParser {
    private val FEET_INCHES_REGEX =
        Regex("""^\s*(\d+(?:\.\d+)?)\s*'\s*(?:(\d+)(?:\s*[-\s]\s*(\d+)\s*/\s*(\d+))?\s*"?)?\s*$""")
    private val FRACTION_ONLY_REGEX =
        Regex("""^\s*(\d+)\s*[-\s]\s*(\d+)\s*/\s*(\d+)\s*"?\s*$""")
    private val PURE_FRACTION_REGEX =
        Regex("""^\s*(\d+)\s*/\s*(\d+)\s*"?\s*$""")

    /**
     * Parses imperial lengths such as "24", "24.5", "24' 6\"", "24' 6-1/2\"" into decimal feet.
     * Returns null when input cannot be parsed safely.
     */
    fun parseToDecimalFeet(raw: String): Double? {
        val cleaned = raw.trim().replace("ft", "'").replace("in", "\"")
        if (cleaned.isEmpty()) return null
        val numeric = cleaned.toDoubleOrNull()?.takeIf { it >= 0.0 && it.isFinite() }
        return numeric
            ?: parseFeetInchesMatch(cleaned)
            ?: parseMixedFractionMatch(cleaned)
            ?: parsePureFractionMatch(cleaned)
    }

    private fun parseFeetInchesMatch(cleaned: String): Double? {
        val match = FEET_INCHES_REGEX.matchEntire(cleaned) ?: return null
        val feet = match.groupValues[1].toDoubleOrNull() ?: return null
        val wholeIn = match.groupValues[2].toDoubleOrNull() ?: 0.0
        val num = match.groupValues[3].toDoubleOrNull() ?: 0.0
        val den = match.groupValues[4].toDoubleOrNull() ?: 1.0
        val total = if (den > 0.0) feet + (wholeIn + num / den) / 12.0 else null
        return total?.takeIf { it >= 0.0 && it.isFinite() }
    }

    private fun parseMixedFractionMatch(cleaned: String): Double? {
        val match = FRACTION_ONLY_REGEX.matchEntire(cleaned) ?: return null
        val whole = match.groupValues[1].toDoubleOrNull() ?: return null
        val num = match.groupValues[2].toDoubleOrNull() ?: return null
        val den = match.groupValues[3].toDoubleOrNull() ?: return null
        return if (den > 0.0) (whole + num / den) / 12.0 else null
    }

    private fun parsePureFractionMatch(cleaned: String): Double? {
        val match = PURE_FRACTION_REGEX.matchEntire(cleaned) ?: return null
        val num = match.groupValues[1].toDoubleOrNull() ?: return null
        val den = match.groupValues[2].toDoubleOrNull() ?: return null
        return if (den > 0.0) (num / den) / 12.0 else null
    }

    fun formatFeetInches(decimalFeet: Double): String {
        val safe = decimalFeet.coerceAtLeast(0.0)
        val totalEighths = (safe * 12.0 * 8.0).roundToInt()
        val feet = totalEighths / (12 * 8)
        val remEighths = totalEighths % (12 * 8)
        val inches = remEighths / 8
        val eighths = remEighths % 8

        val fracText =
            when (eighths) {
                0 -> ""
                2 -> "-1/4"
                4 -> "-1/2"
                6 -> "-3/4"
                else -> "-$eighths/8"
            }
        return when {
            inches == 0 && fracText.isEmpty() -> "$feet' 0\""
            else -> "$feet' $inches$fracText\""
        }
    }

    fun formatDecimal(
        value: Double,
        decimals: Int = 2,
    ): String {
        val factor =
            when (decimals) {
                0 -> 1.0
                1 -> 10.0
                else -> 100.0
            }
        val rounded = kotlin.math.round(value * factor) / factor
        return if (decimals == 0) {
            floor(rounded + 0.5).toInt().toString()
        } else {
            "%.${decimals}f".format(java.util.Locale.US, rounded)
        }
    }
}
