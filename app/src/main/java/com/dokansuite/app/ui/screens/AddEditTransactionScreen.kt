package com.dokansuite.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.AmountEvalResult
import com.dokansuite.app.AmountEvaluator
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.ui.components.*
import com.dokansuite.app.viewmodel.CustomerDetailViewModel
import java.util.Calendar

@Composable
fun AddEditTransactionScreen(
    viewModel: CustomerDetailViewModel,
    initialType: String, // "DUE" or "PAYMENT"
    transactionId: Long = -1L,
    onBackClick: () -> Unit
) {
    val customer by viewModel.customer.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()

    val existingTransaction = remember(transactionId, transactions) {
        if (transactionId > 0) transactions.find { it.id == transactionId } else null
    }

    var transactionType by remember(existingTransaction, initialType) {
        mutableStateOf(existingTransaction?.type ?: initialType)
    }

    val initialAmountStr = existingTransaction?.amountTaka?.toString() ?: ""
    var amountInput by remember(existingTransaction) {
        mutableStateOf(TextFieldValue(initialAmountStr, selection = TextRange(initialAmountStr.length)))
    }
    var noteInput by remember(existingTransaction) {
        mutableStateOf(TextFieldValue(existingTransaction?.note ?: "", selection = TextRange((existingTransaction?.note ?: "").length)))
    }
    var selectedDateMillis by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.dateMillis ?: System.currentTimeMillis())
    }
    var hasTime by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.hasTime ?: true)
    }
    var isError by remember { mutableStateOf(false) }

    val saveAction = {
        val evalResult = AmountEvaluator.evaluate(amountInput.text)
        if (evalResult !is AmountEvalResult.Success || evalResult.amount <= 0) {
            isError = true
        } else {
            val amount = evalResult.amount
            if (existingTransaction != null) {
                viewModel.updateTransaction(
                    existingTransaction.copy(
                        type = transactionType,
                        amountTaka = amount,
                        dateMillis = selectedDateMillis,
                        note = noteInput.text.ifBlank { null },
                        hasTime = hasTime
                    )
                ) {
                    onBackClick()
                }
            } else {
                viewModel.addTransaction(
                    type = transactionType,
                    amountTaka = amount,
                    dateMillis = selectedDateMillis,
                    note = noteInput.text.ifBlank { null },
                    hasTime = hasTime
                ) {
                    onBackClick()
                }
            }
        }
    }

    val context = LocalContext.current
    val formattedDateTime = remember(selectedDateMillis, hasTime) {
        BanglaUtils.formatDateTime(selectedDateMillis, hasTime)
    }

    val isDue = transactionType == "DUE"

    val focusRequester = remember { FocusRequester() }
    rememberAutoShowKeyboard(focusRequester)

    fun showDateTimePicker() {
        val calendar = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        DatePickerDialog(context, { _, selectedYear, selectedMonth, selectedDay ->
            TimePickerDialog(context, { _, selectedHour, selectedMinute ->
                val newCalendar = Calendar.getInstance().apply {
                    set(Calendar.YEAR, selectedYear)
                    set(Calendar.MONTH, selectedMonth)
                    set(Calendar.DAY_OF_MONTH, selectedDay)
                    set(Calendar.HOUR_OF_DAY, selectedHour)
                    set(Calendar.MINUTE, selectedMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                selectedDateMillis = newCalendar.timeInMillis
                hasTime = true
            }, hour, minute, false).show()
        }, year, month, day).show()
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (existingTransaction != null) "লেনদেন এডিট করুন" else "লেনদেন যোগ করুন",
                subtitle = "কাস্টমার: ${customer?.name ?: ""}",
                onBackClick = onBackClick
            )
        },
        contentWindowInsets = WindowInsets(0)
    ) { paddingVals ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingVals)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Type Selector Toggle Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Due Button
                if (isDue) {
                    AppDangerButton(
                        text = "বাকি দিলাম",
                        onClick = { transactionType = "DUE" },
                        icon = Icons.Default.ArrowUpward,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    AppSecondaryButton(
                        text = "বাকি দিলাম",
                        onClick = { transactionType = "DUE" },
                        icon = Icons.Default.ArrowUpward,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Payment Button
                if (!isDue) {
                    AppPrimaryButton(
                        text = "জমা পেলাম",
                        onClick = { transactionType = "PAYMENT" },
                        icon = Icons.Default.ArrowDownward,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    AppSecondaryButton(
                        text = "জমা পেলাম",
                        onClick = { transactionType = "PAYMENT" },
                        icon = Icons.Default.ArrowDownward,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Amount Input
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "টাকার পরিমাণ (৳)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                AmountCalculatorTextField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it
                        if (it.text.isNotBlank() && AmountEvaluator.evaluate(it.text) is AmountEvalResult.Success) {
                            isError = false
                        }
                    },
                    placeholder = "450",
                    leadingIcon = {
                        Text(
                            text = "৳",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    },
                    isExternalError = isError,
                    externalErrorMessage = if (isError) "সঠিক টাকার পরিমাণ লিখুন" else null,
                    focusRequester = focusRequester,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    )
                )
            }

            // Date and Time Picker Field
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "তারিখ ও সময়",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDateTimePicker() }
                ) {
                    AppTextField(
                        value = formattedDateTime,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        trailingIcon = { Icon(Icons.Default.EditCalendar, contentDescription = "তারিখ ও সময় পরিবর্তন") }
                    )
                }
            }

            // Note Input
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "বিবরণ / নোট (ঐচ্ছিক)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                AppTextFieldValue(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    placeholder = "যেমন: চাল ৩ কেজি ও ডাল ১ কেজি",
                    singleLine = false,
                    modifier = Modifier.height(100.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { saveAction() })
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Save Button

            if (isDue) {
                AppDangerButton(
                    text = if (existingTransaction != null) "পরিবর্তন সেভ করুন" else "বাকি সেভ করুন",
                    onClick = saveAction,
                    icon = Icons.Default.Check,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                AppPrimaryButton(
                    text = if (existingTransaction != null) "পরিবর্তন সেভ করুন" else "জমা সেভ করুন",
                    onClick = saveAction,
                    icon = Icons.Default.Check,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
