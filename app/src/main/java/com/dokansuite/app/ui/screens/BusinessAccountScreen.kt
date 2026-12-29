package com.dokansuite.app.ui.screens

import android.app.DatePickerDialog
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.AmountEvalResult
import com.dokansuite.app.AmountEvaluator
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.DailyBusinessEntryEntity
import com.dokansuite.app.ui.components.*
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
            currentOpeningCash = allTimeCashSummary.totalMoneyAdded,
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

@Composable
fun DateFilterChipsRow(
    selectedFilter: DateFilterType,
    onFilterSelected: (DateFilterType) -> Unit,
    onOpenCustomPicker: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedFilter) {
        listState.animateScrollToItem(selectedFilter.ordinal)
    }

    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppInputShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(2.dp)
    ) {
        items(DateFilterType.entries.toTypedArray()) { filter ->
            val isSelected = selectedFilter == filter
            FilterChip(
                selected = isSelected,
                onClick = {
                    if (filter == DateFilterType.CUSTOM) {
                        onOpenCustomPicker()
                    } else {
                        onFilterSelected(filter)
                    }
                },
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = filter.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        if (filter == DateFilterType.CUSTOM) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = AppChipShape,
                modifier = Modifier.height(34.dp)
            )
        }
    }
}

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
fun BusinessSummaryCards(summary: BusinessSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryMiniCard(
                modifier = Modifier.weight(1f),
                title = "বিক্রি",
                amount = summary.totalSales,
                containerColor = Color(0xFFE8F5E9),
                contentColor = Color(0xFF2E7D32)
            )
            SummaryMiniCard(
                modifier = Modifier.weight(1f),
                title = "মাল কেনা",
                amount = summary.totalPurchases,
                containerColor = Color(0xFFFFF3E0),
                contentColor = Color(0xFFE65100)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryMiniCard(
                modifier = Modifier.weight(1f),
                title = "টাকা যোগ",
                amount = summary.totalCashIn,
                containerColor = Color(0xFFE0F7FA),
                contentColor = Color(0xFF006064)
            )
            SummaryMiniCard(
                modifier = Modifier.weight(1f),
                title = "টাকা তোলা",
                amount = summary.totalCashOut,
                containerColor = Color(0xFFEDE7F6),
                contentColor = Color(0xFF512DA8)
            )
        }
    }
}

