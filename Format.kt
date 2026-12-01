package com.productratelist.ui

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

private val money = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))

/** 1250.5 -> "Rs. 1,250.5" */
fun rs(value: Double): String = "Rs. " + money.format(value)

/** For editing fields: 1250.0 -> "1250", 12.5 -> "12.5" */
fun plain(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
