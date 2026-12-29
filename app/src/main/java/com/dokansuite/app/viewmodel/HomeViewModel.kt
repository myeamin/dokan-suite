package com.dokansuite.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dokansuite.app.data.BalanceCalculator
import com.dokansuite.app.data.CustomerDao
import com.dokansuite.app.data.CustomerEntity
import com.dokansuite.app.data.CustomerSummary
import com.dokansuite.app.data.CustomerWithBalance
import com.dokansuite.app.data.DokanDatabase
import com.dokansuite.app.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val customerDao: CustomerDao = DokanDatabase.getDatabase(application).customerDao()
    private val settingsRepository = SettingsRepository(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val customers: StateFlow<List<CustomerWithBalance>> = _searchQuery
        .flatMapLatest { query ->
            customerDao.getCustomersWithBalance(query)
        }
        .onEach { _isInitialLoading.value = false }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allCustomers: Flow<List<CustomerWithBalance>> = customerDao.getCustomersWithBalance("")

    val customerSummary: StateFlow<CustomerSummary> = allCustomers
        .map { list -> BalanceCalculator.calculateSummary(list) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomerSummary(0L, 0L))

    val totalReceivable: StateFlow<Long> = customerSummary
        .map { it.totalReceivable }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val totalPayable: StateFlow<Long> = customerSummary
        .map { it.totalPayable }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val customerCount: StateFlow<Int> = customerDao.getCustomerCount()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val storeName: StateFlow<String> = settingsRepository.storeNameFlow
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "বিসমিল্লাহ স্টোর")

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addCustomer(name: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            customerDao.insertCustomer(CustomerEntity(name = name.trim()))
            onComplete()
        }
    }
}
