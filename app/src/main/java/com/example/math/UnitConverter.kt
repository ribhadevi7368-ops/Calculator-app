package com.example.math

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class ConverterCategory(val label: String) {
    LENGTH("Length"),
    MASS("Mass"),
    TEMPERATURE("Temp"),
    VOLUME("Volume"),
    AREA("Area"),
    SPEED("Speed"),
    DATA("Data"),
    TIME("Time")
}

data class ConversionUnit(
    val id: String,
    val name: String,
    val symbol: String,
    val toBaseFactor: Double // ignored for temperature
)

object UnitConverter {

    val unitsByCategory: Map<ConverterCategory, List<ConversionUnit>> = mapOf(
        ConverterCategory.LENGTH to listOf(
            ConversionUnit("m", "Meter", "m", 1.0),
            ConversionUnit("km", "Kilometer", "km", 1000.0),
            ConversionUnit("cm", "Centimeter", "cm", 0.01),
            ConversionUnit("mm", "Millimeter", "mm", 0.001),
            ConversionUnit("mi", "Mile", "mi", 1609.344),
            ConversionUnit("yd", "Yard", "yd", 0.9144),
            ConversionUnit("ft", "Foot", "ft", 0.3048),
            ConversionUnit("in", "Inch", "in", 0.0254)
        ),
        ConverterCategory.MASS to listOf(
            ConversionUnit("kg", "Kilogram", "kg", 1.0),
            ConversionUnit("g", "Gram", "g", 0.001),
            ConversionUnit("mg", "Milligram", "mg", 1e-6),
            ConversionUnit("lb", "Pound", "lb", 0.45359237),
            ConversionUnit("oz", "Ounce", "oz", 0.028349523125),
            ConversionUnit("t", "Metric Ton", "t", 1000.0)
        ),
        ConverterCategory.TEMPERATURE to listOf(
            ConversionUnit("c", "Celsius", "°C", 1.0),
            ConversionUnit("f", "Fahrenheit", "°F", 1.0),
            ConversionUnit("k", "Kelvin", "K", 1.0)
        ),
        ConverterCategory.VOLUME to listOf(
            ConversionUnit("l", "Liter", "L", 1.0),
            ConversionUnit("ml", "Milliliter", "mL", 0.001),
            ConversionUnit("gal", "US Gallon", "gal", 3.785411784),
            ConversionUnit("qt", "US Quart", "qt", 0.946352946),
            ConversionUnit("cup", "US Cup", "cup", 0.2365882365),
            ConversionUnit("floz", "US Fluid Oz", "fl oz", 0.0295735295625)
        ),
        ConverterCategory.AREA to listOf(
            ConversionUnit("sqm", "Square Meter", "m²", 1.0),
            ConversionUnit("sqkm", "Square Km", "km²", 1_000_000.0),
            ConversionUnit("sqft", "Square Foot", "ft²", 0.09290304),
            ConversionUnit("acre", "Acre", "ac", 4046.8564224),
            ConversionUnit("ha", "Hectare", "ha", 10_000.0)
        ),
        ConverterCategory.SPEED to listOf(
            ConversionUnit("kmh", "Km per hour", "km/h", 1.0 / 3.6),
            ConversionUnit("mph", "Miles per hour", "mph", 0.44704),
            ConversionUnit("ms", "Meters per sec", "m/s", 1.0),
            ConversionUnit("kn", "Knot", "kn", 0.5144444444444445)
        ),
        ConverterCategory.DATA to listOf(
            ConversionUnit("b", "Byte", "B", 1.0),
            ConversionUnit("kb", "Kilobyte", "KB", 1024.0),
            ConversionUnit("mb", "Megabyte", "MB", 1024.0 * 1024.0),
            ConversionUnit("gb", "Gigabyte", "GB", 1024.0 * 1024.0 * 1024.0),
            ConversionUnit("tb", "Terabyte", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0)
        ),
        ConverterCategory.TIME to listOf(
            ConversionUnit("s", "Second", "s", 1.0),
            ConversionUnit("min", "Minute", "min", 60.0),
            ConversionUnit("hr", "Hour", "hr", 3600.0),
            ConversionUnit("day", "Day", "d", 86400.0),
            ConversionUnit("wk", "Week", "wk", 604800.0)
        )
    )

    fun convert(
        value: Double,
        from: ConversionUnit,
        to: ConversionUnit,
        category: ConverterCategory
    ): Double {
        if (from.id == to.id) return value
        return if (category == ConverterCategory.TEMPERATURE) {
            val celsius = when (from.id) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> value
            }
            when (to.id) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> celsius
            }
        } else {
            val baseValue = value * from.toBaseFactor
            baseValue / to.toBaseFactor
        }
    }

    fun formatValue(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        if (value == 0.0) return "0"
        val bd = BigDecimal.valueOf(value).round(MathContext(8, RoundingMode.HALF_UP)).stripTrailingZeros()
        if (bd.compareTo(BigDecimal.ZERO) == 0) return "0"
        val absVal = bd.abs()
        return if (absVal >= BigDecimal("1E10") || absVal < BigDecimal("1E-6")) {
            bd.toString().replace("E+", "E")
        } else {
            MathEvaluator.formatDisplay(bd.toPlainString())
        }
    }
}
