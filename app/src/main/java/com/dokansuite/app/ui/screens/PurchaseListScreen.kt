package com.dokansuite.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.ItemTotalCalculator
import com.dokansuite.app.data.ProductEntity
import com.dokansuite.app.ui.components.*
import com.dokansuite.app.viewmodel.PurchaseCartItem
import com.dokansuite.app.viewmodel.PurchaseListViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseListScreen(
    viewModel: PurchaseListViewModel,
    onOpenOldLists: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val availableProducts by viewModel.availableProducts.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val totalCost by viewModel.totalCost.collectAsStateWithLifecycle()
    val activeListTitle by viewModel.activeListTitle.collectAsStateWithLifecycle()
    val activeListName by viewModel.activeListName.collectAsStateWithLifecycle()
    val isInitialLoading by viewModel.isInitialLoading.collectAsStateWithLifecycle()

    var showClearAllDialog by remember { mutableStateOf(false) }
    var showNewListDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PurchaseCartItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current
    val isKeyboardOpen = WindowInsets.ime.getBottom(density) > 0

    val headerTitle = activeListName ?: "নতুন বাজার লিস্ট"

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column(
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .clickable { showRenameDialog = true },
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = headerTitle, style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Rename",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                            )
                        }
                        Text(
                            text = activeListTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenOldLists) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = "পুরনো লিস্ট",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    TextButton(
                        onClick = { showNewListDialog = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(text = "নতুন", style = MaterialTheme.typography.titleSmall)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                windowInsets = WindowInsets.statusBars
            )
        },
        bottomBar = {
            if (!isKeyboardOpen) {
                Surface(
                    tonalElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "সম্ভাব্য মোট খরচ:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = BanglaUtils.formatTaka(totalCost),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        AppPrimaryButton(
                            text = "শেয়ার করুন",
                            onClick = {
                                val shareText = viewModel.generateShareText()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
                            },
                            enabled = cartItems.isNotEmpty(),
                            icon = Icons.Default.Share
                        )
                    }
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
                    placeholder = "পণ্য খুঁজুন (যেমন: চাল, তেল, ডাল)...",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (searchQuery.isNotBlank() && availableProducts.isNotEmpty()) {
                    item(key = "search_top_spacer", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    items(
                        items = availableProducts,
                        key = { "search_${it.id}" },
                        contentType = { "search_product" }
                    ) { product ->
                        val isAlreadyAdded = cartItems.any { it.productId == product.id }
                        SearchResultCard(
                            product = product,
                            isAlreadyAdded = isAlreadyAdded,
                            onAdd = { qty ->
                                viewModel.addProductToCart(product, qty)
                                viewModel.setSearchQuery("")
                            }
                        )
                    }
                    item(key = "search_divider", contentType = "divider") {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                }

                item(key = "cart_header", contentType = "header") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "বাজারের তালিকা (${BanglaUtils.toBanglaNumber(cartItems.size.toLong())}টি পণ্য)",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (cartItems.isNotEmpty()) {
                            AppTextButton(
                                text = "সব মুছুন",
                                onClick = { showClearAllDialog = true },
                                icon = Icons.Default.DeleteSweep,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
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
                } else if (cartItems.isEmpty()) {
                    item(key = "empty_state", contentType = "empty") {
                        AppEmptyState(
                            message = "বাজার লিস্টে কোনো পণ্য নেই। ওপর থেকে পণ্য খুঁজুন বা যোগ করুন।",
                            icon = Icons.Default.ShoppingCart
                        )
                    }
                } else {
                    items(
                        items = cartItems,
                        key = { it.uiKey },
                        contentType = { "cart_item" }
                    ) { item ->
                        CartItemCard(
                            item = item,
                            onTogglePurchased = { viewModel.toggleItemPurchased(item) },
                            onEdit = { editingItem = item },
                            onRemove = {
                                val removedItem = item
                                viewModel.removeItem(item)
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "'${item.productName}' তালিকা থেকে মুছে ফেলা হয়েছে",
                                        actionLabel = "পূর্বাবস্থায় ফেরান",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.restoreItem(removedItem)
                                    }
                                }
                            }
                        )
                    }
                }

                item(key = "bottom_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }

    if (showNewListDialog) {
        NewListDialog(
            onDismiss = { showNewListDialog = false },
            onCreate = { newName ->
                viewModel.createNewListNamed(newName)
                showNewListDialog = false
            }
        )
    }

    if (showRenameDialog) {
        var renameInput by remember { mutableStateOf(TextFieldValue(headerTitle, selection = TextRange(headerTitle.length))) }
        val focusRequester = remember { FocusRequester() }
        rememberAutoShowKeyboard(focusRequester)
        AppDialog(
            onDismissRequest = { showRenameDialog = false },
            title = "লিস্টের নাম পরিবর্তন করুন",
            confirmText = "সেভ করুন",
            dismissText = "বাতিল",
            onConfirm = {
                viewModel.renameActiveList(renameInput.text)
                showRenameDialog = false
            }
        ) {
            AppTextFieldValue(
                value = renameInput,
                onValueChange = { renameInput = it },
                label = "নাম",
                singleLine = true,
                modifier = Modifier.focusRequester(focusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        viewModel.renameActiveList(renameInput.text)
                        showRenameDialog = false
                    }
                )
            )
        }
    }

    editingItem?.let { item ->
        EditItemDialog(
            item = item,
            onDismiss = { editingItem = null },
            onSave = { newQty, newPrice ->
                viewModel.updateCartItemDetails(item, newQty, newPrice)
                editingItem = null
            }
        )
    }

    if (showClearAllDialog) {
        AppConfirmDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = "বাজারের তালিকা খালি করবেন?",
            message = "আপনার বাজার তালিকার সকল পণ্য মুছে ফেলা হবে। আপনি কি নিশ্চিত?",
            confirmText = "সব মুছে ফেলুন",
            dismissText = "বাতিল",
            isDanger = true,
            onConfirm = {
                val oldItems = cartItems
                val oldTitle = activeListTitle
                val oldName = activeListName
                viewModel.clearAllItems()
                showClearAllDialog = false
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = "বাজার তালিকা মুছে ফেলা হয়েছে",
                        actionLabel = "পূর্বাবস্থায় ফেরান",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restoreListAndItems(null, oldTitle, oldName, oldItems)
                    }
                }
            }
        )
    }
}

