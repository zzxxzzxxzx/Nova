package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserUrlUtils
import com.example.browser.SmartDesktopResolver
import com.example.browser.TabSession
import com.example.data.db.CustomBlockRuleEntity
import com.example.data.db.PermissionPolicy
import com.example.data.db.SitePermissionEntity
import com.example.data.db.SitePermissionType
import com.example.data.settings.BrowserSettings
import com.example.security.AntiFingerprintingEngine
import com.example.security.DomainPrivacyReport
import com.example.security.SecurityRiskLevel
import com.example.security.SiteCookieInspection
import com.example.ui.NovaBrowserViewModel
import com.example.ui.theme.GlassCard
import com.example.ui.theme.GlassIconButton
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.novaOutlinedTextFieldColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecurityDashboardScreen(
    settings: BrowserSettings,
    activeTab: TabSession,
    blockRules: List<CustomBlockRuleEntity>,
    sitePermissions: List<SitePermissionEntity>,
    domainReports: Map<String, DomainPrivacyReport>,
    viewModel: NovaBrowserViewModel,
    onBack: () -> Unit
) {
    val glass = LocalNovaGlass.current
    val scrollState = rememberScrollState()
    var newDomainInput by remember { mutableStateOf("") }
    var isExceptionInput by remember { mutableStateOf(false) }
    var showClearProfileCookiesDialog by remember { mutableStateOf(false) }
    var clearProfileSiteStorage by remember { mutableStateOf(false) }

    val cookieInspection by viewModel.siteCookieInspection.collectAsStateWithLifecycle()
    val sitePreferences by viewModel.siteDesktopPreferences.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val securityEvents by viewModel.securityEvents.collectAsStateWithLifecycle()

    LaunchedEffect(activeTab.id, activeTab.url, activeTab.isIncognito) {
        viewModel.refreshActiveSiteCookieInspection()
    }

    val allProtectionsOn = settings.safeBrowsingEnabled &&
        settings.adBlockerEnabled &&
        settings.trackerProtectionEnabled &&
        settings.httpsOnlyWarning &&
        settings.blockThirdPartyCookies &&
        settings.antiFingerprintingEnabled

    val activeSessionLabel = if (activeTab.isIncognito) {
        "Private Session"
    } else {
        "${activeProfile?.name ?: "Personal"} Profile"
    }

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

    val activeDomain = remember(activeTab.url) {
        SmartDesktopResolver.normalizeDomain(activeTab.url)
    }
    val activeSiteRule = remember(sitePreferences, activeDomain) {
        if (activeDomain.isBlank()) null else sitePreferences.firstOrNull { it.domain == activeDomain }
    }
    val antiFingerprintExemptions = remember(sitePreferences) {
        sitePreferences.filter { it.antiFingerprintException }.sortedBy { it.domain }
    }
    val antiFingerprintStatus = remember(
        settings.antiFingerprintingEnabled,
        activeSiteRule?.antiFingerprintException,
        activeDomain,
        settings.blockThirdPartyCookies,
        activeTab.isIncognito
    ) {
        AntiFingerprintingEngine.buildStatusSummary(
            globalEnabled = settings.antiFingerprintingEnabled,
            isSiteExempted = activeSiteRule?.antiFingerprintException ?: false,
            effectiveDomain = activeDomain,
            blockThirdPartyCookies = settings.blockThirdPartyCookies,
            isIncognito = activeTab.isIncognito
        )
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
                // Unified Security Posture Card
                GlassCard(shape = RoundedCornerShape(24.dp), elevated = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (allProtectionsOn) "All Shields Active" else "Partial Protection",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = glass.accentSoft
                                    ) {
                                        Text(
                                            text = activeSessionLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.accent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Last check: $lastCheckText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "URLhaus + Android Safe Browsing, tracker blocking, IDN defense, and WebView privacy layers.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.accent
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProtectionPostureChip("Safe Browsing", settings.safeBrowsingEnabled)
                            ProtectionPostureChip("Ads & Trackers", settings.adBlockerEnabled && settings.trackerProtectionEnabled)
                            ProtectionPostureChip("HTTPS Check", settings.httpsOnlyWarning)
                            ProtectionPostureChip("3P Cookies", settings.blockThirdPartyCookies || activeTab.isIncognito)
                            ProtectionPostureChip("Anti-Fingerprint", antiFingerprintStatus.activeForCurrentSite)
                            ProtectionPostureChip("IDN Defense", true)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Active Tab Connection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (!activeTab.isHomePage && activeTab.url.isNotBlank()) {
                                val hostLabel = BrowserUrlUtils.extractDisplayHost(activeTab.url)
                                if (hostLabel.isNotBlank()) {
                                    Text(
                                        text = hostLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = glass.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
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
                            if (activeTab.tlsIssuedTo != null || activeTab.tlsIssuedBy != null || activeTab.tlsValidUntil != null) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                activeTab.tlsIssuedTo?.let {
                                    Text("Issued To: $it", style = MaterialTheme.typography.bodySmall)
                                }
                                activeTab.tlsIssuedBy?.let {
                                    Text("Issued By: $it", style = MaterialTheme.typography.bodySmall)
                                }
                                activeTab.tlsValidUntil?.let {
                                    Text("Valid Until: $it", style = MaterialTheme.typography.bodySmall)
                                }
                            } else if (activeTab.isSecureHttps) {
                                Text(
                                    text = "TLS certificate details become available once the page finishes its handshake.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            activeTab.securityReason?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Smart Cookie Management Card
                val inspection = cookieInspection
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = glass.accentSoft,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Cookie,
                                            contentDescription = null,
                                            tint = glass.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Smart Cookie Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = inspection?.profileLabel ?: activeSessionLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.accent
                                    )
                                }
                            }
                            IconButton(
                                onClick = viewModel::refreshActiveSiteCookieInspection,
                                modifier = Modifier.testTag("refresh_cookie_inspection_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh cookie status")
                            }
                        }

                        // Selected Website Section
                        Text(
                            text = "Selected Website",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (inspection == null || !inspection.isSupportedSiteUrl) {
                            Text(
                                text = "Open an HTTP or HTTPS website to inspect and clear visible cookies for that site.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = inspection.host,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${inspection.cookieCount} visible cookie${if (inspection.cookieCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (inspection.cookieCount > 0) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (inspection.cookieNames.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    inspection.cookieNames.take(12).forEach { cookieName ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = glass.glassSurfaceElevated,
                                            border = BorderStroke(1.dp, glass.glassBorder)
                                        ) {
                                            Text(
                                                text = cookieName,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (inspection.cookieNames.size > 12) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = glass.accentSoft
                                        ) {
                                            Text(
                                                text = "+${inspection.cookieNames.size - 12} more",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = glass.accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "No script-accessible cookies reported for ${inspection.host}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            OutlinedButton(
                                onClick = viewModel::clearActiveSiteCookies,
                                enabled = inspection.cookieCount > 0,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("clear_site_cookies_button")
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Site Cookies (${inspection.host})")
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = glass.glassSurfaceElevated,
                            border = BorderStroke(1.dp, glass.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = inspection?.limitationNote ?: SiteCookieInspection.DEFAULT_LIMITATION_NOTE,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        HorizontalDivider()

                        // Current Profile Operations Section
                        Text(
                            text = "Current Profile (${inspection?.profileLabel ?: activeSessionLabel})",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                        ShieldToggleRow(
                            title = "Block Third-Party Cookies",
                            checked = settings.blockThirdPartyCookies,
                            onCheckedChange = viewModel::updateBlockThirdPartyCookies,
                            switchModifier = Modifier.testTag("cookie_block_third_party_switch")
                        )
                        if (activeTab.isIncognito) {
                            Text(
                                text = "Private tabs always block third-party cookies and isolate cookies until all Private tabs are closed.",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accent
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.clearCurrentProfileCookies(
                                        sessionOnly = true,
                                        includeSiteStorage = false
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("clear_session_cookies_button")
                            ) {
                                Text("Session Only", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    clearProfileSiteStorage = false
                                    showClearProfileCookiesDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = glass.errorColor,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("clear_profile_cookies_button")
                            ) {
                                Text("Clear Profile", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Anti-Fingerprinting Protection Card
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = glass.accentSoft,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Fingerprint,
                                            contentDescription = null,
                                            tint = glass.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Anti-Fingerprinting Protection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (antiFingerprintStatus.activeForCurrentSite) {
                                            "Active • Conservative WebView layer"
                                        } else if (!settings.antiFingerprintingEnabled) {
                                            "Disabled globally"
                                        } else {
                                            "Site exception active for $activeDomain"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (antiFingerprintStatus.activeForCurrentSite) glass.successColor else glass.warningColor
                                    )
                                }
                            }
                            Switch(
                                checked = settings.antiFingerprintingEnabled,
                                onCheckedChange = viewModel::updateAntiFingerprinting,
                                modifier = Modifier.testTag("anti_fingerprinting_switch")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            antiFingerprintStatus.activeMitigations.forEach { item ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = if (antiFingerprintStatus.activeForCurrentSite) glass.successColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = glass.glassSurfaceElevated,
                            border = BorderStroke(1.dp, glass.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = antiFingerprintStatus.limitationNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        if (activeDomain.isNotBlank() && BrowserUrlUtils.isAllowedWebUrl(activeTab.url)) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "Site Exception ($activeDomain)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Use standard device WebView User-Agent if this site breaks.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = activeSiteRule?.antiFingerprintException ?: false,
                                    onCheckedChange = { viewModel.toggleSiteAntiFingerprintException(activeDomain) },
                                    modifier = Modifier.testTag("site_anti_fingerprint_exception_switch")
                                )
                            }
                        }

                        if (antiFingerprintExemptions.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                text = "Anti-Fingerprinting Site Exceptions (${antiFingerprintExemptions.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            antiFingerprintExemptions.forEach { rule ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rule.domain,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.toggleSiteAntiFingerprintException(rule.domain) }
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Restore protection for ${rule.domain}"
                                        )
                                    }
                                }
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

                // Shield Controls (non-duplicated protection toggles)
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Shield Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        ShieldToggleRow("Safe Browsing (URLhaus + Android)", settings.safeBrowsingEnabled, viewModel::updateSafeBrowsing)
                        ShieldToggleRow("Ad Blocker (EasyList)", settings.adBlockerEnabled, viewModel::updateAdBlocker)
                        ShieldToggleRow("Tracker Protection (EasyPrivacy)", settings.trackerProtectionEnabled, viewModel::updateTrackerProtection)
                        ShieldToggleRow("HTTPS Protection Warning", settings.httpsOnlyWarning, viewModel::updateHttpsOnlyWarning)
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
                                                    viewModel.updateSitePermissionPolicy(perm.domain, pType, PermissionPolicy.ALLOW)
                                                }
                                            }) { Text("Allow", color = glass.successColor) }
                                        }
                                        if (perm.policy != "BLOCK") {
                                            TextButton(onClick = {
                                                runCatching { SitePermissionType.valueOf(perm.permissionType) }.getOrNull()?.let { pType ->
                                                    viewModel.updateSitePermissionPolicy(perm.domain, pType, PermissionPolicy.BLOCK)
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

    if (showClearProfileCookiesDialog) {
        AlertDialog(
            onDismissRequest = { showClearProfileCookiesDialog = false },
            containerColor = glass.solidDialogBg,
            title = { Text("Clear Profile Cookies?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "This removes all cookies stored in ${cookieInspection?.profileLabel ?: activeSessionLabel} and signs you out of websites in this profile.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { clearProfileSiteStorage = !clearProfileSiteStorage }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = clearProfileSiteStorage,
                            onCheckedChange = { clearProfileSiteStorage = it }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Also clear website storage (localStorage / IndexedDB)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearCurrentProfileCookies(
                            sessionOnly = false,
                            includeSiteStorage = clearProfileSiteStorage
                        )
                        showClearProfileCookiesDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_profile_cookies_button")
                ) {
                    Text("Clear Cookies", color = glass.errorColor)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearProfileCookiesDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProtectionPostureChip(label: String, active: Boolean) {
    val glass = LocalNovaGlass.current
    val fg = if (active) glass.successColor else MaterialTheme.colorScheme.onSurfaceVariant
    val bg = if (active) glass.successColor.copy(alpha = 0.14f) else glass.glassSurfaceElevated
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, if (active) glass.successColor.copy(alpha = 0.35f) else glass.glassBorder)
    ) {
        Text(
            text = if (active) "$label: On" else "$label: Off",
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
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
private fun ShieldToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchModifier: Modifier = Modifier
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchModifier)
    }
}
