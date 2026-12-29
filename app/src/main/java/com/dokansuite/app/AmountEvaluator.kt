package com.dokansuite.app

import java.math.BigDecimal
import java.math.RoundingMode

sealed class AmountEvalResult {
    object Empty : AmountEvalResult()
    data class Success(val amount: Long, val hasOperator: Boolean) : AmountEvalResult()
    data class Error(val message: String, val type: ErrorType) : AmountEvalResult()

    enum class ErrorType {
        INCOMPLETE,
        DIVISION_BY_ZERO,
        INVALID_RESULT,
        OVERFLOW,
        INVALID_SYNTAX
    }
}

object AmountEvaluator {
    private const val BANGLA_DIGITS = "০১২৩৪৫৬৭৮৯"
    private const val ENGLISH_DIGITS = "0123456789"

    fun evaluate(input: String): AmountEvalResult {
        if (input.isBlank()) {
            return AmountEvalResult.Empty
        }

        val hasOperator = input.any { it in "+-* /−×÷" }

        val normalized = StringBuilder(input.length)
        for (ch in input) {
            val banglaIdx = BANGLA_DIGITS.indexOf(ch)
            if (banglaIdx != -1) {
                normalized.append(ENGLISH_DIGITS[banglaIdx])
            } else when (ch) {
                '−' -> normalized.append('-')
                '×' -> normalized.append('*')
                '÷' -> normalized.append('/')
                ',', ' ' -> { /* skip commas and spaces */ }
                else -> normalized.append(ch)
            }
        }

        val normStr = normalized.toString().trim()
        if (normStr.isEmpty()) {
            return AmountEvalResult.Empty
        }

        val tokens = mutableListOf<Token>()
        var i = 0
        val len = normStr.length

        while (i < len) {
            val c = normStr[i]

            if (c in '0'..'9' || c == '.') {
                val start = i
                var dotCount = 0
                while (i < len && (normStr[i] in '0'..'9' || normStr[i] == '.')) {
                    if (normStr[i] == '.') dotCount++
                    i++
                }
                if (dotCount > 1) {
                    return AmountEvalResult.Error("সঠিক হিসাব লিখুন", AmountEvalResult.ErrorType.INVALID_SYNTAX)
                }
                val numStr = normStr.substring(start, i)
                if (numStr == ".") {
                    return AmountEvalResult.Error("অসম্পূর্ণ হিসাব", AmountEvalResult.ErrorType.INCOMPLETE)
                }
                val bg = numStr.toBigDecimalOrNull()
                    ?: return AmountEvalResult.Error("সঠিক হিসাব লিখুন", AmountEvalResult.ErrorType.INVALID_SYNTAX)
                tokens.add(Token.Number(bg))
            } else if (c in "+-*/") {
                if ((c == '-' || c == '+') && (tokens.isEmpty() || tokens.last() is Token.Operator)) {
                    val sign = if (c == '-') -1 else 1
                    i++
                    val start = i
                    var dotCount = 0
                    while (i < len && (normStr[i] in '0'..'9' || normStr[i] == '.')) {
                        if (normStr[i] == '.') dotCount++
                        i++
                    }
                    if (start == i) {
                        return AmountEvalResult.Error("অসম্পূর্ণ হিসাব", AmountEvalResult.ErrorType.INCOMPLETE)
                    }
                    if (dotCount > 1) {
                        return AmountEvalResult.Error("সঠিক হিসাব লিখুন", AmountEvalResult.ErrorType.INVALID_SYNTAX)
                    }
                    val numStr = normStr.substring(start, i)
                    val bg = numStr.toBigDecimalOrNull()
                        ?: return AmountEvalResult.Error("সঠিক হিসাব লিখুন", AmountEvalResult.ErrorType.INVALID_SYNTAX)
                    tokens.add(Token.Number(if (sign == -1) bg.negate() else bg))
                } else {
                    if (tokens.isEmpty() || tokens.last() is Token.Operator) {
                        return AmountEvalResult.Error("অসম্পূর্ণ হিসাব", AmountEvalResult.ErrorType.INCOMPLETE)
                    }
                    tokens.add(Token.Operator(c))
                    i++
                }
            } else {
                return AmountEvalResult.Error("সঠিক হিসাব লিখুন", AmountEvalResult.ErrorType.INVALID_SYNTAX)
            }
        }

        if (tokens.isEmpty()) {
            return AmountEvalResult.Empty
        }

        if (tokens.last() is Token.Operator) {
            return AmountEvalResult.Error("অসম্পূর্ণ হিসাব", AmountEvalResult.ErrorType.INCOMPLETE)
        }

        // Pass 1: Multiplication and Division
        val pass1Tokens = mutableListOf<Token>()
        var idx = 0
        while (idx < tokens.size) {
            val token = tokens[idx]
            if (token is Token.Operator && (token.op == '*' || token.op == '/')) {
                if (pass1Tokens.isEmpty() || idx + 1 >= tokens.size) {
                    return AmountEvalResult.Error("অসম্পূর্ণ হিসাব", AmountEvalResult.ErrorType.INCOMPLETE)
                }
                val prevNumber = (pass1Tokens.removeAt(pass1Tokens.size - 1) as Token.Number).value
                val nextToken = tokens[idx + 1]
                if (nextToken !is Token.Number) {
                    return AmountEvalResult.Error("অসম্পূর্ণ হিসাব", AmountEvalResult.ErrorType.INCOMPLETE)
                }
                val nextNumber = nextToken.value
                val res = if (token.op == '*') {
                    prevNumber.multiply(nextNumber)
                } else {
                    if (nextNumber.compareTo(BigDecimal.ZERO) == 0) {
                        return AmountEvalResult.Error("শূন্য দিয়ে ভাগ করা যাবে না", AmountEvalResult.ErrorType.DIVISION_BY_ZERO)
                    }
                    try {
                        prevNumber.divide(nextNumber, 10, RoundingMode.HALF_UP)
                    } catch (_: ArithmeticException) {
                        return AmountEvalResult.Error("শূন্য দিয়ে ভাগ করা যাবে না", AmountEvalResult.ErrorType.DIVISION_BY_ZERO)
                    }
                }
                pass1Tokens.add(Token.Number(res))
                idx += 2
            } else {
                pass1Tokens.add(token)
                idx++
            }
        }

        // Pass 2: Addition and Subtraction
        var currentAcc = (pass1Tokens[0] as Token.Number).value
        idx = 1
        while (idx < pass1Tokens.size) {
            val opToken = pass1Tokens[idx] as Token.Operator
            val nextNum = (pass1Tokens[idx + 1] as Token.Number).value
            currentAcc = if (opToken.op == '+') {
                currentAcc.add(nextNum)
            } else {
                currentAcc.subtract(nextNum)
            }
            idx += 2
        }

        val rounded = try {
            currentAcc.setScale(0, RoundingMode.HALF_UP)
        } catch (e: ArithmeticException) {
            return AmountEvalResult.Error("পরিমাণ অত্যন্ত বড়", AmountEvalResult.ErrorType.OVERFLOW)
        }

        if (rounded <= BigDecimal.ZERO) {
            return AmountEvalResult.Error("পরিমাণ ০ এর বেশি হতে হবে", AmountEvalResult.ErrorType.INVALID_RESULT)
        }

        val finalLong = try {
            rounded.longValueExact()
        } catch (e: ArithmeticException) {
            return AmountEvalResult.Error("পরিমাণ অত্যন্ত বড়", AmountEvalResult.ErrorType.OVERFLOW)
        }

        return AmountEvalResult.Success(amount = finalLong, hasOperator = hasOperator)
    }

    private sealed class Token {
        data class Number(val value: BigDecimal) : Token()
        data class Operator(val op: Char) : Token()
    }
}
