package com.dokansuite.app.ui.screens.businessaccount

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.dokansuite.app.AmountEvalResult
import com.dokansuite.app.AmountEvaluator
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.DailyBusinessEntryEntity
import com.dokansuite.app.ui.components.*
import java.util.Calendar

@Composable
fun CustomDateRangePickerDialog(
    onDismiss: () -> Unit,
    onApply: (startMillis: Long, endMillis: Long) -> Unit
) {
    val context = LocalContext.current
    var isRangeMode by remember { mutableStateOf(false) }
    var startDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var endDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    AppDialog(
        onDismissRequest = onDismiss,
        title = "তারিখ বাছাই করুন",
        confirmText = "প্রয়োগ করুন",
        dismissText = "বাতিল",
        onConfirm = {
            val start = minOf(startDateMillis, endDateMillis)
            val end = maxOf(startDateMillis, endDateMillis)
            onApply(start, end)
        }
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !isRangeMode,
                onClick = { isRangeMode = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("একটি দিন")
            }
            SegmentedButton(
                selected = isRangeMode,
                onClick = { isRangeMode = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("তারিখের পরিসীমা")
            }
        }

        if (!isRangeMode) {
            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = startDateMillis }
                    val dpd = DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            val selectedCal = Calendar.getInstance().apply { set(y, m, d) }
                            startDateMillis = selectedCal.timeInMillis
                            endDateMillis = selectedCal.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    )
                    dpd.datePicker.maxDate = System.currentTimeMillis()
                    dpd.show()
                },
                shape = AppInputShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("তারিখ: ${BanglaUtils.formatDate(startDateMillis)}")
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = startDateMillis }
                        val dpd = DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val selectedCal = Calendar.getInstance().apply { set(y, m, d) }
                                startDateMillis = selectedCal.timeInMillis
                                if (startDateMillis > endDateMillis) {
                                    endDateMillis = startDateMillis
                                }
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        )
                        dpd.datePicker.maxDate = System.currentTimeMillis()
                        dpd.show()
                    },
                    shape = AppInputShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("শুরুর তারিখ: ${BanglaUtils.formatDate(startDateMillis)}")
                }

                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = endDateMillis }
                        val dpd = DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val selectedCal = Calendar.getInstance().apply { set(y, m, d) }
                                endDateMillis = selectedCal.timeInMillis
                                if (endDateMillis < startDateMillis) {
                                    startDateMillis = endDateMillis
                                }
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        )
                        dpd.datePicker.maxDate = System.currentTimeMillis()
                        dpd.datePicker.minDate = startDateMillis
                        dpd.show()
                    },
                    shape = AppInputShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("শেষের তারিখ: ${BanglaUtils.formatDate(endDateMillis)}")
                }
            }
        }
    }
}

