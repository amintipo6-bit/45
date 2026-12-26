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
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppsFilter
import com.example.data.model.CompatibilityTier
import com.example.data.model.DiscoveredApp
import com.example.data.model.EngineType
import com.example.data.model.WebServicePreset
import com.example.data.presets.WebServiceCatalog
import com.example.ui.CreateCloneRequest
import com.example.ui.components.CloneBadgeAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun AppsCatalogScreen(
    discoveredApps: List<DiscoveredApp>,
    isLoading: Boolean,
    filter: AppsFilter,
    searchQuery: String,
    showSystemApps: Boolean,
    isArabic: Boolean,
    onFilterChange: (AppsFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleSystemApps: () -> Unit,
    onRefresh: () -> Unit,
    onRequestClone: (CreateCloneRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredApps = remember(discoveredApps, filter, searchQuery, showSystemApps) {
        discoveredApps.filter { app ->
            if (!showSystemApps && app.isSystemApp && app.presetUrl == null) return@filter false
            val matchesFilter = when (filter) {
                AppsFilter.ALL -> true
                AppsFilter.WEB_READY -> app.compatibility == CompatibilityTier.WEB_SANDBOX_AND_PROFILE
                AppsFilter.PROFILE_ONLY -> app.compatibility == CompatibilityTier.PROFILE_RECOMMENDED
                AppsFilter.RESTRICTED -> app.compatibility == CompatibilityTier.RESTRICTED_PROTECTED
            }
            val matchesSearch = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = if (isArabic) "الخدمات المتعددة الجاهزة" else "Instant Multi-Account Services",
                subtitle = if (isArabic) {
                    "تعمل فوراً بعمليات منفصلة (:clone_slot) وحسابات مستقلة"
                } else {
                    "Launch immediately inside isolated OS processes"
                },
                trailing = {
                    OutlinedButton(
                        onClick = {
                            onRequestClone(
                                CreateCloneRequest(
                                    packageName = "custom.web.sandbox",
                                    sourceAppName = if (isArabic) "تطبيق ويب مخصص" else "Custom Web App",
                                    defaultUrl = "https://",
                                    defaultAccentHex = 0xFF00B8D4,
                                    defaultSymbol = "W",
                                    suggestedEngine = EngineType.WEB_SANDBOX,
                                    allowWebSandbox = true,
                                    isCustomWebApp = true,
                                ),
                            )
                        },
                        modifier = Modifier.testTag("custom_web_app_btn"),
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isArabic) "رابط مخصص" else "Custom URL")
                    }
                },
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WebServiceCatalog.presets.forEach { preset ->
                    PresetServiceCard(
                        preset = preset,
                        isArabic = isArabic,
                        onClick = {
                            onRequestClone(
                                CreateCloneRequest(
                                    packageName = preset.packageName,
                                    sourceAppName = if (isArabic) preset.nameAr else preset.nameEn,
                                    defaultUrl = preset.url,
                                    defaultAccentHex = preset.accentColorHex,
                                    defaultSymbol = preset.symbol,
                                    suggestedEngine = EngineType.WEB_SANDBOX,
                                    allowWebSandbox = true,
                                    desktopPreferred = preset.desktopPreferred,
                                ),
                            )
                        },
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(
                title = if (isArabic) "التطبيقات المثبتة (${filteredApps.size})" else "Installed Apps (${filteredApps.size})",
                subtitle = if (isArabic) {
                    "تم الاكتشاف عبر Android PackageManager الرسمي"
                } else {
                    "Discovered via Android PackageManager"
                },
                trailing = {
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("refresh_apps_btn")) {
                        Icon(Icons.Filled.Refresh, contentDescription = if (isArabic) "تحديث القائمة" else "Refresh apps")
                    }
                },
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(if (isArabic) "ابحث بالاسم أو الحزمة..." else "Search by name or package...")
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
                    .testTag("apps_search_input"),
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
                    selected = filter == AppsFilter.ALL,
                    onClick = { onFilterChange(AppsFilter.ALL) },
                    label = { Text(if (isArabic) "الكل" else "All") },
                )
                FilterChip(
                    selected = filter == AppsFilter.WEB_READY,
                    onClick = { onFilterChange(AppsFilter.WEB_READY) },
                    label = { Text(if (isArabic) "مساحات متعددة" else "Multi-Space") },
                )
                FilterChip(
                    selected = filter == AppsFilter.PROFILE_ONLY,
                    onClick = { onFilterChange(AppsFilter.PROFILE_ONLY) },
                    label = { Text(if (isArabic) "ملف العمل" else "Work Profile") },
                )
                FilterChip(
                    selected = filter == AppsFilter.RESTRICTED,
                    onClick = { onFilterChange(AppsFilter.RESTRICTED) },
                    label = { Text(if (isArabic) "محمية/مقيدة" else "Restricted") },
                )
                FilterChip(
                    selected = showSystemApps,
                    onClick = onToggleSystemApps,
                    label = { Text(if (isArabic) "تطبيقات النظام" else "System Apps") },
                )
            }
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filteredApps.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isArabic) {
                            "لم يتم العثور على تطبيقات مطابقة. يمكنك دائماً استخدام الخدمات الجاهزة أعلاه."
                        } else {
                            "No matching installed apps found. You can always clone any ready service above."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                DiscoveredAppRow(
                    app = app,
                    isArabic = isArabic,
                    onCloneClick = {
                        val preset = WebServiceCatalog.byPackage[app.packageName]
                        onRequestClone(
                            CreateCloneRequest(
                                packageName = app.packageName,
                                sourceAppName = app.label,
                                defaultUrl = app.presetUrl.orEmpty(),
                                defaultAccentHex = app.accentColorHex,
                                defaultSymbol = preset?.symbol ?: app.label.take(1).uppercase(),
                                suggestedEngine = if (app.presetUrl != null) EngineType.WEB_SANDBOX else EngineType.MANAGED_PROFILE,
                                allowWebSandbox = app.presetUrl != null,
                                desktopPreferred = preset?.desktopPreferred == true,
                            ),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun PresetServiceCard(
    preset: WebServicePreset,
    isArabic: Boolean,
    onClick: () -> Unit,
) {
    val accent = Color(preset.accentColorHex)
    Card(
        modifier = Modifier
            .width(122.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("preset_${preset.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CloneBadgeAvatar(
                symbol = preset.symbol,
                accentColor = accent,
                slotBadge = "+",
                size = 46.dp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isArabic) preset.nameAr else preset.nameEn,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (isArabic) "عزل فوري" else "Instant",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Composable
private fun DiscoveredAppRow(
    app: DiscoveredApp,
    isArabic: Boolean,
    onCloneClick: () -> Unit,
) {
    val tierColor = when (app.compatibility) {
        CompatibilityTier.WEB_SANDBOX_AND_PROFILE -> MaterialTheme.colorScheme.tertiary
        CompatibilityTier.PROFILE_RECOMMENDED -> MaterialTheme.colorScheme.primary
        CompatibilityTier.RESTRICTED_PROTECTED -> Color(0xFFF59E0B)
    }
    val tierLabel = when (app.compatibility) {
        CompatibilityTier.WEB_SANDBOX_AND_PROFILE -> if (isArabic) "متوافق بالكامل" else "Full Isolation"
        CompatibilityTier.PROFILE_RECOMMENDED -> if (isArabic) "ملف العمل" else "Work Profile"
        CompatibilityTier.RESTRICTED_PROTECTED -> if (isArabic) "محمي/مقيد" else "Protected"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (app.iconBitmap != null) {
                    Image(
                        bitmap = app.iconBitmap.asImageBitmap(),
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                } else {
                    CloneBadgeAvatar(
                        symbol = app.label.take(1).uppercase(),
                        accentColor = Color(app.accentColorHex),
                        size = 48.dp,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${app.packageName} • v${app.versionName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(text = tierLabel, color = tierColor)
                        if (app.isInstalledInManagedProfile) {
                            StatusPill(
                                text = if (isArabic) "موجود بملف العمل" else "In Work Profile",
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = onCloneClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("clone_app_btn_${app.packageName}"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isArabic) "نسخ" else "Clone", maxLines = 1)
                }
            }

            if (app.compatibility == CompatibilityTier.RESTRICTED_PROTECTED) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) app.reasonAr else app.reasonEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
