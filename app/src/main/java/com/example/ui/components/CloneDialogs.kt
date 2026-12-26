package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.CloneInstance
import com.example.data.model.EngineType
import com.example.data.presets.WebServiceCatalog
import com.example.engine.SlotRegistry
import com.example.engine.StorageInspector
import com.example.ui.CreateCloneRequest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCloneSheet(
    request: CreateCloneRequest,
    usedSlotsCount: Int,
    hasManagedProfile: Boolean,
    defaultDesktopUa: Boolean,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        displayName: String,
        engineType: EngineType,
        targetUrl: String,
        accentHex: Long,
        symbol: String,
        notificationsEnabled: Boolean,
        desktopUa: Boolean,
        plainPin: String?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var displayName by remember(request) { mutableStateOf("${request.sourceAppName} 2") }
    var engineType by remember(request) { mutableStateOf(request.suggestedEngine) }
    var targetUrl by remember(request) { mutableStateOf(request.defaultUrl) }
    var selectedColor by remember(request) { mutableLongStateOf(request.defaultAccentHex) }
    var badgeSymbol by remember(request) { mutableStateOf(request.defaultSymbol.take(2)) }
    var notificationsEnabled by remember { mutableStateOf(true) }
    var desktopUa by remember(request) { mutableStateOf(request.desktopPreferred || defaultDesktopUa) }
    var pinText by remember { mutableStateOf("") }

    val freeSlots = (SlotRegistry.MAX_CONCURRENT_SLOTS - usedSlotsCount).coerceAtLeast(0)
    val canSubmit = displayName.trim().isNotEmpty() && (
        (engineType == EngineType.WEB_SANDBOX && targetUrl.trim().isNotEmpty() && freeSlots > 0) ||
            engineType == EngineType.MANAGED_PROFILE
        )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CloneBadgeAvatar(
                    symbol = badgeSymbol.ifBlank { "X" },
                    accentColor = Color(selectedColor),
                    slotBadge = if (engineType == EngineType.WEB_SANDBOX) "#${(usedSlotsCount + 1).coerceAtMost(8)}" else "OS",
                    isLocked = pinText.length == 4,
                    size = 54.dp,
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) "إنشاء نسخة معزولة جديدة" else "Create Isolated Clone",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isArabic) {
                            "المساحات المتاحة الآن: $freeSlots من ${SlotRegistry.MAX_CONCURRENT_SLOTS}"
                        } else {
                            "Concurrent isolated slots free: $freeSlots / ${SlotRegistry.MAX_CONCURRENT_SLOTS}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (freeSlots > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (!request.isCustomWebApp) {
                Text(
                    text = if (isArabic) "محرك العزل" else "Isolation Engine",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (request.allowWebSandbox) {
                        FilterChip(
                            selected = engineType == EngineType.WEB_SANDBOX,
                            onClick = { engineType = EngineType.WEB_SANDBOX },
                            label = {
                                Text(if (isArabic) "مساحة ويب معزولة" else "Web Sandbox")
                            },
                            modifier = Modifier.testTag("engine_web_chip"),
                        )
                    }
                    FilterChip(
                        selected = engineType == EngineType.MANAGED_PROFILE,
                        onClick = { engineType = EngineType.MANAGED_PROFILE },
                        label = {
                            Text(if (isArabic) "ملف العمل (OS)" else "Managed Profile")
                        },
                        modifier = Modifier.testTag("engine_profile_chip"),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (engineType == EngineType.WEB_SANDBOX) {
                        if (isArabic) {
                            "يعمل في عملية Android مستقلة (:clone_slot) بمجلد بيانات وكوكيز منفصل تماماً عن التطبيق الأصلي."
                        } else {
                            "Runs in its own Android OS process (:clone_slot) with completely isolated cookies & storage."
                        }
                    } else {
                        if (hasManagedProfile) {
                            if (isArabic) {
                                "تم اكتشاف ملف عمل على الجهاز. سيتم ربط الاختصار بالتطبيق داخل ملف العمل."
                            } else {
                                "Secondary OS profile detected. Links directly to the app inside your Work Profile."
                            }
                        } else {
                            if (isArabic) {
                                "يتطلب إنشاء ملف العمل أولاً من تبويب «النظام» لتشغيل التطبيق الأصلي بحساب ثانٍ دون Root."
                            } else {
                                "Create the Android Managed Profile first in the System tab for native dual-account isolation."
                            }
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text(if (isArabic) "اسم النسخة" else "Clone Display Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clone_name_input"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (engineType == EngineType.WEB_SANDBOX) {
                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it },
                    label = { Text(if (isArabic) "الرابط الآمن (HTTPS)" else "Secure URL (HTTPS)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clone_url_input"),
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = badgeSymbol,
                    onValueChange = { if (it.length <= 2) badgeSymbol = it.uppercase() },
                    label = { Text(if (isArabic) "رمز الأيقونة" else "Badge") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = pinText,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinText = it },
                    label = { Text(if (isArabic) "قفل PIN (اختياري)" else "PIN Lock (4 digits)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.weight(1.4f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (isArabic) "لون التمييز" else "Accent Color",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WebServiceCatalog.accentPalette.forEach { hex ->
                    val selected = hex == selectedColor
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable { selectedColor = hex },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isArabic) "قناة إشعارات مستقلة لهذه النسخة" else "Dedicated notification channel",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = { notificationsEnabled = it },
                )
            }

            if (engineType == EngineType.WEB_SANDBOX) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isArabic) "وضع سطح المكتب (موصى به لواتساب ويب)" else "Desktop mode (recommended for WhatsApp Web)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = desktopUa,
                        onCheckedChange = { desktopUa = it },
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    onConfirm(
                        displayName.trim(),
                        engineType,
                        targetUrl.trim(),
                        selectedColor,
                        badgeSymbol.ifBlank { displayName.take(1).uppercase() },
                        notificationsEnabled,
                        desktopUa,
                        pinText.takeIf { it.length == 4 },
                    )
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_create_clone_button"),
            ) {
                Text(
                    text = if (isArabic) "إنشاء المساحة المعزولة" else "Create Isolated Space",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCloneSheet(
    clone: CloneInstance,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onSave: (CloneInstance) -> Unit,
    onTogglePin: () -> Unit,
    onUpdateLockPin: (String?) -> Unit,
    onSendTestAlert: () -> Unit,
    onClearCache: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(clone.id) { mutableStateOf(clone.displayName) }
    var symbol by remember(clone.id) { mutableStateOf(clone.badgeSymbol) }
    var selectedColor by remember(clone.id) { mutableLongStateOf(clone.accentColorHex) }
    var notifOn by remember(clone.id) { mutableStateOf(clone.notificationsEnabled) }
    var desktopUa by remember(clone.id) { mutableStateOf(clone.desktopUserAgent) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pinDialogOpen by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CloneBadgeAvatar(
                    symbol = symbol.ifBlank { "X" },
                    accentColor = Color(selectedColor),
                    slotBadge = if (clone.slotNumber > 0) "#${clone.slotNumber}" else "OS",
                    isLocked = !clone.pinHash.isNullOrBlank(),
                    size = 54.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = clone.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${StorageInspector.formatBytes(clone.storageBytes)} • ${
                            if (clone.slotNumber > 0) {
                                if (isArabic) "عملية #${clone.slotNumber}" else "Slot #${clone.slotNumber}"
                            } else {
                                if (isArabic) "ملف العمل" else "Managed Profile"
                            }
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onLaunch()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isArabic) "تشغيل" else "Launch")
                }
                OutlinedButton(
                    onClick = onTogglePin,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        if (clone.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (clone.isPinned) {
                            if (isArabic) "إلغاء التثبيت" else "Unpin"
                        } else {
                            if (isArabic) "تثبيت" else "Pin"
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isArabic) "الاسم" else "Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1.8f),
                )
                OutlinedTextField(
                    value = symbol,
                    onValueChange = { if (it.length <= 2) symbol = it.uppercase() },
                    label = { Text(if (isArabic) "الرمز" else "Badge") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WebServiceCatalog.accentPalette.forEach { hex ->
                    val selected = hex == selectedColor
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                if (selected) 3.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                CircleShape,
                            )
                            .clickable { selectedColor = hex },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isArabic) "إشعارات مستقلة" else "Isolated notifications")
                Switch(checked = notifOn, onCheckedChange = { notifOn = it })
            }
            if (clone.engineType == EngineType.WEB_SANDBOX) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (isArabic) "وضع سطح المكتب" else "Desktop User-Agent")
                    Switch(checked = desktopUa, onCheckedChange = { desktopUa = it })
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onSave(
                        clone.copy(
                            displayName = name.trim().ifBlank { clone.displayName },
                            badgeSymbol = symbol.trim().ifBlank { clone.badgeSymbol },
                            accentColorHex = selectedColor,
                            notificationsEnabled = notifOn,
                            desktopUserAgent = desktopUa,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isArabic) "حفظ التغييرات" else "Save Changes")
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onSendTestAlert,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "تجربة إشعار" else "Test Alert", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { pinDialogOpen = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (!clone.pinHash.isNullOrBlank()) {
                            if (isArabic) "إدارة القفل" else "PIN Lock"
                        } else {
                            if (isArabic) "قفل النسخة" else "Set PIN"
                        },
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (clone.engineType == EngineType.WEB_SANDBOX) {
                    OutlinedButton(
                        onClick = onClearCache,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "مسح الكاش" else "Clear Cache", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "حذف النسخة" else "Delete", maxLines = 1)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (isArabic) "حذف النسخة نهائياً؟" else "Delete Clone Permanently?") },
            text = {
                Text(
                    if (isArabic) {
                        "سيتم حذف «${clone.displayName}» ومسح جميع بياناتها المعزولة دون التأثير على التطبيق الأصلي أو النسخ الأخرى."
                    } else {
                        "Deletes '${clone.displayName}' and wipes its isolated directory without affecting the original app or other clones."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) {
                    Text(if (isArabic) "حذف" else "Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
        )
    }

    if (pinDialogOpen) {
        PinSetupDialog(
            title = if (isArabic) "رمز قفل النسخة (4 أرقام)" else "Clone PIN Lock (4 digits)",
            hasExistingPin = !clone.pinHash.isNullOrBlank(),
            isArabic = isArabic,
            onDismiss = { pinDialogOpen = false },
            onSave = { pin ->
                pinDialogOpen = false
                onUpdateLockPin(pin)
            },
        )
    }
}

@Composable
fun PinSetupDialog(
    title: String,
    hasExistingPin: Boolean,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                    label = { Text(if (isArabic) "4 أرقام" else "4 digits") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(pin) },
                enabled = pin.length == 4,
            ) {
                Text(if (isArabic) "حفظ" else "Save")
            }
        },
        dismissButton = {
            Row {
                if (hasExistingPin) {
                    TextButton(onClick = { onSave(null) }) {
                        Text(if (isArabic) "إزالة القفل" else "Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        },
    )
}
