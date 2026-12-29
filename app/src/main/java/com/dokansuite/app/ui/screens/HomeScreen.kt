package com.dokansuite.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.focusRequester
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.R
import com.dokansuite.app.data.CustomerWithBalance
import com.dokansuite.app.ui.components.*
import com.dokansuite.app.viewmodel.HomeViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCustomerClick: (Long) -> Unit
) {
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val totalReceivable by viewModel.totalReceivable.collectAsStateWithLifecycle()
    val totalPayable by viewModel.totalPayable.collectAsStateWithLifecycle()
    val customerCount by viewModel.customerCount.collectAsStateWithLifecycle()
    val storeName by viewModel.storeName.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isInitialLoading by viewModel.isInitialLoading.collectAsStateWithLifecycle()

    var showAddCustomerDialog by remember { mutableStateOf(false) }
    val currentDate = remember { BanglaUtils.formatDate(System.currentTimeMillis()) }

    val listState = rememberLazyListState()
    val isAtTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }

    val isScrollingUp by remember {
        var lastIndex = listState.firstVisibleItemIndex
        var lastOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .map { pair ->
                val index = pair.first
                val offset = pair.second
                val scrollingUp = if (index != lastIndex) {
                    index < lastIndex
                } else {
                    offset < lastOffset
                }
                lastIndex = index
                lastOffset = offset
                scrollingUp
            }
            .distinctUntilChanged()
    }.collectAsState(initial = true)

    val isFabExpanded = isAtTop || isScrollingUp

    Scaffold(
        topBar = {
            AppTopBar(
                title = storeName,
                subtitle = "দোকান সুট • $currentDate"
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = {
                    Text(
                        text = stringResource(R.string.new_customer),
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = stringResource(R.string.add_customer_icon_desc),
                        modifier = Modifier.size(AppIconSize)
                    )
                },
                onClick = {
                    if (!showAddCustomerDialog) {
                        showAddCustomerDialog = true
                    }
                },
                expanded = isFabExpanded,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = AppButtonShape
            )
        },
        contentWindowInsets = WindowInsets(0)
    ) { paddingVals ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingVals)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "summary_section", contentType = "header") {
                Spacer(modifier = Modifier.height(4.dp))
                SummarySection(
                    totalReceivable = totalReceivable,
                    totalPayable = totalPayable
                )
            }

            // Customer List Header & Search
            item(key = "search_header", contentType = "search") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "কাস্টমার তালিকা",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Surface(
                            shape = AppChipShape,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "${BanglaUtils.toBanglaNumber(customerCount.toLong())} জন কাস্টমার",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                    AppSearchField(
                        query = searchQuery,
                        onQueryChange = { viewModel.setSearchQuery(it) },
                        placeholder = "কাস্টমার নাম লিখে খুঁজুন..."
                    )
                }
            }

            // Customer Items List or Empty State
            if (isInitialLoading) {
                // Non-flashing placeholder during initial DB load
                item(key = "loading_placeholder", contentType = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
            } else if (customers.isEmpty()) {
                item(key = "empty_state", contentType = "empty") {
                    AppEmptyState(
                        message = "কোনো কাস্টমার পাওয়া যায়নি",
                        icon = Icons.Default.PersonSearch
                    )
                }
            } else {
                items(
                    items = customers,
                    key = { it.id },
                    contentType = { "customer" }
                ) { customer ->
                    CustomerCard(customer = customer, onClick = { onCustomerClick(customer.id) })
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showAddCustomerDialog) {
        AddCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name ->
                viewModel.addCustomer(name) {
                    showAddCustomerDialog = false
                }
            }
        )
    }
}

@Composable
fun CustomerCard(customer: CustomerWithBalance, onClick: () -> Unit) {
    val initial = remember(customer.name) { customer.name.firstOrNull()?.toString() ?: "ক" }
    val balance = customer.netBalance
    val isAdvance = balance < 0
    val absBalance = remember(balance) { kotlin.math.abs(balance) }
    val formattedBalance = remember(absBalance) { BanglaUtils.formatTaka(absBalance) }
    val dateStr = remember(customer.lastTransactionDate) {
        customer.lastTransactionDate?.let { BanglaUtils.formatDate(it) } ?: "আজ"
    }

    AppCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isAdvance) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isAdvance) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                    )
                }

                Column {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "শেষ লেনদেন: $dateStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedBalance,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isAdvance) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(2.dp))
                AppChip(
                    text = if (isAdvance) "অগ্রিম" else "বাকি",
                    isDue = !isAdvance
                )
            }
        }
    }
}

@Composable
fun AddCustomerDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var nameInput by remember { mutableStateOf(TextFieldValue("")) }
    var isError by remember { mutableStateOf(false) }
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    rememberAutoShowKeyboard(focusRequester)

    AppDialog(
        onDismissRequest = onDismiss,
        title = "নতুন কাস্টমার যোগ করুন",
        confirmText = "সেভ করুন",
        dismissText = "বাতিল",
        onConfirm = {
            if (nameInput.text.isBlank()) {
                isError = true
            } else {
                onSave(nameInput.text.trim())
            }
        }
    ) {
        AppTextFieldValue(
            value = nameInput,
            onValueChange = {
                nameInput = it
                if (it.text.isNotBlank()) isError = false
            },
            label = "কাস্টমারের নাম",
            placeholder = "যেমন: করিম এন্টারপ্রাইজ",
            isError = isError,
            errorMessage = if (isError) "দয়া করে কাস্টমারের নাম লিখুন" else null,
            singleLine = true,
            modifier = Modifier.focusRequester(focusRequester),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                onDone = {
                    if (nameInput.text.isBlank()) {
                        isError = true
                    } else {
                        onSave(nameInput.text.trim())
                    }
                }
            )
        )
    }
}

@Composable
fun SummarySection(
    totalReceivable: Long,
    totalPayable: Long
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SummaryCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            title = "মোট পাবো (বাকি)",
            amount = totalReceivable,
            icon = Icons.Default.ArrowUpward,
            isReceivable = true
        )
        SummaryCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            title = "মোট দেবো (অগ্রিম)",
            amount = totalPayable,
            icon = Icons.Default.ArrowDownward,
            isReceivable = false
        )
    }
}

@Composable
fun SummaryCard(
    modifier: Modifier = Modifier,
    title: String,
    amount: Long,
    icon: ImageVector,
    isReceivable: Boolean
) {
    val cardBg = if (isReceivable) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    }

    val iconBg = if (isReceivable) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }

    val iconTint = if (isReceivable) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    val amountColor = if (isReceivable) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    val formattedAmount = remember(amount) {
        if (amount == 0L) "৳০" else BanglaUtils.formatTaka(amount)
    }

    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            cardBg,
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                AutoResizedText(
                    text = formattedAmount,
                    color = amountColor,
                    fontWeight = FontWeight.ExtraBold,
                    maxFontSize = 22.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AutoResizedText(
    text: String,
    color: Color,
    fontWeight: FontWeight,
    maxFontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = color,
        fontWeight = fontWeight,
        fontSize = maxFontSize,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
