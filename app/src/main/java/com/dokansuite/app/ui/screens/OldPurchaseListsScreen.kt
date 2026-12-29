package com.dokansuite.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.PurchaseListWithItems
import com.dokansuite.app.ui.components.*
import com.dokansuite.app.viewmodel.PurchaseListViewModel
import kotlinx.coroutines.launch

@Composable
fun OldPurchaseListsScreen(
    viewModel: PurchaseListViewModel,
    onBack: () -> Unit,
    onListOpened: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeListId by viewModel.activeListId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.oldListsSearchQuery.collectAsStateWithLifecycle()
    val groupedLists by viewModel.groupedOldPurchaseLists.collectAsStateWithLifecycle()
    val isInitialLoading by viewModel.isInitialLoading.collectAsStateWithLifecycle()

    var renamingList by remember { mutableStateOf<PurchaseListWithItems?>(null) }
    var deleteConfirmList by remember { mutableStateOf<PurchaseListWithItems?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = "পুরনো বাজার লিস্টসমূহ",
                onBackClick = onBack
            )
        }
    ) { paddingVals ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingVals)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AppSearchField(
                query = searchQuery,
                onQueryChange = { viewModel.setOldListsSearchQuery(it) },
                placeholder = "লিস্ট খুঁজুন...",
                modifier = Modifier.padding(16.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                } else if (groupedLists.isEmpty()) {
                    item(key = "empty_state", contentType = "empty") {
                        AppEmptyState(
                            message = "কোনো পুরনো লিস্ট পাওয়া যায়নি",
                            icon = Icons.Default.Receipt
                        )
                    }
                } else {
                    groupedLists.forEach { (groupTitle, listItems) ->
                        item(key = "header_$groupTitle", contentType = "header") {
                            Text(
                                text = groupTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                        }

                        items(
                            items = listItems,
                            key = { "list_${it.list.id}" },
                            contentType = { "old_purchase_list" }
                        ) { item ->
                            OldPurchaseListCard(
                                listWithItems = item,
                                groupTitle = groupTitle,
                                isActive = item.list.id == activeListId,
                                onOpen = {
                                    viewModel.loadList(item)
                                    onListOpened()
                                },
                                onRename = { renamingList = item },
                                onDuplicate = {
                                    viewModel.duplicateList(item)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("লিস্ট কপি করে নতুন লিস্ট তৈরি করা হয়েছে")
                                    }
                                },
                                onShare = {
                                    val sb = StringBuilder()
                                    val displayName = item.list.name?.ifBlank { null } ?: "নামহীন লিস্ট"
                                    sb.append("🛒 বাজার তালিকা ($displayName)\n\n")
                                    for ((idx, li) in item.items.withIndex()) {
                                        val qtyStr = if (li.quantity % 1.0 == 0.0) li.quantity.toInt().toString() else li.quantity.toString()
                                        val status = if (li.isPurchased) " [✓ কেনা হয়েছে]" else ""
                                        sb.append("${BanglaUtils.toBanglaNumber((idx + 1).toLong())}. ${li.productName} - $qtyStr ${li.unitType} = ${BanglaUtils.formatTaka(li.itemTotalTaka)}$status\n")
                                    }
                                    sb.append("\nমোট খরচ: ${BanglaUtils.formatTaka(item.list.totalCostTaka)}")
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, sb.toString())
                                    }
                                    context.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
                                },
                                onDelete = { deleteConfirmList = item }
                            )
                        }
                    }

                    item(key = "bottom_spacer", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }

    renamingList?.let { item ->
        val currentName = item.list.name ?: item.list.title
        var newNameInput by remember { mutableStateOf(TextFieldValue(currentName, selection = TextRange(currentName.length))) }
        val focusRequester = remember { FocusRequester() }
        rememberAutoShowKeyboard(focusRequester)
        AppDialog(
            onDismissRequest = { renamingList = null },
            title = "লিস্টের নাম পরিবর্তন করুন",
            confirmText = "সেভ করুন",
            dismissText = "বাতিল",
            onConfirm = {
                viewModel.renameList(item.list.id, newNameInput.text)
                renamingList = null
            }
        ) {
            AppTextFieldValue(
                value = newNameInput,
                onValueChange = { newNameInput = it },
                label = "নাম",
                singleLine = true,
                modifier = Modifier.focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        viewModel.renameList(item.list.id, newNameInput.text)
                        renamingList = null
                    }
                )
            )
        }
    }

    deleteConfirmList?.let { item ->
        AppConfirmDialog(
            onDismissRequest = { deleteConfirmList = null },
            title = "লিস্ট মুছে ফেলবেন?",
            message = "আপনি কি নিশ্চিতভাবে এই লিস্টটি মুছে ফেলতে চান?",
            confirmText = "মুছে ফেলুন",
            dismissText = "বাতিল",
            isDanger = true,
            onConfirm = {
                val listId = item.list.id
                viewModel.deleteList(listId)
                deleteConfirmList = null
                scope.launch {
                    snackbarHostState.showSnackbar("লিস্ট মুছে ফেলা হয়েছে")
                }
            }
        )
    }
}

@Composable
fun OldPurchaseListCard(
    listWithItems: PurchaseListWithItems,
    groupTitle: String,
    isActive: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val list = listWithItems.list
    val items = listWithItems.items
    val displayName = remember(list.name, list.title) { list.name?.ifBlank { null } ?: "নামহীন লিস্ট" }
    val timeOrDateTimeStr = remember(groupTitle, list.dateMillis) {
        if (groupTitle == "আগের") BanglaUtils.formatDateTime(list.dateMillis) else BanglaUtils.formatTimeOnly(list.dateMillis)
    }
    val itemCount = items.size
    val itemCountStr = remember(itemCount) { BanglaUtils.toBanglaNumber(itemCount.toLong()) }
    val itemSummary = remember(itemCount, itemCountStr) { if (itemCount == 0) "কোনো পণ্য নেই" else "${itemCountStr}টি পণ্য" }
    val row2Text = "$timeOrDateTimeStr • $itemSummary"
    val previewItems = remember(items) { if (items.isNotEmpty()) items.joinToString(", ") { it.productName } else "" }
    val formattedTotal = remember(items.size, list.totalCostTaka) {
        if (items.isNotEmpty() && list.totalCostTaka > 0L) BanglaUtils.formatTaka(list.totalCostTaka) else ""
    }

    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = if (isActive) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth().clickable { onOpen() }
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isActive) {
                        Surface(
                            shape = AppChipShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "চলমান",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (formattedTotal.isNotBlank()) {
                        Text(
                            text = formattedTotal,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "মেনু", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(AppIconSize))
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            AppMenuItem(
                                text = "খুলুন",
                                icon = Icons.Default.FolderOpen,
                                onClick = {
                                    menuExpanded = false
                                    onOpen()
                                }
                            )
                            AppMenuItem(
                                text = "সংশোধন",
                                icon = Icons.Default.Edit,
                                onClick = {
                                    menuExpanded = false
                                    onRename()
                                }
                            )
                            AppMenuItem(
                                text = "কপি করে নতুন লিস্ট",
                                icon = Icons.Default.ContentCopy,
                                onClick = {
                                    menuExpanded = false
                                    onDuplicate()
                                }
                            )
                            AppMenuItem(
                                text = "শেয়ার",
                                icon = Icons.Default.Share,
                                onClick = {
                                    menuExpanded = false
                                    onShare()
                                }
                            )
                            AppMenuItem(
                                text = "মুছুন",
                                icon = Icons.Default.Delete,
                                isDanger = true,
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = row2Text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (itemCount > 0) {
                Text(
                    text = previewItems,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
