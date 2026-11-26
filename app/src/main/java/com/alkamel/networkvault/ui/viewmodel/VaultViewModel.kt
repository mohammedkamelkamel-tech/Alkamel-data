package com.alkamel.networkvault.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alkamel.networkvault.AlkamelVaultApp
import com.alkamel.networkvault.data.local.entity.CredentialEntity
import com.alkamel.networkvault.data.local.entity.DeviceEntity
import com.alkamel.networkvault.data.local.entity.DeviceWithCredentials
import com.alkamel.networkvault.data.model.DeviceCategory
import com.alkamel.networkvault.data.model.VaultFilter
import com.alkamel.networkvault.util.BackupManager
import com.alkamel.networkvault.util.ChromeCsvParser
import com.alkamel.networkvault.util.ImportedDeviceGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AlkamelVaultApp
    private val repository = app.repository
    private val prefs = app.preferences

    private val dbReloadTrigger = MutableStateFlow(0)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(VaultFilter.ALL)
    val selectedFilter: StateFlow<VaultFilter> = _selectedFilter.asStateFlow()

    private val _isDarkMode = MutableStateFlow(prefs.isDarkMode)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _isLockEnabled = MutableStateFlow(prefs.isLockEnabled && prefs.hasPinConfigured())
    val isLockEnabled: StateFlow<Boolean> = _isLockEnabled.asStateFlow()

    private val _isBiometricEnabled = MutableStateFlow(prefs.isBiometricEnabled)
    val isBiometricEnabled: StateFlow<Boolean> = _isBiometricEnabled.asStateFlow()

    private val _hasPinConfigured = MutableStateFlow(prefs.hasPinConfigured())
    val hasPinConfigured: StateFlow<Boolean> = _hasPinConfigured.asStateFlow()

    private val _isUnlocked = MutableStateFlow(!(prefs.isLockEnabled && prefs.hasPinConfigured()))
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _pendingCsvImports = MutableStateFlow<List<ImportedDeviceGroup>>(emptyList())
    val pendingCsvImports: StateFlow<List<ImportedDeviceGroup>> = _pendingCsvImports.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val allDevices: StateFlow<List<DeviceWithCredentials>> = dbReloadTrigger
        .flatMapLatest { repository.observeAllDevices() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val filteredDevices: StateFlow<List<DeviceWithCredentials>> = combine(
        allDevices,
        _searchQuery,
        _selectedFilter
    ) { devices, query, filter ->
        val trimmedQuery = query.trim().lowercase()
        devices.filter { item ->
            val category = DeviceCategory.fromDbValue(item.device.category)
            val matchesFilter = when (filter) {
                VaultFilter.ALL -> true
                VaultFilter.FAVORITES -> item.device.isFavorite
                VaultFilter.MIKROTIK -> category == DeviceCategory.MIKROTIK
                VaultFilter.UBIQUITI -> category == DeviceCategory.UBIQUITI
                VaultFilter.ROUTER -> category == DeviceCategory.ROUTER
                VaultFilter.WEBSITE -> category == DeviceCategory.WEBSITE
                VaultFilter.FTP_OTHER -> category == DeviceCategory.FTP || category == DeviceCategory.OTHER
            }
            if (!matchesFilter) return@filter false
            if (trimmedQuery.isEmpty()) return@filter true

            item.device.title.lowercase().contains(trimmedQuery) ||
                item.device.url.lowercase().contains(trimmedQuery) ||
                item.device.notes.lowercase().contains(trimmedQuery) ||
                item.credentials.any { cred ->
                    cred.username.lowercase().contains(trimmedQuery) ||
                        cred.label.lowercase().contains(trimmedQuery)
                }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: VaultFilter) {
        _selectedFilter.value = filter
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.isDarkMode = enabled
        _isDarkMode.value = enabled
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.isBiometricEnabled = enabled
        _isBiometricEnabled.value = enabled
    }

    fun setLockEnabled(enabled: Boolean): Boolean {
        if (enabled && !prefs.hasPinConfigured()) {
            emitEvent("يرجى تعيين رمز PIN مكون من 4 أرقام أولاً")
            return false
        }
        prefs.isLockEnabled = enabled
        _isLockEnabled.value = enabled
        if (!enabled) {
            _isUnlocked.value = true
        }
        return true
    }

    fun configurePin(pin: String) {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            emitEvent("يجب أن يتكون رمز PIN من 4 أرقام")
            return
        }
        prefs.setPin(pin)
        prefs.isLockEnabled = true
        _hasPinConfigured.value = true
        _isLockEnabled.value = true
        _isUnlocked.value = true
        emitEvent("تم حفظ رمز PIN وتفعيل قفل الخزنة")
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val valid = prefs.verifyPin(pin)
        if (valid) {
            _isUnlocked.value = true
        }
        return valid
    }

    fun unlockWithBiometric() {
        _isUnlocked.value = true
    }

    fun lockNow() {
        if (_isLockEnabled.value) {
            _isUnlocked.value = false
        }
    }

    fun saveDevice(
        existingId: Long,
        title: String,
        url: String,
        category: DeviceCategory,
        notes: String,
        isFavorite: Boolean,
        createdAt: Long,
        credentials: List<CredentialEntity>
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val device = DeviceEntity(
                id = existingId,
                title = title.trim(),
                url = url.trim(),
                category = category.dbValue,
                notes = notes.trim(),
                isFavorite = isFavorite,
                createdAt = if (existingId == 0L) System.currentTimeMillis() else createdAt,
                updatedAt = System.currentTimeMillis()
            )
            repository.saveDeviceWithCredentials(device, credentials)
            emitEvent(if (existingId == 0L) "تمت إضافة الجهاز بنجاح" else "تم تحديث بيانات الجهاز")
        }
    }

    fun toggleFavorite(device: DeviceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleFavorite(device.id, !device.isFavorite)
        }
    }

    fun deleteDevice(device: DeviceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteDevice(device)
            emitEvent("تم حذف الجهاز وجميع حساباته")
        }
    }

    fun addCredentialToDevice(deviceId: Long, label: String, username: String, password: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addCredential(
                CredentialEntity(
                    deviceId = deviceId,
                    label = label.trim(),
                    username = username.trim(),
                    password = password
                )
            )
            emitEvent("تمت إضافة الحساب بنجاح")
        }
    }

    fun updateCredential(credential: CredentialEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateCredential(credential)
            emitEvent("تم تحديث بيانات الحساب")
        }
    }

    fun deleteCredential(credential: CredentialEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCredential(credential)
            emitEvent("تم حذف الحساب")
        }
    }

    // Chrome CSV Import Flow
    fun loadChromeCsvFromUri(uri: Uri, onParsed: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = BackupManager.readTextFromUri(app, uri)
            result.fold(
                onSuccess = { text ->
                    val parsed = ChromeCsvParser.parseChromePasswordsCsv(text)
                    val existing = repository.getAllDevicesOnce()
                    val annotated = ChromeCsvParser.annotateAgainstExisting(parsed, existing)
                    _pendingCsvImports.value = annotated
                    withContext(Dispatchers.Main) {
                        if (annotated.isEmpty()) {
                            emitEvent("لم يتم العثور على حسابات صالحة في ملف CSV")
                            onParsed(false)
                        } else {
                            onParsed(true)
                        }
                    }
                },
                onFailure = { err ->
                    emitEvent(err.message ?: "فشل قراءة ملف CSV")
                    withContext(Dispatchers.Main) { onParsed(false) }
                }
            )
        }
    }

    fun updatePendingCsvGroup(
        groupId: String,
        newTitle: String? = null,
        newCategory: DeviceCategory? = null,
        selected: Boolean? = null
    ) {
        _pendingCsvImports.value = _pendingCsvImports.value.map { group ->
            if (group.groupId == groupId) {
                group.copy(
                    title = newTitle ?: group.title,
                    category = newCategory ?: group.category,
                    selected = selected ?: group.selected
                )
            } else {
                group
            }
        }
    }

    fun toggleSelectAllPendingCsv(selectAll: Boolean) {
        _pendingCsvImports.value = _pendingCsvImports.value.map { group ->
            group.copy(selected = if (selectAll) group.newAccountsCount > 0 else false)
        }
    }

    fun commitPendingCsvImport(onComplete: () -> Unit) {
        val toImport = _pendingCsvImports.value
        viewModelScope.launch(Dispatchers.IO) {
            val summary = repository.importGroupedDevices(toImport)
            _pendingCsvImports.value = emptyList()
            val message = buildString {
                append("تمت إضافة ${summary.addedDevices} جهاز جديد و ${summary.addedAccounts} حساب بنجاح")
                if (summary.skippedDuplicates > 0) {
                    append(" (تم تجاوز ${summary.skippedDuplicates} حساب مكرر)")
                }
            }
            emitEvent(message)
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun clearPendingCsvImport() {
        _pendingCsvImports.value = emptyList()
    }

    // Backup & Restore (JSON + SQLite DB)
    fun exportJsonBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val devices = repository.getAllDevicesOnce()
            BackupManager.exportJsonToUri(app, uri, devices).fold(
                onSuccess = { count -> emitEvent("تم تصدير النسخة الاحتياطية JSON ($count جهاز)") },
                onFailure = { err -> emitEvent(err.message ?: "فشل تصدير ملف JSON") }
            )
        }
    }

    fun importJsonBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val readResult = BackupManager.readTextFromUri(app, uri)
            readResult.fold(
                onSuccess = { jsonText ->
                    runCatching {
                        val parsed = BackupManager.parseJsonBackup(jsonText)
                        repository.replaceAllFromBackup(parsed)
                        val devicesCount = parsed.size
                        val accountsCount = parsed.sumOf { it.second.size }
                        devicesCount to accountsCount
                    }.fold(
                        onSuccess = { (devicesCount, accountsCount) ->
                            emitEvent("تمت استعادة $devicesCount جهاز و $accountsCount حساب من نسخة JSON بنجاح")
                        },
                        onFailure = { emitEvent("ملف JSON غير صالح أو تالف") }
                    )
                },
                onFailure = { err -> emitEvent(err.message ?: "تعذر قراءة ملف النسخة الاحتياطية") }
            )
        }
    }

    fun exportDatabaseBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            BackupManager.exportDatabaseToUri(app, uri).fold(
                onSuccess = { bytes ->
                    val kb = (bytes / 1024).coerceAtLeast(1)
                    emitEvent("تم تصدير قاعدة البيانات alkamel_vault.db ($kb KB)")
                },
                onFailure = { err -> emitEvent(err.message ?: "فشل تصدير قاعدة البيانات") }
            )
        }
    }

    fun importDatabaseBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            BackupManager.restoreDatabaseFromUri(app, uri).fold(
                onSuccess = {
                    dbReloadTrigger.value += 1
                    val restored = repository.getAllDevicesOnce()
                    val devicesCount = restored.size
                    val accountsCount = restored.sumOf { it.credentials.size }
                    emitEvent("تمت استعادة قاعدة البيانات بنجاح ($devicesCount جهاز و $accountsCount حساب)")
                },
                onFailure = { err -> emitEvent(err.message ?: "فشل استعادة قاعدة البيانات") }
            )
        }
    }

    private fun emitEvent(message: String) {
        _events.tryEmit(message)
    }
}
