package com.example.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.MutableContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SafeBrowsingResponse
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.webkit.Profile
import androidx.webkit.ProfileStore
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import androidx.webkit.WebViewRenderProcess
import androidx.webkit.WebViewRenderProcessClient
import com.example.data.settings.BrowserSettings
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.NovaDiagnostics
import com.example.media.WebMediaSnapshot
import com.example.security.AdBlockerEngine
import com.example.security.AntiFingerprintingEngine
import com.example.security.BlockCategory
import com.example.security.SafeBrowsingChecker
import com.example.security.SecurityRiskLevel
import com.example.ui.theme.extractDominantSiteColor
import com.example.ui.theme.parseCssThemeColor
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class TextSelectionAction(val title: String) {
    HIGHLIGHT("Highlight"),
    CLIP_NOTE("Clip to Notes"),
    COPY_TO_NOVA("Copy to NOVA"),
    SEARCH("Search Selected"),
    TRANSLATE("Translate")
}

interface WebViewEventCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, title: String)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onTitleReceived(tabId: String, title: String)
    fun onFaviconReceived(tabId: String, icon: Bitmap?)
    fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onResourceBlocked(tabId: String, category: BlockCategory)
    fun onSubresourceBlocked(tabId: String, url: String, reason: String, riskLevel: SecurityRiskLevel) {}
    fun onSslErrorBlocked(tabId: String, url: String, message: String)
    fun onSafeBrowsingBlocked(tabId: String, url: String, reason: String)
    fun onMainFrameSecurityRisk(
        tabId: String,
        url: String,
        reason: String,
        riskLevel: SecurityRiskLevel,
        decodedHost: String?,
        originalHost: String?
    ) {}
    fun onHttpWarningRequired(tabId: String, url: String)
    fun onNetworkError(tabId: String, description: String)
    fun onWebViewInitFailed(tabId: String, reason: String)
    fun onOpenNewTabRequest(url: String, isIncognito: Boolean)
    fun onDownloadRequested(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long
    )
    fun onExternalIntent(intent: Intent)
    fun onFindResult(tabId: String, activeIndex: Int, totalMatches: Int)
    fun onMediaStateChanged(tabId: String, snapshot: WebMediaSnapshot, title: String, host: String)
    fun onTlsCertificateInfo(tabId: String, issuedBy: String?, issuedTo: String?, validUntil: String?)
    fun onRendererCrashed(tabId: String, didCrash: Boolean)
    fun onRendererResponsiveState(tabId: String, isUnresponsive: Boolean)
    fun onEnterFullscreen(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onExitFullscreen()
    fun onFileChooserRequested(
        filePathCallback: ValueCallback<Array<Uri>>,
        acceptTypes: Array<String>,
        allowMultiple: Boolean
    ): Boolean = false
    fun onSelectedTextAction(tabId: String, action: TextSelectionAction, selectedText: String)
    fun onSelectedTextWithContext(
        tabId: String,
        action: TextSelectionAction,
        selectedText: String,
        contextSnippet: String
    ) {
        onSelectedTextAction(tabId, action, selectedText)
    }
    fun onQuickTranslateRequested(
        tabId: String,
        selectedText: String,
        isSensitiveField: Boolean,
        pageLang: String
    ) {
        if (!isSensitiveField && selectedText.isNotBlank()) {
            onSelectedTextAction(tabId, TextSelectionAction.TRANSLATE, selectedText)
        }
    }
    fun onSnippetAndMetricsExtracted(tabId: String, snippet: String, domNodes: Int, heapMb: Double)
    fun onPermissionRequested(tabId: String, request: PermissionRequest)
    fun onPermissionRequestCanceled(tabId: String, request: PermissionRequest) {}
    fun onGeolocationPromptRequested(tabId: String, origin: String, callback: GeolocationPermissions.Callback)
    fun onScrollCollapseChanged(tabId: String, shouldCollapse: Boolean) {}
    fun onThemeColorChanged(tabId: String, colorArgb: Int?, isAuthoritative: Boolean) {}
}

@SuppressLint("ViewConstructor")
class NovaWebView(
    private val mutableContext: MutableContextWrapper,
    private val appContext: Context,
    private val onSelectionMenuAction: (TextSelectionAction, String, String) -> Unit
) : WebView(mutableContext) {

    @Volatile
    var isTerminatedOrDestroyed: Boolean = false
        internal set

    var softwareFallbackEnabled: Boolean = false
        internal set

    internal var scrollCollapseListener: ((Boolean) -> Unit)? = null
    private var isScrollCollapsed: Boolean = false
    private var accumulatedScrollDelta: Int = 0

    internal fun resetScrollCollapseState(notify: Boolean = false) {
        accumulatedScrollDelta = 0
        if (isScrollCollapsed) {
            isScrollCollapsed = false
            if (notify) {
                scrollCollapseListener?.invoke(false)
            }
        }
    }

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        if (isTerminatedOrDestroyed) return
        val listener = scrollCollapseListener ?: return
        val scrollRange = computeVerticalScrollRange()
        val scrollExtent = computeVerticalScrollExtent()
        if (scrollRange <= scrollExtent) {
            accumulatedScrollDelta = 0
            if (isScrollCollapsed) {
                isScrollCollapsed = false
                listener(false)
            }
            return
        }
        val dy = t - oldt
        val isAtTop = t <= 8
        val isAtBottom = (t + scrollExtent) >= (scrollRange - 8)
        if (isAtTop || isAtBottom) {
            accumulatedScrollDelta = 0
            if (isScrollCollapsed) {
                isScrollCollapsed = false
                listener(false)
            }
            return
        }
        if (dy > 0) {
            accumulatedScrollDelta = if (accumulatedScrollDelta > 0) accumulatedScrollDelta + dy else dy
            if (!isScrollCollapsed && accumulatedScrollDelta > 12) {
                isScrollCollapsed = true
                accumulatedScrollDelta = 0
                listener(true)
            }
        } else if (dy < 0) {
            accumulatedScrollDelta = if (accumulatedScrollDelta < 0) accumulatedScrollDelta + dy else dy
            if (isScrollCollapsed && accumulatedScrollDelta < -12) {
                isScrollCollapsed = false
                accumulatedScrollDelta = 0
                listener(false)
            }
        }
    }

    fun attachActivityContext(hostContext: Context) {
        val resolved = unwrapActivity(hostContext) ?: hostContext
        if (mutableContext.baseContext !== resolved) {
            mutableContext.baseContext = resolved
        }
    }

    fun detachActivityContext() {
        if (mutableContext.baseContext !== appContext) {
            mutableContext.baseContext = appContext
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!isTerminatedOrDestroyed && !isHardwareAccelerated && !softwareFallbackEnabled) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.GPU_RENDERING,
                severity = DiagnosticSeverity.WARNING,
                title = "WebView window not hardware-accelerated",
                detail = "Attached window reported isHardwareAccelerated=false."
            )
        }
    }

    override fun startActionMode(callback: ActionMode.Callback?, type: Int): ActionMode? {
        if (callback == null) return super.startActionMode(null, type)
        return super.startActionMode(wrapCallback(callback), type)
    }

    override fun startActionMode(callback: ActionMode.Callback?): ActionMode? {
        if (callback == null) return super.startActionMode(null)
        return super.startActionMode(wrapCallback(callback))
    }

    private fun wrapCallback(original: ActionMode.Callback): ActionMode.Callback {
        val base2 = original as? ActionMode.Callback2
        return object : ActionMode.Callback2() {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                val created = original.onCreateActionMode(mode, menu)
                if (created) {
                    TextSelectionAction.entries.forEachIndexed { idx, action ->
                        menu.add(Menu.NONE, MENU_BASE_ID + idx, Menu.FIRST + idx, action.title)
                    }
                }
                return created
            }

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean =
                original.onPrepareActionMode(mode, menu)

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                val actionIndex = item.itemId - MENU_BASE_ID
                val matched = TextSelectionAction.entries.getOrNull(actionIndex)
                if (matched != null) {
                    if (!isTerminatedOrDestroyed) {
                        if (matched == TextSelectionAction.HIGHLIGHT) {
                            evaluateJavascript(WebHighlightEngine.JS_EXTRACT_SELECTION_WITH_CONTEXT) { raw ->
                                val (selected, contextSnippet) = WebHighlightEngine.parseSelectionWithContextJson(raw)
                                if (selected.isNotBlank()) {
                                    onSelectionMenuAction(matched, selected, contextSnippet)
                                }
                            }
                        } else if (matched == TextSelectionAction.TRANSLATE) {
                            evaluateJavascript(QuickTranslationEngine.JS_EXTRACT_SAFE_SELECTION) { raw ->
                                val payload = QuickTranslationEngine.parseSelectionPayload(raw)
                                if (payload.isSensitiveField || payload.text.isNotBlank()) {
                                    onSelectionMenuAction(matched, payload.text, raw.orEmpty())
                                }
                            }
                        } else {
                            evaluateJavascript("(function(){ return window.getSelection ? window.getSelection().toString() : ''; })();") { raw ->
                                val selected = PageIntelligenceExtractor.unescapeEvalResult(raw).trim()
                                if (selected.isNotBlank()) {
                                    onSelectionMenuAction(matched, selected, "")
                                }
                            }
                        }
                    }
                    mode.finish()
                    return true
                }
                return original.onActionItemClicked(mode, item)
            }

            override fun onDestroyActionMode(mode: ActionMode) {
                original.onDestroyActionMode(mode)
            }

            override fun onGetContentRect(mode: ActionMode, view: View, outRect: android.graphics.Rect) {
                if (base2 != null) {
                    base2.onGetContentRect(mode, view, outRect)
                } else {
                    super.onGetContentRect(mode, view, outRect)
                }
            }
        }
    }

    companion object {
        private const val MENU_BASE_ID = 0x7F00

        private fun unwrapActivity(ctx: Context): Activity? {
            var c: Context? = ctx
            while (c is ContextWrapper) {
                if (c is Activity) return c
                c = c.baseContext
            }
            return null
        }
    }
}

