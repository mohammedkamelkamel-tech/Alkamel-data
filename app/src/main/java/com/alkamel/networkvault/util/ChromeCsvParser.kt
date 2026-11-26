package com.alkamel.networkvault.util

import com.alkamel.networkvault.data.local.entity.DeviceWithCredentials
import com.alkamel.networkvault.data.model.DeviceCategory
import java.util.UUID

data class ImportedAccount(
    val label: String,
    val username: String,
    val password: String,
    val isDuplicateInVault: Boolean = false
)

data class ImportedDeviceGroup(
    val groupId: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val category: DeviceCategory,
    val notes: String = "",
    val accounts: List<ImportedAccount>,
    val isExistingDevice: Boolean = false,
    val csvDuplicatesSkipped: Int = 0,
    val selected: Boolean = true
) {
    val newAccountsCount: Int
        get() = accounts.count { !it.isDuplicateInVault }

    val vaultDuplicatesCount: Int
        get() = accounts.count { it.isDuplicateInVault }

    val totalSkippedDuplicates: Int
        get() = csvDuplicatesSkipped + vaultDuplicatesCount
}

data class CsvImportResult(
    val addedDevices: Int,
    val addedAccounts: Int,
    val skippedDuplicates: Int
)

object ChromeCsvParser {

    fun parseChromePasswordsCsv(csvContent: String): List<ImportedDeviceGroup> {
        val cleanedContent = csvContent.removePrefix("\uFEFF")
        val rows = parseRfc4180Csv(cleanedContent)
        if (rows.isEmpty()) return emptyList()

        val header = rows.first().map { it.trim().lowercase() }
        val nameIdx = header.indexOfFirst { it == "name" || it == "title" }
        val urlIdx = header.indexOfFirst { it == "url" || it == "origin" || it == "website" || it == "login_uri" }
        val userIdx = header.indexOfFirst { it == "username" || it == "user" || it == "login_username" }
        val passIdx = header.indexOfFirst { it == "password" || it == "pass" || it == "login_password" }
        val noteIdx = header.indexOfFirst { it == "note" || it == "notes" }

        if (urlIdx == -1 || userIdx == -1 || passIdx == -1) {
            return emptyList()
        }

        data class MutableGroup(
            var title: String,
            val url: String,
            val notes: MutableList<String>,
            val accounts: MutableList<ImportedAccount>,
            val seenUserKeys: MutableSet<String>,
            var csvDuplicatesSkipped: Int = 0
        )

        val groupsByKey = LinkedHashMap<String, MutableGroup>()

        for (rowIndex in 1 until rows.size) {
            val row = rows[rowIndex]
            val rawUrl = row.getOrNull(urlIdx)?.trim().orEmpty()
            val username = row.getOrNull(userIdx)?.trim().orEmpty()
            val password = row.getOrNull(passIdx).orEmpty()
            val rawName = if (nameIdx >= 0) row.getOrNull(nameIdx)?.trim().orEmpty() else ""
            val rawNote = if (noteIdx >= 0) row.getOrNull(noteIdx)?.trim().orEmpty() else ""

            if (rawUrl.isBlank() && rawName.isBlank()) continue
            if (username.isBlank() && password.isBlank()) continue

            val effectiveUrl = rawUrl.ifBlank { rawName }.trimEnd('/')
            val normalizedKey = UrlLauncher.normalizeUrlKey(effectiveUrl).ifBlank { effectiveUrl.lowercase() }
            val userKey = buildAccountDedupKey(username, password)

            val existing = groupsByKey[normalizedKey]
            if (existing == null) {
                val suggestedTitle = buildSuggestedTitle(rawName, effectiveUrl)
                val initialAccount = ImportedAccount(
                    label = buildAccountLabel(username, 1),
                    username = username,
                    password = password
                )
                groupsByKey[normalizedKey] = MutableGroup(
                    title = suggestedTitle,
                    url = effectiveUrl,
                    notes = if (rawNote.isNotBlank()) mutableListOf(rawNote) else mutableListOf(),
                    accounts = mutableListOf(initialAccount),
                    seenUserKeys = mutableSetOf(userKey)
                )
            } else {
                if (rawName.isNotBlank() && existing.title == UrlLauncher.extractHostDisplay(existing.url)) {
                    existing.title = rawName
                }
                if (rawNote.isNotBlank() && !existing.notes.contains(rawNote)) {
                    existing.notes.add(rawNote)
                }
                if (existing.seenUserKeys.add(userKey)) {
                    existing.accounts.add(
                        ImportedAccount(
                            label = buildAccountLabel(username, existing.accounts.size + 1),
                            username = username,
                            password = password
                        )
                    )
                } else {
                    existing.csvDuplicatesSkipped++
                }
            }
        }

        return groupsByKey.values.map { group ->
            val category = DeviceCategory.detectCategory(
                url = group.url,
                name = group.title,
                usernames = group.accounts.map { it.username }
            )
            ImportedDeviceGroup(
                title = group.title,
                url = group.url,
                category = category,
                notes = group.notes.joinToString(" | "),
                accounts = group.accounts.toList(),
                csvDuplicatesSkipped = group.csvDuplicatesSkipped,
                selected = true
            )
        }
    }

