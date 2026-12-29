package com.dokansuite.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.data.BackupRepository
import com.dokansuite.app.data.DatabaseSeeder
import com.dokansuite.app.data.DokanDatabase
import com.dokansuite.app.data.DokanKhataBackup
import com.dokansuite.app.data.RecordCounts
import com.dokansuite.app.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ExportState {
    object Idle : ExportState
    object Loading : ExportState
    data class Success(val recordCounts: RecordCounts) : ExportState
    data class Error(val message: String) : ExportState
}

sealed interface ImportState {
    object Idle : ImportState
    object Validating : ImportState
    data class Confirmation(val backup: DokanKhataBackup) : ImportState
    object Importing : ImportState
    object Success : ImportState
    data class Error(val message: String) : ImportState
}

sealed interface DummyDataState {
    object Idle : DummyDataState
    object Generating : DummyDataState
    data class Success(val result: com.dokansuite.app.data.DummyGenerationResult) : DummyDataState
    data class Error(val message: String) : DummyDataState
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val database = DokanDatabase.getDatabase(application)
    private val backupRepository = BackupRepository(application, database, settingsRepository)

    val darkMode: StateFlow<Boolean> = settingsRepository.darkModeFlow
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val storeName: StateFlow<String> = settingsRepository.storeNameFlow
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "বিসমিল্লাহ স্টোর")

    val customUnits: StateFlow<List<String>> = settingsRepository.customUnitsFlow
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lastBackupTime: StateFlow<String> = settingsRepository.lastBackupTimeFlow
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    private val _hasDummyData = MutableStateFlow(false)
    val hasDummyData: StateFlow<Boolean> = _hasDummyData.asStateFlow()

    private val _dummyDataMessage = MutableStateFlow<String?>(null)
    val dummyDataMessage: StateFlow<String?> = _dummyDataMessage.asStateFlow()

    private val _unitError = MutableStateFlow<String?>(null)
    val unitError: StateFlow<String?> = _unitError.asStateFlow()

    private val _unitUsageCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val unitUsageCounts: StateFlow<Map<String, Int>> = _unitUsageCounts.asStateFlow()

    init {
        checkDummyDataState()
        refreshUnitUsageCounts()
    }

    fun refreshUnitUsageCounts() {
        viewModelScope.launch(Dispatchers.IO) {
            val map = mutableMapOf<String, Int>()
            val custom = settingsRepository.customUnitsFlow.first()
            val units = custom + SettingsRepository.DEFAULT_UNITS
            for (u in units) {
                val count = database.productDao().getProductsUsingUnit(u).size
                map[u] = count
            }
            _unitUsageCounts.value = map
        }
    }

    fun checkDummyDataState() {
        viewModelScope.launch(Dispatchers.IO) {
            val seeder = DatabaseSeeder(database)
            _hasDummyData.value = seeder.hasDummyData()
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDarkMode(enabled)
        }
    }

    fun setStoreName(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            settingsRepository.setStoreName(name.trim())
        }
    }

    fun addCustomUnit(unitName: String, onResult: (Boolean, String?) -> Unit) {
        val trimmed = unitName.trim()
        if (trimmed.isBlank()) {
            onResult(false, "এককের নাম খালি রাখা যাবে না")
            return
        }
        val currentCustom = customUnits.value
        if (SettingsRepository.DEFAULT_UNITS.contains(trimmed) || currentCustom.contains(trimmed)) {
            onResult(false, "এই এককটি ইতিমধ্যে রয়েছে")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            settingsRepository.addCustomUnit(trimmed)
            refreshUnitUsageCounts()
            onResult(true, null)
        }
    }

    fun removeCustomUnit(unitName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val products = database.productDao().getProductsUsingUnit(unitName)
            val listItems = database.purchaseListDao().getItemsUsingUnit(unitName)
            if (products.isNotEmpty() || listItems.isNotEmpty()) {
                val productNames = products.map { it.name }.distinct().joinToString(", ")
                val message = if (productNames.isNotBlank()) {
                    "এই এককটি মুছে ফেলা যাবে না কারণ এটি নিম্নলিখিত পণ্যগুলিতে ব্যবহৃত হচ্ছে:\n$productNames"
                } else {
                    "এই এককটি বর্তমানে বাজার লিস্টে ব্যবহৃত হচ্ছে, তাই এটি মুছে ফেলা যাবে না।"
                }
                _unitError.value = message
            } else {
                settingsRepository.removeCustomUnit(unitName)
                refreshUnitUsageCounts()
            }
        }
    }

    fun editCustomUnit(oldName: String, newName: String, onResult: (Boolean, String?) -> Unit) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) {
            onResult(false, "এককের নাম খালি রাখা যাবে না")
            return
        }
        val currentCustom = customUnits.value
        if (trimmed != oldName && (SettingsRepository.DEFAULT_UNITS.contains(trimmed) || currentCustom.contains(trimmed))) {
            onResult(false, "এই এককটি ইতিমধ্যে রয়েছে")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            database.withTransaction {
                val products = database.productDao().getProductsUsingUnit(oldName)
                for (p in products) {
                    database.productDao().updateProduct(p.copy(unitType = trimmed))
                }
                val listItems = database.purchaseListDao().getItemsUsingUnit(oldName)
                for (item in listItems) {
                    database.purchaseListDao().updatePurchaseListItem(item.copy(unitType = trimmed))
                }
                settingsRepository.renameCustomUnit(oldName, trimmed)
            }
            refreshUnitUsageCounts()
            onResult(true, null)
        }
    }

    fun dismissUnitError() {
        _unitError.value = null
    }

    fun exportData(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _exportState.value = ExportState.Loading
            val result = backupRepository.exportToFile(uri)
            result.fold(
                onSuccess = { counts ->
                    val timeStr = BanglaUtils.formatDateTime(System.currentTimeMillis())
                    settingsRepository.setLastBackupTime(timeStr)
                    _exportState.value = ExportState.Success(counts)
                },
                onFailure = { err ->
                    _exportState.value = ExportState.Error(err.message ?: "এক্সপোর্ট করতে সমস্যা হয়েছে।")
                }
            )
        }
    }

    fun prepareImport(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _importState.value = ImportState.Validating
            val result = backupRepository.readBackupFromUri(uri)
            result.fold(
                onSuccess = { backup ->
                    _importState.value = ImportState.Confirmation(backup)
                },
                onFailure = { err ->
                    _importState.value = ImportState.Error(err.message ?: "ফাইল পড়তে সমস্যা হয়েছে।")
                }
            )
        }
    }

    val pendingImportBackup: DokanKhataBackup?
        get() = (_importState.value as? ImportState.Confirmation)?.backup

    fun confirmImport() {
        val backup = pendingImportBackup ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _importState.value = ImportState.Importing
            val result = backupRepository.restoreBackup(backup)
            result.fold(
                onSuccess = {
                    checkDummyDataState()
                    _importState.value = ImportState.Success
                },
                onFailure = { err ->
                    _importState.value = ImportState.Error(err.message ?: "রিস্টোর করতে সমস্যা হয়েছে।")
                }
            )
        }
    }

    fun dismissExportState() {
        _exportState.value = ExportState.Idle
    }

    fun dismissImportState() {
        _importState.value = ImportState.Idle
    }

    private val _dummyDataState = MutableStateFlow<DummyDataState>(DummyDataState.Idle)
    val dummyDataState: StateFlow<DummyDataState> = _dummyDataState.asStateFlow()

    fun dismissDummyDataState() {
        _dummyDataState.value = DummyDataState.Idle
    }

    fun addDummyData() {
        viewModelScope.launch(Dispatchers.IO) {
            val seeder = DatabaseSeeder(database)
            if (!seeder.isDatabaseEmpty()) {
                _dummyDataState.value = DummyDataState.Error(
                    "ডাটাবেস সম্পূর্ণ খালি হলেই কেবল ৩ মাসের নমুনা ডেটা তৈরি করা সম্ভব। নতুন নমুনা ডেটা তৈরি করতে ডাটাবেস খালি রাখুন বা রিসেট করুন।"
                )
            } else {
                _dummyDataState.value = DummyDataState.Generating
                val result = seeder.populateDummyData()
                _hasDummyData.value = true
                _dummyDataState.value = DummyDataState.Success(result)
            }
        }
    }

    fun removeDummyData() {
        viewModelScope.launch(Dispatchers.IO) {
            val seeder = DatabaseSeeder(database)
            seeder.removeDummyData()
            _hasDummyData.value = false
            _dummyDataMessage.value = "সকল ডামি ডেটা সফলভাবে মুছে ফেলা হয়েছে। আপনার আসল ডেটা অপরিবর্তিত রয়েছে।"
        }
    }

    fun dismissDummyDataMessage() {
        _dummyDataMessage.value = null
    }
}
