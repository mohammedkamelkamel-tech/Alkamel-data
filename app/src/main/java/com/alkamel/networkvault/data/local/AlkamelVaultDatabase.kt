package com.alkamel.networkvault.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SimpleSQLiteQuery
import com.alkamel.networkvault.data.local.dao.VaultDao
import com.alkamel.networkvault.data.local.entity.CredentialEntity
import com.alkamel.networkvault.data.local.entity.DeviceEntity

@Database(
    entities = [DeviceEntity::class, CredentialEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AlkamelVaultDatabase : RoomDatabase() {

    abstract fun vaultDao(): VaultDao

    fun checkpoint() {
        try {
            openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)")).use {
                it.moveToFirst()
            }
        } catch (_: Exception) {
            // Safe fallback if journal mode is not WAL
        }
    }

    companion object {
        const val DATABASE_NAME = "alkamel_vault.db"

        @Volatile
        private var INSTANCE: AlkamelVaultDatabase? = null

        fun getInstance(context: Context): AlkamelVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }

        private fun buildDatabase(appContext: Context): AlkamelVaultDatabase {
            return Room.databaseBuilder(
                appContext,
                AlkamelVaultDatabase::class.java,
                DATABASE_NAME
            )
                .setJournalMode(JournalMode.TRUNCATE)
                .build()
        }

        fun closeAndReset() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
