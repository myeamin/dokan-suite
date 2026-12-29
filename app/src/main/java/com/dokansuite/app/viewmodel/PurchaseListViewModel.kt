package com.dokansuite.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.ItemTotalCalculator
import com.dokansuite.app.data.DokanDatabase
import com.dokansuite.app.data.ProductEntity
import com.dokansuite.app.data.PurchaseListEntity
import com.dokansuite.app.data.PurchaseListItemEntity
import com.dokansuite.app.data.PurchaseListWithItems
import com.dokansuite.app.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar

data class PurchaseCartItem(
    val productId: Long? = null,
    val productName: String,
    val unitPriceTaka: Long,
    val unitType: String,
    val quantity: Double,
    val itemTotalTaka: Long,
    val isPurchased: Boolean = false,
    val uiKey: String = productId?.let { "p_$it" } ?: "n_$productName"
)

class PurchaseListViewModel(application: Application) : AndroidViewModel(application) {
    private val productDao = DokanDatabase.getDatabase(application).productDao()
    private val purchaseListDao = DokanDatabase.getDatabase(application).purchaseListDao()
    private val settingsRepository = SettingsRepository(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val availableProducts: StateFlow<List<ProductEntity>> = _searchQuery
        .flatMapLatest { query ->
            productDao.getProducts(query)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cartItems = MutableStateFlow<List<PurchaseCartItem>>(emptyList())
    val cartItems: StateFlow<List<PurchaseCartItem>> = _cartItems.asStateFlow()

    val totalCost: StateFlow<Long> = cartItems.map { items ->
        items.sumOf { it.itemTotalTaka }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    private val _activeListId = MutableStateFlow<Long?>(null)
    val activeListId: StateFlow<Long?> = _activeListId.asStateFlow()

    private val _activeListName = MutableStateFlow<String?>(null)
    val activeListName: StateFlow<String?> = _activeListName.asStateFlow()

    private val _oldListsSearchQuery = MutableStateFlow("")
    val oldListsSearchQuery: StateFlow<String> = _oldListsSearchQuery.asStateFlow()

    val groupedOldPurchaseLists: StateFlow<List<Pair<String, List<PurchaseListWithItems>>>> = combine(
        purchaseListDao.getSavedPurchaseListsWithItems(),
        _oldListsSearchQuery
    ) { savedLists, query ->
        val filtered = if (query.isBlank()) {
            savedLists
        } else {
            savedLists.filter { item ->
                item.list.title.contains(query, ignoreCase = true) ||
                (item.list.name?.contains(query, ignoreCase = true) == true) ||
                item.items.any { it.productName.contains(query, ignoreCase = true) }
            }
        }

        val today = mutableListOf<PurchaseListWithItems>()
        val yesterday = mutableListOf<PurchaseListWithItems>()
        val earlier = mutableListOf<PurchaseListWithItems>()

        val calToday = Calendar.getInstance()
        val calYesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

        for (item in filtered) {
            val calItem = Calendar.getInstance().apply { timeInMillis = item.list.dateMillis }
            when {
                calItem.get(Calendar.YEAR) == calToday.get(Calendar.YEAR) &&
                calItem.get(Calendar.DAY_OF_YEAR) == calToday.get(Calendar.DAY_OF_YEAR) -> today.add(item)

                calItem.get(Calendar.YEAR) == calYesterday.get(Calendar.YEAR) &&
                calItem.get(Calendar.DAY_OF_YEAR) == calYesterday.get(Calendar.DAY_OF_YEAR) -> yesterday.add(item)

                else -> earlier.add(item)
            }
        }

        listOfNotNull(
            if (today.isNotEmpty()) "আজ" to today else null,
            if (yesterday.isNotEmpty()) "গতকাল" to yesterday else null,
            if (earlier.isNotEmpty()) "আগের" to earlier else null
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val saveMutex = Mutex()

    private val _activeListTitle = MutableStateFlow(BanglaUtils.formatDate(System.currentTimeMillis()))
    val activeListTitle: StateFlow<String> = _activeListTitle.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            if (!settingsRepository.totalsCorrectedFlow.first()) {
                purchaseListDao.correctAllSavedTotals()
                settingsRepository.setTotalsCorrected(true)
            }
            purchaseListDao.getSavedPurchaseListsWithItems().firstOrNull()?.firstOrNull()?.let { latestList ->
                loadSavedListWithItems(latestList)
            }
            _isInitialLoading.value = false
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setOldListsSearchQuery(query: String) {
        _oldListsSearchQuery.value = query
    }

    fun createNewListNamed(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                val currentItems = _cartItems.value
                val dateStr = BanglaUtils.formatDate(System.currentTimeMillis())

                if (currentItems.isEmpty() && _activeListId.value != null) {
                    val listId = _activeListId.value!!
                    val existing = purchaseListDao.getAllPurchaseLists().find { it.id == listId }
                    if (existing != null) {
                        val updated = existing.copy(name = name)
                        purchaseListDao.insertPurchaseList(updated)
                        _activeListName.value = name
                        return@withLock
                    }
                }

                if (currentItems.isNotEmpty()) {
                    saveCurrentListInternal()
                }

                val newListEntity = PurchaseListEntity(
                    id = 0L,
                    title = dateStr,
                    dateMillis = System.currentTimeMillis(),
                    totalCostTaka = 0L,
                    name = name
                )
                val newId = purchaseListDao.savePurchaseListWithItems(newListEntity, emptyList())
                _activeListId.value = newId
                _activeListName.value = name
                _activeListTitle.value = dateStr
                _cartItems.value = emptyList()
            }
        }
    }

    fun renameActiveList(newName: String) {
        val currentId = _activeListId.value
        if (currentId != null) {
            renameList(currentId, newName)
        } else {
            _activeListName.value = newName.ifBlank { null }
        }
    }

    fun loadList(listWithItems: PurchaseListWithItems) {
        loadSavedListWithItems(listWithItems)
    }

    fun renameList(listId: Long, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                val existing = purchaseListDao.getAllPurchaseLists().find { it.id == listId }
                if (existing != null) {
                    val updated = existing.copy(name = newName.ifBlank { null })
                    purchaseListDao.insertPurchaseList(updated)
                    if (_activeListId.value == listId) {
                        _activeListName.value = updated.name
                    }
                }
            }
        }
    }

    fun duplicateList(listWithItems: PurchaseListWithItems) {
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                val orig = listWithItems.list
                val newTitle = "${orig.name ?: orig.title} (কপি)"
                val newListEntity = PurchaseListEntity(
                    id = 0L,
                    title = BanglaUtils.formatDate(System.currentTimeMillis()),
                    dateMillis = System.currentTimeMillis(),
                    totalCostTaka = orig.totalCostTaka,
                    name = newTitle
                )
                val newItemEntities = listWithItems.items.map {
                    PurchaseListItemEntity(
                        id = 0L,
                        listId = 0L,
                        productId = it.productId,
                        productName = it.productName,
                        unitPriceTaka = it.unitPriceTaka,
                        unitType = it.unitType,
                        quantity = it.quantity,
                        itemTotalTaka = it.itemTotalTaka,
                        isPurchased = it.isPurchased
                    )
                }
                val newId = purchaseListDao.savePurchaseListWithItems(newListEntity, newItemEntities)
                val newlySaved = purchaseListDao.getSavedPurchaseListsWithItems().firstOrNull()?.find { it.list.id == newId }
                if (newlySaved != null) {
                    loadSavedListWithItems(newlySaved)
                }
            }
        }
    }

    fun deleteList(listId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                purchaseListDao.deleteItemsForList(listId)
                purchaseListDao.deletePurchaseList(listId)
            }
        }
    }

    fun addProductToCart(product: ProductEntity, quantity: Double = 1.0) {
        val current = _cartItems.value.toMutableList()
        val existingIndex = current.indexOfFirst { it.productId == product.id }
        val itemTotal = ItemTotalCalculator.calculateItemTotal(product.unitPriceTaka, quantity, product.unitType)
        if (existingIndex != -1) {
            val existing = current.removeAt(existingIndex)
            val newQty = existing.quantity + quantity
            val newTotal = ItemTotalCalculator.calculateItemTotal(product.unitPriceTaka, newQty, product.unitType)
            val updated = existing.copy(quantity = newQty, itemTotalTaka = newTotal, isPurchased = false)
            current.add(0, updated)
        } else {
            val newItem = PurchaseCartItem(
                productId = product.id,
                productName = product.name,
                unitPriceTaka = product.unitPriceTaka,
                unitType = product.unitType,
                quantity = quantity,
                itemTotalTaka = itemTotal,
                isPurchased = false,
                uiKey = "p_${product.id}"
            )
            current.add(0, newItem)
        }
        _cartItems.value = current
        saveCurrentList()
    }

    fun toggleItemPurchased(item: PurchaseCartItem) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.uiKey == item.uiKey }
        if (index != -1) {
            val existing = current[index]
            current[index] = existing.copy(isPurchased = !existing.isPurchased)
            _cartItems.value = current
            saveCurrentList()
        }
    }

    fun removeItem(item: PurchaseCartItem) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.uiKey == item.uiKey }
        if (index != -1) {
            current.removeAt(index)
            _cartItems.value = current
            saveCurrentList()
        }
    }

    fun restoreItem(item: PurchaseCartItem) {
        val current = _cartItems.value.toMutableList()
        if (current.none { it.uiKey == item.uiKey }) {
            current.add(0, item)
            _cartItems.value = current
            saveCurrentList()
        }
    }

    fun updateCartItemDetails(item: PurchaseCartItem, newQuantity: Double, newUnitPrice: Long) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.uiKey == item.uiKey }
        if (index != -1) {
            val itemTotal = ItemTotalCalculator.calculateItemTotal(newUnitPrice, newQuantity, item.unitType)
            current[index] = item.copy(
                quantity = newQuantity,
                unitPriceTaka = newUnitPrice,
                itemTotalTaka = itemTotal
            )
            _cartItems.value = current
            saveCurrentList()
        }
    }

    fun clearAllItems() {
        val currentListId = _activeListId.value
        _cartItems.value = emptyList()
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                if (currentListId != null) {
                    val existing = purchaseListDao.getAllPurchaseLists().find { it.id == currentListId }
                    if (existing != null) {
                        purchaseListDao.savePurchaseListWithItems(existing, emptyList())
                    }
                }
            }
        }
    }

    fun restoreListAndItems(listId: Long?, title: String, name: String?, items: List<PurchaseCartItem>) {
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                _activeListTitle.value = title
                _activeListName.value = name
                _cartItems.value = items
                if (items.isNotEmpty() || !name.isNullOrEmpty()) {
                    val total = items.sumOf { it.itemTotalTaka }
                    val listEntity = PurchaseListEntity(
                        id = listId ?: 0L,
                        title = title,
                        dateMillis = System.currentTimeMillis(),
                        totalCostTaka = total,
                        name = name
                    )
                    val itemEntities = items.map { item ->
                        PurchaseListItemEntity(
                            listId = listId ?: 0L,
                            productId = item.productId,
                            productName = item.productName,
                            unitPriceTaka = item.unitPriceTaka,
                            unitType = item.unitType,
                            quantity = item.quantity,
                            itemTotalTaka = item.itemTotalTaka,
                            isPurchased = item.isPurchased
                        )
                    }
                    val newId = purchaseListDao.savePurchaseListWithItems(listEntity, itemEntities)
                    _activeListId.value = newId
                }
            }
        }
    }

    private fun saveCurrentList() {
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                saveCurrentListInternal()
            }
        }
    }

    private suspend fun saveCurrentListInternal() {
        val items = _cartItems.value
        val listIdToUse = _activeListId.value ?: 0L
        val activeName = _activeListName.value

        if (items.isEmpty() && activeName == null && listIdToUse == 0L) return

        val total = items.sumOf { it.itemTotalTaka }
        val listEntity = PurchaseListEntity(
            id = listIdToUse,
            title = _activeListTitle.value,
            dateMillis = System.currentTimeMillis(),
            totalCostTaka = total,
            name = activeName
        )
        val itemEntities = items.map { item ->
            PurchaseListItemEntity(
                listId = listIdToUse,
                productId = item.productId,
                productName = item.productName,
                unitPriceTaka = item.unitPriceTaka,
                unitType = item.unitType,
                quantity = item.quantity,
                itemTotalTaka = item.itemTotalTaka,
                isPurchased = item.isPurchased
            )
        }
        val newId = purchaseListDao.savePurchaseListWithItems(listEntity, itemEntities)
        _activeListId.value = newId
    }

    private fun loadSavedListWithItems(savedListWithItems: PurchaseListWithItems) {
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                _activeListId.value = savedListWithItems.list.id
                _activeListName.value = savedListWithItems.list.name
                _activeListTitle.value = savedListWithItems.list.title
                _cartItems.value = savedListWithItems.items.map {
                    PurchaseCartItem(
                        productId = it.productId,
                        productName = it.productName,
                        unitPriceTaka = it.unitPriceTaka,
                        unitType = it.unitType,
                        quantity = it.quantity,
                        itemTotalTaka = it.itemTotalTaka,
                        isPurchased = it.isPurchased,
                        uiKey = it.productId?.let { id -> "p_$id" } ?: "db_${it.id}"
                    )
                }
            }
        }
    }

    fun generateShareText(): String {
        val items = _cartItems.value
        val sb = StringBuilder()
        val displayName = _activeListName.value ?: _activeListTitle.value
        sb.append("🛒 বাজার তালিকা ($displayName)\n\n")
        for ((idx, item) in items.withIndex()) {
            val qtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else item.quantity.toString()
            val status = if (item.isPurchased) " [✓ কেনা হয়েছে]" else ""
            sb.append("${BanglaUtils.toBanglaNumber((idx + 1).toLong())}. ${item.productName} - $qtyStr ${item.unitType} = ${BanglaUtils.formatTaka(item.itemTotalTaka)}$status\n")
        }
        sb.append("\nসম্ভাব্য মোট খরচ: ${BanglaUtils.formatTaka(totalCost.value)}")
        return sb.toString()
    }
}
