package com.dokansuite.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dokansuite.app.data.DokanDatabase
import com.dokansuite.app.data.ProductDao
import com.dokansuite.app.data.ProductEntity
import com.dokansuite.app.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class ProductSortOrder {
    NAME, PRICE, RECENT
}

class ProductViewModel(application: Application) : AndroidViewModel(application) {
    private val productDao: ProductDao = DokanDatabase.getDatabase(application).productDao()
    private val settingsRepository = SettingsRepository(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(ProductSortOrder.NAME)
    val sortOrder: StateFlow<ProductSortOrder> = _sortOrder.asStateFlow()

    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<ProductEntity>> = combine(_searchQuery, _sortOrder) { query, sort ->
        Pair(query, sort)
    }
        .flatMapLatest { (query, sort) ->
            productDao.getProducts(query).map { list ->
                when (sort) {
                    ProductSortOrder.NAME -> list.sortedBy { it.name }
                    ProductSortOrder.PRICE -> list.sortedBy { it.unitPriceTaka }
                    ProductSortOrder.RECENT -> list.sortedByDescending { it.id }
                }
            }
        }
        .onEach { _isInitialLoading.value = false }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val productCount: StateFlow<Int> = productDao.getProductCount()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allUnits: StateFlow<List<String>> = settingsRepository.allUnitsFlow
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.DEFAULT_UNITS)

    fun addCustomUnit(unitName: String, onAdded: (String) -> Unit = {}) {
        val trimmed = unitName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            settingsRepository.addCustomUnit(trimmed)
            onAdded(trimmed)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: ProductSortOrder) {
        _sortOrder.value = order
    }

    fun saveProduct(id: Long = 0L, name: String, unitPriceTaka: Long, stockQuantity: Double, unitType: String, onComplete: () -> Unit) {
        if (name.isBlank() || unitPriceTaka < 0) return
        viewModelScope.launch(Dispatchers.IO) {
            val product = ProductEntity(
                id = id,
                name = name.trim(),
                unitPriceTaka = unitPriceTaka,
                stockQuantity = stockQuantity,
                unitType = unitType
            )
            if (id == 0L) {
                productDao.insertProduct(product)
            } else {
                productDao.updateProduct(product)
            }
            onComplete()
        }
    }

    fun deleteProduct(product: ProductEntity, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            productDao.deleteProduct(product)
            onComplete()
        }
    }
}
