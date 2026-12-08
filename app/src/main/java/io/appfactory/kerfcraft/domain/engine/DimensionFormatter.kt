package io.appfactory.kerfcraft.domain.engine

import io.appfactory.kerfcraft.domain.model.UnitSystem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

private const val FRACTION_DENOMINATOR = 16
private const val MM_PER_FOOT = 304.8
private const val MM_PER_METER = 1000.0
private const val MAX_KERF_MM = 100.0

/**
 * Pure-Kotlin woodworking dimension parser and formatter supporting:
 * - Imperial fractional inches snapped to 1/16" (e.g. `24 3/8"`, `3/4"`, `48"`)
 * - Metric millimeters (`610 mm`, `2440 mm`)
 */
object DimensionFormatter {
    const val MM_PER_INCH = 25.4
    const val MAX_MM = 1_000_000.0
    private const val MAX_INCHES = MAX_MM / MM_PER_INCH

    fun parseToMm(raw: String, unitSystem: UnitSystem): Double? {
        val cleaned =
            raw
                .trim()
                .replace(',', '.')
                .replace("\"", "")
                .replace("''", "")
                .trim()
        if (cleaned.isEmpty()) return null

        val lower = cleaned.lowercase(Locale.US)
        val parsedMm = when {
            lower.endsWith("mm") -> parsePositiveNumber(lower.removeSuffix("mm").trim())
            lower.endsWith("cm") -> parsePositiveNumber(lower.removeSuffix("cm").trim())?.times(10.0)
            lower.endsWith("m") && !lower.endsWith("mm") ->
                parsePositiveNumber(lower.removeSuffix("m").trim())?.times(MM_PER_METER)
            lower.endsWith("in") -> parseInchesValue(lower.removeSuffix("in").trim())?.times(MM_PER_INCH)
            unitSystem == UnitSystem.METRIC -> parsePositiveNumber(cleaned)
            else -> parseInchesValue(cleaned)?.times(MM_PER_INCH)
        }
        return parsedMm?.takeIf { it.isFinite() && it >= 0.0 && it <= MAX_MM }
    }

    fun formatDimension(mm: Double, unitSystem: UnitSystem): String = when (unitSystem) {
        UnitSystem.IMPERIAL -> {
            val safeMm = if (mm.isFinite()) mm.coerceIn(0.0, MAX_MM) else 0.0
            formatInchesFraction(safeMm / MM_PER_INCH)
        }
        UnitSystem.METRIC -> formatMillimeters(mm)
    }

    fun formatPair(lengthMm: Double, widthMm: Double, unitSystem: UnitSystem): String =
        "${formatDimension(lengthMm, unitSystem)} × ${formatDimension(widthMm, unitSystem)}"

    fun formatMillimeters(mm: Double): String {
        if (!mm.isFinite()) return "0 mm"
        val clamped = mm.coerceIn(-MAX_MM, MAX_MM)
        val rounded = round(clamped * 10.0) / 10.0
        val wholeRounded = round(rounded)
        return if (abs(rounded - wholeRounded) < 0.05) {
            "${wholeRounded.toLong()} mm"
        } else {
            String.format(Locale.US, "%.1f mm", rounded)
        }
    }

    fun formatInchesFraction(inches: Double): String {
        if (!inches.isFinite()) return "0\""
        val clamped = inches.coerceIn(0.0, MAX_INCHES)
        val totalSixteenths = round(clamped * FRACTION_DENOMINATOR).toLong()
        val whole = totalSixteenths / FRACTION_DENOMINATOR
        val rem = (totalSixteenths % FRACTION_DENOMINATOR).toInt()
        return if (rem == 0) {
            "$whole\""
        } else {
            val divisor = gcdInt(rem, FRACTION_DENOMINATOR)
            val num = rem / divisor
            val den = FRACTION_DENOMINATOR / divisor
            if (whole == 0L) "$num/$den\"" else "$whole $num/$den\""
        }
    }

    fun formatLinearLength(mm: Double, unitSystem: UnitSystem): String {
        val safeMm = if (mm.isFinite()) mm.coerceIn(0.0, MAX_MM * 100.0) else 0.0
        return when (unitSystem) {
            UnitSystem.IMPERIAL -> String.format(Locale.US, "%.1f ft", safeMm / MM_PER_FOOT)
            UnitSystem.METRIC -> String.format(Locale.US, "%.2f m", safeMm / MM_PER_METER)
        }
    }