@Composable
fun PurchaseShortfallDialog(
    purchaseAmount: Long,
    cashInHand: Long,
    onDismiss: () -> Unit,
    onConfirmAddAndPurchase: () -> Unit
) {
    val shortfall = purchaseAmount - cashInHand
    val cashInHandFormatted = BanglaUtils.formatTaka(cashInHand)
    val shortfallFormatted = BanglaUtils.formatTaka(shortfall)

    AppDialog(
        onDismissRequest = onDismiss,
        title = "হাতে পর্যাপ্ত নগদ নেই",
        confirmText = "হ্যাঁ, সেভ করুন",
        dismissText = "বাতিল",
        onConfirm = onConfirmAddAndPurchase
    ) {
        Text(
            text = "হাতে আছে $cashInHandFormatted, বাকি $shortfallFormatted নিজের টাকা থেকে যোগ হবে?",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SetOpeningCashDialog(
    currentOpeningCash: Long = 0L,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    var amountInput by remember {
        mutableStateOf(TextFieldValue(if (currentOpeningCash > 0) currentOpeningCash.toString() else "", selection = TextRange(if (currentOpeningCash > 0) currentOpeningCash.toString().length else 0)))
    }
    var isError by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    rememberAutoShowKeyboard(focusRequester)

    AppDialog(
        onDismissRequest = onDismiss,
        title = "প্রারম্ভিক নগদ (Opening Cash)",
        confirmText = "সেভ করুন",
        dismissText = "বাতিল",
        onConfirm = {
            val amt = BanglaUtils.parseInputNumber(amountInput.text)
            if (amt < 0) {
                isError = true
            } else {
                onSave(amt)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "আপনার দোকানের ক্যাশে থাকা প্রারম্ভিক বা বর্তমান নগদ টাকার পরিমাণ সেট করুন। এটি আপনার 'হাতে নগদ' ব্যালেন্সের সাথে যোগ হবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppTextFieldValue(
                value = amountInput,
                onValueChange = {
                    amountInput = it
                    if (it.text.isNotBlank()) isError = false
                },
                label = "প্রারম্ভিক নগদ পরিমাণ (৳)",
                placeholder = "যেমন: ১০০০০",
                isError = isError,
                errorMessage = if (isError) "সঠিক পরিমাণ লিখুন" else null,
                singleLine = true,
                modifier = Modifier.focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditBusinessEntryDialog(
    entryToEdit: DailyBusinessEntryEntity?,
    onDismiss: () -> Unit,
    onSave: (dateMillis: Long, entryType: String, amountTaka: Long, note: String?) -> Unit
) {
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf(entryToEdit?.entryType ?: "SALES") }
    var dateMillis by remember { mutableStateOf(entryToEdit?.dateMillis ?: System.currentTimeMillis()) }
    val initialAmountStr = entryToEdit?.amountTaka?.let { if (it > 0) it.toString() else "" } ?: ""
    var amountInput by remember(entryToEdit) {
        mutableStateOf(TextFieldValue(initialAmountStr, selection = TextRange(initialAmountStr.length)))
    }
    val initialNoteStr = entryToEdit?.note ?: ""
    var noteInput by remember(entryToEdit) {
        mutableStateOf(TextFieldValue(initialNoteStr, selection = TextRange(initialNoteStr.length)))
    }

    val focusRequesterAmount = remember { FocusRequester() }
    val focusRequesterNote = remember { FocusRequester() }
    rememberAutoShowKeyboard(focusRequesterAmount)

    val evalResult = remember(amountInput.text) { AmountEvaluator.evaluate(amountInput.text) }
    val parsedAmount = (evalResult as? AmountEvalResult.Success)?.amount ?: 0L
    val isConfirmEnabled = evalResult is AmountEvalResult.Success && parsedAmount > 0L

    AppDialog(
        onDismissRequest = onDismiss,
        title = if (entryToEdit != null) "হিসাব সম্পাদনা করুন" else "নতুন হিসাব যোগ করুন",
        confirmText = "সেভ করুন",
        dismissText = "বাতিল",
        isConfirmEnabled = isConfirmEnabled,
        onConfirm = {
            if (isConfirmEnabled) {
                onSave(
                    dateMillis,
                    selectedType,
                    parsedAmount,
                    noteInput.text.trim().ifBlank { null }
                )
            }
        }
    ) {
        // 1. Single-row Segmented Control for Entry Type Selection
        SegmentedEntryTypeSelector(
            selectedType = selectedType,
            onTypeSelected = { selectedType = it }
        )

        Spacer(modifier = Modifier.height(4.dp))

        // 2. Amount Field directly under chips
        AmountCalculatorTextField(
            value = amountInput,
            onValueChange = { newVal ->
                amountInput = newVal
            },
            label = "টাকার পরিমাণ (৳)",
            placeholder = "যেমন: ৫০০",
            focusRequester = focusRequesterAmount,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = {
                    focusRequesterNote.requestFocus()
                }
            )
        )

        // 3. Note Field
        AppTextFieldValue(
            value = noteInput,
            onValueChange = { noteInput = it },
            label = "বিবরণ / নোট (ঐচ্ছিক)",
            placeholder = "যেমন: চাল ও ডাল বিক্রি",
            singleLine = true,
            modifier = Modifier.focusRequester(focusRequesterNote),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (isConfirmEnabled) {
                        onSave(
                            dateMillis,
                            selectedType,
                            parsedAmount,
                            noteInput.text.trim().ifBlank { null }
                        )
                    }
                }
            )
        )

        Spacer(modifier = Modifier.height(2.dp))

        // 4. Date as a small compact chip below the note
        Surface(
            shape = AppChipShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .wrapContentWidth()
                .clickable {
                    val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                    val dpd = DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            val selectedCal = Calendar.getInstance().apply {
                                timeInMillis = dateMillis
                                set(y, m, d)
                            }
                            dateMillis = selectedCal.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    )
                    dpd.datePicker.maxDate = System.currentTimeMillis()
                    dpd.show()
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Event,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = BanglaUtils.formatDate(dateMillis),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
