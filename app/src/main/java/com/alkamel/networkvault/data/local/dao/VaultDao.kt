package com.alkamel.networkvault.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.alkamel.networkvault.data.local.entity.CredentialEntity
import com.alkamel.networkvault.data.local.entity.DeviceEntity
import com.alkamel.networkvault.data.local.entity.DeviceWithCredentials
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {

    @Transaction
    @Query("SELECT * FROM devices ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeAllDevicesWithCredentials(): Flow<List<DeviceWithCredentials>>

    @Transaction
    @Query("SELECT * FROM devices ORDER BY isFavorite DESC, updatedAt DESC")
    suspend fun getAllDevicesWithCredentialsOnce(): List<DeviceWithCredentials>

    @Transaction
    @Query("SELECT * FROM devices WHERE id = :deviceId LIMIT 1")
    fun observeDeviceWithCredentials(deviceId: Long): Flow<DeviceWithCredentials?>

    @Transaction
    @Query("SELECT * FROM devices WHERE id = :deviceId LIMIT 1")
    suspend fun getDeviceWithCredentialsById(deviceId: Long): DeviceWithCredentials?

    @Transaction
    @Query(
        """
        SELECT DISTINCT d.* FROM devices d
        LEFT JOIN credentials c ON c.deviceId = d.id
        WHERE d.title LIKE '%' || :query || '%'
           OR d.url LIKE '%' || :query || '%'
           OR d.notes LIKE '%' || :query || '%'
           OR c.username LIKE '%' || :query || '%'
           OR c.label LIKE '%' || :query || '%'
        ORDER BY d.isFavorite DESC, d.updatedAt DESC
        """
    )
    fun searchDevicesWithCredentials(query: String): Flow<List<DeviceWithCredentials>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: DeviceEntity): Long

    @Update
    suspend fun updateDevice(device: DeviceEntity)

    @Delete
    suspend fun deleteDevice(device: DeviceEntity)

    @Query("UPDATE devices SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :deviceId")
    suspend fun updateFavorite(deviceId: Long, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCredential(credential: CredentialEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCredentials(credentials: List<CredentialEntity>)

    @Update
    suspend fun updateCredential(credential: CredentialEntity)

    @Delete
    suspend fun deleteCredential(credential: CredentialEntity)

    @Query("DELETE FROM credentials WHERE deviceId = :deviceId")
    suspend fun deleteCredentialsForDevice(deviceId: Long)

    @Query("DELETE FROM devices")
    suspend fun deleteAllDevices()

    @Transaction
    suspend fun saveDeviceWithCredentials(
        device: DeviceEntity,
        credentials: List<CredentialEntity>
    ): Long {
        val now = System.currentTimeMillis()
        val deviceId = if (device.id == 0L) {
            insertDevice(device.copy(createdAt = now, updatedAt = now))
        } else {
            updateDevice(device.copy(updatedAt = now))
            deleteCredentialsForDevice(device.id)
            device.id
        }
        val mappedCredentials = credentials
            .filter { it.username.isNotBlank() || it.password.isNotBlank() }
            .map { it.copy(id = 0L, deviceId = deviceId) }
        if (mappedCredentials.isNotEmpty()) {
            insertCredentials(mappedCredentials)
        }
        return deviceId
    }

    @Transaction
    suspend fun replaceAllFromBackup(items: List<Pair<DeviceEntity, List<CredentialEntity>>>) {
        deleteAllDevices()
        items.forEach { (device, creds) ->
            val newId = insertDevice(device.copy(id = 0L))
            if (creds.isNotEmpty()) {
                insertCredentials(creds.map { it.copy(id = 0L, deviceId = newId) })
            }
        }
    }
}
