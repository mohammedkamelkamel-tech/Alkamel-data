package com.alkamel.networkvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.alkamel.networkvault.data.local.entity.CredentialEntity
import com.alkamel.networkvault.data.local.entity.DeviceWithCredentials
import com.alkamel.networkvault.data.model.DeviceCategory
import com.alkamel.networkvault.ui.components.categoryColor
import com.alkamel.networkvault.ui.components.categoryIcon
import com.alkamel.networkvault.ui.theme.AccentAmber
import com.alkamel.networkvault.ui.theme.AccentRose
import java.util.UUID

private data class CredentialDraft(
    val tempId: String = UUID.randomUUID().toString(),
    val label: String = "",
    val username: String = "",
    val password: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditDeviceScreen(
    existingItem: DeviceWithCredentials?,
    onBack: () -> Unit,
    onSave: (
        existingId: Long,
        title: String,
        url: String,
        category: DeviceCategory,
        notes: String,
        isFavorite: Boolean,
        createdAt: Long,
        credentials: List<CredentialEntity>
    ) -> Unit
) {
    var title by remember(existingItem) { mutableStateOf(existingItem?.device?.title.orEmpty()) }
    var url by remember(existingItem) { mutableStateOf(existingItem?.device?.url.orEmpty()) }
    var notes by remember(existingItem) { mutableStateOf(existingItem?.device?.notes.orEmpty()) }
    var isFavorite by remember(existingItem) { mutableStateOf(existingItem?.device?.isFavorite ?: false) }
    var category by remember(existingItem) {
        mutableStateOf(
            if (existingItem != null) {
                DeviceCategory.fromDbValue(existingItem.device.category)
            } else {
                DeviceCategory.MIKROTIK
            }
        )
    }
    var userManuallyPickedCategory by remember(existingItem) { mutableStateOf(existingItem != null) }

    val drafts = remember(existingItem) {
        mutableStateListOf<CredentialDraft>().apply {
            val existingCreds = existingItem?.credentials.orEmpty()
            if (existingCreds.isNotEmpty()) {
                addAll(
                    existingCreds.map {
                        CredentialDraft(
                            label = it.label,
                            username = it.username,
                            password = it.password
                        )
                    }
                )
            } else {
                add(CredentialDraft(label = "حساب الإدارة الرئيسي"))
            }
        }
    }

    val canSave = title.isNotBlank() && url.isNotBlank()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (existingItem == null) "إضافة جهاز جديد" else "تعديل بيانات الجهاز",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { isFavorite = !isFavorite }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "تثبيت في المفضلة",
                            tint = if (isFavorite) AccentAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("الاسم المخصص للجهاز أو الموقع *") },
                placeholder = { Text("مثلاً: مايكروتك الرئيسي، نانو برج الشمال، بوابة الدمج") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { newUrl ->
                        url = newUrl
                        if (!userManuallyPickedCategory && newUrl.isNotBlank()) {
                            category = DeviceCategory.detectCategory(
                                url = newUrl,
                                name = title,
                                usernames = drafts.map { it.username }
                            )
                        }
                    },
                    label = { Text("URL / IP Address & Port *") },
                    placeholder = { Text("http://192.168.88.1:8080") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "التصنيف",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    contentPadding = PaddingValues(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(DeviceCategory.entries) { cat ->
                        val selected = category == cat
                        val catColor = categoryColor(cat)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                category = cat
                                userManuallyPickedCategory = true
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIcon(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else catColor
                                )
                            },
                            label = { Text("${cat.arabicLabel} (${cat.dbValue})") },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات إضافية (البرج، المنطقة، رقم المنفذ، التشفير)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Multiple Accounts Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "حسابات الدخول (${drafts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { drafts.add(CredentialDraft(label = "حساب إضافي #${drafts.size + 1}")) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة حساب آخر")
                }
            }

            drafts.forEachIndexed { index, draft ->
                var showPass by remember(draft.tempId) { mutableStateOf(false) }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "حساب #${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (drafts.size > 1) {
                                IconButton(
                                    onClick = { drafts.removeAt(index) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "حذف الحساب",
                                        tint = AccentRose,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = draft.label,
                            onValueChange = { drafts[index] = draft.copy(label = it) },
                            label = { Text("وصف الحساب (مثل: إدارة، مراقبة، فني)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = draft.username,
                                onValueChange = { drafts[index] = draft.copy(username = it) },
                                label = { Text("Username") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draft.password,
                                onValueChange = { drafts[index] = draft.copy(password = it) },
                                label = { Text("Password") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPass = !showPass }) {
                                        Icon(
                                            imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "إظهار/إخفاء"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    val mappedCredentials = drafts.map {
                        CredentialEntity(
                            deviceId = existingItem?.device?.id ?: 0L,
                            label = it.label.trim(),
                            username = it.username.trim(),
                            password = it.password
                        )
                    }
                    onSave(
                        existingItem?.device?.id ?: 0L,
                        title,
                        url,
                        category,
                        notes,
                        isFavorite,
                        existingItem?.device?.createdAt ?: System.currentTimeMillis(),
                        mappedCredentials
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (existingItem == null) "حفظ الجهاز والحسابات" else "حفظ التعديلات",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
