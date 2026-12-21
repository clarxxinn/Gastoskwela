package com.clarxxinn.gastoskwela.utils

import java.math.BigDecimal
import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale

object MoneyUtils {

    fun parseCentavos(
        input: String,
        allowZero: Boolean = false
    ): Long? {
        return try {
            val value = input.trim()
            if (value.any { !it.isDigit() && it != '.' }) return null
            val amount = BigDecimal(value)

            if (amount.signum() < 0) return null
            if (!allowZero && amount.signum() == 0) return null

            amount.movePointRight(2).longValueExact()
        } catch (_: NumberFormatException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    fun format(centavos: Long): String = format(centavos.toBigInteger())

    fun format(centavos: BigInteger): String {
        val locale = Locale.Builder()
            .setLanguage("en")
            .setRegion("PH")
            .build()

        return NumberFormat.getCurrencyInstance(locale)
            .format(BigDecimal(centavos, 2))
    }
}
