package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserUrlUtils
import com.example.browser.TabSession
import com.example.data.db.CustomBlockRuleEntity
import com.example.data.db.SitePermissionType
import com.example.data.settings.BrowserSettings
import com.example.security.DomainPrivacyReport
import com.example.security.SecurityRiskLevel
import com.example.ui.NovaBrowserViewModel
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.novaOutlinedTextFieldColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SecurityDashboardScreen(
    settings: BrowserSettings,
    activeTab: TabSession,
    blockRules: List<CustomBlockRuleEntity>,
    sitePermissions: List<com.example.data.db.SitePermissionEntity>,
    domainReports: Map<String, DomainPrivacyReport>,
    viewModel: NovaBrowserViewModel,
    onBack: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val scrollState = rememberScrollState()
    var newDomainInput by remember { mutableStateOf("") }
    var isExceptionInput by remember { mutableStateOf(false) }

    val allProtectionsOn = settings.safeBrowsingEnabled &&
        settings.adBlockerEnabled &&
        settings.trackerProtectionEnabled &&
        settings.httpsOnlyWarning

    val lastCheckText = remember(settings.lastSecurityCheckTimestamp) {
        if (settings.lastSecurityCheckTimestamp <= 0L) {
            "No URL check run yet"
        } else {
            SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault())
                .format(Date(settings.lastSecurityCheckTimestamp))
        }
    }

    val sortedReports = remember(domainReports) {
        domainReports.values.sortedByDescending { it.trackersBlocked + it.adsBlocked }.take(12)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    modifier = Modifier.testTag("security_back_button")
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Security Dashboard",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(shape = RoundedCornerShape(24.dp), elevated = true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeColor = if (allProtectionsOn) glass.successColor else glass.warningColor
                        Surface(
                            shape = CircleShape,
                            color = if (allProtectionsOn) glass.successContainer else glass.warningContainer,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (allProtectionsOn) "All Shields Active" else "Partial Protection Active",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Last check: $lastCheckText",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Uses verified URLhaus lookups + Android Safe Browsing alongside local heuristics.",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accent
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatGlassTile("Ads Blocked", settings.totalAdsBlocked.toString(), glass.accent, Modifier.weight(1f))
                    StatGlassTile("Trackers Blocked", settings.totalTrackersBlocked.toString(), glass.successColor, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatGlassTile("Threats Blocked", settings.totalDangerousUrlsBlocked.toString(), glass.errorColor, Modifier.weight(1f))
                    StatGlassTile("Subresources Blocked", settings.totalBlockedSubresources.toString(), glass.warningColor, Modifier.weight(1f))
                }

                // Current Connection + TLS Details
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Active Tab Connection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (activeTab.isHomePage || activeTab.url.isBlank()) {
                            Text("On NOVA Home (local screen)", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (activeTab.isSecureHttps) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (activeTab.isSecureHttps) glass.successColor else glass.warningColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (activeTab.isSecureHttps) "HTTPS Encrypted Connection" else "Insecure HTTP Connection",
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = "${activeTab.securityCheckStatus.label} (${activeTab.detectionSource.label})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            activeTab.tlsIssuedBy?.let {
                                Text("Certificate Issuer: $it (Valid until ${activeTab.tlsValidUntil ?: "Unknown"})", style = MaterialTheme.typography.bodySmall)
                            }
                            activeTab.securityReason?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Intelligent IDN & Punycode Protection Engine Card
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = glass.accent.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Shield,
                                            contentDescription = null,
                                            tint = glass.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Intelligent IDN Protection Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Punycode & Homograph Defense", style = MaterialTheme.typography.labelSmall, color = glass.accent)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = glass.successColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glass.successColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "Distinguishes legitimate internationalized domains (Thai, Cyrillic, Arabic, Japanese, etc.) from deceptive homograph brand attacks using Unicode normalization and script boundary analysis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (activeTab.isIdn && !activeTab.decodedUnicodeHost.isNullOrBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text("Active Tab IDN Transparency", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Decoded Domain:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(activeTab.decodedUnicodeHost, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            val displayHost = BrowserUrlUtils.extractDisplayHost(activeTab.url)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Punycode / ACE:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(displayHost, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                // Per-Domain Privacy Reports
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Per-Domain Privacy Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (sortedReports.isNotEmpty()) {
                                TextButton(onClick = viewModel::clearDomainReports) { Text("Reset") }
                            }
                        }
                        if (sortedReports.isEmpty()) {
                            Text(
                                "Blocked ads and trackers per visited domain will appear here during your browsing session.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            sortedReports.forEach { report ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(report.pageDomain, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${report.trackersBlocked} trackers • ${report.adsBlocked} ads",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = glass.successColor
                                        )
                                    }
                                    val topTrackers = report.trackerDomains.entries.sortedByDescending { it.value }.take(3)
                                    if (topTrackers.isNotEmpty()) {
                                        Text(
                                            text = "Trackers: " + topTrackers.joinToString { "${it.key} (${it.value})" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
                                }
                            }
                        }
                    }
                }

                // Recent Security Interceptions Log
                val securityEvents by viewModel.securityEvents.collectAsStateWithLifecycle()
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Security Interceptions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (securityEvents.isNotEmpty()) {
                                TextButton(onClick = viewModel::clearSecurityEvents) { Text("Clear Log") }
                            }
                        }
                        if (securityEvents.isEmpty()) {
                            Text(
                                "No security threats or deceptive subresources intercepted yet in this session.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
                            securityEvents.forEach { event ->
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (event.riskLevel == SecurityRiskLevel.DANGEROUS) glass.errorColor.copy(alpha = 0.16f) else glass.warningColor.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = event.riskLevel.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (event.riskLevel == SecurityRiskLevel.DANGEROUS) glass.errorColor else glass.warningColor,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = glass.accentSoft
                                            ) {
                                                Text(
                                                    text = if (event.isSubresource) "Subresource" else "Navigation",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = glass.onAccentSoft,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            timeFormat.format(Date(event.timestamp)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val domainDisplay = if (!event.decodedHost.isNullOrBlank()) {
                                        "${event.decodedHost} (${event.host})"
                                    } else {
                                        event.host
                                    }
                                    Text(
                                        text = domainDisplay,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = event.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                }

                // Shield Controls
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Shield Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        ShieldToggleRow("Safe Browsing (URLhaus + Android)", settings.safeBrowsingEnabled, viewModel::updateSafeBrowsing)
                        ShieldToggleRow("Ad Blocker (EasyList)", settings.adBlockerEnabled, viewModel::updateAdBlocker)
                        ShieldToggleRow("Tracker Protection (EasyPrivacy)", settings.trackerProtectionEnabled, viewModel::updateTrackerProtection)
                        ShieldToggleRow("HTTPS Protection Warning", settings.httpsOnlyWarning, viewModel::updateHttpsOnlyWarning)
                        ShieldToggleRow("Block Third-Party Cookies", settings.blockThirdPartyCookies, viewModel::updateBlockThirdPartyCookies)
                        ShieldToggleRow("Clear History & Cookies on Exit", settings.clearDataOnExit, viewModel::updateClearDataOnExit)
                    }
                }

                // Custom Blocklist & Site Exceptions
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Custom Blocklist & Site Exceptions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = newDomainInput,
                            onValueChange = { newDomainInput = it },
                            label = { Text("Domain (e.g. ads.example.com)") },
                            singleLine = true,
                            colors = novaOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (isExceptionInput) "Mode: Allow Exception" else "Mode: Block Domain")
                            Switch(checked = isExceptionInput, onCheckedChange = { isExceptionInput = it })
                        }
                        Button(
                            onClick = {
                                if (newDomainInput.isNotBlank()) {
                                    viewModel.viewModelScopeAddRule(newDomainInput, isExceptionInput)
                                    newDomainInput = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isExceptionInput) "Add Site Exception" else "Add Blocked Domain")
                        }

                        blockRules.forEach { rule ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(rule.domain, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = if (rule.isException) "Allowed Exception" else "Blocked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rule.isException) glass.successColor else glass.errorColor
                                    )
                                }
                                IconButton(onClick = { viewModel.viewModelScopeRemoveRule(rule.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove rule")
                                }
                            }
                        }
                    }
                }

                // Website Permissions Card
                var selectedPermissionFilter by remember { mutableStateOf<SitePermissionType?>(null) }
                val filteredPermissions = remember(sitePermissions, selectedPermissionFilter) {
                    if (selectedPermissionFilter == null) sitePermissions
                    else sitePermissions.filter { it.permissionType == selectedPermissionFilter?.name }
                }
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Website Permissions (Camera, Mic, Location, Notifications)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Manage site-specific permissions granted or blocked across browsing sessions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedPermissionFilter == null,
                                onClick = { selectedPermissionFilter = null },
                                label = { Text("All (${sitePermissions.size})") }
                            )
                            SitePermissionType.entries.forEach { pType ->
                                val count = sitePermissions.count { it.permissionType == pType.name }
                                FilterChip(
                                    selected = selectedPermissionFilter == pType,
                                    onClick = { selectedPermissionFilter = if (selectedPermissionFilter == pType) null else pType },
                                    label = { Text("${pType.label} ($count)") }
                                )
                            }
                        }
                        if (filteredPermissions.isEmpty()) {
                            Text(
                                text = if (sitePermissions.isEmpty()) "No stored site permissions yet." else "No stored ${selectedPermissionFilter?.label?.lowercase()} permissions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            filteredPermissions.forEach { perm ->
                                val permLabel = runCatching {
                                    SitePermissionType.valueOf(perm.permissionType).label
                                }.getOrDefault(perm.permissionType)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(perm.domain, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = "$permLabel • Policy: ${perm.policy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (perm.policy) {
                                                "ALLOW" -> glass.successColor
                                                "BLOCK" -> glass.errorColor
                                                else -> glass.accent
                                            }
                                        )
                                    }
                                    Row {
                                        if (perm.policy != "ALLOW") {
                                            TextButton(onClick = {
                                                runCatching { SitePermissionType.valueOf(perm.permissionType) }.getOrNull()?.let { pType ->
                                                    viewModel.updateSitePermissionPolicy(perm.domain, pType, com.example.data.db.PermissionPolicy.ALLOW)
                                                }
                                            }) { Text("Allow", color = glass.successColor) }
                                        }
                                        if (perm.policy != "BLOCK") {
                                            TextButton(onClick = {
                                                runCatching { SitePermissionType.valueOf(perm.permissionType) }.getOrNull()?.let { pType ->
                                                    viewModel.updateSitePermissionPolicy(perm.domain, pType, com.example.data.db.PermissionPolicy.BLOCK)
                                                }
                                            }) { Text("Block", color = glass.errorColor) }
                                        }
                                        IconButton(onClick = { viewModel.revokeSitePermission(perm.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Revoke permission")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StatGlassTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    GlassCard(shape = RoundedCornerShape(18.dp), modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = accent)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ShieldToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
