package io.appfactory.kerfcraft

import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.model.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DimensionFormatterTest {
    @Test
    fun parseToMm_parsesMixedImperialAndSimpleFractions() {
        assertEquals(619.125, DimensionFormatter.parseToMm("24 3/8", UnitSystem.IMPERIAL) ?: 0.0, 1e-4)
        assertEquals(619.125, DimensionFormatter.parseToMm("24-3/8\"", UnitSystem.IMPERIAL) ?: 0.0, 1e-4)
        assertEquals(19.05, DimensionFormatter.parseToMm("3/4", UnitSystem.IMPERIAL) ?: 0.0, 1e-4)
        assertEquals(3.175, DimensionFormatter.parseToMm("1/8", UnitSystem.IMPERIAL) ?: 0.0, 1e-4)
        assertEquals(1219.2, DimensionFormatter.parseToMm("48\"", UnitSystem.IMPERIAL) ?: 0.0, 1e-4)
        assertEquals(622.3, DimensionFormatter.parseToMm("24.5 in", UnitSystem.METRIC) ?: 0.0, 1e-4)
    }

    @Test
    fun parseToMm_parsesMetricAndExplicitSuffixes() {
        assertEquals(610.0, DimensionFormatter.parseToMm("610", UnitSystem.METRIC) ?: 0.0, 1e-4)
        assertEquals(610.0, DimensionFormatter.parseToMm("610mm", UnitSystem.IMPERIAL) ?: 0.0, 1e-4)
        assertEquals(610.0, DimensionFormatter.parseToMm("61cm", UnitSystem.IMPERIAL) ?: 0.0, 1e-4)
        assertEquals(1220.0, DimensionFormatter.parseToMm("1.22m", UnitSystem.METRIC) ?: 0.0, 1e-4)
        assertEquals(1220.0, DimensionFormatter.parseToMm("1.22 m", UnitSystem.IMPERIAL) ?: 0.0, 1e-4)
    }

    @Test
    fun parseToMm_invalidAndNegativeInputsReturnNull() {
        assertNull(DimensionFormatter.parseToMm("", UnitSystem.IMPERIAL))
        assertNull(DimensionFormatter.parseToMm("   ", UnitSystem.METRIC))
        assertNull(DimensionFormatter.parseToMm("abc", UnitSystem.IMPERIAL))
        assertNull(DimensionFormatter.parseToMm("-5", UnitSystem.METRIC))
        assertNull(DimensionFormatter.parseToMm("-5", UnitSystem.IMPERIAL))
        assertNull(DimensionFormatter.parseToMm("-1/4", UnitSystem.IMPERIAL))
        assertNull(DimensionFormatter.parseToMm("24 -3/8", UnitSystem.IMPERIAL))
        assertNull(DimensionFormatter.parseToMm("1/0", UnitSystem.IMPERIAL))
        assertNull(DimensionFormatter.parseToMm("24 1/2 3/8", UnitSystem.IMPERIAL))
        assertNull(DimensionFormatter.parseToMm("-10mm", UnitSystem.METRIC))
        assertNull(DimensionFormatter.parseToMm("-2cm", UnitSystem.METRIC))
        assertNull(DimensionFormatter.parseToMm("-1m", UnitSystem.METRIC))
    }

    @Test
    fun formatInchesFraction_snapsToSixteenthsAndReducesFraction() {
        assertEquals("24 3/8\"", DimensionFormatter.formatInchesFraction(24.375))
        assertEquals("1/16\"", DimensionFormatter.formatInchesFraction(0.0625))
        assertEquals("3/4\"", DimensionFormatter.formatInchesFraction(0.75))
        assertEquals("12\"", DimensionFormatter.formatInchesFraction(12.0))
        assertEquals("0\"", DimensionFormatter.formatInchesFraction(-1.5))
        assertEquals("24\"", DimensionFormatter.formatInchesFraction(24.02))
        assertEquals("24 1/16\"", DimensionFormatter.formatInchesFraction(24.05))
        assertEquals("24 3/8\"", DimensionFormatter.formatDimension(619.125, UnitSystem.IMPERIAL))
        assertEquals("610 mm", DimensionFormatter.formatDimension(610.0, UnitSystem.METRIC))
        assertEquals("24 3/8\" × 12\"", DimensionFormatter.formatPair(619.125, 304.8, UnitSystem.IMPERIAL))
        assertEquals(Triple(24, 3, 8), DimensionFormatter.splitImperialSixteenths(619.125))
        assertEquals(254.0, DimensionFormatter.snapMmToSixteenthInch(254.5), 1e-4)
    }

    @Test
    fun formatKerf_formatsImperialThirtySecondsAndMetricMm() {
        assertEquals("1/8\"", DimensionFormatter.formatKerf(3.175, UnitSystem.IMPERIAL))
        assertEquals("3/32\"", DimensionFormatter.formatKerf(2.38125, UnitSystem.IMPERIAL))
        assertEquals("1/16\"", DimensionFormatter.formatKerf(1.5875, UnitSystem.IMPERIAL))
        assertEquals("0\"", DimensionFormatter.formatKerf(0.0, UnitSystem.IMPERIAL))
        assertEquals("3.2 mm", DimensionFormatter.formatKerf(3.175, UnitSystem.METRIC))
    }

    @Test
    fun formatLinearLength_formatsFeetAndMeters() {
        assertEquals("1.0 ft", DimensionFormatter.formatLinearLength(304.8, UnitSystem.IMPERIAL))
        assertEquals("10.0 ft", DimensionFormatter.formatLinearLength(3048.0, UnitSystem.IMPERIAL))
        assertEquals("1.00 m", DimensionFormatter.formatLinearLength(1000.0, UnitSystem.METRIC))
        assertEquals("2.45 m", DimensionFormatter.formatLinearLength(2450.0, UnitSystem.METRIC))
    }

    @Test
    fun parseToMm_rejectsOverflowAndNonFiniteInputs() {
        assertNull(DimensionFormatter.parseToMm("1e308", UnitSystem.METRIC))
        assertNull(DimensionFormatter.parseToMm("1e308", UnitSystem.IMPERIAL))
        assertNull(DimensionFormatter.parseToMm("1e307 m", UnitSystem.METRIC))
        assertNull(DimensionFormatter.parseToMm("1e307 cm", UnitSystem.METRIC))
        assertNull(DimensionFormatter.parseToMm("1e307 in", UnitSystem.IMPERIAL))
        assertNull(DimensionFormatter.parseToMm("999999999999", UnitSystem.METRIC))
        assertNull(DimensionFormatter.parseToMm("NaN", UnitSystem.METRIC))
        assertNull(DimensionFormatter.parseToMm("Infinity", UnitSystem.IMPERIAL))
    }

    @Test
    fun formatters_handleNonFiniteAndExtremeValuesSafely() {
        assertEquals("0 mm", DimensionFormatter.formatMillimeters(Double.NaN))
        assertEquals("0 mm", DimensionFormatter.formatMillimeters(Double.POSITIVE_INFINITY))
        assertEquals("1000000 mm", DimensionFormatter.formatMillimeters(1e308))
        assertEquals("0\"", DimensionFormatter.formatInchesFraction(Double.NaN))
        assertEquals("0\"", DimensionFormatter.formatInchesFraction(Double.POSITIVE_INFINITY))
        assertEquals(Triple(0, 0, 1), DimensionFormatter.splitImperialSixteenths(Double.NaN))
        assertEquals("0\"", DimensionFormatter.formatKerf(Double.NaN, UnitSystem.IMPERIAL))
        assertEquals("0.0 mm", DimensionFormatter.formatKerf(Double.POSITIVE_INFINITY, UnitSystem.METRIC))
        assertEquals("100.0 mm", DimensionFormatter.formatKerf(1e308, UnitSystem.METRIC))
    }
}
