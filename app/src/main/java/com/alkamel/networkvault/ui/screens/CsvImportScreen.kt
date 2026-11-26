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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alkamel.networkvault.data.model.DeviceCategory
import com.alkamel.networkvault.ui.components.LtrMonospaceText
import com.alkamel.networkvault.ui.components.formatAccountCountArabic
import com.alkamel.networkvault.ui.theme.AccentAmber
import com.alkamel.networkvault.ui.theme.AccentEmerald
import com.alkamel.networkvault.util.ImportedDeviceGroup

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvImportScreen(
    pendingGroups: List<ImportedDeviceGroup>,
    onPickCsvFile: () -> Unit,
    onUpdateGroup: (groupId: String, title: String?, category: DeviceCategory?, selected: Boolean?) -> Unit,
    onToggleSelectAll: (Boolean) -> Unit,
    onCommitImport: () -> Unit,
    onBack: () -> Unit
) {
    val selectedGroups = pendingGroups.filter { it.selected && it.newAccountsCount > 0 }
    val newDevicesCount = selectedGroups.count { !it.isExistingDevice }
    val mergedDevicesCount = selectedGroups.count { it.isExistingDevice }
    val newAccountsCount = selectedGroups.sumOf { it.newAccountsCount }
    val skippedDuplicatesCount = pendingGroups.sumOf { it.totalSkippedDuplicates }
    val selectableCount = pendingGroups.count { it.newAccountsCount > 0 }
    val allSelected = selectableCount > 0 && selectedGroups.size == selectableCount

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "استيراد Chrome CSV",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    TextButton(onClick = onPickCsvFile) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("اختيار ملف")
                    }
                }
            )
        },
        bottomBar = {
            if (pendingGroups.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$newDevicesCount جهاز جديد · ${formatAccountCountArabic(newAccountsCount)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    if (mergedDevicesCount > 0) {
                                        append("دمج مع $mergedDevicesCount جهاز موجود")
                                    }
                                    if (skippedDuplicatesCount > 0) {
                                        if (isNotEmpty()) append(" · ")
                                        append("تجاوز $skippedDuplicatesCount مكرر")
                                    }
                                    if (isEmpty()) {
                                        append("جاهز للحفظ في قاعدة البيانات")
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onCommitImport,
                            enabled = selectedGroups.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حفظ الاستيراد")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (pendingGroups.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "استيراد ذكي من Google Passwords CSV",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "يتم قراءة ملف CSV بترميز UTF-8 ومعالجة الفواصل داخل النصوص المحاطة بعلامات اقتباس، وتجميع الحسابات المشتركة في نفس الرابط أو الـ IP تحت جهاز واحد مع تجاوز المكررات تلقائياً.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onPickCsvFile,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اختر ملف Chrome Passwords (.csv)")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ملخص المعاينة قبل الحفظ",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = { onToggleSelectAll(!allSelected) },
                                    enabled = selectableCount > 0,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (allSelected) "إلغاء تحديد الكل" else "تحديد الكل")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SummaryMetric(
                                    label = "أجهزة جديدة",
                                    value = "$newDevicesCount",
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetric(
                                    label = "حسابات جديدة",
                                    value = "$newAccountsCount",
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetric(
                                    label = "مكررات متجاوزة",
                                    value = "$skippedDuplicatesCount",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                items(pendingGroups, key = { it.groupId }) { group ->
                    val hasNewAccounts = group.newAccountsCount > 0
                    val statusText = when {
                        !hasNewAccounts -> "جميع حساباته موجودة مسبقاً (سيتم تجاوزه)"
                        group.isExistingDevice -> "جهاز موجود في الخزنة · سيتم دمج ${formatAccountCountArabic(group.newAccountsCount)}"
                        else -> "جهاز جديد · ${formatAccountCountArabic(group.newAccountsCount)}"
                    }
                    val statusColor = when {
                        !hasNewAccounts -> MaterialTheme.colorScheme.onSurfaceVariant
                        group.isExistingDevice -> AccentAmber
                        else -> AccentEmerald
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (group.selected && hasNewAccounts) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = group.selected && hasNewAccounts,
                                    enabled = hasNewAccounts,
                                    onCheckedChange = { checked ->
                                        onUpdateGroup(group.groupId, null, null, checked)
                                    }
                                )
                                OutlinedTextField(
                                    value = group.title,
                                    onValueChange = { newTitle ->
                                        onUpdateGroup(group.groupId, newTitle, null, null)
                                    },
                                    label = { Text("اسم الجهاز") },
                                    singleLine = true,
                                    enabled = hasNewAccounts,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor,
                                fontWeight = FontWeight.SemiBold
                            )

                            LtrMonospaceText(
                                text = group.url,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12,
                                maxLines = 2
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(DeviceCategory.entries) { cat ->
                                    FilterChip(
                                        selected = group.category == cat,
                                        enabled = hasNewAccounts,
                                        onClick = {
                                            onUpdateGroup(group.groupId, null, cat, null)
                                        },
                                        label = { Text(cat.dbValue) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }

                            val newUsers = group.accounts.filter { !it.isDuplicateInVault }
                            if (newUsers.isNotEmpty()) {
                                Text(
                                    text = "الحسابات الجديدة: " +
                                        newUsers.joinToString(" ، ") { it.username.ifBlank { "(بدون اسم)" } },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (group.totalSkippedDuplicates > 0) {
                                Text(
                                    text = "تم تجاوز ${group.totalSkippedDuplicates} حساب مكرر لنفس الجهاز واسم المستخدم",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
