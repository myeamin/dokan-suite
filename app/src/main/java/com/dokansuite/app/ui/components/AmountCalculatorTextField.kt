package com.dokansuite.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dokansuite.app.AmountEvalResult
import com.dokansuite.app.AmountEvaluator
import com.dokansuite.app.BanglaUtils

/**
 * Reusable amount calculator text field component.
 * Evaluates expressions like 120+50×2 live, displays preview or Bangla errors,
 * and includes a row of operator (+ − × ÷) buttons that insert at cursor and keep keyboard open.
 */
@Composable
fun AmountCalculatorTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "450",
    leadingIcon: @Composable (() -> Unit)? = null,
    isExternalError: Boolean = false,
    externalErrorMessage: String? = null,
    focusRequester: FocusRequester? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.Decimal,
        imeAction = ImeAction.Next
    ),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onEvalResultChanged: ((AmountEvalResult) -> Unit)? = null
) {
    val evalResult = remember(value.text) { AmountEvaluator.evaluate(value.text) }

    LaunchedEffect(evalResult) {
        onEvalResultChanged?.invoke(evalResult)
    }

    val isError = isExternalError || evalResult is AmountEvalResult.Error
    val errorMessage = when {
        evalResult is AmountEvalResult.Error -> evalResult.message
        isExternalError -> externalErrorMessage ?: "সঠিক টাকার পরিমাণ লিখুন"
        else -> null
    }

    val localFocusRequester = focusRequester ?: remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AppTextFieldValue(
            value = value,
            onValueChange = { newVal ->
                if (newVal.text.all { isAllowedInputChar(it) }) {
                    onValueChange(newVal)
                }
            },
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            isError = isError,
            errorMessage = errorMessage,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(localFocusRequester),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions
        )

        // Live calculation result preview when operator is present and result is Success
        if (evalResult is AmountEvalResult.Success && evalResult.hasOperator) {
            Text(
                text = "= ৳ ${BanglaUtils.toBanglaNumberWithCommas(evalResult.amount)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }

        // Operator buttons (+ − × ÷)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val operators = listOf("+", "−", "×", "÷")
            operators.forEach { op ->
                Surface(
                    onClick = {
                        val updatedValue = insertOperatorAtCursor(value, op)
                        onValueChange(updatedValue)
                        localFocusRequester.requestFocus()
                        keyboardController?.show()
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = op,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun isAllowedInputChar(ch: Char): Boolean {
    return ch in '0'..'9' ||
            ch in '০'..'৯' ||
            ch == '+' || ch == '-' || ch == '*' || ch == '/' ||
            ch == '−' || ch == '×' || ch == '÷' ||
            ch == '.' || ch == ',' || ch == ' '
}

private fun insertOperatorAtCursor(current: TextFieldValue, op: String): TextFieldValue {
    val text = current.text
    val start = current.selection.min.coerceIn(0, text.length)
    val end = current.selection.max.coerceIn(0, text.length)
    val newText = text.substring(0, start) + op + text.substring(end)
    val newCursorPos = start + op.length
    return TextFieldValue(
        text = newText,
        selection = TextRange(newCursorPos)
    )
}
