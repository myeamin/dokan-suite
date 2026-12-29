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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.ProductEntity
import com.dokansuite.app.data.SettingsRepository
import com.dokansuite.app.ui.components.*
import com.dokansuite.app.ui.theme.appTextFieldColors
import com.dokansuite.app.viewmodel.ProductSortOrder
import com.dokansuite.app.viewmodel.ProductViewModel

@Composable
fun ProductListScreen(
    viewModel: ProductViewModel
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val productCount by viewModel.productCount.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val allUnits by viewModel.allUnits.collectAsStateWithLifecycle()
    val isInitialLoading by viewModel.isInitialLoading.collectAsStateWithLifecycle()

    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf<ProductEntity?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val isScrolled = listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20

    Scaffold(
        topBar = {
            AppTopBar(
                title = "পণ্য তালিকা",
                subtitle = "মোট ${BanglaUtils.toBanglaNumber(productCount.toLong())}টি পণ্য",
                actions = {
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.Sort,
                                contentDescription = "সর্ট",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "নাম",
                                        fontWeight = if (sortOrder == ProductSortOrder.NAME) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    viewModel.setSortOrder(ProductSortOrder.NAME)
                                    sortMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "দাম",
                                        fontWeight = if (sortOrder == ProductSortOrder.PRICE) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    viewModel.setSortOrder(ProductSortOrder.PRICE)
                                    sortMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "সাম্প্রতিক",
                                        fontWeight = if (sortOrder == ProductSortOrder.RECENT) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    viewModel.setSortOrder(ProductSortOrder.RECENT)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (isScrolled) {
                FloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showAddEditDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "নতুন পণ্য")
                }
            } else {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showAddEditDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = AppButtonShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(AppIconSize))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "নতুন পণ্য", style = MaterialTheme.typography.titleMedium)
                }
            }
        },
        contentWindowInsets = WindowInsets(0)
    ) { paddingVals ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingVals)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppSearchField(
                    query = searchQuery,
                    onQueryChange = { viewModel.setSearchQuery(it) },
                    placeholder = "পণ্যের নাম লিখে খুঁজুন...",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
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
                } else if (products.isEmpty()) {
                    item(key = "empty_state", contentType = "empty") {
                        AppEmptyState(
                            message = "কোনো পণ্য পাওয়া যায়নি",
                            icon = Icons.Default.Inventory2
                        )
                    }
                } else {
                    items(
                        items = products,
                        key = { it.id },
                        contentType = { "product" }
                    ) { product ->
                        ProductRow(
                            product = product,
                            onClick = {
                                editingProduct = product
                                showAddEditDialog = true
                            },
                            onEdit = {
                                editingProduct = product
                                showAddEditDialog = true
                            },
                            onDelete = {
                                showDeleteConfirmDialog = product
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        AddEditProductDialog(
            product = editingProduct,
            availableUnits = allUnits,
            onDismiss = { showAddEditDialog = false },
            onAddCustomUnit = { customUnit ->
                viewModel.addCustomUnit(customUnit)
            },
            onSave = { name, price, unit ->
                viewModel.saveProduct(
                    id = editingProduct?.id ?: 0L,
                    name = name,
                    unitPriceTaka = price,
                    stockQuantity = editingProduct?.stockQuantity ?: 0.0,
                    unitType = unit
                ) {
                    showAddEditDialog = false
                }
            }
        )
    }

    showDeleteConfirmDialog?.let { prod ->
        AppConfirmDialog(
            onDismissRequest = { showDeleteConfirmDialog = null },
            title = "পণ্য মুছে ফেলুন?",
            message = "আপনি কি নিশ্চিতভাবে '${prod.name}' পণ্যটি তালিকা থেকে মুছে ফেলতে চান?",
            confirmText = "মুছে ফেলুন",
            dismissText = "বাতিল",
            onConfirm = {
                viewModel.deleteProduct(prod)
                showDeleteConfirmDialog = null
            }
        )
    }
}

@Composable
fun ProductRow(
    product: ProductEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val formattedPrice = remember(product.unitPriceTaka) {
        BanglaUtils.formatTaka(product.unitPriceTaka)
    }

    var menuExpanded by remember { mutableStateOf(false) }

    AppCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = formattedPrice,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = " / ${product.unitType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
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
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        AppMenuItem(
                            text = "সংশোধন",
                            icon = Icons.Default.Edit,
                            onClick = {
                                menuExpanded = false
                                onEdit()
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductDialog(
    product: ProductEntity?,
    availableUnits: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onAddCustomUnit: (String) -> Unit = {},
    onSave: (String, Long, String) -> Unit
) {
    val initialName = product?.name ?: ""
    val initialPrice = product?.unitPriceTaka?.toString() ?: ""

    var nameInput by remember { mutableStateOf(TextFieldValue(initialName, selection = TextRange(initialName.length))) }
    var priceInput by remember { mutableStateOf(TextFieldValue(initialPrice, selection = TextRange(initialPrice.length))) }
    var selectedUnit by remember { mutableStateOf(product?.unitType ?: availableUnits.firstOrNull() ?: "কেজি") }

    val units = availableUnits.ifEmpty { SettingsRepository.DEFAULT_UNITS }
    var unitExpanded by remember { mutableStateOf(false) }

    var showAddCustomUnitDialog by remember { mutableStateOf(false) }
    var isError by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    rememberAutoShowKeyboard(focusRequester)

    AppDialog(
        onDismissRequest = onDismiss,
        title = if (product == null) "নতুন পণ্য যোগ করুন" else "পণ্য এডিট করুন",
        confirmText = "সেভ করুন",
        dismissText = "বাতিল",
        onConfirm = {
            val price = BanglaUtils.parseInputNumber(priceInput.text)
            if (nameInput.text.isBlank() || price < 0) {
                isError = true
            } else {
                onSave(nameInput.text.trim(), price, selectedUnit)
            }
        }
    ) {
        AppTextFieldValue(
            value = nameInput,
            onValueChange = {
                nameInput = it
                if (it.text.isNotBlank()) isError = false
            },
            label = "পণ্যের নাম",
            placeholder = "যেমন: মিনিকেট চাল",
            singleLine = true,
            isError = isError,
            errorMessage = if (isError && nameInput.text.isBlank()) "দয়া করে পণ্যের নাম লিখুন" else null,
            modifier = Modifier.focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppTextFieldValue(
                value = priceInput,
                onValueChange = { priceInput = it },
                label = "দাম (৳)",
                placeholder = "75",
                singleLine = true,
                isError = isError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        val price = BanglaUtils.parseInputNumber(priceInput.text)
                        if (nameInput.text.isBlank() || price < 0) {
                            isError = true
                        } else {
                            onSave(nameInput.text.trim(), price, selectedUnit)
                        }
                    }
                ),
                modifier = Modifier.weight(1f)
            )

            ExposedDropdownMenuBox(
                expanded = unitExpanded,
                onExpandedChange = { unitExpanded = !unitExpanded },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = selectedUnit,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("একক (Unit)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                    shape = AppInputShape,
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    colors = appTextFieldColors()
                )
                ExposedDropdownMenu(
                    expanded = unitExpanded,
                    onDismissRequest = { unitExpanded = false }
                ) {
                    units.forEach { unit ->
                        DropdownMenuItem(
                            text = { Text(unit, style = MaterialTheme.typography.bodyMedium) },
                            onClick = {
                                selectedUnit = unit
                                unitExpanded = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "+ নতুন একক",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        },
                        onClick = {
                            unitExpanded = false
                            showAddCustomUnitDialog = true
                        }
                    )
                }
            }
        }
    }

    if (showAddCustomUnitDialog) {
        AddCustomUnitDialog(
            onDismiss = { showAddCustomUnitDialog = false },
            onAddUnit = { customUnit ->
                onAddCustomUnit(customUnit)
                selectedUnit = customUnit
                showAddCustomUnitDialog = false
            }
        )
    }
}

@Composable
fun AddCustomUnitDialog(
    onDismiss: () -> Unit,
    onAddUnit: (String) -> Unit
) {
    var unitNameInput by remember { mutableStateOf(TextFieldValue("")) }
    var isError by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    rememberAutoShowKeyboard(focusRequester)

    AppDialog(
        onDismissRequest = onDismiss,
        title = "নতুন একক যোগ করুন",
        subtitle = "এককের নাম (যেমন: কার্টন, বক্স, হালি)",
        confirmText = "যোগ করুন",
        dismissText = "বাতিল",
        onConfirm = {
            if (unitNameInput.text.isBlank()) {
                isError = true
            } else {
                onAddUnit(unitNameInput.text.trim())
            }
        }
    ) {
        AppTextFieldValue(
            value = unitNameInput,
            onValueChange = {
                unitNameInput = it
                if (it.text.isNotBlank()) isError = false
            },
            placeholder = "কার্টন",
            singleLine = true,
            isError = isError,
            errorMessage = if (isError) "এককের নাম লিখুন" else null,
            modifier = Modifier.focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (unitNameInput.text.isNotBlank()) {
                        onAddUnit(unitNameInput.text.trim())
                    } else {
                        isError = true
                    }
                }
            )
        )
    }
}
