package com.alkamel.networkvault.autofill

import android.app.assist.AssistStructure
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveInfo
import android.service.autofill.SaveRequest
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import com.alkamel.networkvault.R
import com.alkamel.networkvault.data.local.entity.CredentialEntity
import com.alkamel.networkvault.data.local.entity.DeviceEntity
import com.alkamel.networkvault.data.model.DeviceCategory
import com.alkamel.networkvault.data.repository.VaultRepository
import com.alkamel.networkvault.util.UrlLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class VaultAutofillService : AutofillService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        val structure = request.fillContexts.lastOrNull()?.structure
        if (structure == null) {
            callback.onSuccess(null)
            return
        }

        val parsed = parseStructure(structure)
        if (parsed.usernameId == null && parsed.passwordId == null) {
            callback.onSuccess(null)
            return
        }

        val job = serviceScope.launch {
            try {
                val repo = VaultRepository(applicationContext)
                val queryHost = parsed.webDomain.orEmpty().trim()
                val matchedDevices = if (queryHost.isNotBlank()) {
                    val exactMatches = repo.findMatchingDevicesForDomain(queryHost)
                    if (exactMatches.isNotEmpty()) {
                        exactMatches
                    } else {
                        repo.getAllDevicesOnce().filter { it.device.isFavorite }.take(6)
                    }
                } else {
                    repo.getAllDevicesOnce().take(12)
                }

                val responseBuilder = FillResponse.Builder()
                var datasetCount = 0

                for (deviceWithCreds in matchedDevices) {
                    val device = deviceWithCreds.device
                    for (cred in deviceWithCreds.credentials) {
                        val presentation = RemoteViews(packageName, R.layout.autofill_list_item).apply {
                            val titleText = if (cred.label.isNotBlank()) {
                                "${device.title} · ${cred.label}"
                            } else {
                                device.title
                            }
                            setTextViewText(R.id.autofill_title, titleText)
                            setTextViewText(R.id.autofill_subtitle, cred.username)
                        }

                        val datasetBuilder = Dataset.Builder(presentation)
                        var hasField = false

                        parsed.usernameId?.let { userFieldId ->
                            if (cred.username.isNotBlank()) {
                                datasetBuilder.setValue(
                                    userFieldId,
                                    AutofillValue.forText(cred.username),
                                    presentation
                                )
                                hasField = true
                            }
                        }

                        parsed.passwordId?.let { passFieldId ->
                            if (cred.password.isNotBlank()) {
                                datasetBuilder.setValue(
                                    passFieldId,
                                    AutofillValue.forText(cred.password),
                                    presentation
                                )
                                hasField = true
                            }
                        }

                        if (hasField) {
                            responseBuilder.addDataset(datasetBuilder.build())
                            datasetCount++
                        }
                    }
                }

                val saveIds = listOfNotNull(parsed.usernameId, parsed.passwordId).toTypedArray()
                if (saveIds.isNotEmpty()) {
                    val saveType = when {
                        parsed.usernameId != null && parsed.passwordId != null ->
                            SaveInfo.SAVE_DATA_TYPE_USERNAME or SaveInfo.SAVE_DATA_TYPE_PASSWORD
                        parsed.passwordId != null -> SaveInfo.SAVE_DATA_TYPE_PASSWORD
                        else -> SaveInfo.SAVE_DATA_TYPE_USERNAME
                    }
                    responseBuilder.setSaveInfo(
                        SaveInfo.Builder(saveType, saveIds).build()
                    )
                }

                if (datasetCount > 0 || saveIds.isNotEmpty()) {
                    callback.onSuccess(responseBuilder.build())
                } else {
                    callback.onSuccess(null)
                }
            } catch (e: Exception) {
                callback.onFailure(e.message)
            }
        }

        cancellationSignal.setOnCancelListener {
            job.cancel()
        }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        val structure = request.fillContexts.lastOrNull()?.structure
        if (structure == null) {
            callback.onSuccess()
            return
        }

        val parsed = parseStructure(structure)
        val username = parsed.usernameValue.orEmpty().trim()
        val password = parsed.passwordValue.orEmpty()
        val domain = parsed.webDomain.orEmpty().trim()

        if (domain.isBlank() || (username.isBlank() && password.isBlank())) {
            callback.onSuccess()
            return
        }

        serviceScope.launch {
            try {
                val repo = VaultRepository(applicationContext)
                val fullUrl = buildString {
                    val scheme = parsed.webScheme?.takeIf { it.isNotBlank() } ?: "http"
                    append(scheme)
                    append("://")
                    append(domain)
                }
                val existing = repo.findMatchingDevicesForDomain(domain).firstOrNull()
                if (existing != null) {
                    val existingCred = existing.credentials.firstOrNull {
                        username.isNotBlank() && it.username.equals(username, ignoreCase = true)
                    }
                    if (existingCred != null) {
                        if (existingCred.password != password && password.isNotBlank()) {
                            repo.updateCredential(existingCred.copy(password = password))
                        }
                    } else {
                        repo.addCredential(
                            CredentialEntity(
                                deviceId = existing.device.id,
                                label = "محفوظ تلقائياً",
                                username = username,
                                password = password
                            )
                        )
                    }
                } else {
                    val category = DeviceCategory.detectCategory(
                        url = fullUrl,
                        name = domain,
                        usernames = listOf(username)
                    )
                    repo.saveDeviceWithCredentials(
                        device = DeviceEntity(
                            title = UrlLauncher.extractHostDisplay(fullUrl),
                            url = fullUrl,
                            category = category.dbValue,
                            notes = "تم الحفظ عبر خدمة الملء التلقائي"
                        ),
                        credentials = listOf(
                            CredentialEntity(
                                deviceId = 0L,
                                label = "الحساب الرئيسي",
                                username = username,
                                password = password
                            )
                        )
                    )
                }
                callback.onSuccess()
            } catch (e: Exception) {
                callback.onFailure(e.message)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private data class ParsedStructure(
        var webDomain: String? = null,
        var webScheme: String? = null,
        var usernameId: AutofillId? = null,
        var passwordId: AutofillId? = null,
        var usernameValue: String? = null,
        var passwordValue: String? = null
    )

    private fun parseStructure(structure: AssistStructure): ParsedStructure {
        val result = ParsedStructure()
        for (i in 0 until structure.windowNodeCount) {
            val root = structure.getWindowNodeAt(i).rootViewNode
            traverseNode(root, result)
        }
        return result
    }

    private fun traverseNode(node: AssistStructure.ViewNode, result: ParsedStructure) {
        if (!node.webDomain.isNullOrBlank() && result.webDomain.isNullOrBlank()) {
            result.webDomain = node.webDomain
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (!node.webScheme.isNullOrBlank() && result.webScheme.isNullOrBlank()) {
                result.webScheme = node.webScheme
            }
        }

        val autofillId = node.autofillId
        if (autofillId != null) {
            val isPassword = isPasswordNode(node)
            val isUsername = !isPassword && isUsernameNode(node)

            if (isPassword && result.passwordId == null) {
                result.passwordId = autofillId
                result.passwordValue = node.autofillValue?.takeIf { it.isText }?.textValue?.toString()
                    ?: node.text?.toString()
            } else if (isUsername && result.usernameId == null) {
                result.usernameId = autofillId
                result.usernameValue = node.autofillValue?.takeIf { it.isText }?.textValue?.toString()
                    ?: node.text?.toString()
            }
        }

        for (i in 0 until node.childCount) {
            traverseNode(node.getChildAt(i), result)
        }
    }

    private fun isPasswordNode(node: AssistStructure.ViewNode): Boolean {
        val hints = node.autofillHints.orEmpty()
        if (hints.any { it.equals(View.AUTOFILL_HINT_PASSWORD, ignoreCase = true) || it.contains("password", ignoreCase = true) }) {
            return true
        }

        val htmlAttrs = node.htmlInfo?.attributes.orEmpty()
        if (htmlAttrs.any { pair ->
                pair.first.equals("type", ignoreCase = true) &&
                    pair.second.equals("password", ignoreCase = true)
            }
        ) {
            return true
        }

        val variation = node.inputType and InputType.TYPE_MASK_VARIATION
        val isPasswordInput = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            (node.inputType and InputType.TYPE_NUMBER_VARIATION_PASSWORD) == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        if (isPasswordInput) return true

        val combinedMeta = listOfNotNull(
            node.idEntry,
            node.hint,
            htmlAttrs.firstOrNull { it.first.equals("name", true) }?.second,
            htmlAttrs.firstOrNull { it.first.equals("id", true) }?.second
        ).joinToString(" ").lowercase()

        return combinedMeta.contains("pass") ||
            combinedMeta.contains("pwd") ||
            combinedMeta.contains("كلمة المرور") ||
            combinedMeta.contains("كلمة السر")
    }

    private fun isUsernameNode(node: AssistStructure.ViewNode): Boolean {
        val hints = node.autofillHints.orEmpty()
        if (hints.any {
                it.equals(View.AUTOFILL_HINT_USERNAME, ignoreCase = true) ||
                    it.equals(View.AUTOFILL_HINT_EMAIL_ADDRESS, ignoreCase = true) ||
                    it.contains("user", ignoreCase = true) ||
                    it.contains("email", ignoreCase = true)
            }
        ) {
            return true
        }

        val htmlTag = node.htmlInfo?.tag?.lowercase()
        val htmlAttrs = node.htmlInfo?.attributes.orEmpty()
        val htmlType = htmlAttrs.firstOrNull { it.first.equals("type", true) }?.second?.lowercase()

        val isEditableText = node.className?.contains("EditText", ignoreCase = true) == true ||
            (htmlTag == "input" && (htmlType == null || htmlType in listOf("text", "email", "tel")))

        if (!isEditableText) return false

        val variation = node.inputType and InputType.TYPE_MASK_VARIATION
        if (variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
        ) {
            return true
        }

        val combinedMeta = listOfNotNull(
            node.idEntry,
            node.hint,
            htmlAttrs.firstOrNull { it.first.equals("name", true) }?.second,
            htmlAttrs.firstOrNull { it.first.equals("id", true) }?.second,
            htmlAttrs.firstOrNull { it.first.equals("autocomplete", true) }?.second
        ).joinToString(" ").lowercase()

        return combinedMeta.contains("user") ||
            combinedMeta.contains("login") ||
            combinedMeta.contains("name") ||
            combinedMeta.contains("email") ||
            combinedMeta.contains("account") ||
            combinedMeta.contains("المستخدم")
    }
}
