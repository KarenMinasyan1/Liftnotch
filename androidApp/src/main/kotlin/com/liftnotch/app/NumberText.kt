package com.liftnotch.app

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.util.Locale

/** The number as someone would type it: no grouping, and at most two decimals. */
fun Double.toInputText(locale: Locale): String =
    BigDecimal(this)
        .setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()
        .replace('.', DecimalFormatSymbols.getInstance(locale).decimalSeparator)

/** Accepts a point and a comma, because some keyboards only offer one of them. */
fun String.toWeightOrNull(): Double? =
    if (matches(plainNumber)) replace(',', '.').toDouble() else null

private val plainNumber = Regex("""[0-9]+([.,][0-9]*)?|[.,][0-9]+""")