@Composable
fun SummaryMiniCard(
    modifier: Modifier = Modifier,
    title: String,
    amount: Long,
    containerColor: Color,
    contentColor: Color
) {
    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = BanglaUtils.formatTaka(amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BusinessSummaryCard(
    allTimeCash: AllTimeCashSummary,
    onSetOpeningCash: () -> Unit
) {
    var detailsExpanded by remember { mutableStateOf(false) }
    val isPositive = allTimeCash.cashInHand >= 0L
    val cardBg = if (isPositive) Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
    val contentColor = if (isPositive) Color(0xFF1B5E20) else Color(0xFFE65100)

    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: ব্যবসার সারাংশ (সর্বমোট)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ব্যবসার সারাংশ (সর্বমোট)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Large হাতে নগদ Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cardBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = contentColor
                        )
                        Text(
                            text = "হাতে নগদ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                    }

                    Text(
                        text = BanglaUtils.formatTaka(allTimeCash.cashInHand),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = contentColor
                    )
                }
            }

            // 2x2 Small Rectangular Tiles with 12dp Corners
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryTile(
                        modifier = Modifier.weight(1f),
                        label = "আমার বিনিয়োগ",
                        value = BanglaUtils.formatTaka(allTimeCash.totalMoneyAdded),
                        color = Color(0xFF006064)
                    )
                    SummaryTile(
                        modifier = Modifier.weight(1f),
                        label = "মোট বিক্রি",
                        value = BanglaUtils.formatTaka(allTimeCash.totalSales),
                        color = Color(0xFF2E7D32)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryTile(
                        modifier = Modifier.weight(1f),
                        label = "মোট মাল কেনা",
                        value = BanglaUtils.formatTaka(allTimeCash.totalPurchases),
                        color = Color(0xFFE65100)
                    )
                    SummaryTile(
                        modifier = Modifier.weight(1f),
                        label = "মোট টাকা তোলা",
                        value = BanglaUtils.formatTaka(allTimeCash.totalMoneyWithdrawn),
                        color = Color(0xFF512DA8)
                    )
                }
            }

            // Collapsible "বিস্তারিত" Row (~48dp height when collapsed)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { detailsExpanded = !detailsExpanded }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (detailsExpanded) 12.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (detailsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "বিস্তারিত হিসাব",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        TextButton(
                            onClick = onSetOpeningCash,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(text = "প্রারম্ভিক ক্যাশ পরিবর্তন", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (detailsExpanded) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• প্রারম্ভিক ক্যাশ:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(BanglaUtils.formatTaka(allTimeCash.openingCash), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (allTimeCash.additionalMoneyAdded > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• + টাকা যোগ:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("+ ${BanglaUtils.formatTaka(allTimeCash.additionalMoneyAdded)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF006064))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• + বিক্রি:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("+ ${BanglaUtils.formatTaka(allTimeCash.totalSales)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("• − মাল কেনা:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("− ${BanglaUtils.formatTaka(allTimeCash.totalPurchases)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                        }
                        if (allTimeCash.totalMoneyWithdrawn > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• − টাকা তোলা:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("− ${BanglaUtils.formatTaka(allTimeCash.totalMoneyWithdrawn)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF512DA8))
                            }
                        }
                        if (allTimeCash.totalOldExpensesAndPayments > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• − পুরোনো খরচ/পেমেন্ট:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("− ${BanglaUtils.formatTaka(allTimeCash.totalOldExpensesAndPayments)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("= হাতে নগদ:", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(BanglaUtils.formatTaka(allTimeCash.cashInHand), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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

@Composable
fun BusinessChartCard(
    comparison: PeriodComparison,
    chartData: List<ChartBarData>,
    comparisonName: String
) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Comparison banner (hidden if no previous data)
            if (comparison.hasPreviousData) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val icon = when {
                        comparison.isNoChange -> Icons.Default.Remove
                        comparison.isIncrease -> Icons.Default.ArrowUpward
                        else -> Icons.Default.ArrowDownward
                    }
                    val iconTint = when {
                        comparison.isNoChange -> MaterialTheme.colorScheme.onSurfaceVariant
                        comparison.isIncrease -> Color(0xFF2E7D32)
                        else -> Color(0xFFC62828)
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )

                    val text = when {
                        comparison.isNoChange -> "$comparisonName সমান বিক্রি (৳০)"
                        comparison.isIncrease -> {
                            val diffText = BanglaUtils.formatTaka(comparison.diffSales)
                            val pctStr = comparison.percentageText?.let { " ($it)" } ?: ""
                            "$comparisonName $diffText বেশি বিক্রি$pctStr"
                        }
                        else -> {
                            val diffText = BanglaUtils.formatTaka(kotlin.math.abs(comparison.diffSales))
                            val pctStr = comparison.percentageText?.let { " ($it)" } ?: ""
                            "$comparisonName $diffText কম বিক্রি$pctStr"
                        }
                    }

                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Compact Canvas Bar Chart (Shortened height: 65.dp)
            BusinessBarChart(chartData = chartData)
        }
    }
}

@Composable
fun BusinessBarChart(chartData: List<ChartBarData>) {
    if (chartData.isEmpty()) return

    val maxVal = remember(chartData) {
        val m = chartData.maxOfOrNull { maxOf(it.sales, it.purchases) } ?: 1L
        if (m == 0L) 1L else m
    }

    val density = LocalDensity.current
    val isDark = isSystemInDarkTheme()
    val salesTextColor = if (isDark) Color(0xFF81C784).toArgb() else Color(0xFF2E7D32).toArgb()
    val purTextColor = if (isDark) Color(0xFFFFB74D).toArgb() else Color(0xFFE65100).toArgb()

    val textPaint = remember(density) {
        Paint().apply {
            textSize = density.density * 9.5f // ~9.5sp
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .padding(top = 4.dp, bottom = 2.dp)
        ) {
            val width = size.width
            val height = size.height
            val barCount = chartData.size
            val sectionWidth = width / barCount
            val minBarHeightPx = 6.dp.toPx()
            val topReservedPx = 38.dp.toPx()
            val bottomPadPx = 4.dp.toPx()
            val chartAreaHeight = height - topReservedPx - bottomPadPx

            val baseTextSize = density.density * 9.5f
            val maxLabelWidth = sectionWidth * 0.95f

            chartData.forEachIndexed { idx, bar ->
                val xCenter = sectionWidth * idx + sectionWidth / 2f
                val barGroupWidth = sectionWidth * 0.5f
                val singleBarWidth = barGroupWidth / 2f

                val salesH = if (bar.sales > 0L) maxOf((bar.sales.toFloat() / maxVal) * chartAreaHeight, minBarHeightPx) else 0f
                val purH = if (bar.purchases > 0L) maxOf((bar.purchases.toFloat() / maxVal) * chartAreaHeight, minBarHeightPx) else 0f

                val salesX = xCenter - barGroupWidth / 2f
                val purX = salesX + singleBarWidth

                var salesText = ""
                var salesWidth = 0f
                var salesTextSize = baseTextSize
                if (bar.sales > 0L) {
                    salesText = BanglaUtils.formatTaka(bar.sales)
                    textPaint.textSize = baseTextSize
                    salesWidth = textPaint.measureText(salesText)
                    if (salesWidth > maxLabelWidth) {
                        salesTextSize = baseTextSize * (maxLabelWidth / salesWidth)
                        textPaint.textSize = salesTextSize
                        salesWidth = textPaint.measureText(salesText)
                    }
                }

                var purText = ""
                var purWidth = 0f
                var purTextSize = baseTextSize
                if (bar.purchases > 0L) {
                    purText = BanglaUtils.formatTaka(bar.purchases)
                    textPaint.textSize = baseTextSize
                    purWidth = textPaint.measureText(purText)
                    if (purWidth > maxLabelWidth) {
                        purTextSize = baseTextSize * (maxLabelWidth / purWidth)
                        textPaint.textSize = purTextSize
                        purWidth = textPaint.measureText(purText)
                    }
                }

                val salesBarTop = height - bottomPadPx - salesH
                val purBarTop = height - bottomPadPx - purH

                if (bar.sales > 0L) {
                    drawRect(
                        color = Color(0xFF4CAF50),
                        topLeft = Offset(salesX, salesBarTop),
                        size = Size(singleBarWidth - 2.dp.toPx(), salesH)
                    )
                }
                if (bar.purchases > 0L) {
                    drawRect(
                        color = Color(0xFFFF9800),
                        topLeft = Offset(purX, purBarTop),
                        size = Size(singleBarWidth - 2.dp.toPx(), purH)
                    )
                }

                val hasSales = bar.sales > 0L
                val hasPur = bar.purchases > 0L

                if (hasSales && hasPur) {
                    val salesCenterX = salesX + singleBarWidth / 2f
                    val purCenterX = purX + singleBarWidth / 2f
                    val salesLeft = salesCenterX - salesWidth / 2f
                    val salesRight = salesCenterX + salesWidth / 2f
                    val purLeft = purCenterX - purWidth / 2f
                    val purRight = purCenterX + purWidth / 2f
                    val collide = salesRight > purLeft && purRight > salesLeft

                    if (collide) {
                        val textHeight = maxOf(salesTextSize, purTextSize)
                        val lineSpace = textHeight + 2.dp.toPx()

                        val tallerBarTop = minOf(salesBarTop, purBarTop)
                        val bottomY = tallerBarTop - 3.dp.toPx()
                        val topY = bottomY - lineSpace

                        textPaint.color = purTextColor
                        textPaint.textSize = purTextSize
                        drawContext.canvas.nativeCanvas.drawText(
                            purText,
                            xCenter,
                            topY,
                            textPaint
                        )
                        textPaint.color = salesTextColor
                        textPaint.textSize = salesTextSize
                        drawContext.canvas.nativeCanvas.drawText(
                            salesText,
                            xCenter,
                            bottomY,
                            textPaint
                        )
                    } else {
                        textPaint.color = salesTextColor
                        textPaint.textSize = salesTextSize
                        drawContext.canvas.nativeCanvas.drawText(
                            salesText,
                            salesCenterX,
                            salesBarTop - 3.dp.toPx(),
                            textPaint
                        )
                        textPaint.color = purTextColor
                        textPaint.textSize = purTextSize
                        drawContext.canvas.nativeCanvas.drawText(
                            purText,
                            purCenterX,
                            purBarTop - 3.dp.toPx(),
                            textPaint
                        )
                    }
                } else if (hasSales) {
                    val salesCenterX = salesX + singleBarWidth / 2f
                    textPaint.color = salesTextColor
                    textPaint.textSize = salesTextSize
                    drawContext.canvas.nativeCanvas.drawText(
                        salesText,
                        salesCenterX,
                        salesBarTop - 3.dp.toPx(),
                        textPaint
                    )
                } else if (hasPur) {
                    val purCenterX = purX + singleBarWidth / 2f
                    textPaint.color = purTextColor
                    textPaint.textSize = purTextSize
                    drawContext.canvas.nativeCanvas.drawText(
                        purText,
                        purCenterX,
                        purBarTop - 3.dp.toPx(),
                        textPaint
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            chartData.forEach { bar ->
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun BusinessEntryCard(
    entry: DailyBusinessEntryEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (label, badgeBg, badgeFg) = when (entry.entryType) {
        "SALES" -> Triple("বিক্রি", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        "PURCHASE" -> Triple("মাল কেনা", Color(0xFFFFF3E0), Color(0xFFE65100))
        "EXPENSE" -> Triple("দোকান খরচ", Color(0xFFFFEBEE), Color(0xFFC62828))
        "CASH_IN" -> Triple("টাকা যোগ", Color(0xFFE0F7FA), Color(0xFF006064))
        "CASH_OUT" -> Triple("টাকা তোলা", Color(0xFFEDE7F6), Color(0xFF512DA8))
        "SUPPLIER_PAYMENT" -> Triple("সাপ্লায়ার পেমেন্ট", Color(0xFFFFF8E1), Color(0xFFF57F17))
        else -> Triple(entry.entryType, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    val timeStr = BanglaUtils.formatTimeOnly(entry.dateMillis)
    var menuExpanded by remember { mutableStateOf(false) }

    AppCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = AppChipShape,
                    color = badgeBg
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = BanglaUtils.formatTaka(entry.amountTaka),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val noteStr = entry.note?.ifBlank { null }
                    if (noteStr != null) {
                        Text(
                            text = noteStr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "মেনু",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("সংশোধন করুন") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "মুছে ফেলুন",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SegmentedEntryTypeSelector(
    selectedType: String,
    onTypeSelected: (String) -> Unit
) {
    val types = listOf(
        "SALES" to "বিক্রি",
        "PURCHASE" to "মাল কেনা",
        "CASH_IN" to "টাকা যোগ",
        "CASH_OUT" to "টাকা তোলা"
    )

    val primaryGreen = Color(0xFF0A6847)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            types.forEach { (typeKey, typeLabel) ->
                val isSelected = selectedType == typeKey
                val bg = if (isSelected) primaryGreen else Color.Transparent
                val fg = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = bg,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onTypeSelected(typeKey) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = fg,
                            maxLines = 2,
                            softWrap = true,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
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
