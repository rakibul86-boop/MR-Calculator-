package com.example.domain.calc

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class UnitDef(val symbol: String, val name: String, val toBaseFactor: Double)

enum class ConverterCategory(val label: String, val units: List<UnitDef>) {
    CURRENCY("Currency", emptyList()),
    LENGTH(
        "Length",
        listOf(
            UnitDef("m", "Meter", 1.0),
            UnitDef("km", "Kilometer", 1000.0),
            UnitDef("cm", "Centimeter", 0.01),
            UnitDef("mm", "Millimeter", 0.001),
            UnitDef("mi", "Mile", 1609.344),
            UnitDef("yd", "Yard", 0.9144),
            UnitDef("ft", "Foot", 0.3048),
            UnitDef("in", "Inch", 0.0254),
            UnitDef("nmi", "Nautical Mile", 1852.0)
        )
    ),
    WEIGHT(
        "Weight",
        listOf(
            UnitDef("kg", "Kilogram", 1.0),
            UnitDef("g", "Gram", 0.001),
            UnitDef("mg", "Milligram", 1e-6),
            UnitDef("t", "Metric Ton", 1000.0),
            UnitDef("lb", "Pound", 0.45359237),
            UnitDef("oz", "Ounce", 0.028349523125),
            UnitDef("st", "Stone", 6.35029318)
        )
    ),
    TEMPERATURE(
        "Temperature",
        listOf(
            UnitDef("°C", "Celsius", 1.0),
            UnitDef("°F", "Fahrenheit", 1.0),
            UnitDef("K", "Kelvin", 1.0)
        )
    ),
    AREA(
        "Area",
        listOf(
            UnitDef("m²", "Square Meter", 1.0),
            UnitDef("km²", "Square Kilometer", 1e6),
            UnitDef("cm²", "Square Centimeter", 1e-4),
            UnitDef("ha", "Hectare", 10000.0),
            UnitDef("ac", "Acre", 4046.8564224),
            UnitDef("ft²", "Square Foot", 0.09290304),
            UnitDef("in²", "Square Inch", 0.00064516),
            UnitDef("mi²", "Square Mile", 2589988.110336)
        )
    ),
    VOLUME(
        "Volume",
        listOf(
            UnitDef("L", "Liter", 1.0),
            UnitDef("mL", "Milliliter", 0.001),
            UnitDef("m³", "Cubic Meter", 1000.0),
            UnitDef("gal", "US Gallon", 3.785411784),
            UnitDef("qt", "US Quart", 0.946352946),
            UnitDef("pt", "US Pint", 0.473176473),
            UnitDef("cup", "US Cup", 0.2365882365),
            UnitDef("fl oz", "Fluid Ounce", 0.0295735296)
        )
    ),
    SPEED(
        "Speed",
        listOf(
            UnitDef("m/s", "Meter/sec", 1.0),
            UnitDef("km/h", "Kilometer/hr", 0.277777778),
            UnitDef("mph", "Mile/hr", 0.44704),
            UnitDef("kn", "Knot", 0.514444444),
            UnitDef("ft/s", "Foot/sec", 0.3048)
        )
    ),
    TIME(
        "Time",
        listOf(
            UnitDef("s", "Second", 1.0),
            UnitDef("ms", "Millisecond", 0.001),
            UnitDef("min", "Minute", 60.0),
            UnitDef("h", "Hour", 3600.0),
            UnitDef("d", "Day", 86400.0),
            UnitDef("wk", "Week", 604800.0),
            UnitDef("mo", "Month (30d)", 2592000.0),
            UnitDef("yr", "Year (365d)", 31536000.0)
        )
    ),
    PRESSURE(
        "Pressure",
        listOf(
            UnitDef("Pa", "Pascal", 1.0),
            UnitDef("kPa", "Kilopascal", 1000.0),
            UnitDef("bar", "Bar", 100000.0),
            UnitDef("atm", "Atmosphere", 101325.0),
            UnitDef("psi", "PSI", 6894.75729),
            UnitDef("mmHg", "mmHg (Torr)", 133.322387)
        )
    ),
    ENERGY(
        "Energy",
        listOf(
            UnitDef("J", "Joule", 1.0),
            UnitDef("kJ", "Kilojoule", 1000.0),
            UnitDef("cal", "Calorie", 4.184),
            UnitDef("kcal", "Kilocalorie", 4184.0),
            UnitDef("Wh", "Watt-hour", 3600.0),
            UnitDef("kWh", "Kilowatt-hour", 3600000.0),
            UnitDef("BTU", "BTU", 1055.05585)
        )
    ),
    POWER(
        "Power",
        listOf(
            UnitDef("W", "Watt", 1.0),
            UnitDef("kW", "Kilowatt", 1000.0),
            UnitDef("MW", "Megawatt", 1e6),
            UnitDef("hp", "Horsepower", 745.699872),
            UnitDef("BTU/h", "BTU/hr", 0.29307107)
        )
    ),
    DATA(
        "Data",
        listOf(
            UnitDef("B", "Byte", 1.0),
            UnitDef("KB", "Kilobyte (1024)", 1024.0),
            UnitDef("MB", "Megabyte", 1048576.0),
            UnitDef("GB", "Gigabyte", 1073741824.0),
            UnitDef("TB", "Terabyte", 1099511627776.0),
            UnitDef("PB", "Petabyte", 1125899906842624.0),
            UnitDef("bit", "Bit", 0.125)
        )
    ),
    ANGLE(
        "Angle",
        listOf(
            UnitDef("°", "Degree", 1.0),
            UnitDef("rad", "Radian", 57.2957795131),
            UnitDef("grad", "Gradian", 0.9),
            UnitDef("rev", "Revolution", 360.0)
        )
    ),
    FREQUENCY(
        "Frequency",
        listOf(
            UnitDef("Hz", "Hertz", 1.0),
            UnitDef("kHz", "Kilohertz", 1000.0),
            UnitDef("MHz", "Megahertz", 1e6),
            UnitDef("GHz", "Gigahertz", 1e9),
            UnitDef("RPM", "Rev/min", 1.0 / 60.0)
        )
    )
}

object UnitConverterEngine {
    fun convert(
        category: ConverterCategory,
        value: Double,
        fromUnit: UnitDef,
        toUnit: UnitDef
    ): Double {
        if (category == ConverterCategory.TEMPERATURE) {
            val celsius = when (fromUnit.symbol) {
                "°C" -> value
                "°F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            return when (toUnit.symbol) {
                "°C" -> celsius
                "°F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> celsius
            }
        }
        val base = BigDecimal.valueOf(value)
            .multiply(BigDecimal.valueOf(fromUnit.toBaseFactor), MathContext.DECIMAL128)
        return base.divide(BigDecimal.valueOf(toUnit.toBaseFactor), 16, RoundingMode.HALF_EVEN).toDouble()
    }

    fun convertCurrency(
        amount: Double,
        fromCode: String,
        toCode: String,
        ratesFromUsd: Map<String, Double>
    ): Double {
        val fromRate = ratesFromUsd[fromCode] ?: return Double.NaN
        val toRate = ratesFromUsd[toCode] ?: return Double.NaN
        if (fromRate == 0.0) return Double.NaN
        return (amount / fromRate) * toRate
    }
}
