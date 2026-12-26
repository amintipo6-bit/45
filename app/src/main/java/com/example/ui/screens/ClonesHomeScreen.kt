package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CloneInstance
import com.example.data.model.DiagnosticReport
import com.example.data.model.EngineType
import com.example.data.model.HomeFilter
import com.example.engine.SlotRegistry
import com.example.engine.StorageInspector
import com.example.ui.components.CloneBadgeAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun ClonesHomeScreen(
    clones: List<CloneInstance>,
    diagnostics: DiagnosticReport?,
    filter: HomeFilter,
    searchQuery: String,
    compactGrid: Boolean,
    isArabic: Boolean,
    onFilterChange: (HomeFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onLaunchClone: (CloneInstance) -> Unit,
    onEditClone: (CloneInstance) -> Unit,
    onExploreApps: () -> Unit,
    onOpenSystem: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val usedSlots = remember(clones) {
        clones.count { it.engineType == EngineType.WEB_SANDBOX && it.slotNumber > 0 }
    }
    val totalStorage = remember(clones) {
        clones.sumOf { it.storageBytes }
    }
    val filteredClones = remember(clones, filter, searchQuery) {
        clones.filter { clone ->
            val matchesFilter = when (filter) {
                HomeFilter.ALL -> true
                HomeFilter.WEB_SANDBOX -> clone.engineType == EngineType.WEB_SANDBOX
                HomeFilter.MANAGED_PROFILE -> clone.engineType == EngineType.MANAGED_PROFILE
                HomeFilter.PINNED -> clone.isPinned
            }
            val matchesSearch = searchQuery.isBlank() ||
                clone.displayName.contains(searchQuery, ignoreCase = true) ||
                clone.sourceAppName.contains(searchQuery, ignoreCase = true) ||
                clone.packageName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HeroIsolationCard(
                diagnostics = diagnostics,
                cloneCount = clones.size,
                usedSlots = usedSlots,
                totalStorageBytes = totalStorage,
                isArabic = isArabic,
                onClick = onOpenSystem,
            )
        }

        if (clones.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(if (isArabic) "ابحث في النسخ المعزولة..." else "Search isolated clones...")
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input"),
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = filter == HomeFilter.ALL,
                        onClick = { onFilterChange(HomeFilter.ALL) },
                        label = { Text(if (isArabic) "الكل (${clones.size})" else "All (${clones.size})") },
                    )
                    FilterChip(
                        selected = filter == HomeFilter.WEB_SANDBOX,
                        onClick = { onFilterChange(HomeFilter.WEB_SANDBOX) },
                        label = { Text(if (isArabic) "مساحات معزولة" else "Web Sandbox") },
                    )
                    FilterChip(
                        selected = filter == HomeFilter.MANAGED_PROFILE,
                        onClick = { onFilterChange(HomeFilter.MANAGED_PROFILE) },
                        label = { Text(if (isArabic) "ملف العمل" else "Work Profile") },
                    )
                    FilterChip(
                        selected = filter == HomeFilter.PINNED,
                        onClick = { onFilterChange(HomeFilter.PINNED) },
                        label = { Text(if (isArabic) "المثبتة" else "Pinned") },
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = if (isArabic) "النسخ النشطة" else "Active Clones",
                subtitle = if (isArabic) {
                    "كل نسخة تعمل ببيانات وإعدادات مستقلة دون Root"
                } else {
                    "Each instance runs with isolated data — zero Root"
                },
            )
        }

        if (filteredClones.isEmpty()) {
            item {
                EmptyClonesState(
                    hasAnyClones = clones.isNotEmpty(),
                    isArabic = isArabic,
                    onAction = if (clones.isEmpty()) onExploreApps else { { onFilterChange(HomeFilter.ALL); onSearchChange("") } },
                )
            }
        } else if (compactGrid) {
            val chunked = filteredClones.chunked(2)
            items(chunked, key = { pair -> pair.joinToString("-") { it.id } }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { clone ->
                        CloneGridCard(
                            clone = clone,
                            isArabic = isArabic,
                            onLaunch = { onLaunchClone(clone) },
                            onEdit = { onEditClone(clone) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(filteredClones, key = { it.id }) { clone ->
                CloneListCard(
                    clone = clone,
                    isArabic = isArabic,
                    onLaunch = { onLaunchClone(clone) },
                    onEdit = { onEditClone(clone) },
                )
            }
        }
    }
}

@Composable
private fun HeroIsolationCard(
    diagnostics: DiagnosticReport?,
    cloneCount: Int,
    usedSlots: Int,
    totalStorageBytes: Long,
    isArabic: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("hero_status_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A141D)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(178.dp)) {
            Image(
                painter = painterResource(id = R.drawable.hero_isolation_banner_1798309029856),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xE6070D13),
                                Color(0xB309121B),
                                Color(0x7309121B),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = Color(0xFF3FE0A8),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "عزل حقيقي بدون Root" else "True Root-Free Isolation",
                            color = Color(0xFF3FE0A8),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "Android ${diagnostics?.androidVersion ?: "15"}",
                            color = Color.White,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                Column {
                    Text(
                        text = if (isArabic) "مساحات متعددة الحسابات" else "Multi-Account Workspaces",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (diagnostics?.isInfinixOrXos == true) {
                            diagnostics.xosVersionLabel ?: "Infinix / XOS Ready"
                        } else {
                            "${diagnostics?.manufacturer ?: "Android"} ${diagnostics?.model.orEmpty()}".trim()
                        },
                        color = Color(0xFFB4CBD9),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeroMetricChip(
                        icon = Icons.Filled.ContentCopy,
                        label = "$usedSlots/${SlotRegistry.MAX_CONCURRENT_SLOTS}",
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricChip(
                        icon = Icons.Filled.Storage,
                        label = StorageInspector.formatBytes(totalStorageBytes),
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricChip(
                        icon = Icons.Filled.Memory,
                        label = diagnostics?.let { "${it.availableRamMb} MB" } ?: "$cloneCount",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Color(0xFF10202C).copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF26E1FF),
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = Color.White,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CloneListCard(
    clone: CloneInstance,
    isArabic: Boolean,
    onLaunch: () -> Unit,
    onEdit: () -> Unit,
) {
    val accent = Color(clone.accentColorHex)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onLaunch)
            .testTag("clone_card_${clone.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CloneBadgeAvatar(
                symbol = clone.badgeSymbol,
                accentColor = accent,
                slotBadge = if (clone.slotNumber > 0) "#${clone.slotNumber}" else "OS",
                isLocked = !clone.pinHash.isNullOrBlank(),
                size = 54.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = clone.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (clone.isPinned) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        text = if (clone.engineType == EngineType.WEB_SANDBOX) {
                            if (isArabic) "مساحة #${clone.slotNumber}" else "Slot #${clone.slotNumber}"
                        } else {
                            if (isArabic) "ملف العمل" else "Work OS"
                        },
                        color = accent,
                    )
                    Text(
                        text = StorageInspector.formatBytes(clone.storageBytes),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = if (clone.notificationsEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = if (clone.notificationsEnabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("clone_edit_${clone.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = if (isArabic) "إدارة النسخة" else "Manage clone",
                )
            }

            FilledTonalIconButton(
                onClick = onLaunch,
                modifier = Modifier.testTag("clone_launch_${clone.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = if (isArabic) "تشغيل" else "Launch",
                )
            }
        }
    }
}

@Composable
private fun CloneGridCard(
    clone: CloneInstance,
    isArabic: Boolean,
    onLaunch: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(clone.accentColorHex)
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onLaunch),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Manage", modifier = Modifier.size(18.dp))
                }
                CloneBadgeAvatar(
                    symbol = clone.badgeSymbol,
                    accentColor = accent,
                    slotBadge = if (clone.slotNumber > 0) "#${clone.slotNumber}" else "OS",
                    isLocked = !clone.pinHash.isNullOrBlank(),
                    size = 56.dp,
                    modifier = Modifier.align(Alignment.Center).padding(top = 6.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = clone.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            StatusPill(
                text = if (clone.engineType == EngineType.WEB_SANDBOX) {
                    if (isArabic) "عملية #${clone.slotNumber}" else "Slot #${clone.slotNumber}"
                } else {
                    if (isArabic) "ملف العمل" else "Work OS"
                },
                color = accent,
            )
        }
    }
}

@Composable
private fun EmptyClonesState(
    hasAnyClones: Boolean,
    isArabic: Boolean,
    onAction: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (hasAnyClones) {
                    if (isArabic) "لا توجد نتائج مطابقة" else "No matching clones"
                } else {
                    if (isArabic) "ابدأ بإنشاء أول نسخة معزولة" else "Create your first isolated clone"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (hasAnyClones) {
                    if (isArabic) "جرّب تغيير الفلتر أو البحث" else "Try clearing your filter or search"
                } else {
                    if (isArabic) {
                        "اختر من التطبيقات المثبتة أو خدمات التواصل الجاهزة لتشغيل حسابات متعددة ببيانات منفصلة تماماً."
                    } else {
                        "Pick an installed app or ready multi-account service to run separate accounts with completely isolated storage."
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.testTag("empty_state_action_btn"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (hasAnyClones) {
                        if (isArabic) "عرض الكل" else "Show All"
                    } else {
                        if (isArabic) "تصفح التطبيقات للاستنساخ" else "Browse Apps to Clone"
                    },
                )
            }
        }
    }
}
