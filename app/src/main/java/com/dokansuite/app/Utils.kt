package com.dokansuite.app

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object ItemTotalCalculator {
    fun calculateItemTotal(unitPrice: Long, qty: Double, unitType: String): Long {
        val trimmedUnit = unitType.trim()
        return when (trimmedUnit) {
            "গ্রাম", "মিলি" -> kotlin.math.round((unitPrice * qty) / 1000.0).toLong()
            else -> kotlin.math.round(unitPrice * qty).toLong()
        }
    }
}

object BanglaUtils {
    private val englishDigits = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private fun convertDigitsToBangla(input: String): String {
        val out = StringBuilder(input.length)
        for (ch in input) {
            val idx = ch - '0'
            if (idx in 0..9) {
                out.append(banglaDigits[idx])
            } else {
                out.append(ch)
            }
        }
        return out.toString()
    }

    fun toBanglaNumber(number: Long): String {
        return convertDigitsToBangla(number.toString())
    }

    fun toBanglaNumber(input: String): String {
        return convertDigitsToBangla(input)
    }

    fun toBanglaNumberWithCommas(number: Long): String {
        val absVal = abs(number)
        val str = absVal.toString()
        // Format with South Asian numbering system (e.g. 15,400 or 1,54,400)
        val formatted = if (str.length > 3) {
            val lastThree = str.substring(str.length - 3)
            val rest = str.substring(0, str.length - 3)
            val revRest = rest.reversed()
            val chunked = revRest.chunked(2).joinToString(",").reversed()
            "$chunked,$lastThree"
        } else {
            str
        }
        val result = convertDigitsToBangla(formatted)
        return if (number < 0) "-$result" else result
    }

    fun formatTaka(amount: Long): String {
        return "৳ ${toBanglaNumberWithCommas(amount)}"
    }

    fun parseInputNumber(input: String): Long {
        if (input.isBlank()) return 0L
        val clean = StringBuilder(input.length)
        for (ch in input) {
            val banglaIdx = banglaDigits.indexOf(ch)
            if (banglaIdx != -1) {
                clean.append(englishDigits[banglaIdx])
            } else if (ch in '0'..'9') {
                clean.append(ch)
            }
        }
        return clean.toString().toLongOrNull() ?: 0L
    }

    fun parseInputDouble(input: String): Double {
        if (input.isBlank()) return 0.0
        val clean = StringBuilder(input.length)
        for (ch in input) {
            val banglaIdx = banglaDigits.indexOf(ch)
            if (banglaIdx != -1) {
                clean.append(englishDigits[banglaIdx])
            } else if (ch in '0'..'9' || ch == '.') {
                clean.append(ch)
            }
        }
        return clean.toString().toDoubleOrNull() ?: 0.0
    }

    fun formatDate(timestampMillis: Long): String {
        val calendar = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val txYear = calendar.get(Calendar.YEAR)
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)

        val pattern = if (txYear == currentYear) "dd MMMM" else "dd MMMM yyyy"
        val sdf = SimpleDateFormat(pattern, Locale.forLanguageTag("bn-BD"))
        val engDate = sdf.format(Date(timestampMillis))
        return convertDigitsToBangla(engDate)
    }

    fun formatTimeOnly(timestampMillis: Long): String {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestampMillis
        }
        val hourOfDay = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val period = when (hourOfDay) {
            in 0..4 -> "রাত"
            in 5..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..17 -> "বিকাল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }

        val hour12 = when (val h = hourOfDay % 12) {
            0 -> 12
            else -> h
        }

        val hourBangla = toBanglaNumber(hour12.toLong())
        val minuteBangla = if (minute < 10) {
            "০${toBanglaNumber(minute.toLong())}"
        } else {
            toBanglaNumber(minute.toLong())
        }

        return "$period $hourBangla:$minuteBangla"
    }

    fun formatDateTime(timestampMillis: Long, hasTime: Boolean = true): String {
        val dateStr = formatDate(timestampMillis)
        return if (hasTime) "$dateStr, ${formatTimeOnly(timestampMillis)}" else dateStr
    }
}
