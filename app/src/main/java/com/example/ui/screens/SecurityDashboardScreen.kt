package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.NovaAlertDialog
import com.example.ui.components.NovaCard
import com.example.ui.components.NovaOutlinedButton
import com.example.ui.components.NovaPrimaryButton
import com.example.ui.components.NovaSectionCard
import com.example.ui.components.NovaSegmentedControl
import com.example.ui.components.NovaSwitch
import com.example.ui.components.NovaSwitchRow
import com.example.ui.components.NovaTextField
import com.example.ui.components.NovaTonalIconButton
import com.example.ui.components.NovaTopAppBar
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.NovaSpacing
import com.example.ui.theme.NovaContentMaxWidth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            NovaTopAppBar(
                title = "Security Dashboard",
                subtitle = activeSessionLabel,
                navigationIconModifier = Modifier.testTag("security_back_button"),
                scrollBehavior = scrollBehavior,
                onNavigateBack = onBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NovaContentMaxWidth)
                    .align(Alignment.TopCenter)
                    .verticalScroll(scrollState)
                    .padding(horizontal = NovaSpacing.lg, vertical = NovaSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(NovaSpacing.lg)
            ) {
                // 1. Expressive Material 3 Security Overview Hero Card
                val glass = LocalNovaGlass.current
                val heroBg = if (allProtectionsOn) glass.successContainer else MaterialTheme.colorScheme.tertiaryContainer
                val heroAccent = if (allProtectionsOn) glass.successColor else MaterialTheme.colorScheme.onTertiaryContainer
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = heroBg,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                Column(modifier = Modifier.padding(NovaSpacing.xl)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = heroAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(NovaSpacing.lg))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                            ) {
                                Text(
                                    text = if (allProtectionsOn) "All Shields Active" else "Partial Protection",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = activeSessionLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Last URL check: $lastCheckText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "URLhaus (skipped in Private mode) + Android Safe Browsing, EasyList/EasyPrivacy filtering, IDN homograph check, and WebView cookie/UA protections.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(NovaSpacing.md))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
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

                // 2x2 Expressive Colored M3 Tonal Stat Tiles
                Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        StatTile(
                            label = "Ads Blocked",
                            value = settings.totalAdsBlocked.toString(),
                            valueColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Trackers Blocked",
                            value = settings.totalTrackersBlocked.toString(),
                            valueColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                    ) {
                        StatTile(
                            label = "Threats Blocked",
                            value = settings.totalDangerousUrlsBlocked.toString(),
                            valueColor = if (settings.totalDangerousUrlsBlocked > 0) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            containerColor = if (settings.totalDangerousUrlsBlocked > 0) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Subresources Blocked",
                            value = settings.totalBlockedSubresources.toString(),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 2. Active Tab Connection + TLS Details
                NovaSectionCard(
                    title = "Active Tab Connection",
                    subtitle = if (!activeTab.isHomePage && activeTab.url.isNotBlank()) {
                        BrowserUrlUtils.extractDisplayHost(activeTab.url).ifBlank { null }
                    } else null,
                    icon = if (activeTab.isHomePage || activeTab.isSecureHttps) Icons.Outlined.Lock else Icons.Outlined.WarningAmber
                ) {
                    if (activeTab.isHomePage || activeTab.url.isBlank()) {
                        Text(
                            text = "On NOVA Home (local screen — no external connection active)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (activeTab.isSecureHttps) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = NovaSpacing.md, vertical = NovaSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = if (activeTab.isSecureHttps) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = if (activeTab.isSecureHttps) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (activeTab.isSecureHttps) "HTTPS Encrypted Connection" else "Insecure HTTP Connection",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (activeTab.isSecureHttps) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        }
                                    )
                                }
                            }
                            Text(
                                text = "${activeTab.securityCheckStatus.label} (${activeTab.detectionSource.label})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (activeTab.tlsIssuedTo != null || activeTab.tlsIssuedBy != null || activeTab.tlsValidUntil != null) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                activeTab.tlsIssuedTo?.let {
                                    ConnectionDetailRow("Issued To", it)
                                }
                                activeTab.tlsIssuedBy?.let {
                                    ConnectionDetailRow("Issued By", it)
                                }
                                activeTab.tlsValidUntil?.let {
                                    ConnectionDetailRow("Valid Until", it)
                                }
                            } else if (activeTab.isSecureHttps) {
                                Text(
                                    text = "TLS certificate details become available once the page completes its handshake.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            activeTab.securityReason?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 3. Shield Controls
                NovaSectionCard(
                    title = "Privacy & Protection Controls",
                    subtitle = "Core safety & content filtering",
                    icon = Icons.Outlined.GppGood
                ) {
                    NovaSwitchRow(
                        title = "Safe Browsing (URLhaus + Android)",
                        subtitle = "Verify URLs against malware and phishing feeds",
                        checked = settings.safeBrowsingEnabled,
                        onCheckedChange = viewModel::updateSafeBrowsing
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    NovaSwitchRow(
                        title = "Ad Blocker (EasyList)",
                        subtitle = "Block intrusive advertising scripts and domains",
                        checked = settings.adBlockerEnabled,
                        onCheckedChange = viewModel::updateAdBlocker
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    NovaSwitchRow(
                        title = "Tracker Protection (EasyPrivacy)",
                        subtitle = "Block cross-site analytics and strip tracking parameters",
                        checked = settings.trackerProtectionEnabled,
                        onCheckedChange = viewModel::updateTrackerProtection
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    NovaSwitchRow(
                        title = "HTTPS Protection Warning",
                        subtitle = "Warn before loading unencrypted HTTP pages",
                        checked = settings.httpsOnlyWarning,
                        onCheckedChange = viewModel::updateHttpsOnlyWarning
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    NovaSwitchRow(
                        title = "Clear History & Cookies on Exit",
                        subtitle = "Automatically wipe browsing state when exiting NOVA",
                        checked = settings.clearDataOnExit,
                        onCheckedChange = viewModel::updateClearDataOnExit
                    )
                }

                // 4. Smart Cookie Management Card
                val inspection = cookieInspection
                NovaSectionCard(
                    title = "Smart Cookie Management",
                    subtitle = inspection?.profileLabel ?: activeSessionLabel,
                    icon = Icons.Outlined.Cookie,
                    trailing = {
                        NovaTonalIconButton(
                            icon = Icons.Outlined.Refresh,
                            contentDescription = "Refresh cookie status",
                            onClick = viewModel::refreshActiveSiteCookieInspection,
                            modifier = Modifier.testTag("refresh_cookie_inspection_button")
                        )
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)) {
                        Text(
                            text = "Selected Website",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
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
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (inspection.cookieCount > 0) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                ) {
                                    Text(
                                        text = "${inspection.cookieCount} visible cookie${if (inspection.cookieCount == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (inspection.cookieCount > 0) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = 3.dp)
                                    )
                                }
                            }

                            if (inspection.cookieNames.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    inspection.cookieNames.take(12).forEach { cookieName ->
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = cookieName,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = NovaSpacing.xs)
                                            )
                                        }
                                    }
                                    if (inspection.cookieNames.size > 12) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "+${inspection.cookieNames.size - 12} more",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = NovaSpacing.xs)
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

                            NovaOutlinedButton(
                                text = "Clear Site Cookies (${inspection.host})",
                                icon = Icons.Outlined.DeleteOutline,
                                enabled = inspection.cookieCount > 0,
                                onClick = viewModel::clearActiveSiteCookies,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clear_site_cookies_button")
                            )
                        }

                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(NovaSpacing.md),
                                horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = inspection?.limitationNote ?: SiteCookieInspection.DEFAULT_LIMITATION_NOTE,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        Text(
                            text = "Current Profile (${inspection?.profileLabel ?: activeSessionLabel})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Block Third-Party Cookies",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            NovaSwitch(
                                checked = settings.blockThirdPartyCookies,
                                onCheckedChange = viewModel::updateBlockThirdPartyCookies,
                                modifier = Modifier.testTag("cookie_block_third_party_switch")
                            )
                        }
                        if (activeTab.isIncognito) {
                            Text(
                                text = "Private tabs always block third-party cookies and isolate cookies until all Private tabs are closed.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
                        ) {
                            NovaOutlinedButton(
                                text = "Session Only",
                                onClick = {
                                    viewModel.clearCurrentProfileCookies(
                                        sessionOnly = true,
                                        includeSiteStorage = false
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("clear_session_cookies_button")
                            )
                            OutlinedButton(
                                onClick = {
                                    clearProfileSiteStorage = false
                                    showClearProfileCookiesDialog = true
                                },
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                    contentColor = MaterialTheme.colorScheme.error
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

                // 5. Anti-Fingerprinting Protection Card
                NovaSectionCard(
                    title = "Anti-Fingerprinting Protection",
                    subtitle = if (antiFingerprintStatus.activeForCurrentSite) {
                        "Active • Conservative WebView layer"
                    } else if (!settings.antiFingerprintingEnabled) {
                        "Disabled globally"
                    } else {
                        "Site exception active for $activeDomain"
                    },
                    icon = Icons.Outlined.Fingerprint,
                    trailing = {
                        NovaSwitch(
                            checked = settings.antiFingerprintingEnabled,
                            onCheckedChange = viewModel::updateAntiFingerprinting,
                            modifier = Modifier.testTag("anti_fingerprinting_switch")
                        )
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)) {
                        Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)) {
                            antiFingerprintStatus.activeMitigations.forEach { item ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = if (antiFingerprintStatus.activeForCurrentSite) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(NovaSpacing.sm))
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = antiFingerprintStatus.limitationNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(NovaSpacing.md)
                            )
                        }

                        if (activeDomain.isNotBlank() && BrowserUrlUtils.isAllowedWebUrl(activeTab.url)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = NovaSpacing.sm)
                                ) {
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
                                NovaSwitch(
                                    checked = activeSiteRule?.antiFingerprintException ?: false,
                                    onCheckedChange = { viewModel.toggleSiteAntiFingerprintException(activeDomain) },
                                    modifier = Modifier.testTag("site_anti_fingerprint_exception_switch")
                                )
                            }
                        }

                        if (antiFingerprintExemptions.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Text(
                                text = "Anti-Fingerprinting Site Exceptions (${antiFingerprintExemptions.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            antiFingerprintExemptions.forEach { rule ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rule.domain,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.toggleSiteAntiFingerprintException(rule.domain) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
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

                // 6. Intelligent IDN & Punycode Protection Engine Card
                NovaSectionCard(
                    title = "Intelligent IDN Protection",
                    subtitle = "Punycode & Homograph Defense",
                    icon = Icons.Outlined.Language,
                    trailing = {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = NovaSpacing.xs)
                            )
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                        Text(
                            text = "Distinguishes legitimate internationalized domains from deceptive homograph attacks using Unicode normalization and script boundary analysis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (activeTab.isIdn && !activeTab.decodedUnicodeHost.isNullOrBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Text(
                                text = "Active Tab IDN Transparency",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            ConnectionDetailRow("Decoded Domain", activeTab.decodedUnicodeHost)
                            ConnectionDetailRow("Punycode / ACE", BrowserUrlUtils.extractDisplayHost(activeTab.url))
                        }
                    }
                }

                // 7. Website Permissions Card
                var selectedPermissionFilter by remember { mutableStateOf<SitePermissionType?>(null) }
                val filteredPermissions = remember(sitePermissions, selectedPermissionFilter) {
                    if (selectedPermissionFilter == null) sitePermissions
                    else sitePermissions.filter { it.permissionType == selectedPermissionFilter?.name }
                }
                NovaSectionCard(
                    title = "Website Permissions",
                    subtitle = "Camera, Microphone, Location & Notifications",
                    icon = Icons.Outlined.VerifiedUser
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)) {
                        Text(
                            text = "Manage site-specific permissions granted or blocked across browsing sessions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(NovaSpacing.sm)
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
                                text = if (sitePermissions.isEmpty()) {
                                    "No stored site permissions yet."
                                } else {
                                    "No stored ${selectedPermissionFilter?.label?.lowercase()} permissions."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            filteredPermissions.forEachIndexed { index, perm ->
                                val permLabel = runCatching {
                                    SitePermissionType.valueOf(perm.permissionType).label
                                }.getOrDefault(perm.permissionType)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = perm.domain,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$permLabel • ${perm.policy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (perm.policy) {
                                                "ALLOW" -> MaterialTheme.colorScheme.primary
                                                "BLOCK" -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (perm.policy != "ALLOW") {
                                            TextButton(
                                                onClick = {
                                                    runCatching { SitePermissionType.valueOf(perm.permissionType) }.getOrNull()?.let { pType ->
                                                        viewModel.updateSitePermissionPolicy(perm.domain, pType, PermissionPolicy.ALLOW)
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) { Text("Allow", color = MaterialTheme.colorScheme.primary) }
                                        }
                                        if (perm.policy != "BLOCK") {
                                            TextButton(
                                                onClick = {
                                                    runCatching { SitePermissionType.valueOf(perm.permissionType) }.getOrNull()?.let { pType ->
                                                        viewModel.updateSitePermissionPolicy(perm.domain, pType, PermissionPolicy.BLOCK)
                                                    }
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) { Text("Block", color = MaterialTheme.colorScheme.error) }
                                        }
                                        IconButton(
                                            onClick = { viewModel.revokeSitePermission(perm.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Revoke permission")
                                        }
                                    }
                                }
                                if (index < filteredPermissions.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }

                // 8. Custom Blocklist & Site Exceptions
                NovaSectionCard(
                    title = "Custom Blocklist & Exceptions",
                    subtitle = "User-defined domain allow/block rules",
                    icon = Icons.AutoMirrored.Outlined.Rule
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)) {
                        NovaTextField(
                            value = newDomainInput,
                            onValueChange = { newDomainInput = it },
                            label = "Domain (e.g. ads.example.com)",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        NovaSegmentedControl(
                            options = listOf(false, true),
                            selectedOption = isExceptionInput,
                            onOptionSelected = { isExceptionInput = it },
                            labelProvider = { exception -> if (exception) "Allow Exception" else "Block Domain" }
                        )
                        NovaPrimaryButton(
                            text = if (isExceptionInput) "Add Site Exception" else "Add Blocked Domain",
                            icon = Icons.Outlined.Add,
                            enabled = newDomainInput.isNotBlank(),
                            onClick = {
                                if (newDomainInput.isNotBlank()) {
                                    viewModel.viewModelScopeAddRule(newDomainInput, isExceptionInput)
                                    newDomainInput = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (blockRules.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            blockRules.forEachIndexed { index, rule ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rule.domain,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = if (rule.isException) "Allowed Exception" else "Blocked",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (rule.isException) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.error
                                            }
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.viewModelScopeRemoveRule(rule.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove rule")
                                    }
                                }
                                if (index < blockRules.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }

                // 9. Per-Domain Privacy Report
                NovaSectionCard(
                    title = "Per-Domain Privacy Report",
                    subtitle = "Session ad & tracker activity",
                    icon = Icons.Outlined.Public,
                    trailing = if (sortedReports.isNotEmpty()) {
                        {
                            TextButton(
                                onClick = viewModel::clearDomainReports,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Reset")
                            }
                        }
                    } else null
                ) {
                    if (sortedReports.isEmpty()) {
                        Text(
                            text = "Blocked ads and trackers per visited domain will appear here during your browsing session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                            sortedReports.forEachIndexed { index, report ->
                                Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = report.pageDomain,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${report.trackersBlocked} trackers • ${report.adsBlocked} ads",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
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
                                }
                                if (index < sortedReports.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = NovaSpacing.xs),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 10. Recent Security Interceptions Log
                NovaSectionCard(
                    title = "Recent Security Interceptions",
                    subtitle = "Blocked navigations & subresources",
                    icon = Icons.Outlined.Security,
                    trailing = if (securityEvents.isNotEmpty()) {
                        {
                            TextButton(
                                onClick = viewModel::clearSecurityEvents,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Clear Log")
                            }
                        }
                    } else null
                ) {
                    if (securityEvents.isEmpty()) {
                        Text(
                            text = "No security threats or deceptive subresources intercepted yet in this session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
                        Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.sm)) {
                            securityEvents.forEachIndexed { index, event ->
                                Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)) {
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
                                                shape = MaterialTheme.shapes.small,
                                                color = if (event.riskLevel == SecurityRiskLevel.DANGEROUS) {
                                                    MaterialTheme.colorScheme.errorContainer
                                                } else {
                                                    MaterialTheme.colorScheme.tertiaryContainer
                                                }
                                            ) {
                                                Text(
                                                    text = event.riskLevel.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (event.riskLevel == SecurityRiskLevel.DANGEROUS) {
                                                        MaterialTheme.colorScheme.onErrorContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onTertiaryContainer
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = if (event.isSubresource) "Subresource" else "Navigation",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = timeFormat.format(Date(event.timestamp)),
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
                                }
                                if (index < securityEvents.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = NovaSpacing.xs),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(NovaSpacing.xxl))
            }
        }
    }

    if (showClearProfileCookiesDialog) {
        NovaAlertDialog(
            title = "Clear Profile Cookies?",
            icon = Icons.Outlined.Cookie,
            onDismissRequest = { showClearProfileCookiesDialog = false },
            confirmText = "Clear Cookies",
            confirmModifier = Modifier.testTag("confirm_clear_profile_cookies_button"),
            onConfirm = {
                viewModel.clearCurrentProfileCookies(
                    sessionOnly = false,
                    includeSiteStorage = clearProfileSiteStorage
                )
                showClearProfileCookiesDialog = false
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(NovaSpacing.md)) {
                Text(
                    text = "This removes all cookies stored in ${cookieInspection?.profileLabel ?: activeSessionLabel} and signs you out of websites in this profile.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { clearProfileSiteStorage = !clearProfileSiteStorage }
                        .padding(vertical = NovaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = clearProfileSiteStorage,
                        onCheckedChange = { clearProfileSiteStorage = it }
                    )
                    Spacer(modifier = Modifier.width(NovaSpacing.sm))
                    Text(
                        text = "Also clear website storage (localStorage / IndexedDB)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtectionPostureChip(label: String, active: Boolean) {
    val container = if (active) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = container,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = NovaSpacing.sm, vertical = NovaSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (active) Icons.Outlined.CheckCircle else Icons.Outlined.RemoveCircleOutline,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (active) "$label: On" else "$label: Off",
                style = MaterialTheme.typography.labelSmall,
                color = content,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        contentColor = valueColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NovaSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NovaSpacing.xs)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = valueColor.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ConnectionDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = NovaSpacing.md)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
