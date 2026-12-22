package com.voiceos.app.core.device

import java.util.Locale
import kotlin.math.roundToLong

object MathAndUnitController {

    fun evaluate(rawInput: String): ExecutionResult {
        val cleaned = rawInput.trim().lowercase(Locale.ROOT)
            .removePrefix("calculate ")
            .removePrefix("convert ")
            .removePrefix("what is ")
            .trim()

        // 1. Percentage: "18% of 2500"
        Regex("""^(\d+(?:\.\d+)?)\s*%\s*of\s*(\d+(?:\.\d+)?)$""").find(cleaned)?.let { m ->
            val pct = m.groupValues[1].toDoubleOrNull()
            val base = m.groupValues[2].toDoubleOrNull()
            if (pct != null && base != null) {
                val res = (pct / 100.0) * base
                return ExecutionResult.Success("${formatNumber(pct)}% of ${formatNumber(base)} is ${formatNumber(res)}.")
            }
        }

        // 2. Unit conversion: "10 kg to pounds", "5 miles to km", "100 c to f"
        Regex("""^(\d+(?:\.\d+)?)\s*([a-z]+)\s+(?:to|in)\s+([a-z]+)$""").find(cleaned)?.let { m ->
            val value = m.groupValues[1].toDoubleOrNull()
            val from = m.groupValues[2]
            val to = m.groupValues[3]
            if (value != null) {
                convertUnits(value, from, to)?.let { (converted, targetLabel) ->
                    return ExecutionResult.Success("${formatNumber(value)} $from is ${formatNumber(converted)} $targetLabel.")
                }
            }
        }

        // 3. Basic arithmetic: "245 times 18", "15 + 27"
        val mathNormalized = cleaned
            .replace("plus", "+")
            .replace("minus", "-")
            .replace("times", "*")
            .replace("multiplied by", "*")
            .replace("divided by", "/")
            .replace(Regex("""\s+x\s+"""), " * ")

        Regex("""^(\d+(?:\.\d+)?)\s*([+\-*/])\s*(\d+(?:\.\d+)?)$""").find(mathNormalized)?.let { m ->
            val a = m.groupValues[1].toDoubleOrNull()
            val op = m.groupValues[2]
            val b = m.groupValues[3].toDoubleOrNull()
            if (a != null && b != null) {
                val result = when (op) {
                    "+" -> a + b
                    "-" -> a - b
                    "*" -> a * b
                    "/" -> if (b == 0.0) return ExecutionResult.Failure("Cannot divide by zero.") else a / b
                    else -> null
                }
                if (result != null) {
                    return ExecutionResult.Success("The answer is ${formatNumber(result)}.")
                }
            }
        }

        return ExecutionResult.Failure("Could not evaluate \"$rawInput\". Try \"Calculate 25 times 12\" or \"Convert 10 kg to pounds\".")
    }

    private fun convertUnits(value: Double, fromRaw: String, toRaw: String): Pair<Double, String>? {
        val from = normalizeUnit(fromRaw)
        val to = normalizeUnit(toRaw)
        return when (from to to) {
            "kg" to "lb" -> (value * 2.20462) to "pounds"
            "lb" to "kg" -> (value / 2.20462) to "kilograms"
            "km" to "mi" -> (value * 0.621371) to "miles"
            "mi" to "km" -> (value / 0.621371) to "kilometers"
            "cm" to "in" -> (value / 2.54) to "inches"
            "in" to "cm" -> (value * 2.54) to "centimeters"
            "gb" to "mb" -> (value * 1024.0) to "MB"
            "mb" to "gb" -> (value / 1024.0) to "GB"
            "c" to "f" -> ((value * 9.0 / 5.0) + 32.0) to "Fahrenheit"
            "f" to "c" -> ((value - 32.0) * 5.0 / 9.0) to "Celsius"
            else -> null
        }
    }

    private fun normalizeUnit(unit: String): String = when (unit) {
        "kg", "kilogram", "kilograms", "kilo", "kilos" -> "kg"
        "lb", "lbs", "pound", "pounds" -> "lb"
        "km", "kilometer", "kilometers", "kilometre", "kilometres" -> "km"
        "mi", "mile", "miles" -> "mi"
        "cm", "centimeter", "centimeters" -> "cm"
        "in", "inch", "inches" -> "in"
        "gb", "gigabyte", "gigabytes" -> "gb"
        "mb", "megabyte", "megabytes" -> "mb"
        "c", "celsius" -> "c"
        "f", "fahrenheit" -> "f"
        else -> unit
    }

    private fun formatNumber(value: Double): String {
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }
}
