package com.alkamel.networkvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.alkamel.networkvault.data.local.entity.CredentialEntity
import com.alkamel.networkvault.data.local.entity.DeviceWithCredentials
import com.alkamel.networkvault.data.model.DeviceCategory
import com.alkamel.networkvault.ui.components.ConfirmDeleteDialog
import com.alkamel.networkvault.ui.components.CredentialCard
import com.alkamel.networkvault.ui.components.LtrMonospaceText
import com.alkamel.networkvault.ui.components.categoryColor
import com.alkamel.networkvault.ui.components.categoryIcon
import com.alkamel.networkvault.ui.components.formatAccountCountArabic
import com.alkamel.networkvault.ui.theme.AccentAmber
import com.alkamel.networkvault.ui.theme.AccentRose
import com.alkamel.networkvault.util.UrlLauncher

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailSheet(
    item: DeviceWithCredentials,
    onDismiss: () -> Unit,
    onEditDevice: () -> Unit,
    onDeleteDevice: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddCredential: (label: String, username: String, password: String) -> Unit,
    onUpdateCredential: (CredentialEntity) -> Unit,
    onDeleteCredential: (CredentialEntity) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val category = DeviceCategory.fromDbValue(item.device.category)
    val accent = categoryColor(category)

    var showDeleteDeviceDialog by remember { mutableStateOf(false) }
    var credentialToDelete by remember { mutableStateOf<CredentialEntity?>(null) }
    var credentialToEdit by remember { mutableStateOf<CredentialEntity?>(null) }
    var showAddCredentialDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = category.arabicLabel,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.device.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${category.dbValue} · ${formatAccountCountArabic(item.credentials.size)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (item.device.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "المفضلة",
                        tint = if (item.device.isFavorite) AccentAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // URL / IP Box + Open in browser
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الرابط أو عنوان الـ IP",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        LtrMonospaceText(
                            text = item.device.url,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14,
                            maxLines = 2
                        )
                    }
                    IconButton(
                        onClick = {
                            UrlLauncher.copyToClipboard(
                                context = context,
                                label = "الرابط",
                                value = item.device.url,
                                toastMessage = "تم نسخ الرابط"
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "نسخ الرابط",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { UrlLauncher.openInBrowser(context, item.device.url) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فتح في المتصفح")
                }
                OutlinedButton(
                    onClick = onEditDevice,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تعديل")
                }
                OutlinedButton(
                    onClick = { showDeleteDeviceDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRose),
                    border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف", modifier = Modifier.size(18.dp))
                }
            }

            if (item.device.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "ملاحظات الجهاز",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.device.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(14.dp))

            // Accounts Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "الحسابات المرتبطة (${item.credentials.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { showAddCredentialDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة حساب")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (item.credentials.isEmpty()) {
                Text(
                    text = "لا توجد حسابات مسجلة لهذا الجهاز بعد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item.credentials.forEach { cred ->
                        CredentialCard(
                            credential = cred,
                            onEdit = { credentialToEdit = cred },
                            onDelete = { credentialToDelete = cred }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDeviceDialog) {
        ConfirmDeleteDialog(
            title = "تأكيد حذف الجهاز",
            message = "هل أنت متأكد من حذف «${item.device.title}» وجميع الحسابات المرتبطة به نهائياً؟",
            onConfirm = {
                showDeleteDeviceDialog = false
                onDeleteDevice()
            },
            onDismiss = { showDeleteDeviceDialog = false }
        )
    }

    credentialToDelete?.let { cred ->
        ConfirmDeleteDialog(
            title = "تأكيد حذف الحساب",
            message = "هل تريد حذف حساب «${cred.username}» من هذا الجهاز؟",
            onConfirm = {
                credentialToDelete = null
                onDeleteCredential(cred)
            },
            onDismiss = { credentialToDelete = null }
        )
    }

    if (showAddCredentialDialog) {
        CredentialFormDialog(
            title = "إضافة حساب جديد",
            initialLabel = "",
            initialUsername = "",
            initialPassword = "",
            onSave = { label, username, password ->
                showAddCredentialDialog = false
                onAddCredential(label, username, password)
            },
            onDismiss = { showAddCredentialDialog = false }
        )
    }

    credentialToEdit?.let { cred ->
        CredentialFormDialog(
            title = "تعديل الحساب",
            initialLabel = cred.label,
            initialUsername = cred.username,
            initialPassword = cred.password,
            onSave = { label, username, password ->
                credentialToEdit = null
                onUpdateCredential(
                    cred.copy(
                        label = label.trim(),
                        username = username.trim(),
                        password = password
                    )
                )
            },
            onDismiss = { credentialToEdit = null }
        )
    }
}

@Composable
private fun CredentialFormDialog(
    title: String,
    initialLabel: String,
    initialUsername: String,
    initialPassword: String,
    onSave: (label: String, username: String, password: String) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf(initialLabel) }
    var username by remember { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf(initialPassword) }
    var showPassword by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("وصف الحساب (مثل: حساب الإدارة الرئيسي)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username / اسم المستخدم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password / كلمة المرور") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "إظهار/إخفاء"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(label, username, password) },
                enabled = username.isNotBlank() || password.isNotBlank()
            ) {
                Text("حفظ", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
