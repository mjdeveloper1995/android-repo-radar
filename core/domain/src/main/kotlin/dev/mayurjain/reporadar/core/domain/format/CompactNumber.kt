package dev.mayurjain.reporadar.core.domain.format

import java.math.RoundingMode

/** 950 -> "950", 1_234 -> "1.2k", 53_756 -> "53.8k", 1_100_000 -> "1.1M". */
object CompactNumber {
    fun format(value: Int): String {
        val abs = kotlin.math.abs(value.toLong())
        val sign = if (value < 0) "-" else ""
        return when {
            abs < 1_000 -> "$sign$abs"
            abs < 999_500 -> sign + scaled(abs, 1_000) + "k"
            else -> sign + scaled(abs, 1_000_000) + "M"
        }
    }

    private fun scaled(value: Long, unit: Long): String {
        val decimal = value.toBigDecimal().divide(unit.toBigDecimal())
        val places = if (decimal >= 100.toBigDecimal()) 0 else 1
        return decimal.setScale(places, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }
}
