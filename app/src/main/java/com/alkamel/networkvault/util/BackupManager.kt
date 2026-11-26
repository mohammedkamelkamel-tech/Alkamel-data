package com.alkamel.networkvault.util

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.alkamel.networkvault.data.local.AlkamelVaultDatabase
import com.alkamel.networkvault.data.local.entity.CredentialEntity
import com.alkamel.networkvault.data.local.entity.DeviceEntity
import com.alkamel.networkvault.data.local.entity.DeviceWithCredentials
import com.alkamel.networkvault.data.model.DeviceCategory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object BackupManager {

    private const val BACKUP_SCHEMA_VERSION = 1

    fun serializeToJson(devices: List<DeviceWithCredentials>): String {
        val root = JSONObject().apply {
            put("app", "com.alkamel.networkvault")
            put("version", BACKUP_SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
        }
        val devicesArray = JSONArray()
        devices.forEach { item ->
            val deviceObj = JSONObject().apply {
                put("title", item.device.title)
                put("url", item.device.url)
                put("category", item.device.category)
                put("notes", item.device.notes)
                put("isFavorite", item.device.isFavorite)
                put("createdAt", item.device.createdAt)
                put("updatedAt", item.device.updatedAt)

                val credsArray = JSONArray()
                item.credentials.forEach { cred ->
                    credsArray.put(
                        JSONObject().apply {
                            put("label", cred.label)
                            put("username", cred.username)
                            put("password", cred.password)
                        }
                    )
                }
                put("credentials", credsArray)
            }
            devicesArray.put(deviceObj)
        }
        root.put("devices", devicesArray)
        return root.toString(2)
    }

    fun parseJsonBackup(jsonText: String): List<Pair<DeviceEntity, List<CredentialEntity>>> {
        val root = JSONObject(jsonText)
        val devicesArray = root.getJSONArray("devices")
        val now = System.currentTimeMillis()
        val result = mutableListOf<Pair<DeviceEntity, List<CredentialEntity>>>()

        for (i in 0 until devicesArray.length()) {
            val obj = devicesArray.getJSONObject(i)
            val device = DeviceEntity(
                title = obj.optString("title", "").ifBlank { "جهاز شبكة" },
                url = obj.optString("url", ""),
                category = DeviceCategory.fromDbValue(obj.optString("category", "Other")).dbValue,
                notes = obj.optString("notes", ""),
                isFavorite = obj.optBoolean("isFavorite", false),
                createdAt = obj.optLong("createdAt", now),
                updatedAt = obj.optLong("updatedAt", now)
            )
            val credsArray = obj.optJSONArray("credentials") ?: JSONArray()
            val creds = mutableListOf<CredentialEntity>()
            for (j in 0 until credsArray.length()) {
                val cObj = credsArray.getJSONObject(j)
                creds.add(
                    CredentialEntity(
                        deviceId = 0L,
                        label = cObj.optString("label", ""),
                        username = cObj.optString("username", ""),
                        password = cObj.optString("password", "")
                    )
                )
            }
            result.add(device to creds)
        }
        return result
    }

    fun exportJsonToUri(context: Context, uri: Uri, devices: List<DeviceWithCredentials>): Result<Int> {
        return runCatching {
            val payload = serializeToJson(devices)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("تعذر فتح ملف التصدير")
            devices.size
        }
    }

    fun readTextFromUri(context: Context, uri: Uri): Result<String> {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("تعذر قراءة الملف المختار")
        }
    }

    fun exportDatabaseToUri(context: Context, uri: Uri): Result<Long> {
        return runCatching {
            val db = AlkamelVaultDatabase.getInstance(context)
            db.checkpoint()
            val dbFile = context.getDatabasePath(AlkamelVaultDatabase.DATABASE_NAME)
            if (!dbFile.exists()) {
                error("ملف قاعدة البيانات غير موجود بعد")
            }
            var bytesCopied = 0L
            context.contentResolver.openOutputStream(uri)?.use { out ->
                dbFile.inputStream().use { input ->
                    bytesCopied = input.copyTo(out)
                }
                out.flush()
            } ?: error("تعذر فتح مسار حفظ قاعدة البيانات")
            bytesCopied
        }
    }

    fun restoreDatabaseFromUri(context: Context, uri: Uri): Result<Unit> {
        return runCatching {
            val tempFile = File(context.cacheDir, "restore_verify_${System.currentTimeMillis()}.db")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { out ->
                        input.copyTo(out)
                    }
                } ?: error("تعذر قراءة ملف قاعدة البيانات")

                if (!isValidSqliteVaultFile(tempFile)) {
                    error("الملف المختار ليس قاعدة بيانات صالحة لتطبيق الكامل-خزنة الشبكة")
                }

                AlkamelVaultDatabase.closeAndReset()

                val targetDb = context.getDatabasePath(AlkamelVaultDatabase.DATABASE_NAME)
                targetDb.parentFile?.mkdirs()

                File("${targetDb.path}-wal").delete()
                File("${targetDb.path}-shm").delete()
                File("${targetDb.path}-journal").delete()

                tempFile.inputStream().use { input ->
                    targetDb.outputStream().use { out ->
                        input.copyTo(out)
                    }
                }

                // Re-initialize Room instance cleanly
                AlkamelVaultDatabase.getInstance(context)
            } finally {
                tempFile.delete()
            }
        }
    }

    private fun isValidSqliteVaultFile(file: File): Boolean {
        if (!file.exists() || file.length() < 100) return false
        val header = ByteArray(16)
        file.inputStream().use { input ->
            if (input.read(header) != 16) return false
        }
        val magic = String(header, Charsets.US_ASCII)
        if (magic != "SQLite format 3\u0000") return false

        return try {
            val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { sqlite ->
                val cursor = sqlite.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name IN ('devices', 'credentials')",
                    null
                )
                cursor.use { c ->
                    val found = mutableSetOf<String>()
                    while (c.moveToNext()) {
                        found.add(c.getString(0))
                    }
                    found.contains("devices") && found.contains("credentials")
                }
            }
        } catch (_: Exception) {
            false
        }
    }
}
