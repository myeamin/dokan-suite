package com.dokansuite.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.DailyBusinessEntryEntity
import com.dokansuite.app.ui.components.*
import com.dokansuite.app.ui.screens.businessaccount.*
import com.dokansuite.app.viewmodel.*
import java.util.Calendar

private fun formatDateHeader(timestampMillis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val now = Calendar.getInstance()

    val isToday = cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)

    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)

    val dateFormatted = BanglaUtils.formatDate(timestampMillis)
    return when {
        isToday -> "আজ, $dateFormatted"
        isYesterday -> "গতকাল, $dateFormatted"
        else -> dateFormatted
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BusinessAccountScreen(
    viewModel: BusinessAccountViewModel
) {
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val currentDateRange by viewModel.currentDateRange.collectAsStateWithLifecycle()
    val currentSummary by viewModel.currentSummary.collectAsStateWithLifecycle()
    val periodComparison by viewModel.periodComparison.collectAsStateWithLifecycle()
    val chartData by viewModel.chartData.collectAsStateWithLifecycle()
    val currentEntries by viewModel.currentEntries.collectAsStateWithLifecycle()
    val allTimeCashSummary by viewModel.allTimeCashSummary.collectAsStateWithLifecycle()

    var showAddEditEntryDialog by remember { mutableStateOf(false) }
    var entryToEdit by remember { mutableStateOf<DailyBusinessEntryEntity?>(null) }
    var entryToDelete by remember { mutableStateOf<DailyBusinessEntryEntity?>(null) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var showSetOpeningCashDialog by remember { mutableStateOf(false) }
    var pendingPurchaseData by remember { mutableStateOf<Triple<Long, Long, String?>?>(null) }

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20
        }
    }

    // Group entries by date (newest date first)
    val groupedEntries = remember(currentEntries) {
        currentEntries
            .groupBy { formatDateHeader(it.dateMillis) }
            .toList()
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "ব্যবসার হিসাব",
                subtitle = currentDateRange.label
            )
        },
        floatingActionButton = {
            if (isScrolled) {
                FloatingActionButton(
                    onClick = {
                        entryToEdit = null
                        showAddEditEntryDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "নতুন এন্ট্রি")
                }
            } else {
                ExtendedFloatingActionButton(
                    onClick = {
                        entryToEdit = null
                        showAddEditEntryDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = AppButtonShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(AppIconSize))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "নতুন এন্ট্রি", style = MaterialTheme.typography.titleMedium)
                }
            }
        },
        contentWindowInsets = WindowInsets(0)
    ) { paddingVals ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingVals)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. ব্যবসার সারাংশ (সর্বমোট) at the top
            item(key = "cash_balance_card") {
                BusinessSummaryCard(
                    allTimeCash = allTimeCashSummary,
                    onSetOpeningCash = { showSetOpeningCashDialog = true }
                )
            }

            // 2. Sticky Date Filter
            stickyHeader(key = "filter_chips") {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    DateFilterChipsRow(
                        selectedFilter = selectedFilter,
                        onFilterSelected = { viewModel.setFilter(it) },
                        onOpenCustomPicker = { showCustomRangeDialog = true }
                    )
                }
            }

            // 3. Heading below date filter that follows it
            item(key = "period_heading") {
                val headingTitle = when (selectedFilter) {
                    DateFilterType.TODAY -> "আজকের হিসাব"
                    DateFilterType.YESTERDAY -> "গতকালের হিসাব"
                    DateFilterType.THIS_WEEK -> "এই সপ্তাহের হিসাব"
                    DateFilterType.THIS_MONTH -> "এই মাসের হিসাব"
                    DateFilterType.CUSTOM -> "নির্বাচিত সময়ের হিসাব"
                }
                Text(
                    text = headingTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                )
            }

            // 4. Four Period Summary Cards (বিক্রি, মাল কেনা, টাকা যোগ, টাকা তোলা)
            item(key = "summary_cards") {
                BusinessSummaryCards(summary = currentSummary)
            }

            // 5. Comparison & Bar Chart Card (Only shown when there are entries/data)
            if (currentEntries.isNotEmpty()) {
                item(key = "chart_section") {
                    BusinessChartCard(
                        comparison = periodComparison,
                        chartData = chartData,
                        comparisonName = currentDateRange.comparisonName
                    )
                }
            }

            // 6. Entries List Header
            item(key = "entries_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "হিসাবের বিবরণী",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = AppChipShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${BanglaUtils.toBanglaNumber(currentEntries.size.toLong())} টি এন্ট্রি",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (currentEntries.isEmpty()) {
                item(key = "empty_entries") {
                    AppEmptyState(
                        message = "এই সময়ে কোনো হিসাব নেই",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong
                    )
                }
            } else {
                // Grouped by date headers
                groupedEntries.forEach { (dateHeader, entriesForDate) ->
                    item(key = "date_header_$dateHeader") {
                        Text(
                            text = dateHeader,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }

                    items(
                        items = entriesForDate,
                        key = { it.id },
                        contentType = { "entry" }
                    ) { entry ->
                        BusinessEntryCard(
                            entry = entry,
                            onClick = {
                                entryToEdit = entry
                                showAddEditEntryDialog = true
                            },
                            onEdit = {
                                entryToEdit = entry
                                showAddEditEntryDialog = true
                            },
                            onDelete = {
                                entryToDelete = entry
                            }
                        )
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    if (showAddEditEntryDialog) {
        AddEditBusinessEntryDialog(
            entryToEdit = entryToEdit,
            onDismiss = {
                showAddEditEntryDialog = false
                entryToEdit = null
            },
            onSave = { dateMillis, entryType, amountTaka, note ->
                if (entryType == "PURCHASE" && entryToEdit == null && amountTaka > allTimeCashSummary.cashInHand) {
                    pendingPurchaseData = Triple(dateMillis, amountTaka, note)
                    showAddEditEntryDialog = false
                    entryToEdit = null
                } else {
                    viewModel.addOrUpdateEntry(
                        id = entryToEdit?.id ?: 0L,
                        dateMillis = dateMillis,
                        entryType = entryType,
                        expenseCategory = null,
                        amountTaka = amountTaka,
                        note = note
                    ) {
                        showAddEditEntryDialog = false
                        entryToEdit = null
                    }
                }
            }
        )
    }

    pendingPurchaseData?.let { (dateMillis, amountTaka, note) ->
        PurchaseShortfallDialog(
            purchaseAmount = amountTaka,
            cashInHand = allTimeCashSummary.cashInHand,
            onDismiss = { pendingPurchaseData = null },
            onConfirmAddAndPurchase = {
                pendingPurchaseData = null
                viewModel.addPurchaseWithShortfall(dateMillis, amountTaka, note)
            }
        )
    }

    if (showSetOpeningCashDialog) {
        SetOpeningCashDialog(
            currentOpeningCash = allTimeCashSummary.openingCash,
            onDismiss = { showSetOpeningCashDialog = false },
            onSave = { openingAmount ->
                viewModel.setOpeningCashBalance(openingAmount) {
                    showSetOpeningCashDialog = false
                }
            }
        )
    }

    if (entryToDelete != null) {
        AppConfirmDialog(
            onDismissRequest = { entryToDelete = null },
            title = "এন্ট্রি মুছে ফেলুন",
            message = "আপনি কি নিশ্চিতভাবে এই এন্ট্রিটি মুছে ফেলতে চান?",
            onConfirm = {
                entryToDelete?.let { entry ->
                    viewModel.deleteEntry(entry) {
                        entryToDelete = null
                        showAddEditEntryDialog = false
                        entryToEdit = null
                    }
                }
            }
        )
    }

    if (showCustomRangeDialog) {
        CustomDateRangePickerDialog(
            onDismiss = { showCustomRangeDialog = false },
            onApply = { startMillis, endMillis ->
                viewModel.setCustomRange(startMillis, endMillis)
                showCustomRangeDialog = false
            }
        )
    }
}