@Composable
fun NewListDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var nameInput by remember { mutableStateOf(TextFieldValue("")) }
    var isError by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    rememberAutoShowKeyboard(focusRequester)

    val submit = {
        val trimmed = nameInput.text.trim()
        if (trimmed.isEmpty()) {
            isError = true
        } else {
            onCreate(trimmed)
        }
    }

    AppDialog(
        onDismissRequest = onDismiss,
        title = "নতুন লিস্টের নাম",
        confirmText = "তৈরি করুন",
        dismissText = "বাতিল",
        onConfirm = submit
    ) {
        AppTextFieldValue(
            value = nameInput,
            onValueChange = {
                nameInput = it
                if (it.text.isNotBlank()) isError = false
            },
            placeholder = "যেমন: সাপ্তাহিক বাজার",
            isError = isError,
            errorMessage = if (isError) "লিস্টের নাম লিখুন" else null,
            singleLine = true,
            modifier = Modifier.focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { submit() }
            )
        )
    }
}

@Composable
fun SearchResultCard(
    product: ProductEntity,
    isAlreadyAdded: Boolean,
    onAdd: (Double) -> Unit
) {
    var qtyInput by remember { mutableStateOf("1") }
    val qty = remember(qtyInput) {
        BanglaUtils.parseInputDouble(qtyInput).let { if (it <= 0) 1.0 else it }
    }
    val itemTotal = remember(product.unitPriceTaka, qty, product.unitType) {
        ItemTotalCalculator.calculateItemTotal(product.unitPriceTaka, qty, product.unitType)
    }
    val formattedUnitPrice = remember(product.unitPriceTaka) {
        BanglaUtils.formatTaka(product.unitPriceTaka)
    }
    val formattedItemTotal = remember(itemTotal) {
        BanglaUtils.formatTaka(itemTotal)
    }
    val priceUnit = remember(product.unitType) {
        when (product.unitType.trim()) {
            "গ্রাম" -> "কেজি"
            "মিলি" -> "লিটার"
            else -> product.unitType
        }
    }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$formattedUnitPrice / $priceUnit",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            onAdd(qty)
                        }
                    ),
                    singleLine = true,
                    modifier = Modifier.width(90.dp)
                )
                Text(
                    text = product.unitType,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "মোট $formattedItemTotal",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (isAlreadyAdded) {
                Button(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onAdd(qty)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(text = "লিস্টে আছে", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onAdd(qty)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "যোগ করুন", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CartItemCard(
    item: PurchaseCartItem,
    onTogglePurchased: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    val formattedTotal = remember(item.itemTotalTaka) {
        BanglaUtils.formatTaka(item.itemTotalTaka)
    }
    val formattedUnitPrice = remember(item.unitPriceTaka) {
        BanglaUtils.formatTaka(item.unitPriceTaka)
    }
    val banglaQtyStr = remember(item.quantity) {
        BanglaUtils.toBanglaNumber(item.quantity.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() })
    }
    val priceUnit = remember(item.unitType) {
        when (item.unitType.trim()) {
            "গ্রাম" -> "কেজি"
            "মিলি" -> "লিটার"
            else -> item.unitType
        }
    }

    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = AppCardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (item.isPurchased) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (item.isPurchased) 0.dp else 1.dp),
        border = if (item.isPurchased) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Checkbox(
                    checked = item.isPurchased,
                    onCheckedChange = { onTogglePurchased() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        uncheckedColor = MaterialTheme.colorScheme.outline
                    )
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.productName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (item.isPurchased) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (item.isPurchased) TextDecoration.LineThrough else TextDecoration.None
                    )
                    Text(
                        text = "$banglaQtyStr ${item.unitType} × $formattedUnitPrice / $priceUnit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.None
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = formattedTotal,
                    color = if (item.isPurchased) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = TextDecoration.None
                )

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
                                onRemove()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditItemDialog(
    item: PurchaseCartItem,
    onDismiss: () -> Unit,
    onSave: (Double, Long) -> Unit
) {
    val initialQtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else item.quantity.toString()
    val initialPriceStr = item.unitPriceTaka.toString()

    var qtyInput by remember { mutableStateOf(TextFieldValue(initialQtyStr, selection = TextRange(initialQtyStr.length))) }
    var priceInput by remember { mutableStateOf(TextFieldValue(initialPriceStr, selection = TextRange(initialPriceStr.length))) }

    var qtyError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }

    val focusRequester = remember { FocusRequester() }
    rememberAutoShowKeyboard(focusRequester)

    val liveQty = BanglaUtils.parseInputDouble(qtyInput.text)
    val livePrice = BanglaUtils.parseInputNumber(priceInput.text)
    val calculatedTotal = ItemTotalCalculator.calculateItemTotal(livePrice, liveQty, item.unitType)
    val formattedLiveTotal = BanglaUtils.formatTaka(calculatedTotal)

    val validateAndSave = {
        val q = BanglaUtils.parseInputDouble(qtyInput.text)
        val pText = priceInput.text
        val p = BanglaUtils.parseInputNumber(pText)

        var hasError = false
        if (qtyInput.text.isBlank() || q <= 0.0) {
            qtyError = "সঠিক পরিমাণ লিখুন"
            hasError = true
        } else {
            qtyError = null
        }

        if (pText.isBlank() || p < 0) {
            priceError = "সঠিক মূল্য লিখুন"
            hasError = true
        } else {
            priceError = null
        }

        if (!hasError) {
            onSave(q, p)
        }
    }

    AppDialog(
        onDismissRequest = onDismiss,
        title = "সংশোধন করুন",
        subtitle = item.productName,
        confirmText = "সেভ করুন",
        dismissText = "বাতিল",
        onConfirm = validateAndSave
    ) {
        AppTextFieldValue(
            value = qtyInput,
            onValueChange = {
                qtyInput = it
                if (qtyError != null) qtyError = null
            },
            label = "পরিমাণ (${item.unitType})",
            isError = qtyError != null,
            errorMessage = qtyError,
            singleLine = true,
            modifier = Modifier.focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            )
        )

        AppTextFieldValue(
            value = priceInput,
            onValueChange = {
                priceInput = it
                if (priceError != null) priceError = null
            },
            label = "একক মূল্য (৳)",
            isError = priceError != null,
            errorMessage = priceError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { validateAndSave() }
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "মোট: $formattedLiveTotal",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
