package com.alkamel.networkvault

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alkamel.networkvault.data.local.entity.DeviceWithCredentials
import com.alkamel.networkvault.security.BiometricHelper
import com.alkamel.networkvault.ui.screens.AddEditDeviceScreen
import com.alkamel.networkvault.ui.screens.CsvImportScreen
import com.alkamel.networkvault.ui.screens.DeviceDetailSheet
import com.alkamel.networkvault.ui.screens.HomeScreen
import com.alkamel.networkvault.ui.screens.LockScreen
import com.alkamel.networkvault.ui.screens.SettingsScreen
import com.alkamel.networkvault.ui.theme.AlkamelNetworkVaultTheme
import com.alkamel.networkvault.ui.viewmodel.VaultViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed class VaultRoute {
    data object Home : VaultRoute()
    data class AddEdit(val editingDevice: DeviceWithCredentials? = null) : VaultRoute()
    data object CsvImport : VaultRoute()
    data object Settings : VaultRoute()
}

class MainActivity : FragmentActivity() {

    private val viewModel: VaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

            AlkamelNetworkVaultTheme(darkTheme = isDarkMode) {
                AlkamelVaultRoot(
                    activity = this,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun AlkamelVaultRoot(
    activity: FragmentActivity,
    viewModel: VaultViewModel
) {
    val context = LocalContext.current
    val allDevices by viewModel.allDevices.collectAsStateWithLifecycle()
    val filteredDevices by viewModel.filteredDevices.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isLockEnabled by viewModel.isLockEnabled.collectAsStateWithLifecycle()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsStateWithLifecycle()
    val hasPinConfigured by viewModel.hasPinConfigured.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val pendingCsvImports by viewModel.pendingCsvImports.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf<VaultRoute>(VaultRoute.Home) }
    var selectedDeviceId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // SAF File Pickers & Exporters
    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.loadChromeCsvFromUri(uri) { success ->
                if (success) {
                    currentRoute = VaultRoute.CsvImport
                }
            }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportJsonBackup(uri)
        }
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importJsonBackup(uri)
        }
    }

    val dbExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.exportDatabaseBackup(uri)
        }
    }

    val dbImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importDatabaseBackup(uri)
        }
    }

    if (isLockEnabled && !isUnlocked) {
        val canUseBio = isBiometricEnabled && BiometricHelper.isBiometricAvailable(context)
        LockScreen(
            canUseBiometric = canUseBio,
            onVerifyPin = { pin -> viewModel.verifyPinAndUnlock(pin) },
            onRequestBiometric = {
                BiometricHelper.authenticate(
                    activity = activity,
                    onSuccess = { viewModel.unlockWithBiometric() },
                    onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                )
            }
        )
        return
    }

    BackHandler(enabled = currentRoute != VaultRoute.Home) {
        if (currentRoute == VaultRoute.CsvImport) {
            viewModel.clearPendingCsvImport()
        }
        currentRoute = VaultRoute.Home
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val route = currentRoute) {
            VaultRoute.Home -> {
                HomeScreen(
                    devices = filteredDevices,
                    totalDeviceCount = allDevices.size,
                    searchQuery = searchQuery,
                    selectedFilter = selectedFilter,
                    isDarkMode = isDarkMode,
                    isLockEnabled = isLockEnabled,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onFilterSelected = viewModel::selectFilter,
                    onToggleDarkMode = { viewModel.setDarkMode(!isDarkMode) },
                    onDeviceClick = { item -> selectedDeviceId = item.device.id },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddDeviceClick = { currentRoute = VaultRoute.AddEdit(null) },
                    onImportCsvClick = { currentRoute = VaultRoute.CsvImport },
                    onSettingsClick = { currentRoute = VaultRoute.Settings },
                    onLockClick = { viewModel.lockNow() }
                )
            }

            is VaultRoute.AddEdit -> {
                AddEditDeviceScreen(
                    existingItem = route.editingDevice,
                    onBack = { currentRoute = VaultRoute.Home },
                    onSave = { existingId, title, url, category, notes, isFavorite, createdAt, credentials ->
                        viewModel.saveDevice(
                            existingId = existingId,
                            title = title,
                            url = url,
                            category = category,
                            notes = notes,
                            isFavorite = isFavorite,
                            createdAt = createdAt,
                            credentials = credentials
                        )
                        currentRoute = VaultRoute.Home
                    }
                )
            }

            VaultRoute.CsvImport -> {
                CsvImportScreen(
                    pendingGroups = pendingCsvImports,
                    onPickCsvFile = {
                        csvPickerLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                    },
                    onUpdateGroup = viewModel::updatePendingCsvGroup,
                    onToggleSelectAll = viewModel::toggleSelectAllPendingCsv,
                    onCommitImport = {
                        viewModel.commitPendingCsvImport {
                            currentRoute = VaultRoute.Home
                        }
                    },
                    onBack = {
                        viewModel.clearPendingCsvImport()
                        currentRoute = VaultRoute.Home
                    }
                )
            }

            VaultRoute.Settings -> {
                val dateStamp = remember {
                    SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                }
                SettingsScreen(
                    isDarkMode = isDarkMode,
                    isLockEnabled = isLockEnabled,
                    isBiometricEnabled = isBiometricEnabled,
                    hasPinConfigured = hasPinConfigured,
                    onToggleDarkMode = viewModel::setDarkMode,
                    onToggleLock = viewModel::setLockEnabled,
                    onToggleBiometric = viewModel::setBiometricEnabled,
                    onSavePin = viewModel::configurePin,
                    onOpenCsvImport = { currentRoute = VaultRoute.CsvImport },
                    onExportJson = { jsonExportLauncher.launch("alkamel_vault_$dateStamp.json") },
                    onImportJson = { jsonImportLauncher.launch(arrayOf("application/json", "*/*")) },
                    onExportDb = { dbExportLauncher.launch("alkamel_vault_$dateStamp.db") },
                    onImportDb = { dbImportLauncher.launch(arrayOf("application/octet-stream", "application/x-sqlite3", "*/*")) },
                    onBack = { currentRoute = VaultRoute.Home }
                )
            }
        }

        val activeDetailItem = selectedDeviceId?.let { id ->
            allDevices.firstOrNull { it.device.id == id }
        }
        if (activeDetailItem != null) {
            DeviceDetailSheet(
                item = activeDetailItem,
                onDismiss = { selectedDeviceId = null },
                onEditDevice = {
                    selectedDeviceId = null
                    currentRoute = VaultRoute.AddEdit(activeDetailItem)
                },
                onDeleteDevice = {
                    selectedDeviceId = null
                    viewModel.deleteDevice(activeDetailItem.device)
                },
                onToggleFavorite = { viewModel.toggleFavorite(activeDetailItem.device) },
                onAddCredential = { label, username, password ->
                    viewModel.addCredentialToDevice(activeDetailItem.device.id, label, username, password)
                },
                onUpdateCredential = viewModel::updateCredential,
                onDeleteCredential = viewModel::deleteCredential
            )
        }
    }
}
