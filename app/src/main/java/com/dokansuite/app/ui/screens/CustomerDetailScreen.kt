package com.dokansuite.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.TransactionEntity
import com.dokansuite.app.ui.components.*
import com.dokansuite.app.viewmodel.CustomerDetailViewModel

@Composable
fun CustomerDetailScreen(
    viewModel: CustomerDetailViewModel,
    onBackClick: () -> Unit,
    onAddEditTransaction: (type: String, transactionId: Long?) -> Unit
) {
    val customer by viewModel.customer.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val netBalance by viewModel.netBalance.collectAsStateWithLifecycle()
    val isInitialLoading by viewModel.isInitialLoading.collectAsStateWithLifecycle()

    val isAdvance = netBalance < 0
    val absBalance = remember(netBalance) { kotlin.math.abs(netBalance) }

    Scaffold(
        topBar = {
            AppTopBar(
                title = customer?.name ?: "কাস্টমার বিবরণ",
                subtitle = "কাস্টমার হিসাব বিবরণী",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AppDangerButton(
                        text = "বাকি",
                        onClick = { onAddEditTransaction("DUE", null) },
                        icon = Icons.Default.ArrowUpward,
                        modifier = Modifier.weight(1f)
                    )

                    AppPrimaryButton(
                        text = "জমা",
                        onClick = { onAddEditTransaction("PAYMENT", null) },
                        icon = Icons.Default.ArrowDownward,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets(0)
    ) { paddingVals ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingVals)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "balance_card", contentType = "header") {
                Spacer(modifier = Modifier.height(4.dp))
                AppCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isAdvance) "বর্তমান মোট অগ্রিম" else "বর্তমান মোট বাকি",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = BanglaUtils.formatTaka(absBalance),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAdvance) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }

                        Surface(
                            shape = AppChipShape,
                            color = if (isAdvance) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAdvance) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (isAdvance) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isAdvance) "অগ্রিম" else "পাবো",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isAdvance) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            item(key = "history_header", contentType = "header") {
                Text(
                    text = "লেনদেনের ইতিহাস",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (isInitialLoading) {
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
            } else if (transactions.isEmpty()) {
                item(key = "empty_state", contentType = "empty") {
                    AppEmptyState(
                        message = "এখনো কোনো লেনদেন যোগ করা হয়নি",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong
                    )
                }
            } else {
                items(
                    items = transactions,
                    key = { it.id },
                    contentType = { "transaction" }
                ) { tx ->
                    TransactionItemCard(
                        transaction = tx,
                        onEdit = { onAddEditTransaction(tx.type, tx.id) },
                        onDelete = { viewModel.deleteTransaction(tx) }
                    )
                }
            }

            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun TransactionItemCard(
    transaction: TransactionEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDue = transaction.type == "DUE"
    val formattedDate = remember(transaction.dateMillis, transaction.hasTime) {
        BanglaUtils.formatDateTime(transaction.dateMillis, transaction.hasTime)
    }
    val formattedAmount = remember(transaction.amountTaka) { BanglaUtils.formatTaka(transaction.amountTaka) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isDue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDue) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = null,
                    tint = if (isDue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = transaction.note ?: if (isDue) "বাকি মাল ক্রয়" else "নগদ জমা",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.wrapContentWidth(unbounded = true)
            ) {
                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(4.dp))
                AppChip(
                    text = if (isDue) "বাকি" else "জমা",
                    isDue = isDue
                )
            }

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "মেনু",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(AppIconSize)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    AppMenuItem(
                        text = "সংশোধন",
                        icon = Icons.Default.Edit,
                        onClick = {
                            showMenu = false
                            onEdit()
                        }
                    )
                    AppMenuItem(
                        text = "মুছুন",
                        icon = Icons.Default.Delete,
                        isDanger = true,
                        onClick = {
                            showMenu = false
                            showDeleteDialog = true
                        }
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        AppConfirmDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = "লেনদেন মুছে ফেলুন?",
            message = "আপনি কি নিশ্চিতভাবে এই লেনদেনটি মুছে ফেলতে চান?",
            confirmText = "মুছে ফেলুন",
            dismissText = "বাতিল",
            isDanger = true,
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            }
        )
    }
}