    fun formatKerf(kerfMm: Double, unitSystem: UnitSystem): String {
        val safeKerf = if (kerfMm.isFinite()) kerfMm.coerceIn(0.0, MAX_KERF_MM) else 0.0
        return when (unitSystem) {
            UnitSystem.IMPERIAL -> {
                val inches = safeKerf / MM_PER_INCH
                val thirtySeconds = round(inches * 32.0).toInt()
                if (thirtySeconds == 0) {
                    "0\""
                } else {
                    val divisor = gcdInt(thirtySeconds, 32)
                    "${thirtySeconds / divisor}/${32 / divisor}\""
                }
            }
            UnitSystem.METRIC -> String.format(Locale.US, "%.1f mm", safeKerf)
        }
    }

    fun formatCurrency(amount: Double): String {
        val safeAmount = if (amount.isFinite()) amount.coerceAtLeast(0.0) else 0.0
        return String.format(Locale.US, "$%.2f", safeAmount)
    }

    fun snapMmToSixteenthInch(mm: Double): Double {
        if (!mm.isFinite()) return 0.0
        val safeMm = mm.coerceIn(0.0, MAX_MM)
        val inches = safeMm / MM_PER_INCH
        val snappedInches = round(inches * FRACTION_DENOMINATOR) / FRACTION_DENOMINATOR.toDouble()
        return snappedInches * MM_PER_INCH
    }

    fun splitImperialSixteenths(mm: Double): Triple<Int, Int, Int> {
        if (!mm.isFinite()) return Triple(0, 0, 1)
        val safeMm = mm.coerceIn(0.0, MAX_MM)
        val inches = safeMm / MM_PER_INCH
        val total = round(inches * FRACTION_DENOMINATOR).toLong()
        val whole = (total / FRACTION_DENOMINATOR).toInt()
        val rem = (total % FRACTION_DENOMINATOR).toInt()
        return if (rem == 0) {
            Triple(whole, 0, 1)
        } else {
            val g = gcdInt(rem, FRACTION_DENOMINATOR)
            Triple(whole, rem / g, FRACTION_DENOMINATOR / g)
        }
    }
}

fun formatDecimalInches(mm: Double): String {
    val safeMm = if (mm.isFinite()) mm.coerceIn(0.0, DimensionFormatter.MAX_MM) else 0.0
    return String.format(Locale.US, "%.3f\"", safeMm / DimensionFormatter.MM_PER_INCH)
}

fun formatDimensionInputSeed(mm: Double, unitSystem: UnitSystem): String {
    val safeMm = if (mm.isFinite()) mm.coerceIn(0.0, DimensionFormatter.MAX_MM) else 0.0
    return when (unitSystem) {
        UnitSystem.IMPERIAL ->
            DimensionFormatter.formatInchesFraction(safeMm / DimensionFormatter.MM_PER_INCH).removeSuffix("\"")
        UnitSystem.METRIC -> "${round(safeMm).toLong()}"
    }
}

private fun parseInchesValue(raw: String): Double? {
    val normalized = raw.trim().replace(Regex("(?<=\\d)-(?=\\d)"), " ").replace(Regex("\\s+"), " ")
    val tokens = if (normalized.isEmpty()) emptyList() else normalized.split(" ")
    return when (tokens.size) {
        1 -> parseSingleInchToken(tokens[0])
        2 -> {
            val whole = tokens[0].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
            val frac = parseFractionToken(tokens[1])
            if (whole != null && frac != null) whole + frac else null
        }
        else -> null
    }
}

private fun parseSingleInchToken(token: String): Double? = if (token.contains('/')) {
    parseFractionToken(token)
} else {
    token.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
}

private fun parseFractionToken(token: String): Double? {
    val parts = token.split('/')
    if (parts.size != 2) return null
    val num = parts[0].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    val den = parts[1].toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
    return if (num != null && den != null) num / den else null
}

private fun parsePositiveNumber(text: String): Double? = text.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }

private fun gcdInt(a: Int, b: Int): Int {
    var x = abs(a)
    var y = abs(b)
    while (y != 0) {
        val t = x % y
        x = y
        y = t
    }
    return x.coerceAtLeast(1)
}