    fun annotateAgainstExisting(
        groups: List<ImportedDeviceGroup>,
        existingDevices: List<DeviceWithCredentials>
    ): List<ImportedDeviceGroup> {
        val existingByNormUrl = existingDevices.associateBy { UrlLauncher.normalizeUrlKey(it.device.url) }

        return groups.map { group ->
            val normKey = UrlLauncher.normalizeUrlKey(group.url)
            val existing = existingByNormUrl[normKey]
            if (existing == null) {
                group.copy(isExistingDevice = false, selected = group.accounts.isNotEmpty())
            } else {
                val existingUserKeys = existing.credentials
                    .map { buildAccountDedupKey(it.username, it.password) }
                    .toSet()

                val annotatedAccounts = group.accounts.map { acc ->
                    val key = buildAccountDedupKey(acc.username, acc.password)
                    acc.copy(isDuplicateInVault = existingUserKeys.contains(key))
                }
                val hasNewAccounts = annotatedAccounts.any { !it.isDuplicateInVault }
                group.copy(
                    title = existing.device.title,
                    category = DeviceCategory.fromDbValue(existing.device.category),
                    accounts = annotatedAccounts,
                    isExistingDevice = true,
                    selected = hasNewAccounts
                )
            }
        }
    }

    fun buildAccountDedupKey(username: String, password: String): String {
        val normalizedUser = username.trim().lowercase()
        return if (normalizedUser.isNotEmpty()) {
            "u:$normalizedUser"
        } else {
            "p:$password"
        }
    }

    private fun buildSuggestedTitle(rawName: String, url: String): String {
        val host = UrlLauncher.extractHostDisplay(url)
        return when {
            rawName.isBlank() -> host
            rawName.equals(url, ignoreCase = true) -> host
            else -> rawName
        }
    }

    private fun buildAccountLabel(username: String, index: Int): String {
        return when (username.trim().lowercase()) {
            "admin", "administrator", "root", "sadmin" -> "حساب الإدارة"
            "ubnt" -> "حساب Ubiquiti"
            "user", "guest", "viewer" -> "حساب مراقبة"
            else -> if (index == 1) "الحساب الرئيسي" else "حساب #$index"
        }
    }

    private fun parseRfc4180Csv(content: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val length = content.length

        while (i < length) {
            val ch = content[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < length && content[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.clear()
                    }
                    '\r' -> {
                        if (i + 1 < length && content[i + 1] == '\n') {
                            i++
                        }
                        currentRow.add(field.toString())
                        field.clear()
                        if (currentRow.any { it.isNotBlank() }) {
                            rows.add(currentRow.toList())
                        }
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.clear()
                        if (currentRow.any { it.isNotBlank() }) {
                            rows.add(currentRow.toList())
                        }
                        currentRow.clear()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            if (currentRow.any { it.isNotBlank() }) {
                rows.add(currentRow.toList())
            }
        }
        return rows
    }
}
