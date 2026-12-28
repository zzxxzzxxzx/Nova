package com.example.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.MutableContextWrapper
import android.graphics.Bitmap
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.net.Uri
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.NovaDiagnostics
import com.example.media.WebMediaSnapshot
import com.example.security.BlockCategory
import com.example.security.SecurityRiskLevel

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
