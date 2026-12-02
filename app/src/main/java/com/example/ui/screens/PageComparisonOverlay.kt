package com.example.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.browser.BrowserUrlUtils
import com.example.browser.NovaWebView
import com.example.browser.TabSession
import com.example.browser.WebViewPoolManager
import com.example.data.db.BookmarkEntity
import com.example.data.settings.SearchEngine
import com.example.data.settings.SearchShortcut
import com.example.ui.components.NovaCard
import com.example.ui.theme.LocalNovaGlass
import com.example.ui.theme.novaOutlinedTextFieldColors

@Composable
fun PageComparisonOverlay(
    leftUrl: String,
    rightUrl: String,
    isIncognito: Boolean,
    profileId: String,
    searchEngine: SearchEngine,
    searchShortcuts: List<SearchShortcut>,
    openTabs: List<TabSession>,
    bookmarks: List<BookmarkEntity>,
    webViewPool: WebViewPoolManager,
    onUpdateUrls: (String, String) -> Unit,
    onSwapPanes: () -> Unit,
    onOpenInTab: (String) -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalNovaGlass.current

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("page_comparison_overlay"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                        Text(
                            text = if (isIncognito) "Compare Pages (Private)" else "Compare Pages",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Independent scrolling per pane",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onSwapPanes,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("comparison_swap_button")
                        ) {
                            Icon(Icons.Outlined.SwapHoriz, contentDescription = "Swap panes")
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("comparison_close_button")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close comparison")
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val sideBySide = maxWidth >= 600.dp
                if (sideBySide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        ComparisonPane(
                            paneTag = "left",
                            targetUrl = leftUrl,
                            isIncognito = isIncognito,
                            profileId = profileId,
                            searchEngine = searchEngine,
                            searchShortcuts = searchShortcuts,
                            openTabs = openTabs,
                            bookmarks = bookmarks,
                            webViewPool = webViewPool,
                            onUrlCommitted = { nextLeft -> onUpdateUrls(nextLeft, rightUrl) },
                            onOpenInTab = onOpenInTab,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        ComparisonPane(
                            paneTag = "right",
                            targetUrl = rightUrl,
                            isIncognito = isIncognito,
                            profileId = profileId,
                            searchEngine = searchEngine,
                            searchShortcuts = searchShortcuts,
                            openTabs = openTabs,
                            bookmarks = bookmarks,
                            webViewPool = webViewPool,
                            onUrlCommitted = { nextRight -> onUpdateUrls(leftUrl, nextRight) },
                            onOpenInTab = onOpenInTab,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        ComparisonPane(
                            paneTag = "left",
                            targetUrl = leftUrl,
                            isIncognito = isIncognito,
                            profileId = profileId,
                            searchEngine = searchEngine,
                            searchShortcuts = searchShortcuts,
                            openTabs = openTabs,
                            bookmarks = bookmarks,
                            webViewPool = webViewPool,
                            onUrlCommitted = { nextLeft -> onUpdateUrls(nextLeft, rightUrl) },
                            onOpenInTab = onOpenInTab,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                        HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        ComparisonPane(
                            paneTag = "right",
                            targetUrl = rightUrl,
                            isIncognito = isIncognito,
                            profileId = profileId,
                            searchEngine = searchEngine,
                            searchShortcuts = searchShortcuts,
                            openTabs = openTabs,
                            bookmarks = bookmarks,
                            webViewPool = webViewPool,
                            onUrlCommitted = { nextRight -> onUpdateUrls(leftUrl, nextRight) },
                            onOpenInTab = onOpenInTab,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonPane(
    paneTag: String,
    targetUrl: String,
    isIncognito: Boolean,
    profileId: String,
    searchEngine: SearchEngine,
    searchShortcuts: List<SearchShortcut>,
    openTabs: List<TabSession>,
    bookmarks: List<BookmarkEntity>,
    webViewPool: WebViewPoolManager,
    onUrlCommitted: (String) -> Unit,
    onOpenInTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalNovaGlass.current

    var urlDraft by remember(targetUrl) { mutableStateOf(targetUrl) }
    var currentLoadedUrl by remember { mutableStateOf("") }
    var pageTitle by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(100) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSourcePicker by remember { mutableStateOf(false) }

    val paneWebView: NovaWebView? = remember(isIncognito, profileId) {
        webViewPool.createEphemeralComparisonWebView(
            hostContext = context,
            isIncognito = isIncognito,
            profileId = profileId,
            onUrlUpdated = { u ->
                currentLoadedUrl = u
                urlDraft = u
                errorMessage = null
            },
            onTitleUpdated = { t -> pageTitle = t },
            onProgressUpdated = { p -> progress = p },
            onNavStateUpdated = { back, fwd ->
                canGoBack = back
                canGoForward = fwd
            },
            onError = { err -> errorMessage = err }
        )
    }

    DisposableEffect(paneWebView, isIncognito) {
        onDispose {
            webViewPool.destroyEphemeralComparisonWebView(paneWebView, isIncognito)
        }
    }

    LaunchedEffect(targetUrl, paneWebView) {
        val clean = targetUrl.trim()
        if (paneWebView != null && clean.isNotBlank() && BrowserUrlUtils.isAllowedWebUrl(clean)) {
            if (clean != currentLoadedUrl) {
                errorMessage = null
                currentLoadedUrl = clean
                paneWebView.loadUrl(clean)
            }
        }
    }

    val submitInput: (String) -> Unit = { raw ->
        val resolved = BrowserUrlUtils.resolveInputToUrl(raw, searchEngine, searchShortcuts)
        if (BrowserUrlUtils.isAllowedWebUrl(resolved)) {
            errorMessage = null
            urlDraft = resolved
            currentLoadedUrl = resolved
            paneWebView?.loadUrl(resolved)
            onUrlCommitted(resolved)
        } else {
            errorMessage = "Enter a valid http:// or https:// web address."
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { paneWebView?.takeIf { it.canGoBack() }?.goBack() },
                enabled = canGoBack,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = { paneWebView?.takeIf { it.canGoForward() }?.goForward() },
                enabled = canGoForward,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Forward", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    errorMessage = null
                    paneWebView?.reload()
                },
                enabled = currentLoadedUrl.isNotBlank(),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Reload", modifier = Modifier.size(18.dp))
            }

            OutlinedTextField(
                value = urlDraft,
                onValueChange = { urlDraft = it },
                placeholder = { Text("URL or select tab/bookmark") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { submitInput(urlDraft) }),
                colors = novaOutlinedTextFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("comparison_${paneTag}_url_input")
            )

            Box {
                IconButton(
                    onClick = { showSourcePicker = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("comparison_${paneTag}_picker_button")
                ) {
                    Icon(Icons.Outlined.Tab, contentDescription = "Choose tab or bookmark", modifier = Modifier.size(18.dp))
                }
                DropdownMenu(
                    expanded = showSourcePicker,
                    onDismissRequest = { showSourcePicker = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    val webTabs = openTabs.filter { !it.isHomePage && BrowserUrlUtils.isAllowedWebUrl(it.url) }
                    if (webTabs.isNotEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Open Tabs", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                            onClick = {},
                            enabled = false
                        )
                        webTabs.take(6).forEach { t ->
                            DropdownMenuItem(
                                text = {
                                    Text(t.title.ifBlank { t.url }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                leadingIcon = { Icon(Icons.Outlined.Tab, null, modifier = Modifier.size(16.dp)) },
                                onClick = {
                                    showSourcePicker = false
                                    submitInput(t.url)
                                }
                            )
                        }
                    }
                    val webBookmarks = bookmarks.filter { BrowserUrlUtils.isAllowedWebUrl(it.url) }
                    if (webBookmarks.isNotEmpty()) {
                        if (webTabs.isNotEmpty()) HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Bookmarks", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                            onClick = {},
                            enabled = false
                        )
                        webBookmarks.take(6).forEach { b ->
                            DropdownMenuItem(
                                text = {
                                    Text(b.title.ifBlank { b.url }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                leadingIcon = { Icon(Icons.Outlined.Bookmarks, null, modifier = Modifier.size(16.dp)) },
                                onClick = {
                                    showSourcePicker = false
                                    submitInput(b.url)
                                }
                            )
                        }
                    }
                    if (webTabs.isEmpty() && webBookmarks.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No open tabs or bookmarks available") },
                            onClick = { showSourcePicker = false }
                        )
                    }
                }
            }

            if (BrowserUrlUtils.isAllowedWebUrl(currentLoadedUrl)) {
                IconButton(
                    onClick = { onOpenInTab(currentLoadedUrl) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open in full tab", modifier = Modifier.size(18.dp))
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val activeErr = errorMessage
            when {
                paneWebView == null -> {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("WebView unavailable for comparison pane.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                activeErr != null -> {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        NovaCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = glass.warningColor)
                                Text(activeErr, style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(
                                    onClick = {
                                        errorMessage = null
                                        if (BrowserUrlUtils.isAllowedWebUrl(currentLoadedUrl)) {
                                            paneWebView.loadUrl(currentLoadedUrl)
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }

                targetUrl.isBlank() && currentLoadedUrl.isBlank() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Choose a webpage to compare",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Type a URL above or pick from open tabs and bookmarks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { showSourcePicker = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Select Tab or Bookmark")
                            }
                        }
                    }
                }

                else -> {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                (paneWebView.parent as? ViewGroup)?.removeView(paneWebView)
                                addView(paneWebView)
                            }
                        },
                        onRelease = { container ->
                            container.removeView(paneWebView)
                        }
                    )
                }
            }
        }
    }
}
