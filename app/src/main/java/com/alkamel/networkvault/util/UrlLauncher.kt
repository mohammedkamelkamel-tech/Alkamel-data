package com.alkamel.networkvault.util

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import java.net.URI

object UrlLauncher {

    fun ensureScheme(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        val lower = trimmed.lowercase()
        val hasScheme = lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("ftp://") ||
            lower.startsWith("ftps://") ||
            lower.startsWith("sftp://") ||
            lower.startsWith("ssh://")
        return if (hasScheme) trimmed else "http://$trimmed"
    }

    fun openInBrowser(context: Context, rawUrl: String) {
        val normalized = ensureScheme(rawUrl)
        if (normalized.isBlank()) {
            Toast.makeText(context, "الرابط فارغ", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح الرابط في المتصفح", Toast.LENGTH_SHORT).show()
        }
    }

    fun copyToClipboard(
        context: Context,
        label: String,
        value: String,
        isSensitive: Boolean = false,
        toastMessage: String = "تم النسخ إلى الحافظة"
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, value)
        if (isSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    fun normalizeUrlKey(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            val withScheme = ensureScheme(trimmed)
            val uri = URI(withScheme)
            val scheme = (uri.scheme ?: "http").lowercase()
            val host = (uri.host ?: trimmed).lowercase().removePrefix("www.")
            val port = if (uri.port != -1 && !(scheme == "http" && uri.port == 80) && !(scheme == "https" && uri.port == 443)) {
                ":${uri.port}"
            } else {
                ""
            }
            "$scheme://$host$port"
        } catch (_: Exception) {
            trimmed.lowercase().trimEnd('/')
        }
    }

    fun extractHostOnly(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            val uri = URI(ensureScheme(trimmed))
            (uri.host ?: trimmed).removePrefix("www.")
        } catch (_: Exception) {
            trimmed
                .substringAfter("://", trimmed)
                .substringBefore("/")
                .substringBefore(":")
                .removePrefix("www.")
        }
    }

    fun extractHostDisplay(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return "جهاز شبكة"
        return try {
            val uri = URI(ensureScheme(trimmed))
            val host = uri.host ?: return trimmed
            if (uri.port != -1) "$host:${uri.port}" else host
        } catch (_: Exception) {
            trimmed.substringAfter("://", trimmed).substringBefore("/")
        }
    }
}
