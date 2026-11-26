package com.alkamel.networkvault.data.repository

import android.content.Context
import com.alkamel.networkvault.data.local.AlkamelVaultDatabase
import com.alkamel.networkvault.data.local.entity.CredentialEntity
import com.alkamel.networkvault.data.local.entity.DeviceEntity
import com.alkamel.networkvault.data.local.entity.DeviceWithCredentials
import com.alkamel.networkvault.util.ChromeCsvParser
import com.alkamel.networkvault.util.CsvImportResult
import com.alkamel.networkvault.util.ImportedDeviceGroup
import com.alkamel.networkvault.util.UrlLauncher
import kotlinx.coroutines.flow.Flow

class VaultRepository(private val appContext: Context) {

    private fun dao() = AlkamelVaultDatabase.getInstance(appContext).vaultDao()

    fun observeAllDevices(): Flow<List<DeviceWithCredentials>> {
        return dao().observeAllDevicesWithCredentials()
    }

    fun observeDevice(deviceId: Long): Flow<DeviceWithCredentials?> {
        return dao().observeDeviceWithCredentials(deviceId)
    }

    suspend fun getAllDevicesOnce(): List<DeviceWithCredentials> {
        return dao().getAllDevicesWithCredentialsOnce()
    }

    suspend fun saveDeviceWithCredentials(
        device: DeviceEntity,
        credentials: List<CredentialEntity>
    ): Long {
        return dao().saveDeviceWithCredentials(device, credentials)
    }

    suspend fun toggleFavorite(deviceId: Long, isFavorite: Boolean) {
        dao().updateFavorite(deviceId, isFavorite)
    }

    suspend fun deleteDevice(device: DeviceEntity) {
        dao().deleteDevice(device)
    }

    suspend fun addCredential(credential: CredentialEntity): Long {
        val id = dao().insertCredential(credential)
        val device = dao().getDeviceWithCredentialsById(credential.deviceId)?.device
        if (device != null) {
            dao().updateDevice(device.copy(updatedAt = System.currentTimeMillis()))
        }
        return id
    }

    suspend fun updateCredential(credential: CredentialEntity) {
        dao().updateCredential(credential)
        val device = dao().getDeviceWithCredentialsById(credential.deviceId)?.device
        if (device != null) {
            dao().updateDevice(device.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteCredential(credential: CredentialEntity) {
        dao().deleteCredential(credential)
    }

    suspend fun importGroupedDevices(groups: List<ImportedDeviceGroup>): CsvImportResult {
        val existingDevices = dao().getAllDevicesWithCredentialsOnce()
        val existingByNormUrl = existingDevices
            .associateBy { UrlLauncher.normalizeUrlKey(it.device.url) }
            .toMutableMap()

        var addedDevices = 0
        var addedAccounts = 0
        var skippedDuplicates = 0

        for (group in groups) {
            if (!group.selected || group.accounts.isEmpty()) continue
            skippedDuplicates += group.csvDuplicatesSkipped

            val cleanedUrl = group.url.trim().trimEnd('/')
            val normKey = UrlLauncher.normalizeUrlKey(cleanedUrl)
            val existing = existingByNormUrl[normKey]

            if (existing != null) {
                val existingUserKeys = existing.credentials
                    .map { ChromeCsvParser.buildAccountDedupKey(it.username, it.password) }
                    .toMutableSet()

                val newCreds = mutableListOf<CredentialEntity>()
                for (acc in group.accounts) {
                    val key = ChromeCsvParser.buildAccountDedupKey(acc.username, acc.password)
                    if (existingUserKeys.add(key)) {
                        newCreds.add(
                            CredentialEntity(
                                deviceId = existing.device.id,
                                label = acc.label,
                                username = acc.username,
                                password = acc.password
                            )
                        )
                    } else {
                        skippedDuplicates++
                    }
                }

                if (newCreds.isNotEmpty()) {
                    dao().insertCredentials(newCreds)
                    val updatedDevice = existing.device.copy(
                        title = group.title.trim().ifBlank { existing.device.title },
                        category = group.category.dbValue,
                        updatedAt = System.currentTimeMillis()
                    )
                    dao().updateDevice(updatedDevice)
                    existingByNormUrl[normKey] = existing.copy(
                        device = updatedDevice,
                        credentials = existing.credentials + newCreds
                    )
                    addedAccounts += newCreds.size
                }
            } else {
                val now = System.currentTimeMillis()
                val newDevice = DeviceEntity(
                    title = group.title.trim().ifBlank { UrlLauncher.extractHostDisplay(cleanedUrl) },
                    url = cleanedUrl,
                    category = group.category.dbValue,
                    notes = group.notes,
                    isFavorite = false,
                    createdAt = now,
                    updatedAt = now
                )
                val deviceId = dao().insertDevice(newDevice)

                val seenUserKeys = mutableSetOf<String>()
                val creds = mutableListOf<CredentialEntity>()
                for (acc in group.accounts) {
                    val key = ChromeCsvParser.buildAccountDedupKey(acc.username, acc.password)
                    if (seenUserKeys.add(key)) {
                        creds.add(
                            CredentialEntity(
                                deviceId = deviceId,
                                label = acc.label,
                                username = acc.username,
                                password = acc.password
                            )
                        )
                    } else {
                        skippedDuplicates++
                    }
                }

                if (creds.isNotEmpty()) {
                    dao().insertCredentials(creds)
                }
                existingByNormUrl[normKey] = DeviceWithCredentials(
                    device = newDevice.copy(id = deviceId),
                    credentials = creds
                )
                addedDevices++
                addedAccounts += creds.size
            }
        }

        return CsvImportResult(
            addedDevices = addedDevices,
            addedAccounts = addedAccounts,
            skippedDuplicates = skippedDuplicates
        )
    }

    suspend fun replaceAllFromBackup(items: List<Pair<DeviceEntity, List<CredentialEntity>>>) {
        dao().replaceAllFromBackup(items)
    }

    suspend fun findMatchingDevicesForDomain(targetDomainOrHost: String): List<DeviceWithCredentials> {
        val all = dao().getAllDevicesWithCredentialsOnce()
        val normalizedTarget = targetDomainOrHost.trim().lowercase()
        if (normalizedTarget.isBlank()) return all

        return all.filter { item ->
            val host = UrlLauncher.extractHostOnly(item.device.url).lowercase()
            host == normalizedTarget ||
                host.endsWith(".$normalizedTarget") ||
                normalizedTarget.endsWith(".$host") ||
                item.device.url.lowercase().contains(normalizedTarget)
        }
    }
}