class WebViewPoolManager(
    context: Context,
    private val adBlockerEngine: AdBlockerEngine,
    private val callbacks: WebViewEventCallbacks,
    private val safeBrowsingChecker: SafeBrowsingChecker = SafeBrowsingChecker()
) {
    private val appContext: Context = context.applicationContext
    private val normalPool = ConcurrentHashMap<String, NovaWebView>()
    private val privatePool = ConcurrentHashMap<String, NovaWebView>()
    private val incognitoMap = ConcurrentHashMap<String, Boolean>()
    private val tabProfileMap = ConcurrentHashMap<String, String>()
    // Thread-safe URL cache so shouldInterceptRequest (Chromium IO thread) NEVER calls WebView.getUrl()
    private val activeUrlByTab = ConcurrentHashMap<String, String>()
    private val crashCountByTab = ConcurrentHashMap<String, Int>()
    private val pausedTabIds = ConcurrentHashMap.newKeySet<String>()
    private val allowedHttpOnce = ConcurrentHashMap.newKeySet<String>()
    private val allowedSuspiciousOnce = ConcurrentHashMap.newKeySet<String>()
    private val compatByTab = ConcurrentHashMap<String, ResolvedSiteCompatibility>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val safeBrowsingStarted = java.util.concurrent.atomic.AtomicBoolean(false)

    fun hasPendingIncognitoCleanup(): Boolean =
        appContext.getSharedPreferences(RUNTIME_FLAGS_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_INCOGNITO_DIRTY, false)

    private fun markIncognitoDirty(dirty: Boolean) {
        appContext.getSharedPreferences(RUNTIME_FLAGS_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INCOGNITO_DIRTY, dirty)
            .apply()
    }

    private fun ensureSafeBrowsingStarted() {
        if (safeBrowsingStarted.compareAndSet(false, true)) {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.START_SAFE_BROWSING)) {
                runCatching { WebViewCompat.startSafeBrowsing(appContext) {} }
            }
        }
    }

    fun isMultiProfileIsolationSupported(): Boolean =
        WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    @Volatile
    private var currentSettings: BrowserSettings = BrowserSettings()
    @Volatile
    private var lastAppliedWebSettings: WebViewConfigSnapshot? = null
    private val certDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)

    private data class WebViewConfigSnapshot(
        val safeBrowsingEnabled: Boolean,
        val textZoomPercent: Int,
        val forceDarkWebContent: Boolean,
        val blockThirdPartyCookies: Boolean,
        val antiFingerprintingEnabled: Boolean
    )

    private val defaultUserAgent: String by lazy {
        runCatching { WebSettings.getDefaultUserAgent(appContext) }
            .getOrDefault("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36")
    }

    private fun poolFor(isIncognito: Boolean): ConcurrentHashMap<String, NovaWebView> =
        if (isIncognito) privatePool else normalPool

    fun updateSettings(settings: BrowserSettings) {
        currentSettings = settings
        val nextConfig = WebViewConfigSnapshot(
            safeBrowsingEnabled = settings.safeBrowsingEnabled,
            textZoomPercent = settings.textZoomPercent.coerceIn(75, 180),
            forceDarkWebContent = settings.forceDarkWebContent,
            blockThirdPartyCookies = settings.blockThirdPartyCookies,
            antiFingerprintingEnabled = settings.antiFingerprintingEnabled
        )
        if (lastAppliedWebSettings == nextConfig) return
        lastAppliedWebSettings = nextConfig

        normalPool.forEach { (tabId, webView) ->
            if (!webView.isTerminatedOrDestroyed) {
                runCatching { applySettingsToWebView(webView, settings, isIncognito = false, tabId = tabId) }
                    .onFailure { err ->
                        NovaDiagnostics.log(
                            category = DiagnosticCategory.WEBVIEW_INIT,
                            severity = DiagnosticSeverity.WARNING,
                            title = "Failed updating Normal WebView settings",
                            detail = "Tab=$tabId",
                            throwable = err
                        )
                    }
            }
        }
        privatePool.forEach { (tabId, webView) ->
            if (!webView.isTerminatedOrDestroyed) {
                runCatching { applySettingsToWebView(webView, settings, isIncognito = true, tabId = tabId) }
                    .onFailure { err ->
                        NovaDiagnostics.log(
                            category = DiagnosticCategory.WEBVIEW_INIT,
                            severity = DiagnosticSeverity.WARNING,
                            title = "Failed updating Private WebView settings",
                            detail = "Tab=$tabId",
                            throwable = err
                        )
                    }
            }
        }
    }

    fun allowHttpOnce(url: String) {
        allowedHttpOnce.add(url)
        allowedHttpOnce.add(url.trimEnd('/'))
    }

    fun allowSuspiciousOnce(url: String) {
        allowedSuspiciousOnce.add(url)
        allowedSuspiciousOnce.add(url.trimEnd('/'))
    }

    fun activeWebViewCount(): Int = normalPool.size + privatePool.size

    fun normalWebViewCount(): Int = normalPool.size

    fun privateWebViewCount(): Int = privatePool.size

    fun ownsWebViewInSession(tabId: String, isIncognito: Boolean): Boolean =
        poolFor(isIncognito)[tabId]?.isTerminatedOrDestroyed == false

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        hostContext: Context? = null,
        profileId: String = "default"
    ): NovaWebView? {
        val resolvedProfileId = if (isIncognito) "incognito" else profileId.trim().ifBlank { "default" }
        // Never cross session boundaries: reject/purge any stale WebView in the opposite session pool
        poolFor(!isIncognito).remove(tabId)?.let { crossSessionView ->
            crossSessionView.isTerminatedOrDestroyed = true
            detachFromParent(crossSessionView)
            crossSessionView.detachActivityContext()
            runCatching { crossSessionView.destroy() }
        }

        val targetPool = poolFor(isIncognito)
        targetPool[tabId]?.let { existing ->
            val profileMatches = isIncognito || tabProfileMap[tabId] == resolvedProfileId
            if (!existing.isTerminatedOrDestroyed && incognitoMap[tabId] == isIncognito && profileMatches) {
                if (hostContext != null) {
                    existing.attachActivityContext(hostContext)
                }
                val existingCompat = compatByTab[tabId]
                if (existingCompat != null) {
                    runCatching { applyCompatibilityConfig(tabId, existing, existingCompat) }
                } else {
                    runCatching { applyDesktopMode(existing, isDesktopMode) }
                }
                return existing
            } else {
                targetPool.remove(tabId)
                detachFromParent(existing)
                runCatching { existing.destroy() }
            }
        }

        return try {
            ensureSafeBrowsingStarted()
            val wrappedContext = MutableContextWrapper(hostContext ?: appContext)
            val webView = NovaWebView(wrappedContext, appContext) { action, selectedText, contextSnippet ->
                if (action == TextSelectionAction.TRANSLATE) {
                    val payload = QuickTranslationEngine.parseSelectionPayload(contextSnippet)
                    callbacks.onQuickTranslateRequested(
                        tabId = tabId,
                        selectedText = payload.text.ifBlank { selectedText },
                        isSensitiveField = payload.isSensitiveField,
                        pageLang = payload.pageLang
                    )
                } else {
                    callbacks.onSelectedTextWithContext(tabId, action, selectedText, contextSnippet)
                }
            }.apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                if (hostContext != null) {
                    attachActivityContext(hostContext)
                }
                // Apply hardware acceleration by default; fall back to software only if this tab repeatedly crashed
                val crashes = crashCountByTab[tabId] ?: 0
                if (crashes >= 2) {
                    softwareFallbackEnabled = true
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    NovaDiagnostics.log(
                        category = DiagnosticCategory.GPU_RENDERING,
                        severity = DiagnosticSeverity.WARNING,
                        title = "Applied per-tab software rendering fallback",
                        detail = "Tab=$tabId had $crashes renderer crashes; using LAYER_TYPE_SOFTWARE."
                    )
                } else {
                    setLayerType(View.LAYER_TYPE_NONE, null)
                }
            }

            if (isIncognito) {
                markIncognitoDirty(true)
            }
            if (isMultiProfileIsolationSupported()) {
                if (isIncognito) {
                    runCatching {
                        ProfileStore.getInstance().getOrCreateProfile(INCOGNITO_PROFILE_NAME)
                        WebViewCompat.setProfile(webView, INCOGNITO_PROFILE_NAME)
                    }.onFailure { err ->
                        NovaDiagnostics.log(
                            category = DiagnosticCategory.WEBVIEW_INIT,
                            severity = DiagnosticSeverity.WARNING,
                            title = "Incognito profile setup failed",
                            detail = "Falling back to cleared default cookie separation.",
                            throwable = err
                        )
                    }
                } else {
                    val webProfileName = resolveWebViewProfileName(resolvedProfileId)
                    runCatching {
                        if (webProfileName != Profile.DEFAULT_PROFILE_NAME) {
                            ProfileStore.getInstance().getOrCreateProfile(webProfileName)
                        }
                        WebViewCompat.setProfile(webView, webProfileName)
                    }.onFailure { err ->
                        NovaDiagnostics.log(
                            category = DiagnosticCategory.WEBVIEW_INIT,
                            severity = DiagnosticSeverity.WARNING,
                            title = "Browser profile setup failed",
                            detail = "Profile=$resolvedProfileId fell back to default WebView profile.",
                            throwable = err
                        )
                    }
                }
            }

            incognitoMap[tabId] = isIncognito
            tabProfileMap[tabId] = resolvedProfileId
            configureWebView(webView, tabId, isIncognito, isDesktopMode)
            targetPool[tabId] = webView
            webView
        } catch (t: Throwable) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.WEBVIEW_INIT,
                severity = DiagnosticSeverity.FATAL,
                title = "WebView initialization failed",
                detail = "Could not create Chromium WebView instance for tab $tabId.",
                throwable = t
            )
            callbacks.onWebViewInitFailed(
                tabId,
                t.localizedMessage ?: "Android System WebView is unavailable or updating."
            )
            null
        }
    }

    fun attachWebViewToContainer(
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        container: ViewGroup,
        hostContext: Context,
        profileId: String = "default"
    ): Boolean {
        val webView = getOrCreateWebView(
            tabId = tabId,
            isIncognito = isIncognito,
            isDesktopMode = isDesktopMode,
            hostContext = hostContext,
            profileId = profileId
        ) ?: return false
        if (webView.isTerminatedOrDestroyed) return false
        webView.attachActivityContext(hostContext)
        if (webView.parent !== container) {
            detachFromParent(webView)
            container.removeAllViews()
            container.addView(
                webView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        return true
    }

    fun detachWebViewFromContainer(tabId: String, container: ViewGroup) {
        val isIncognito = incognitoMap[tabId] ?: privatePool.containsKey(tabId)
        detachWebViewFromContainer(tabId, isIncognito, container)
    }

    fun detachWebViewFromContainer(tabId: String, isIncognito: Boolean, container: ViewGroup) {
        val webView = poolFor(isIncognito)[tabId]
        if (webView != null && webView.parent === container) {
            container.removeView(webView)
            webView.detachActivityContext()
        } else {
            container.removeAllViews()
        }
    }

    fun getExistingWebView(tabId: String, isIncognito: Boolean? = null): NovaWebView? {
        val candidate = when (isIncognito) {
            true -> privatePool[tabId]
            false -> normalPool[tabId]
            null -> normalPool[tabId] ?: privatePool[tabId]
        }
        return candidate?.takeUnless { it.isTerminatedOrDestroyed }
    }

    fun resetScrollCollapseState(tabId: String) {
        getExistingWebView(tabId)?.resetScrollCollapseState(notify = false)
    }

    fun safeLoadUrl(
        tabId: String,
        url: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        profileId: String = "default"
    ): Boolean {
        if (!BrowserUrlUtils.isAllowedWebUrl(url)) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.NAVIGATION_ERROR,
                severity = DiagnosticSeverity.WARNING,
                title = "Blocked invalid URL navigation",
                detail = "Host=${NovaDiagnostics.sanitizeUrlHost(url)}"
            )
            callbacks.onNetworkError(tabId, "Unsupported or malformed URL scheme.")
            return false
        }

        val wv = getOrCreateWebView(
            tabId = tabId,
            isIncognito = isIncognito,
            isDesktopMode = isDesktopMode,
            profileId = profileId
        ) ?: return false
        if (wv.isTerminatedOrDestroyed) return false
        return try {
            activeUrlByTab[tabId] = url
            wv.loadUrl(url)
            true
        } catch (t: Throwable) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.NAVIGATION_ERROR,
                severity = DiagnosticSeverity.ERROR,
                title = "WebView.loadUrl failed",
                detail = "Host=${NovaDiagnostics.sanitizeUrlHost(url)}",
                throwable = t
            )
            callbacks.onNetworkError(tabId, t.localizedMessage ?: "Navigation failed.")
            false
        }
    }

    fun navigateToTimelineEntry(
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        profileId: String,
        stepsDelta: Int,
        targetUrl: String
    ): Boolean {
        val existing = getExistingWebView(tabId, isIncognito)
        if (existing != null && stepsDelta != 0 && existing.canGoBackOrForward(stepsDelta)) {
            val historyList = runCatching { existing.copyBackForwardList() }.getOrNull()
            val candidateIndex = (historyList?.currentIndex ?: -1) + stepsDelta
            val historyUrl = if (historyList != null && candidateIndex in 0 until historyList.size) {
                historyList.getItemAtIndex(candidateIndex)?.url.orEmpty()
            } else ""
            if (historyUrl.isNotBlank() && historyUrl.trimEnd('/') == targetUrl.trimEnd('/')) {
                activeUrlByTab[tabId] = targetUrl
                existing.goBackOrForward(stepsDelta)
                callbacks.onNavigationStateChanged(tabId, existing.canGoBack(), existing.canGoForward())
                return true
            }
        }
        return safeLoadUrl(tabId, targetUrl, isIncognito, isDesktopMode, profileId)
    }

    fun normalPoolTabIds(): Set<String> = normalPool.keys.toSet()

    fun saveWebViewState(tabId: String, isIncognito: Boolean): Bundle? {
        if (isIncognito) return null
        val wv = normalPool[tabId]?.takeUnless { it.isTerminatedOrDestroyed } ?: return null
        return runCatching {
            val bundle = Bundle()
            val list = wv.saveState(bundle)
            if (list != null && list.size > 0 && !bundle.isEmpty) bundle else null
        }.getOrNull()
    }

    fun restoreWebViewState(
        tabId: String,
        expectedUrl: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        savedState: Bundle,
        profileId: String = "default"
    ): Boolean {
        if (isIncognito || savedState.isEmpty) return false
        if (expectedUrl.isNotBlank() && !BrowserUrlUtils.isAllowedWebUrl(expectedUrl)) return false
        val wv = getOrCreateWebView(
            tabId = tabId,
            isIncognito = false,
            isDesktopMode = isDesktopMode,
            profileId = profileId
        ) ?: return false
        if (wv.isTerminatedOrDestroyed) return false
        return runCatching {
            if (expectedUrl.isNotBlank()) {
                activeUrlByTab[tabId] = expectedUrl
            }
            val list = wv.restoreState(savedState)
            val restoredUrl = list?.currentItem?.url.orEmpty()
            if (list != null && list.size > 0 && restoredUrl.isNotBlank() && BrowserUrlUtils.isAllowedWebUrl(restoredUrl)) {
                if (expectedUrl.isNotBlank() && restoredUrl.trimEnd('/') != expectedUrl.trimEnd('/')) {
                    activeUrlByTab[tabId] = expectedUrl
                    wv.loadUrl(expectedUrl)
                } else {
                    activeUrlByTab[tabId] = restoredUrl
                }
                callbacks.onNavigationStateChanged(tabId, wv.canGoBack(), wv.canGoForward())
                true
            } else {
                NovaDiagnostics.logSessionDebug(
                    title = "WebView bundle restore incomplete",
                    detail = "Tab=$tabId fell back to URL load (listSize=${list?.size ?: 0})"
                )
                false
            }
        }.onFailure { err ->
            NovaDiagnostics.log(
                category = DiagnosticCategory.SESSION,
                severity = DiagnosticSeverity.WARNING,
                title = "WebView bundle restore failed",
                detail = "Tab=$tabId will reload URL directly.",
                throwable = err
            )
        }.getOrDefault(false)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(
        webView: NovaWebView,
        tabId: String,
        isIncognito: Boolean,
        isDesktopMode: Boolean
    ) {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = !isIncognito
            @Suppress("DEPRECATION")
            saveFormData = !isIncognito && !currentSettings.antiFingerprintingEnabled
            allowFileAccess = false
            allowContentAccess = false
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            mediaPlaybackRequiresUserGesture = false
            cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            setGeolocationEnabled(true)
            setGeolocationDatabasePath(appContext.filesDir.path)
        }

        val existingCompat = compatByTab[tabId]
        if (existingCompat != null) {
            applyCompatibilityConfig(tabId, webView, existingCompat)
        } else {
            applyDesktopMode(webView, isDesktopMode)
        }
        applySettingsToWebView(webView, currentSettings, isIncognito, tabId)
        webView.scrollCollapseListener = { shouldCollapse ->
            callbacks.onScrollCollapseChanged(tabId, shouldCollapse)
        }

        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_VIEW_RENDERER_CLIENT_BASIC_USAGE)) {
            runCatching {
                WebViewCompat.setWebViewRenderProcessClient(
                    webView,
                    ContextCompat.getMainExecutor(appContext),
                    object : WebViewRenderProcessClient() {
                        override fun onRenderProcessUnresponsive(view: WebView, renderer: WebViewRenderProcess?) {
                            NovaDiagnostics.log(
                                category = DiagnosticCategory.CHROMIUM_ERROR,
                                severity = DiagnosticSeverity.WARNING,
                                title = "Renderer process unresponsive",
                                detail = "Tab=$tabId host=${NovaDiagnostics.sanitizeUrlHost(activeUrlByTab[tabId])}"
                            )
                            callbacks.onRendererResponsiveState(tabId, true)
                        }

                        override fun onRenderProcessResponsive(view: WebView, renderer: WebViewRenderProcess?) {
                            callbacks.onRendererResponsiveState(tabId, false)
                        }
                    }
                )
            }.onFailure { err ->
                NovaDiagnostics.log(
                    category = DiagnosticCategory.WEBVIEW_INIT,
                    severity = DiagnosticSeverity.WARNING,
                    title = "RenderProcessClient registration skipped",
                    detail = "Tab=$tabId",
                    throwable = err
                )
            }
        }

        webView.addJavascriptInterface(
            object {
                @JavascriptInterface
                fun onMediaUpdate(json: String) {
                    mainHandler.post {
                        val wv = poolFor(isIncognito)[tabId] ?: return@post
                        if (wv.isTerminatedOrDestroyed) return@post
                        val currentUrl = activeUrlByTab[tabId].orEmpty()
                        if (currentUrl.isBlank() || currentUrl.startsWith("about:")) return@post
                        val title = wv.title.orEmpty().ifBlank { BrowserUrlUtils.extractDisplayHost(currentUrl) }
                        val snapshot = parseMediaSnapshotJson(json)
                        callbacks.onMediaStateChanged(
                            tabId = tabId,
                            snapshot = snapshot,
                            title = title,
                            host = BrowserUrlUtils.extractDisplayHost(currentUrl)
                        )
                    }
                }
            },
            "NovaMediaBridge"
        )

        webView.setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                callbacks.onFindResult(tabId, activeMatchOrdinal, numberOfMatches)
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            if (!url.isNullOrBlank()) {
                callbacks.onDownloadRequested(url, userAgent, contentDisposition, mimeType, contentLength)
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                callbacks.onProgressChanged(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    callbacks.onTitleReceived(tabId, title)
                }
            }

            override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
                callbacks.onFaviconReceived(tabId, icon)
                if (icon != null) {
                    val dominant = extractDominantSiteColor(icon)
                    if (dominant != null) {
                        callbacks.onThemeColorChanged(tabId, dominant.toArgb(), isAuthoritative = false)
                    }
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val hitUrl = runCatching { view?.hitTestResult?.extra }.getOrNull()
                if (!hitUrl.isNullOrBlank() && BrowserUrlUtils.isAllowedWebUrl(hitUrl)) {
                    callbacks.onOpenNewTabRequest(hitUrl, isIncognito)
                    return true
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val hostCtx = view?.context ?: appContext
                val parentProfileId = tabProfileMap[tabId] ?: "default"
                val destroyed = java.util.concurrent.atomic.AtomicBoolean(false)
                val tempWebView = runCatching {
                    WebView(hostCtx).apply {
                        if (isMultiProfileIsolationSupported()) {
                            runCatching {
                                val targetProfile = if (isIncognito) {
                                    INCOGNITO_PROFILE_NAME
                                } else {
                                    resolveWebViewProfileName(parentProfileId)
                                }
                                if (targetProfile != Profile.DEFAULT_PROFILE_NAME) {
                                    ProfileStore.getInstance().getOrCreateProfile(targetProfile)
                                }
                                WebViewCompat.setProfile(this, targetProfile)
                            }
                        }
                        settings.apply {
                            javaScriptEnabled = false
                            allowFileAccess = false
                            allowContentAccess = false
                            setSupportMultipleWindows(false)
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                v: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val target = request?.url?.toString().orEmpty()
                                if (BrowserUrlUtils.isAllowedWebUrl(target)) {
                                    callbacks.onOpenNewTabRequest(target, isIncognito)
                                }
                                if (destroyed.compareAndSet(false, true)) {
                                    runCatching {
                                        v?.stopLoading()
                                        v?.destroy()
                                    }
                                }
                                return true
                            }

                            override fun onReceivedSslError(
                                v: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                handler?.cancel()
                            }
                        }
                    }
                }.getOrNull() ?: return false
                mainHandler.postDelayed({
                    if (destroyed.compareAndSet(false, true)) {
                        runCatching {
                            tempWebView.stopLoading()
                            tempWebView.destroy()
                        }
                    }
                }, 5_000L)
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                if (filePathCallback == null) return false
                val acceptTypes = fileChooserParams?.acceptTypes
                    ?.filter { it.isNotBlank() }
                    ?.toTypedArray()
                    ?: emptyArray()
                val allowMultiple = fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                val handled = callbacks.onFileChooserRequested(filePathCallback, acceptTypes, allowMultiple)
                if (!handled) {
                    filePathCallback.onReceiveValue(null)
                }
                return handled
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) {
                    callbacks.onEnterFullscreen(view, callback)
                }
            }

            override fun onHideCustomView() {
                callbacks.onExitFullscreen()
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                if (request != null) {
                    callbacks.onPermissionRequested(tabId, request)
                }
            }

            override fun onPermissionRequestCanceled(request: PermissionRequest?) {
                if (request != null) {
                    callbacks.onPermissionRequestCanceled(tabId, request)
                }
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                if (origin != null && callback != null) {
                    callbacks.onGeolocationPromptRequested(tabId, origin, callback)
                } else {
                    callback?.invoke(origin, false, false)
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val urlStr = uri.toString()
                val scheme = uri.scheme?.lowercase().orEmpty()

                if (scheme != "http" && scheme != "https" && scheme != "about" && scheme != "data") {
                    val safeExternalSchemes = setOf("mailto", "tel", "sms", "smsto", "geo", "market")
                    if (!request.isForMainFrame || !request.hasGesture() || scheme !in safeExternalSchemes) {
                        NovaDiagnostics.log(
                            category = DiagnosticCategory.NAVIGATION_ERROR,
                            severity = DiagnosticSeverity.WARNING,
                            title = "Blocked external scheme launch ($scheme)",
                            detail = "mainFrame=${request.isForMainFrame} hasGesture=${request.hasGesture()}"
                        )
                        return true
                    }
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                            addCategory(Intent.CATEGORY_BROWSABLE)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        callbacks.onExternalIntent(intent)
                    }.onFailure { err ->
                        NovaDiagnostics.log(
                            category = DiagnosticCategory.NAVIGATION_ERROR,
                            severity = DiagnosticSeverity.WARNING,
                            title = "External scheme launch failed ($scheme)",
                            detail = "No handler or invalid URI for scheme '$scheme'.",
                            throwable = err
                        )
                    }
                    return true
                }

                if (request.isForMainFrame && (scheme == "http" || scheme == "https")) {
                    val securityResult = safeBrowsingChecker.checkLocalFast(
                        url = urlStr,
                        safeBrowsingEnabled = currentSettings.safeBrowsingEnabled,
                        httpsOnlyWarning = currentSettings.httpsOnlyWarning,
                        isMainFrame = true
                    )
                    when (securityResult?.riskLevel) {
                        SecurityRiskLevel.DANGEROUS -> {
                            callbacks.onMainFrameSecurityRisk(
                                tabId = tabId,
                                url = urlStr,
                                reason = securityResult.reason ?: "Blocked dangerous navigation.",
                                riskLevel = SecurityRiskLevel.DANGEROUS,
                                decodedHost = securityResult.decodedUnicodeHost,
                                originalHost = securityResult.originalHost
                            )
                            return true
                        }
                        SecurityRiskLevel.SUSPICIOUS -> {
                            if (!allowedSuspiciousOnce.remove(urlStr) && !allowedSuspiciousOnce.remove(urlStr.trimEnd('/'))) {
                                callbacks.onMainFrameSecurityRisk(
                                    tabId = tabId,
                                    url = urlStr,
                                    reason = securityResult.reason ?: "Suspicious or deceptive domain detected.",
                                    riskLevel = SecurityRiskLevel.SUSPICIOUS,
                                    decodedHost = securityResult.decodedUnicodeHost,
                                    originalHost = securityResult.originalHost
                                )
                                return true
                            }
                        }
                        else -> Unit
                    }
                }

                if (scheme == "http" && currentSettings.httpsOnlyWarning && request.isForMainFrame) {
                    if (!allowedHttpOnce.remove(urlStr) && !allowedHttpOnce.remove(urlStr.trimEnd('/'))) {
                        callbacks.onHttpWarningRequired(tabId, urlStr)
                        return true
                    }
                }

                val currentUiUrl = activeUrlByTab[tabId]
                if (request.isForMainFrame &&
                    currentSettings.openLinksInNewTabs &&
                    request.hasGesture() &&
                    !currentUiUrl.isNullOrBlank() &&
                    currentUiUrl != urlStr
                ) {
                    callbacks.onOpenNewTabRequest(urlStr, isIncognito)
                    return true
                }

                if (request.isForMainFrame) {
                    activeUrlByTab[tabId] = urlStr
                }

                return false
            }

            /**
             * CRITICAL: Called on a Chromium background IO thread!
             * NEVER call WebView methods (view.url, view.settings, etc.) here or Android throws
             * RuntimeException("A WebView method was called on thread ...").
             */
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                return try {
                    val reqUrl = request?.url?.toString() ?: return null
                    val pageUrl = activeUrlByTab[tabId]
                        ?: request.requestHeaders?.get("Referer")
                        ?: reqUrl
                    val settingsSnapshot = currentSettings

                    val isMainFrame = request.isForMainFrame

                    // 1. Evaluate IDN & threat safety for both main-frame redirects and subresources
                    if (isMainFrame) {
                        val mainResult = safeBrowsingChecker.checkLocalFast(
                            url = reqUrl,
                            safeBrowsingEnabled = settingsSnapshot.safeBrowsingEnabled,
                            httpsOnlyWarning = settingsSnapshot.httpsOnlyWarning,
                            isMainFrame = true
                        )
                        if (mainResult != null && (mainResult.riskLevel == SecurityRiskLevel.DANGEROUS ||
                            (mainResult.riskLevel == SecurityRiskLevel.SUSPICIOUS &&
                                !allowedSuspiciousOnce.contains(reqUrl) &&
                                !allowedSuspiciousOnce.contains(reqUrl.trimEnd('/'))))
                        ) {
                            mainHandler.post {
                                callbacks.onMainFrameSecurityRisk(
                                    tabId = tabId,
                                    url = reqUrl,
                                    reason = mainResult.reason ?: "Blocked potentially unsafe navigation.",
                                    riskLevel = mainResult.riskLevel,
                                    decodedHost = mainResult.decodedUnicodeHost,
                                    originalHost = mainResult.originalHost
                                )
                            }
                            return adBlockerEngine.emptyWebResponse()
                        }
                    } else {
                        val subresourceResult = safeBrowsingChecker.evaluateSubresource(
                            requestUrl = reqUrl,
                            pageUrl = pageUrl,
                            safeBrowsingEnabled = settingsSnapshot.safeBrowsingEnabled
                        )
                        if (subresourceResult.riskLevel == SecurityRiskLevel.DANGEROUS ||
                            subresourceResult.riskLevel == SecurityRiskLevel.SUSPICIOUS
                        ) {
                            NovaDiagnostics.log(
                                category = DiagnosticCategory.NETWORK_ERROR,
                                severity = DiagnosticSeverity.WARNING,
                                title = "Subresource blocked by Security Engine",
                                detail = "Tab=$tabId | Risk=${subresourceResult.riskLevel} | Reason=${subresourceResult.reason}"
                            )
                            callbacks.onSubresourceBlocked(
                                tabId,
                                reqUrl,
                                subresourceResult.reason ?: "Blocked potentially harmful subresource.",
                                subresourceResult.riskLevel
                            )
                            return adBlockerEngine.emptyWebResponse()
                        }
                    }

                    // 2. Ad & Tracker Blocking (pass isMainFrame & resourceType to protect top-level nav & type rules)
                    val resourceType = AdBlockerEngine.resourceTypeFromHeaders(
                        request.requestHeaders.orEmpty(),
                        isMainFrame
                    )
                    val decision = adBlockerEngine.evaluateRequest(
                        requestUrl = reqUrl,
                        pageUrl = pageUrl,
                        adBlockerEnabled = settingsSnapshot.adBlockerEnabled,
                        trackerProtectionEnabled = settingsSnapshot.trackerProtectionEnabled,
                        resourceType = resourceType,
                        isMainFrame = isMainFrame
                    )
                    if (decision.shouldBlock) {
                        callbacks.onResourceBlocked(tabId, decision.category)
                        adBlockerEngine.emptyWebResponse()
                    } else {
                        null
                    }
                } catch (t: Throwable) {
                    NovaDiagnostics.log(
                        category = DiagnosticCategory.CHROMIUM_ERROR,
                        severity = DiagnosticSeverity.WARNING,
                        title = "shouldInterceptRequest guard caught error",
                        detail = "Tab=$tabId",
                        throwable = t
                    )
                    null
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val targetUrl = url.orEmpty()
                if (targetUrl.isNotBlank()) {
                    activeUrlByTab[tabId] = targetUrl
                }
                (view as? NovaWebView)?.resetScrollCollapseState(notify = true)
                callbacks.onPageStarted(tabId, targetUrl)
                view?.let {
                    callbacks.onNavigationStateChanged(tabId, it.canGoBack(), it.canGoForward())
                }
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                if (!url.isNullOrBlank()) {
                    activeUrlByTab[tabId] = url
                }
                view?.let {
                    callbacks.onNavigationStateChanged(tabId, it.canGoBack(), it.canGoForward())
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val finalUrl = url.orEmpty()
                if (finalUrl.isNotBlank()) {
                    activeUrlByTab[tabId] = finalUrl
                }
                val title = view?.title.orEmpty().ifBlank { BrowserUrlUtils.extractDisplayHost(finalUrl) }
                callbacks.onPageFinished(tabId, finalUrl, title)
                val novaView = view as? NovaWebView
                if (view != null && novaView?.isTerminatedOrDestroyed != true) {
                    callbacks.onNavigationStateChanged(tabId, view.canGoBack(), view.canGoForward())
                    detectMediaPlayback(view, tabId, title, finalUrl)
                    extractTlsInfo(view, tabId)
                    extractQuickSnippetAndMetrics(view, tabId)
                    injectFloatingOmniboxScrollClearance(view)
                    extractThemeColorMeta(view, tabId)
                    applyTargetedCompatShimIfPresent(view, tabId, finalUrl)
                }
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                handler?.cancel()
                val errUrl = error?.url ?: activeUrlByTab[tabId].orEmpty()
                val errDetail = when (error?.primaryError) {
                    SslError.SSL_EXPIRED -> "The website's SSL/TLS certificate has expired."
                    SslError.SSL_IDMISMATCH -> "Certificate hostname does not match this website."
                    SslError.SSL_UNTRUSTED -> "The certificate authority is not trusted."
                    SslError.SSL_NOTYETVALID -> "The certificate is not yet valid."
                    else -> "Invalid or unsafe TLS certificate detected."
                }
                NovaDiagnostics.log(
                    category = DiagnosticCategory.NETWORK_ERROR,
                    severity = DiagnosticSeverity.WARNING,
                    title = "TLS certificate rejected",
                    detail = "Host=${NovaDiagnostics.sanitizeUrlHost(errUrl)} | $errDetail"
                )
                callbacks.onSslErrorBlocked(tabId, errUrl, errDetail)
            }

            override fun onSafeBrowsingHit(
                view: WebView?,
                request: WebResourceRequest?,
                threatType: Int,
                callback: SafeBrowsingResponse?
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    callback?.backToSafety(true)
                }
                val threatUrl = request?.url?.toString() ?: activeUrlByTab[tabId].orEmpty()
                NovaDiagnostics.log(
                    category = DiagnosticCategory.NAVIGATION_ERROR,
                    severity = DiagnosticSeverity.WARNING,
                    title = "Android Safe Browsing blocked navigation",
                    detail = "Host=${NovaDiagnostics.sanitizeUrlHost(threatUrl)} threatType=$threatType"
                )
                callbacks.onSafeBrowsingBlocked(
                    tabId,
                    threatUrl,
                    "Blocked by Android Safe Browsing protection."
                )
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame != true) return
                val errorCode = error?.errorCode ?: ERROR_UNKNOWN
                // Ignore cancelled requests triggered by redirects or user stop/override
                if (errorCode == ERROR_UNKNOWN && error?.description?.toString()?.contains("ERR_ABORTED", ignoreCase = true) == true) {
                    return
                }
                val rawDesc = error?.description?.toString()?.trim().orEmpty()
                if (rawDesc.equals("net::ERR_ABORTED", ignoreCase = true)) return

                val friendlyDesc = when (errorCode) {
                    ERROR_HOST_LOOKUP -> "Site address could not be resolved ($rawDesc). Check spelling or DNS/internet connection."
                    ERROR_CONNECT -> "Could not connect to server ($rawDesc)."
                    ERROR_TIMEOUT -> "The website took too long to respond ($rawDesc)."
                    ERROR_REDIRECT_LOOP -> "Too many redirects occurred while loading this page."
                    ERROR_FAILED_SSL_HANDSHAKE -> "Secure TLS handshake failed ($rawDesc)."
                    else -> rawDesc.ifBlank { "Unable to load webpage (code $errorCode)." }
                }
                NovaDiagnostics.log(
                    category = DiagnosticCategory.NETWORK_ERROR,
                    severity = DiagnosticSeverity.ERROR,
                    title = "Main-frame network error ($errorCode)",
                    detail = "Host=${NovaDiagnostics.sanitizeUrlHost(request.url?.toString())} | $friendlyDesc"
                )
                callbacks.onNetworkError(tabId, friendlyDesc)
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 500) {
                    NovaDiagnostics.log(
                        category = DiagnosticCategory.CHROMIUM_ERROR,
                        severity = DiagnosticSeverity.WARNING,
                        title = "Server HTTP ${errorResponse?.statusCode}",
                        detail = "Host=${NovaDiagnostics.sanitizeUrlHost(request.url?.toString())}"
                    )
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    detail?.didCrash() == true
                } else {
                    true
                }
                val priority = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    detail?.rendererPriorityAtExit() ?: -1
                } else -1

                crashCountByTab[tabId] = (crashCountByTab[tabId] ?: 0) + 1
                NovaDiagnostics.log(
                    category = DiagnosticCategory.RENDERER_CRASH,
                    severity = DiagnosticSeverity.ERROR,
                    title = if (didCrash) "WebView renderer process crashed" else "WebView renderer killed by OS",
                    detail = "Tab=$tabId host=${NovaDiagnostics.sanitizeUrlHost(activeUrlByTab[tabId])} didCrash=$didCrash priority=$priority"
                )

                (view as? NovaWebView)?.isTerminatedOrDestroyed = true
                val sessionPool = poolFor(isIncognito)
                sessionPool.remove(tabId)?.let { dead ->
                    dead.isTerminatedOrDestroyed = true
                    detachFromParent(dead)
                    dead.detachActivityContext()
                    runCatching { dead.destroy() }
                }
                callbacks.onRendererCrashed(tabId, didCrash)
                return true
            }
        }
    }

    private fun extractTlsInfo(webView: WebView, tabId: String) {
        val cert = runCatching { webView.certificate }.getOrNull()
        if (cert == null) {
            callbacks.onTlsCertificateInfo(tabId, null, null, null)
            return
        }
        val issuedBy = cert.issuedBy?.cName?.ifBlank { cert.issuedBy?.dName }
        val issuedTo = cert.issuedTo?.cName?.ifBlank { cert.issuedTo?.dName }
        val validUntil = cert.validNotAfterDate?.let { certDateFormat.format(it) }
        callbacks.onTlsCertificateInfo(tabId, issuedBy, issuedTo, validUntil)
    }

    private fun extractQuickSnippetAndMetrics(webView: WebView, tabId: String) {
        if ((webView as? NovaWebView)?.isTerminatedOrDestroyed == true) return
        runCatching {
            // Use textContent instead of innerText to avoid triggering a synchronous layout/reflow pass on page finish
            webView.evaluateJavascript(
                "(function(){ var raw=(document.body&&document.body.textContent)?document.body.textContent:''; var t=raw.replace(/\\s+/g,' ').trim().slice(0,420); var d=document.getElementsByTagName('*').length; var h=(window.performance&&window.performance.memory)?(window.performance.memory.usedJSHeapSize/(1024*1024)):(d*0.015); return JSON.stringify({s:t,d:d,h:h}); })();"
            ) { raw ->
                val jsonStr = PageIntelligenceExtractor.unescapeEvalResult(raw)
                if (jsonStr.isNotBlank()) {
                    runCatching {
                        val obj = org.json.JSONObject(jsonStr)
                        callbacks.onSnippetAndMetricsExtracted(
                            tabId = tabId,
                            snippet = obj.optString("s", ""),
                            domNodes = obj.optInt("d", 0),
                            heapMb = obj.optDouble("h", 0.0)
                        )
                    }
                }
            }
        }
    }

    private fun extractThemeColorMeta(webView: WebView, tabId: String) {
        if ((webView as? NovaWebView)?.isTerminatedOrDestroyed == true) return
        runCatching {
            webView.evaluateJavascript(
                "(function(){ var m=document.querySelector('meta[name=\"theme-color\"], meta[name=\"THEME-COLOR\"]'); return m ? (m.getAttribute('content')||'') : ''; })();"
            ) { raw ->
                val rawColor = PageIntelligenceExtractor.unescapeEvalResult(raw).trim()
                val parsed = parseCssThemeColor(rawColor)
                if (parsed != null) {
                    callbacks.onThemeColorChanged(tabId, parsed.toArgb(), isAuthoritative = true)
                }
            }
        }
    }

    /**
     * Applies non-intrusive bottom scroll clearance on scrollable documents so footer links
     * at the very bottom of a page remain reachable above the floating omnibox capsule while
     * keeping the WebView viewport 100% full-bleed edge-to-edge.
     */
    private fun injectFloatingOmniboxScrollClearance(webView: WebView) {
        if ((webView as? NovaWebView)?.isTerminatedOrDestroyed == true) return
        runCatching {
            webView.evaluateJavascript(
                """
                (function() {
                    var docEl = document.documentElement;
                    var body = document.body;
                    if (!docEl || !body) return;
                    docEl.style.scrollPaddingBottom = '88px';
                    if (body.dataset && body.dataset.novaBottomClearanceApplied === '1') return;
                    var htmlStyle = window.getComputedStyle(docEl);
                    var bodyStyle = window.getComputedStyle(body);
                    if (htmlStyle.overflowY === 'hidden' || bodyStyle.overflowY === 'hidden') return;
                    if (docEl.scrollHeight <= window.innerHeight + 16) return;
                    var currentPad = parseFloat(bodyStyle.paddingBottom) || 0;
                    if (currentPad < 84) {
                        body.style.paddingBottom = '84px';
                    }
                    if (body.dataset) {
                        body.dataset.novaBottomClearanceApplied = '1';
                    }
                })();
                """.trimIndent(),
                null
            )
        }
    }

    private fun applySettingsToWebView(
        webView: WebView,
        settings: BrowserSettings,
        isIncognito: Boolean = false,
        tabId: String? = null
    ) {
        if ((webView as? NovaWebView)?.isTerminatedOrDestroyed == true) return
        if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
            runCatching {
                WebSettingsCompat.setSafeBrowsingEnabled(webView.settings, settings.safeBrowsingEnabled)
            }
        }
        webView.settings.textZoom = settings.textZoomPercent.coerceIn(75, 180)
        @Suppress("DEPRECATION")
        webView.settings.saveFormData = !isIncognito && !settings.antiFingerprintingEnabled
        if (tabId != null) {
            val compat = compatByTab[tabId]
            if (compat != null) {
                webView.settings.userAgentString = compat.resolveUserAgent(
                    defaultUserAgent = defaultUserAgent,
                    desktopUserAgent = DESKTOP_USER_AGENT,
                    legacyAndroidUserAgent = WebCompatibilityResolver.LEGACY_ANDROID_USER_AGENT,
                    antiFingerprintingEnabled = settings.antiFingerprintingEnabled
                )
            }
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            runCatching {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, settings.forceDarkWebContent)
            }
        }
        runCatching {
            val cookieManager = getCookieManagerForWebView(webView, isIncognito)
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(
                webView,
                !settings.blockThirdPartyCookies && !isIncognito
            )
        }
    }

    private fun getCookieManagerForWebView(webView: WebView, isIncognito: Boolean): CookieManager {
        if (isMultiProfileIsolationSupported()) {
            val profile = runCatching { WebViewCompat.getProfile(webView) }.getOrNull()
            if (profile != null) return profile.cookieManager
        }
        return CookieManager.getInstance()
    }

    /**
     * Resolves the CookieManager and WebStorage belonging strictly to [profileId] and [isIncognito].
     * Never falls back to the default profile store when an isolated incognito/custom profile
     * has not been instantiated yet.
     */
    fun resolveCookieStore(
        profileId: String,
        isIncognito: Boolean
    ): Triple<CookieManager?, WebStorage?, Boolean> {
        val cleanId = profileId.trim().ifBlank { "default" }
        if (isMultiProfileIsolationSupported()) {
            return runCatching {
                val store = ProfileStore.getInstance()
                if (isIncognito) {
                    val profile = store.getProfile(INCOGNITO_PROFILE_NAME)
                    Triple(profile?.cookieManager, profile?.webStorage, true)
                } else if (cleanId == "default") {
                    Triple(CookieManager.getInstance(), WebStorage.getInstance(), true)
                } else {
                    val profile = store.getProfile(resolveWebViewProfileName(cleanId))
                    Triple(profile?.cookieManager, profile?.webStorage, true)
                }
            }.getOrElse {
                Triple(null, null, true)
            }
        }
        if (isIncognito) {
            return if (privatePool.isNotEmpty()) {
                Triple(CookieManager.getInstance(), WebStorage.getInstance(), false)
            } else {
                Triple(null, null, false)
            }
        }
        return Triple(CookieManager.getInstance(), WebStorage.getInstance(), cleanId == "default")
    }

    fun applyDesktopMode(webView: WebView, isDesktop: Boolean) {
        if ((webView as? NovaWebView)?.isTerminatedOrDestroyed == true) return
        val effectiveUa = if (currentSettings.antiFingerprintingEnabled) {
            if (isDesktop) {
                AntiFingerprintingEngine.buildReducedDesktopUserAgent(defaultUserAgent)
            } else {
                AntiFingerprintingEngine.buildReducedMobileUserAgent(defaultUserAgent)
            }
        } else {
            if (isDesktop) DESKTOP_USER_AGENT else defaultUserAgent
        }
        webView.settings.apply {
            userAgentString = effectiveUa
            useWideViewPort = isDesktop
            loadWithOverviewMode = isDesktop
        }
    }

    fun applyCompatibilityConfig(
        tabId: String,
        webView: WebView,
        compatibility: ResolvedSiteCompatibility
    ) {
        if ((webView as? NovaWebView)?.isTerminatedOrDestroyed == true) return
        compatByTab[tabId] = compatibility
        webView.settings.apply {
            userAgentString = compatibility.resolveUserAgent(
                defaultUserAgent = defaultUserAgent,
                desktopUserAgent = DESKTOP_USER_AGENT,
                legacyAndroidUserAgent = WebCompatibilityResolver.LEGACY_ANDROID_USER_AGENT,
                antiFingerprintingEnabled = currentSettings.antiFingerprintingEnabled
            )
            useWideViewPort = compatibility.useWideViewPort
            loadWithOverviewMode = compatibility.loadWithOverviewMode
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
        }
    }

    private fun applyTargetedCompatShimIfPresent(webView: WebView, tabId: String, pageUrl: String) {
        val compat = compatByTab[tabId] ?: return
        val currentDomain = SmartDesktopResolver.normalizeDomain(pageUrl)
        if (compat.domain.isNotBlank() && currentDomain.isNotBlank() && compat.domain != currentDomain) {
            return
        }
        val script = WebCompatibilityResolver.buildTargetedCompatibilityScript(
            forceZoom = compat.forceZoom,
            applyViewportShim = compat.applyViewportShim
        ) ?: return
        runCatching { webView.evaluateJavascript(script, null) }
    }

    fun detachFromParent(webView: WebView) {
        (webView.parent as? ViewGroup)?.removeView(webView)
    }

    fun captureThumbnail(tabId: String): Bitmap? {
        val webView = getExistingWebView(tabId) ?: return null
        if (webView.width <= 0 || webView.height <= 0 || !webView.isAttachedToWindow) return null
        return try {
            val targetWidth = 300
            val aspect = webView.height.toFloat() / webView.width.toFloat()
            val targetHeight = (targetWidth * aspect).toInt().coerceIn(220, 480)
            val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            val scaleX = targetWidth.toFloat() / webView.width.toFloat()
            val scaleY = targetHeight.toFloat() / webView.height.toFloat()
            canvas.scale(scaleX, scaleY)
            webView.draw(canvas)
            bitmap
        } catch (t: Throwable) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.MEMORY_WARNING,
                severity = DiagnosticSeverity.WARNING,
                title = "Thumbnail capture failed",
                detail = "Tab=$tabId",
                throwable = t
            )
            null
        }
    }

    fun captureFullPageBitmap(tabId: String): Bitmap? {
        val webView = getExistingWebView(tabId) ?: return null
        if (webView.width <= 0 || webView.height <= 0 || !webView.isAttachedToWindow) return null
        return try {
            val density = webView.resources.displayMetrics.density.coerceAtLeast(1f)
            val contentH = (webView.contentHeight * density).toInt()
                .coerceAtLeast(webView.height)
                .coerceAtMost(minOf(webView.height * 4, 4800))
            val bitmap = Bitmap.createBitmap(webView.width, contentH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val savedScrollY = webView.scrollY
            webView.scrollTo(0, 0)
            webView.draw(canvas)
            webView.scrollTo(0, savedScrollY)
            bitmap
        } catch (t: Throwable) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.MEMORY_WARNING,
                severity = DiagnosticSeverity.ERROR,
                title = "Full-page screenshot failed",
                detail = "Tab=$tabId (possible low memory or GPU layer constraint)",
                throwable = t
            )
            null
        }
    }

    fun extractPageText(tabId: String, onResult: (String) -> Unit) {
        val webView = getExistingWebView(tabId)
        if (webView == null) {
            onResult("")
            return
        }
        runCatching {
            webView.evaluateJavascript(
                "(function(){ return (document.body && document.body.innerText) ? document.body.innerText.slice(0, 16000) : ''; })();"
            ) { raw ->
                onResult(PageIntelligenceExtractor.unescapeEvalResult(raw))
            }
        }.onFailure { onResult("") }
    }

    fun extractReaderContent(tabId: String, onResult: (title: String, content: String) -> Unit) {
        val webView = getExistingWebView(tabId)
        if (webView == null) {
            onResult("", "")
            return
        }
        runCatching {
            webView.evaluateJavascript(PageIntelligenceExtractor.JS_EXTRACT_READER) { raw ->
                val (title, content) = PageIntelligenceExtractor.parseReaderJson(raw)
                onResult(title, content)
            }
        }.onFailure { onResult("", "") }
    }

    fun evaluateJavascriptSafe(
        tabId: String,
        script: String,
        isIncognito: Boolean? = null,
        onResult: (String?) -> Unit = {}
    ) {
        val webView = getExistingWebView(tabId, isIncognito)
        if (webView == null || webView.isTerminatedOrDestroyed) {
            onResult(null)
            return
        }
        runCatching {
            webView.evaluateJavascript(script) { raw -> onResult(raw) }
        }.onFailure {
            onResult(null)
        }
    }

    fun applyHighlightsToTab(
        tabId: String,
        isIncognito: Boolean,
        highlights: List<HighlightAnchorPayload>,
        scrollToId: Long? = null,
        onResult: (applied: Int, missing: Int) -> Unit = { _, _ -> }
    ) {
        if (isIncognito || highlights.isEmpty()) {
            onResult(0, 0)
            return
        }
        val webView = getExistingWebView(tabId, isIncognito = false)
        if (webView == null || webView.isTerminatedOrDestroyed) {
            onResult(0, highlights.size)
            return
        }
        val script = WebHighlightEngine.buildHighlightInjectionJs(highlights, scrollToId)
        runCatching {
            webView.evaluateJavascript(script) { raw ->
                val (applied, missing) = WebHighlightEngine.parseHighlightApplyReport(raw)
                onResult(applied, missing)
            }
        }.onFailure {
            onResult(0, highlights.size)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun createEphemeralComparisonWebView(
        hostContext: Context,
        isIncognito: Boolean,
        profileId: String,
        onUrlUpdated: (String) -> Unit,
        onTitleUpdated: (String) -> Unit,
        onProgressUpdated: (Int) -> Unit,
        onNavStateUpdated: (canGoBack: Boolean, canGoForward: Boolean) -> Unit,
        onError: (String) -> Unit
    ): NovaWebView? {
        return try {
            ensureSafeBrowsingStarted()
            if (isIncognito) markIncognitoDirty(true)
            val wrappedContext = MutableContextWrapper(hostContext)
            val webView = NovaWebView(wrappedContext, appContext) { _, _, _ -> }.apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                attachActivityContext(hostContext)
                setLayerType(View.LAYER_TYPE_NONE, null)
            }
            if (isMultiProfileIsolationSupported()) {
                val targetProfile = if (isIncognito) INCOGNITO_PROFILE_NAME else resolveWebViewProfileName(profileId)
                runCatching {
                    if (targetProfile != Profile.DEFAULT_PROFILE_NAME) {
                        ProfileStore.getInstance().getOrCreateProfile(targetProfile)
                    }
                    WebViewCompat.setProfile(webView, targetProfile)
                }
            }
            webView.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = !isIncognito
                @Suppress("DEPRECATION")
                saveFormData = !isIncognito && !currentSettings.antiFingerprintingEnabled
                allowFileAccess = false
                allowContentAccess = false
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                builtInZoomControls = true
                displayZoomControls = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                userAgentString = if (currentSettings.antiFingerprintingEnabled) {
                    AntiFingerprintingEngine.buildReducedMobileUserAgent(defaultUserAgent)
                } else {
                    defaultUserAgent
                }
            }
            applySettingsToWebView(webView, currentSettings, isIncognito)

            val activePaneUrlRef = java.util.concurrent.atomic.AtomicReference("")
            webView.webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    mainHandler.post { onProgressUpdated(newProgress) }
                }
                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        mainHandler.post { onTitleUpdated(title) }
                    }
                }
            }
            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val uri = request?.url ?: return false
                    val urlStr = uri.toString()
                    val scheme = uri.scheme?.lowercase().orEmpty()
                    if (scheme != "http" && scheme != "https") return true
                    if (scheme == "http" && currentSettings.httpsOnlyWarning && request.isForMainFrame) {
                        mainHandler.post { onError("HTTPS-Only warning: $urlStr uses insecure HTTP.") }
                        return true
                    }
                    if (request.isForMainFrame) {
                        val securityResult = safeBrowsingChecker.checkLocalFast(
                            url = urlStr,
                            safeBrowsingEnabled = currentSettings.safeBrowsingEnabled,
                            httpsOnlyWarning = currentSettings.httpsOnlyWarning,
                            isMainFrame = true
                        )
                        if (securityResult != null && (securityResult.riskLevel == SecurityRiskLevel.DANGEROUS ||
                            securityResult.riskLevel == SecurityRiskLevel.SUSPICIOUS)
                        ) {
                            mainHandler.post { onError(securityResult.reason ?: "Blocked potentially unsafe navigation.") }
                            return true
                        }
                        activePaneUrlRef.set(urlStr)
                    }
                    return false
                }

                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                    return try {
                        val reqUrl = request?.url?.toString() ?: return null
                        val pageUrl = activePaneUrlRef.get().ifBlank { reqUrl }
                        val s = currentSettings
                        val isMainFrame = request.isForMainFrame
                        if (isMainFrame) {
                            val sec = safeBrowsingChecker.checkLocalFast(
                                url = reqUrl,
                                safeBrowsingEnabled = s.safeBrowsingEnabled,
                                httpsOnlyWarning = s.httpsOnlyWarning,
                                isMainFrame = true
                            )
                            if (sec != null && (sec.riskLevel == SecurityRiskLevel.DANGEROUS ||
                                sec.riskLevel == SecurityRiskLevel.SUSPICIOUS)
                            ) {
                                mainHandler.post { onError(sec.reason ?: "Blocked potentially unsafe navigation.") }
                                return adBlockerEngine.emptyWebResponse()
                            }
                        } else {
                            val sub = safeBrowsingChecker.evaluateSubresource(
                                requestUrl = reqUrl,
                                pageUrl = pageUrl,
                                safeBrowsingEnabled = s.safeBrowsingEnabled
                            )
                            if (sub.riskLevel == SecurityRiskLevel.DANGEROUS ||
                                sub.riskLevel == SecurityRiskLevel.SUSPICIOUS
                            ) {
                                return adBlockerEngine.emptyWebResponse()
                            }
                        }
                        val resourceType = AdBlockerEngine.resourceTypeFromHeaders(
                            request.requestHeaders.orEmpty(),
                            isMainFrame
                        )
                        val decision = adBlockerEngine.evaluateRequest(
                            requestUrl = reqUrl,
                            pageUrl = pageUrl,
                            adBlockerEnabled = s.adBlockerEnabled,
                            trackerProtectionEnabled = s.trackerProtectionEnabled,
                            resourceType = resourceType,
                            isMainFrame = isMainFrame
                        )
                        if (decision.shouldBlock) adBlockerEngine.emptyWebResponse() else null
                    } catch (_: Throwable) {
                        null
                    }
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    val u = url.orEmpty()
                    if (u.isNotBlank()) {
                        activePaneUrlRef.set(u)
                        mainHandler.post { onUrlUpdated(u) }
                    }
                    view?.let { v -> mainHandler.post { onNavStateUpdated(v.canGoBack(), v.canGoForward()) } }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    val u = url.orEmpty()
                    if (u.isNotBlank()) {
                        activePaneUrlRef.set(u)
                        mainHandler.post { onUrlUpdated(u) }
                    }
                    val t = view?.title.orEmpty()
                    if (t.isNotBlank()) {
                        mainHandler.post { onTitleUpdated(t) }
                    }
                    view?.let { v -> mainHandler.post { onNavStateUpdated(v.canGoBack(), v.canGoForward()) } }
                }

                override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                    handler?.cancel()
                    mainHandler.post { onError("Blocked: TLS/SSL certificate could not be verified.") }
                }

                override fun onSafeBrowsingHit(
                    view: WebView?,
                    request: WebResourceRequest?,
                    threatType: Int,
                    callback: SafeBrowsingResponse?
                ) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        callback?.backToSafety(true)
                    }
                    mainHandler.post { onError("Blocked by Safe Browsing protection.") }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        val msg = error?.description?.toString().orEmpty().ifBlank { "Unable to load webpage." }
                        mainHandler.post { onError(msg) }
                    }
                }
            }
            webView
        } catch (t: Throwable) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.WEBVIEW_INIT,
                severity = DiagnosticSeverity.WARNING,
                title = "Comparison WebView init failed",
                detail = t.message ?: "Unknown error",
                throwable = t
            )
            null
        }
    }

    fun destroyEphemeralComparisonWebView(webView: NovaWebView?, isIncognito: Boolean) {
        if (webView == null) return
        webView.isTerminatedOrDestroyed = true
        detachFromParent(webView)
        webView.detachActivityContext()
        runCatching { webView.stopLoading() }
        if (isIncognito) {
            runCatching {
                webView.clearCache(true)
                webView.clearFormData()
                webView.clearHistory()
            }
        }
        runCatching { webView.destroy() }
    }

    fun extractPageIntelligence(tabId: String, onResult: (PageIntelligenceResult) -> Unit) {
        val webView = getExistingWebView(tabId)
        if (webView == null) {
            onResult(PageIntelligenceResult())
            return
        }
        runCatching {
            webView.evaluateJavascript(PageIntelligenceExtractor.JS_EXTRACT_INTELLIGENCE) { raw ->
                onResult(PageIntelligenceExtractor.parseIntelligenceJson(raw))
            }
        }.onFailure { onResult(PageIntelligenceResult()) }
    }

    fun detectMediaPlayback(webView: WebView, tabId: String, title: String, url: String) {
        if ((webView as? NovaWebView)?.isTerminatedOrDestroyed == true) return
        runCatching {
            webView.evaluateJavascript(JS_MEDIA_OBSERVER_AND_SNAPSHOT) { res ->
                val json = PageIntelligenceExtractor.unescapeEvalResult(res)
                val snapshot = parseMediaSnapshotJson(json)
                callbacks.onMediaStateChanged(
                    tabId = tabId,
                    snapshot = snapshot,
                    title = title,
                    host = BrowserUrlUtils.extractDisplayHost(url)
                )
            }
        }
    }

    private fun parseMediaSnapshotJson(rawJson: String): WebMediaSnapshot {
        val obj = runCatching { org.json.JSONObject(rawJson) }.getOrNull() ?: return WebMediaSnapshot()
        return WebMediaSnapshot(
            hasPlayableMedia = obj.optBoolean("playable", false),
            isActivelyPlaying = obj.optBoolean("playing", false),
            hasVideo = obj.optBoolean("video", false),
            hasAudibleOutput = obj.optBoolean("audible", false),
            isFullscreen = obj.optBoolean("fs", false),
            playbackRate = obj.optDouble("rate", 1.0).toFloat().coerceIn(0.5f, 2.0f)
        )
    }

    fun controlActiveMedia(tabId: String, play: Boolean) {
        val webView = getExistingWebView(tabId) ?: return
        val js = if (play) {
            "document.querySelectorAll('video,audio').forEach(function(e){ if(e.paused) e.play().catch(function(){}); });"
        } else {
            "document.querySelectorAll('video,audio').forEach(function(e){ if(!e.paused) e.pause(); });"
        }
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun seekActiveMedia(tabId: String, deltaSeconds: Int) {
        val webView = getExistingWebView(tabId) ?: return
        val js = "document.querySelectorAll('video,audio').forEach(function(e){ try { e.currentTime += ($deltaSeconds); } catch(_){} });"
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun setMediaPlaybackRate(tabId: String, rate: Float) {
        val webView = getExistingWebView(tabId) ?: return
        val safeRate = rate.coerceIn(0.5f, 2.0f)
        runCatching {
            webView.evaluateJavascript(
                "document.querySelectorAll('video,audio').forEach(function(e){ try { e.playbackRate = $safeRate; } catch(_){} });",
                null
            )
        }
    }

    fun pauseInactiveTabs(activeTabId: String?, allowBackgroundMedia: Boolean) {
        val pauseAll = !allowBackgroundMedia && activeTabId == null
        val allPools = listOf(normalPool, privatePool)
        allPools.forEach { sessionPool ->
            sessionPool.forEach { (id, webView) ->
                if (!webView.isTerminatedOrDestroyed) {
                    val shouldPause = pauseAll || id != activeTabId
                    if (shouldPause) {
                        if (pausedTabIds.add(id)) {
                            runCatching { webView.onPause() }
                        }
                    } else {
                        if (pausedTabIds.remove(id)) {
                            runCatching { webView.onResume() }
                        }
                    }
                }
            }
        }
    }

    fun clearInactiveCaches(activeTabId: String?, includeDiskFiles: Boolean = false) {
        listOf(normalPool, privatePool).forEach { sessionPool ->
            sessionPool.forEach { (id, webView) ->
                if (id != activeTabId && !webView.isTerminatedOrDestroyed) {
                    runCatching { webView.clearCache(includeDiskFiles) }
                }
            }
        }
    }

    fun suspendTab(tabId: String, isIncognito: Boolean) {
        activeUrlByTab.remove(tabId)
        pausedTabIds.remove(tabId)
        compatByTab.remove(tabId)
        poolFor(isIncognito).remove(tabId)?.let { webView ->
            webView.isTerminatedOrDestroyed = true
            detachFromParent(webView)
            webView.detachActivityContext()
            runCatching { webView.stopLoading() }
            if (isIncognito) {
                runCatching {
                    webView.clearCache(true)
                    webView.clearFormData()
                    webView.clearHistory()
                }
            }
            runCatching { webView.destroy() }
        }
    }

    fun inspectWebViewCacheBytes(): Long {
        val cacheDir = appContext.cacheDir ?: return 0L
        return computeDirSize(File(cacheDir, "WebView")) + computeDirSize(File(cacheDir, "http-cache"))
    }

    private fun computeDirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun destroyTab(tabId: String, isIncognito: Boolean, remainingIncognitoCount: Int) {
        if (incognitoMap[tabId] == isIncognito || !incognitoMap.containsKey(tabId)) {
            incognitoMap.remove(tabId)
            tabProfileMap.remove(tabId)
            activeUrlByTab.remove(tabId)
            crashCountByTab.remove(tabId)
            pausedTabIds.remove(tabId)
            compatByTab.remove(tabId)
        }
        poolFor(isIncognito).remove(tabId)?.let { webView ->
            webView.isTerminatedOrDestroyed = true
            detachFromParent(webView)
            webView.detachActivityContext()
            runCatching { webView.stopLoading() }
            if (isIncognito) {
                runCatching {
                    webView.clearCache(true)
                    webView.clearFormData()
                    webView.clearHistory()
                }
            }
            runCatching { webView.destroy() }
        }
        if (isIncognito && remainingIncognitoCount == 0 && privatePool.isEmpty()) {
            wipeIncognitoSessionData()
        }
    }

    fun suspendNormalProfileWebViews() {
        normalPool.keys.toList().forEach { id ->
            incognitoMap.remove(id)
            tabProfileMap.remove(id)
            activeUrlByTab.remove(id)
            pausedTabIds.remove(id)
            compatByTab.remove(id)
            normalPool.remove(id)?.let { wv ->
                wv.isTerminatedOrDestroyed = true
                detachFromParent(wv)
                wv.detachActivityContext()
                runCatching { wv.stopLoading() }
                runCatching { wv.destroy() }
            }
        }
    }

    fun wipeCustomProfileStorage(profileId: String) {
        val cleanId = profileId.trim()
        if (cleanId.isBlank() || cleanId == "default") return
        if (isMultiProfileIsolationSupported()) {
            val webProfileName = resolveWebViewProfileName(cleanId)
            runCatching {
                val store = ProfileStore.getInstance()
                val profile = store.getProfile(webProfileName)
                if (profile != null) {
                    profile.webStorage.deleteAllData()
                    profile.cookieManager.removeAllCookies {
                        runCatching {
                            profile.cookieManager.flush()
                            store.deleteProfile(webProfileName)
                        }
                    }
                } else {
                    store.deleteProfile(webProfileName)
                }
            }
        }
    }

    fun wipeIncognitoSessionData() {
        if (isMultiProfileIsolationSupported()) {
            runCatching {
                val store = ProfileStore.getInstance()
                val profile = store.getProfile(INCOGNITO_PROFILE_NAME)
                if (profile != null) {
                    profile.webStorage.deleteAllData()
                    profile.cookieManager.removeAllCookies {
                        runCatching {
                            profile.cookieManager.flush()
                            store.deleteProfile(INCOGNITO_PROFILE_NAME)
                        }
                    }
                } else {
                    store.deleteProfile(INCOGNITO_PROFILE_NAME)
                }
            }
        } else {
            runCatching {
                CookieManager.getInstance().removeSessionCookies {
                    runCatching { CookieManager.getInstance().flush() }
                }
            }
        }
        markIncognitoDirty(false)
    }

    fun clearAllBrowsingCookiesAndStorage(
        profileId: String = "default",
        isIncognito: Boolean = false
    ) {
        runCatching {
            if (isIncognito) {
                wipeIncognitoSessionData()
                privatePool.values.forEach { wv ->
                    if (!wv.isTerminatedOrDestroyed) wv.clearCache(true)
                }
                return@runCatching
            }
            val cleanProfileId = profileId.trim().ifBlank { "default" }
            if (cleanProfileId != "default" && isMultiProfileIsolationSupported()) {
                val webProfileName = resolveWebViewProfileName(cleanProfileId)
                val profile = ProfileStore.getInstance().getProfile(webProfileName)
                profile?.cookieManager?.removeAllCookies(null)
                profile?.cookieManager?.flush()
                profile?.webStorage?.deleteAllData()
                normalPool.forEach { (tabId, wv) ->
                    if (!wv.isTerminatedOrDestroyed && tabProfileMap[tabId] == cleanProfileId) {
                        wv.clearCache(true)
                    }
                }
            } else {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
                normalPool.values.forEach { wv ->
                    if (!wv.isTerminatedOrDestroyed) wv.clearCache(true)
                }
                if (!isMultiProfileIsolationSupported()) {
                    privatePool.values.forEach { wv ->
                        if (!wv.isTerminatedOrDestroyed) wv.clearCache(true)
                    }
                }
            }
        }
    }

    fun destroyAll() {
        val hadPrivate = privatePool.isNotEmpty()
        listOf(normalPool, privatePool).forEach { sessionPool ->
            sessionPool.keys.toList().forEach { id ->
                sessionPool.remove(id)?.let { wv ->
                    wv.isTerminatedOrDestroyed = true
                    detachFromParent(wv)
                    wv.detachActivityContext()
                    runCatching { wv.stopLoading() }
                    runCatching { wv.destroy() }
                }
            }
        }
        if (hadPrivate) wipeIncognitoSessionData()
        incognitoMap.clear()
        tabProfileMap.clear()
        activeUrlByTab.clear()
        crashCountByTab.clear()
        pausedTabIds.clear()
        compatByTab.clear()
    }

    private fun resolveWebViewProfileName(profileId: String): String {
        val clean = profileId.trim().ifBlank { "default" }
        if (clean == "default") return Profile.DEFAULT_PROFILE_NAME
        val safe = clean.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return "nova_profile_$safe"
    }

    companion object {
        private const val RUNTIME_FLAGS_PREFS = "nova_runtime_flags"
        private const val KEY_INCOGNITO_DIRTY = "incognito_profile_dirty"
        private const val INCOGNITO_PROFILE_NAME = "nova_incognito"
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

        private val JS_MEDIA_OBSERVER_AND_SNAPSHOT = """
            (function(){
              function inspect(){
                var els = document.querySelectorAll('video,audio');
                var hasPlayable = false;
                var isPlaying = false;
                var hasVideo = false;
                var audible = false;
                var rate = 1.0;
                var fs = !!document.fullscreenElement;
                for (var i = 0; i < els.length; i++){
                  var el = els[i];
                  var isVid = el.tagName === 'VIDEO';
                  var style = window.getComputedStyle ? window.getComputedStyle(el) : null;
                  var hidden = style && (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0');
                  var rect = isVid && el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                  var tinyOrZero = isVid && rect && (rect.width < 120 || rect.height < 80) && !fs;
                  var isMutedAmbientBanner = isVid && el.muted && !el.controls && !fs;
                  if (hidden && isVid && !fs) continue;
                  if (tinyOrZero && el.muted && !el.controls) continue;
                  var ready = (el.readyState || 0) >= 2;
                  var hasDur = (isFinite(el.duration) && el.duration > 0.5) || (el.currentTime || 0) > 0;
                  var genuineControlsOrAudio = (!el.muted && (el.volume || 0) > 0) || el.controls || fs;
                  if (hasDur && (el.controls || !isMutedAmbientBanner)) {
                    hasPlayable = true;
                    if (isVid && !tinyOrZero) hasVideo = true;
                  }
                  if (!el.paused && !el.ended && ready && hasDur && genuineControlsOrAudio && !isMutedAmbientBanner) {
                    isPlaying = true;
                    if (isVid) hasVideo = true;
                    if (!el.muted && (el.volume || 0) > 0) audible = true;
                    if (el.playbackRate) rate = el.playbackRate;
                  }
                }
                return JSON.stringify({playable:hasPlayable, playing:isPlaying, video:hasVideo, audible:audible, fs:fs, rate:rate});
              }
              if (!window.__novaMediaHooked) {
                window.__novaMediaHooked = true;
                var notifyTimer = null;
                var sendUpdate = function(){
                  if (notifyTimer) clearTimeout(notifyTimer);
                  notifyTimer = setTimeout(function(){
                    try {
                      if (window.NovaMediaBridge && window.NovaMediaBridge.onMediaUpdate) {
                        window.NovaMediaBridge.onMediaUpdate(inspect());
                      }
                    } catch(_) {}
                  }, 120);
                };
                ['play','playing','pause','ended','emptied','error','ratechange','volumechange','fullscreenchange'].forEach(function(evt){
                  document.addEventListener(evt, sendUpdate, true);
                });
              }
              return inspect();
            })();
        """.trimIndent()
    }
}
