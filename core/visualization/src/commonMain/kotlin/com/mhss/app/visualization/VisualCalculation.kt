package com.mhss.app.visualization

import kotlin.math.pow

fun calculateAll(
    componentsById: Map<String, VisualComponent>,
    controls: Map<String, Double>
): Map<String, Double?> {
    val results = HashMap<String, Double?>()

    fun resolve(id: String): Double? {
        if (id in results) return results[id]
        val result = componentsById[id]?.calculation?.let { calculation ->
            evaluate(calculation) { operand ->
                when {
                    operand.control != null -> controls[operand.control] ?: operand.number
                    operand.component != null -> resolve(operand.component)
                    else -> operand.number
                }
            }
        }
        results[id] = result
        return result
    }

    componentsById.values.forEach { if (it.calculation != null) resolve(it.id) }
    return results
}

private inline fun evaluate(calculation: VisualCalculation, valueOf: (VisualOperand) -> Double?): Double? {
    val inputs = calculation.inputs.map { valueOf(it) ?: return null }
    val result = when (calculation.operation) {
        CalculationOperation.Add -> inputs.sum()
        CalculationOperation.Subtract -> inputs.reduce { total, value -> total - value }
        CalculationOperation.Multiply -> inputs.reduce { total, value -> total * value }
        CalculationOperation.Divide -> inputs.reduce { total, value ->
            if (value == 0.0) Double.NaN else total / value
        }
        CalculationOperation.Power -> inputs.reduce { base, exponent -> base.pow(exponent) }
    }
    return result.takeIf { it.isFinite() }
}
