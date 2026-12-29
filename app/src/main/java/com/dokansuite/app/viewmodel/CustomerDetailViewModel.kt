package com.dokansuite.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dokansuite.app.data.CustomerEntity
import com.dokansuite.app.data.DokanDatabase
import com.dokansuite.app.data.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CustomerDetailViewModel(application: Application, val customerId: Long) : AndroidViewModel(application) {
    private val customerDao = DokanDatabase.getDatabase(application).customerDao()
    private val transactionDao = DokanDatabase.getDatabase(application).transactionDao()

    private val _customer = MutableStateFlow<CustomerEntity?>(null)
    val customer: StateFlow<CustomerEntity?> = _customer.asStateFlow()

    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    val transactions: StateFlow<List<TransactionEntity>> = transactionDao.getTransactionsForCustomer(customerId)
        .onEach { _isInitialLoading.value = false }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val netBalance: StateFlow<Long> = transactions.map { list ->
        var due = 0L
        var payment = 0L
        for (tx in list) {
            if (tx.type == "DUE") due += tx.amountTaka
            else if (tx.type == "PAYMENT") payment += tx.amountTaka
        }
        due - payment
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    init {
        loadCustomer()
    }

    private fun loadCustomer() {
        viewModelScope.launch(Dispatchers.IO) {
            _customer.value = customerDao.getCustomerById(customerId)
        }
    }

    fun addTransaction(type: String, amountTaka: Long, dateMillis: Long, note: String?, hasTime: Boolean = true, onComplete: () -> Unit) {
        if (amountTaka <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            transactionDao.insertTransaction(
                TransactionEntity(
                    customerId = customerId,
                    type = type,
                    amountTaka = amountTaka,
                    dateMillis = dateMillis,
                    note = note?.ifBlank { null },
                    hasTime = hasTime
                )
            )
            viewModelScope.launch(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun updateTransaction(transaction: TransactionEntity, onComplete: () -> Unit = {}) {
        if (transaction.amountTaka <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            transactionDao.insertTransaction(transaction)
            viewModelScope.launch(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun deleteTransaction(transaction: TransactionEntity, onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            transactionDao.deleteTransaction(transaction)
            viewModelScope.launch(Dispatchers.Main) {
                onComplete()
            }
        }
    }
}
