package io.appfactory.kerfcraft.domain.engine

import io.appfactory.kerfcraft.domain.model.UnitSystem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Pure-Kotlin woodworking dimension parser and formatter supporting:
 * - Imperial fractional inches snapped to 1/16" (e.g. `24 3/8"`, `3/4"`, `48"`)
 * - Metric millimeters (`610 mm`, `2440 mm`)
 */
object DimensionFormatter {
    const val MM_PER_INCH = 25.4
    private const val FRACTION_DENOMINATOR = 16
    private const val MM_PER_FOOT = 304.8
    private const val MM_PER_METER = 1000.0

    /**
     * Parses user dimension input in the given [unitSystem] into millimeters.
     * Accepts mixed fractions (`24 3/8`, `24-3/8`), simple fractions (`3/4`, `1/8`),
     * decimals (`24.375`), or explicit unit suffixes (`mm`, `cm`, `m`, `in`, `"`).
     */
    fun parseToMm(raw: String, unitSystem: UnitSystem): Double? {
        val cleaned = raw.trim().replace("\"", "").replace("''", "").trim()
        if (cleaned.isEmpty()) return null

        val lower = cleaned.lowercase(Locale.US)
        return when {
            lower.endsWith("mm") -> parsePositiveNumber(lower.removeSuffix("mm").trim())
            lower.endsWith("cm") -> parsePositiveNumber(lower.removeSuffix("cm").trim())?.times(10.0)
            lower.endsWith("m") && !lower.endsWith("mm") ->
                parsePositiveNumber(lower.removeSuffix("m").trim())?.times(MM_PER_METER)
            lower.endsWith("in") -> parseInchesValue(lower.removeSuffix("in").trim())?.times(MM_PER_INCH)
            unitSystem == UnitSystem.METRIC -> parsePositiveNumber(cleaned)
            else -> parseInchesValue(cleaned)?.times(MM_PER_INCH)
        }
    }

    fun parseInchesValue(raw: String): Double? {
        val normalized = raw.trim().replace('-', ' ').replace(Regex("\\s+"), " ")
        val tokens = if (normalized.isEmpty()) emptyList() else normalized.split(" ")
        return when (tokens.size) {
            1 -> parseSingleInchToken(tokens[0])
            2 -> {
                val whole = tokens[0].toDoubleOrNull()
                val frac = parseFractionToken(tokens[1])
                if (whole != null && frac != null && whole >= 0.0 && frac >= 0.0) whole + frac else null
            }
            else -> null
        }
    }

    private fun parseSingleInchToken(token: String): Double? =
        if (token.contains('/')) {
            parseFractionToken(token)
        } else {
            token.toDoubleOrNull()?.takeIf { it >= 0.0 }
        }

    private fun parseFractionToken(token: String): Double? {
        val parts = token.split('/')
        val num = parts.getOrNull(0)?.toDoubleOrNull()
        val den = parts.getOrNull(1)?.toDoubleOrNull()
        return if (parts.size == 2 && num != null && den != null && den > 0.0 && num >= 0.0) {
            num / den
        } else {
            null
        }
    }

    private fun parsePositiveNumber(text: String): Double? {
        val value = text.toDoubleOrNull() ?: return null
        return if (value >= 0.0) value else null
    }

    fun formatDimension(mm: Double, unitSystem: UnitSystem): String =
        when (unitSystem) {
            UnitSystem.IMPERIAL -> formatInchesFraction(mm / MM_PER_INCH)
            UnitSystem.METRIC -> formatMillimeters(mm)
        }

    fun formatPair(lengthMm: Double, widthMm: Double, unitSystem: UnitSystem): String =
        "${formatDimension(lengthMm, unitSystem)} × ${formatDimension(widthMm, unitSystem)}"

    fun formatMillimeters(mm: Double): String {
        val rounded = (mm * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.roundToInt()) < 0.05) {
            "${rounded.roundToInt()} mm"
        } else {
            String.format(Locale.US, "%.1f mm", rounded)
        }
    }

    fun formatInchesFraction(inches: Double): String {
        val clamped = inches.coerceAtLeast(0.0)
        val totalSixteenths = (clamped * FRACTION_DENOMINATOR).roundToInt()
        val whole = totalSixteenths / FRACTION_DENOMINATOR
        val rem = totalSixteenths % FRACTION_DENOMINATOR
        if (rem == 0) return "$whole\""
        val divisor = gcd(rem, FRACTION_DENOMINATOR)
        val num = rem / divisor
        val den = FRACTION_DENOMINATOR / divisor
        return if (whole == 0) "$num/$den\"" else "$whole $num/$den\""
    }

    fun formatDecimalInches(mm: Double): String =
        String.format(Locale.US, "%.3f\"", mm / MM_PER_INCH)

    fun formatLinearLength(mm: Double, unitSystem: UnitSystem): String =
        when (unitSystem) {
            UnitSystem.IMPERIAL -> String.format(Locale.US, "%.1f ft", mm / MM_PER_FOOT)
            UnitSystem.METRIC -> String.format(Locale.US, "%.2f m", mm / MM_PER_METER)
        }

    fun formatKerf(kerfMm: Double, unitSystem: UnitSystem): String =
        when (unitSystem) {
            UnitSystem.IMPERIAL -> {
                val inches = kerfMm / MM_PER_INCH
                val thirtySeconds = (inches * 32.0).roundToInt()
                if (thirtySeconds == 0) {
                    "0\""
                } else {
                    val divisor = gcd(thirtySeconds, 32)
                    "${thirtySeconds / divisor}/${32 / divisor}\""
                }
            }
            UnitSystem.METRIC -> String.format(Locale.US, "%.1f mm", kerfMm)
        }

    fun formatInputSeed(mm: Double, unitSystem: UnitSystem): String =
        when (unitSystem) {
            UnitSystem.IMPERIAL -> formatInchesFraction(mm / MM_PER_INCH).removeSuffix("\"")
            UnitSystem.METRIC -> "${mm.roundToInt()}"
        }

    fun formatCurrency(amount: Double): String =
        String.format(Locale.US, "$%.2f", amount.coerceAtLeast(0.0))

    fun snapMmToSixteenthInch(mm: Double): Double {
        val inches = mm / MM_PER_INCH
        val snappedInches = (inches * FRACTION_DENOMINATOR).roundToInt() / FRACTION_DENOMINATOR.toDouble()
        return snappedInches * MM_PER_INCH
    }

    fun splitImperialSixteenths(mm: Double): Triple<Int, Int, Int> {
        val inches = (mm / MM_PER_INCH).coerceAtLeast(0.0)
        val total = (inches * FRACTION_DENOMINATOR).roundToInt()
        val whole = floor(total / FRACTION_DENOMINATOR.toDouble()).toInt()
        val rem = total % FRACTION_DENOMINATOR
        if (rem == 0) return Triple(whole, 0, 1)
        val g = gcd(rem, FRACTION_DENOMINATOR)
        return Triple(whole, rem / g, FRACTION_DENOMINATOR / g)
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = abs(a)
        var y = abs(b)
        while (y != 0) {
            val t = x % y
            x = y
            y = t
        }
        return x.coerceAtLeast(1)
    }
}
