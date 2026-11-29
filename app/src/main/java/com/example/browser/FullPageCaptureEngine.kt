package com.example.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.webkit.WebView
import com.example.diagnostics.DiagnosticCategory
import com.example.diagnostics.DiagnosticSeverity
import com.example.diagnostics.NovaDiagnostics
import com.example.performance.AdaptiveMemoryManager
import com.example.performance.MemoryPressureLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

data class FullPageCaptureProgress(
    val step: Int,
    val totalSteps: Int,
    val statusLabel: String
)

data class FullPageCaptureResult(
    val tempFilePath: String,
    val pageTitle: String,
    val pageUrl: String,
    val widthPx: Int,
    val heightPx: Int,
    val isPartialTruncated: Boolean = false,
    val usedViewportFallback: Boolean = false,
    val fallbackReason: String? = null,
    val isIncognito: Boolean = false
)

data class CaptureBudgetPlan(
    val targetWidth: Int,
    val targetHeight: Int,
    val scale: Float,
    val stepCount: Int,
    val isPartialTruncated: Boolean,
    val useViewportOnly: Boolean,
    val fallbackReason: String? = null
)

object FullPageCaptureEngine {

    private const val CAPTURE_DIR_NAME = "captures"
    private const val NORMAL_MAX_BYTES = 24L * 1024L * 1024L
    private const val MODERATE_MAX_BYTES = 14L * 1024L * 1024L
    private const val MAX_HEIGHT_NORMAL = 14000
    private const val MAX_HEIGHT_MODERATE = 9000
    private const val MAX_STEPS_NORMAL = 16
    private const val MAX_STEPS_MODERATE = 10
    private const val TILE_SETTLE_DELAY_MS = 130L

    fun planCaptureBudget(
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        scrollHeightPx: Int,
        memoryPressure: MemoryPressureLevel
    ): CaptureBudgetPlan {
        val safeVw = viewportWidthPx.coerceAtLeast(1)
        val safeVh = viewportHeightPx.coerceAtLeast(1)
        val safeScrollH = scrollHeightPx.coerceAtLeast(safeVh)

        if (memoryPressure == MemoryPressureLevel.CRITICAL) {
            return CaptureBudgetPlan(
                targetWidth = safeVw,
                targetHeight = safeVh,
                scale = 1f,
                stepCount = 1,
                isPartialTruncated = safeScrollH > safeVh,
                useViewportOnly = true,
                fallbackReason = "Device memory is low — captured current viewport."
            )
        }

        if (safeScrollH <= safeVh + 24) {
            return CaptureBudgetPlan(
                targetWidth = safeVw,
                targetHeight = safeVh,
                scale = 1f,
                stepCount = 1,
                isPartialTruncated = false,
                useViewportOnly = true,
                fallbackReason = null
            )
        }

        val maxHeight = if (memoryPressure == MemoryPressureLevel.MODERATE) MAX_HEIGHT_MODERATE else MAX_HEIGHT_NORMAL
        val maxSteps = if (memoryPressure == MemoryPressureLevel.MODERATE) MAX_STEPS_MODERATE else MAX_STEPS_NORMAL
        val maxBytes = if (memoryPressure == MemoryPressureLevel.MODERATE) MODERATE_MAX_BYTES else NORMAL_MAX_BYTES

        val rawCappedHeight = min(safeScrollH, min(maxHeight, safeVh * maxSteps))
        val truncatedByLimit = safeScrollH > rawCappedHeight

        // Choose scale so ARGB_8888 (4 bytes/px) fits cleanly inside memory budget
        val maxPixels = maxBytes / 4L
        val estimatedPixels = safeVw.toLong() * rawCappedHeight.toLong()
        val scale = if (estimatedPixels > maxPixels && estimatedPixels > 0) {
            kotlin.math.sqrt(maxPixels.toDouble() / estimatedPixels.toDouble()).toFloat().coerceIn(0.45f, 1f)
        } else {
            1f
        }

        val targetW = (safeVw * scale).roundToInt().coerceAtLeast(1)
        val targetH = (rawCappedHeight * scale).roundToInt().coerceAtLeast(1)
        val steps = ceil(rawCappedHeight.toDouble() / safeVh.toDouble()).toInt().coerceIn(1, maxSteps)

        return CaptureBudgetPlan(
            targetWidth = targetW,
            targetHeight = targetH,
            scale = scale,
            stepCount = steps,
            isPartialTruncated = truncatedByLimit,
            useViewportOnly = false,
            fallbackReason = null
        )
    }

    suspend fun captureWebViewToTempFile(
        context: Context,
        webView: NovaWebView,
        pageTitle: String,
        pageUrl: String,
        isIncognito: Boolean,
        onProgress: (FullPageCaptureProgress) -> Unit
    ): Result<FullPageCaptureResult> {
        if (webView.isTerminatedOrDestroyed || !webView.isAttachedToWindow || webView.width <= 0 || webView.height <= 0) {
            return Result.failure(IllegalStateException("Webpage is not ready to capture yet"))
        }

        val metrics = withContext(Dispatchers.Main) {
            readPageMetrics(webView)
        }
        val vw = webView.width
        val vh = webView.height
        val density = webView.resources.displayMetrics.density.coerceAtLeast(1f)
        val estimatedCssScrollH = if (metrics != null && metrics.scrollHeightCss > 0) {
            (metrics.scrollHeightCss * density).roundToInt()
        } else {
            (webView.contentHeight * density).roundToInt().coerceAtLeast(vh)
        }

        val pressure = AdaptiveMemoryManager.inspectMemoryPressure(context)
        val plan = planCaptureBudget(
            viewportWidthPx = vw,
            viewportHeightPx = vh,
            scrollHeightPx = estimatedCssScrollH,
            memoryPressure = pressure
        )

        val savedScrollX = withContext(Dispatchers.Main) { webView.scrollX }
        val savedScrollY = withContext(Dispatchers.Main) { webView.scrollY }
        var stitchedBitmap: Bitmap? = null
        var tileBitmap: Bitmap? = null

        return try {
            onProgress(FullPageCaptureProgress(0, plan.stepCount, "Preparing page capture…"))

            if (plan.useViewportOnly) {
                val bmp = withContext(Dispatchers.Main) {
                    val out = Bitmap.createBitmap(plan.targetWidth, plan.targetHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(out)
                    webView.draw(canvas)
                    out
                }
                stitchedBitmap = bmp
                val file = writeTempPng(context, bmp)
                Result.success(
                    FullPageCaptureResult(
                        tempFilePath = file.absolutePath,
                        pageTitle = pageTitle,
                        pageUrl = pageUrl,
                        widthPx = bmp.width,
                        heightPx = bmp.height,
                        isPartialTruncated = plan.isPartialTruncated,
                        usedViewportFallback = plan.fallbackReason != null,
                        fallbackReason = plan.fallbackReason,
                        isIncognito = isIncognito
                    )
                )
            } else {
                val outBmp = Bitmap.createBitmap(plan.targetWidth, plan.targetHeight, Bitmap.Config.ARGB_8888)
                stitchedBitmap = outBmp
                val outCanvas = Canvas(outBmp)
                val tmpTile = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888)
                tileBitmap = tmpTile
                val tileCanvas = Canvas(tmpTile)

                var actualViewportFallback = false
                var fallbackNotice: String? = null
                var capturedHeightScaled = 0

                val cssViewportH = metrics?.innerHeightCss?.takeIf { it > 0 } ?: (vh / density).roundToInt().coerceAtLeast(1)
                var fixedHidden = false

                for (step in 0 until plan.stepCount) {
                    onProgress(
                        FullPageCaptureProgress(
                            step = step + 1,
                            totalSteps = plan.stepCount,
                            statusLabel = "Capturing section ${step + 1} of ${plan.stepCount}…"
                        )
                    )
                    val targetScrollYPx = step * vh
                    val targetScrollYCss = ((step * vh) / density).roundToInt()

                    val observedScrollYPx = withContext(Dispatchers.Main) {
                        if (step == 0) {
                            evalJsAwait(webView, "window.scrollTo(0, 0);")
                        } else {
                            if (!fixedHidden) {
                                evalJsAwait(webView, JS_HIDE_FIXED_STICKY)
                                fixedHidden = true
                            }
                            evalJsAwait(webView, "window.scrollTo(0, $targetScrollYCss);")
                        }
                        // Allow layout & lazy images to settle
                        delay(TILE_SETTLE_DELAY_MS)
                        val scrollNowCss = evalJsAwait(webView, "(window.scrollY || document.documentElement.scrollTop || 0);")
                            ?.toDoubleOrNull() ?: (webView.scrollY / density).toDouble()
                        (scrollNowCss * density).roundToInt().coerceAtLeast(webView.scrollY)
                    }

                    // If page locked scrolling (e.g., overflow:hidden SPA) on step 1, fallback cleanly to viewport
                    if (step == 1 && observedScrollYPx <= 4 && targetScrollYPx > 24) {
                        actualViewportFallback = true
                        fallbackNotice = "This page locks scrolling — captured visible viewport."
                        capturedHeightScaled = (vh * plan.scale).roundToInt().coerceAtMost(plan.targetHeight)
                        break
                    }

                    withContext(Dispatchers.Main) {
                        tileCanvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
                        // Compensate Canvas for WebView scroll position when drawing viewport
                        tileCanvas.save()
                        tileCanvas.translate(-webView.scrollX.toFloat(), -webView.scrollY.toFloat())
                        webView.draw(tileCanvas)
                        tileCanvas.restore()
                    }

                    val logicalTopPx = if (step == 0) 0 else observedScrollYPx
                    val destTop = (logicalTopPx * plan.scale).roundToInt().coerceIn(0, plan.targetHeight - 1)
                    val remainingDestH = (plan.targetHeight - destTop).coerceAtLeast(1)
                    val sliceHeightScaled = (vh * plan.scale).roundToInt().coerceAtMost(remainingDestH)
                    val srcSliceH = (sliceHeightScaled / plan.scale).roundToInt().coerceIn(1, vh)

                    val srcRect = Rect(0, 0, vw, srcSliceH)
                    val dstRect = Rect(0, destTop, plan.targetWidth, destTop + sliceHeightScaled)
                    outCanvas.drawBitmap(tmpTile, srcRect, dstRect, null)
                    capturedHeightScaled = maxOf(capturedHeightScaled, dstRect.bottom)

                    if (dstRect.bottom >= plan.targetHeight || (step > 0 && cssViewportH <= 0)) {
                        break
                    }
                }

                val finalBitmap = if (actualViewportFallback && capturedHeightScaled in 1 until outBmp.height) {
                    Bitmap.createBitmap(outBmp, 0, 0, outBmp.width, capturedHeightScaled)
                } else {
                    outBmp
                }
                if (finalBitmap !== outBmp) {
                    outBmp.recycle()
                    stitchedBitmap = finalBitmap
                }

                val file = writeTempPng(context, finalBitmap)
                Result.success(
                    FullPageCaptureResult(
                        tempFilePath = file.absolutePath,
                        pageTitle = pageTitle,
                        pageUrl = pageUrl,
                        widthPx = finalBitmap.width,
                        heightPx = finalBitmap.height,
                        isPartialTruncated = plan.isPartialTruncated && !actualViewportFallback,
                        usedViewportFallback = actualViewportFallback,
                        fallbackReason = fallbackNotice,
                        isIncognito = isIncognito
                    )
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (oom: OutOfMemoryError) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.MEMORY_WARNING,
                severity = DiagnosticSeverity.ERROR,
                title = "Full-page screenshot hit OOM; attempting viewport fallback",
                detail = "vw=$vw vh=$vh",
                throwable = oom
            )
            Result.failure(IllegalStateException("Not enough memory to stitch full page"))
        } catch (t: Throwable) {
            NovaDiagnostics.log(
                category = DiagnosticCategory.MEMORY_WARNING,
                severity = DiagnosticSeverity.ERROR,
                title = "Full-page screenshot failed",
                detail = t.message ?: "Unknown capture error",
                throwable = t
            )
            Result.failure(t)
        } finally {
            tileBitmap?.recycle()
            stitchedBitmap?.recycle()
            withContext(NonCancellable + Dispatchers.Main) {
                if (!webView.isTerminatedOrDestroyed) {
                    runCatching {
                        evalJsAwait(webView, JS_RESTORE_FIXED_STICKY)
                        val xCss = (savedScrollX / density).roundToInt()
                        val yCss = (savedScrollY / density).roundToInt()
                        evalJsAwait(webView, "window.scrollTo($xCss, $yCss);")
                        webView.scrollTo(savedScrollX, savedScrollY)
                    }
                }
            }
        }
    }

    private suspend fun writeTempPng(context: Context, bitmap: Bitmap): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, CAPTURE_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "nova_preview_${UUID.randomUUID()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 94, out)
        }
        file
    }

    fun cleanupCaptureFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun cleanupAllTempCaptures(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, CAPTURE_DIR_NAME)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    private data class PageMetricsCss(
        val scrollHeightCss: Int,
        val innerHeightCss: Int
    )

    private suspend fun readPageMetrics(webView: NovaWebView): PageMetricsCss? {
        val raw = evalJsAwait(webView, JS_READ_METRICS) ?: return null
        val jsonStr = PageIntelligenceExtractor.unescapeEvalResult(raw)
        if (jsonStr.isBlank()) return null
        return runCatching {
            val obj = JSONObject(jsonStr)
            PageMetricsCss(
                scrollHeightCss = obj.optInt("sh", 0),
                innerHeightCss = obj.optInt("ih", 0)
            )
        }.getOrNull()
    }

    private suspend fun evalJsAwait(webView: NovaWebView, script: String): String? =
        suspendCancellableCoroutine { cont ->
            if (webView.isTerminatedOrDestroyed) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }
            runCatching {
                webView.evaluateJavascript(script) { result ->
                    if (cont.isActive) cont.resume(result)
                }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }

    private const val JS_READ_METRICS = """
        (function() {
            try {
                var de = document.documentElement;
                var b = document.body;
                var sh = Math.max(
                    de ? de.scrollHeight : 0,
                    b ? b.scrollHeight : 0,
                    window.innerHeight || 0
                );
                return JSON.stringify({ sh: Math.round(sh), ih: Math.round(window.innerHeight || 0) });
            } catch(_) {
                return '';
            }
        })();
    """

    private const val JS_HIDE_FIXED_STICKY = """
        (function() {
            try {
                var all = document.querySelectorAll('*');
                for (var i = 0; i < Math.min(all.length, 1500); i++) {
                    var el = all[i];
                    var st = window.getComputedStyle ? window.getComputedStyle(el) : null;
                    if (st && (st.position === 'fixed' || st.position === 'sticky')) {
                        if (!el.hasAttribute('data-nova-cap-vis')) {
                            el.setAttribute('data-nova-cap-vis', el.style.visibility || '');
                            el.style.visibility = 'hidden';
                        }
                    }
                }
            } catch(_) {}
        })();
    """

    private const val JS_RESTORE_FIXED_STICKY = """
        (function() {
            try {
                var marked = document.querySelectorAll('[data-nova-cap-vis]');
                for (var i = 0; i < marked.length; i++) {
                    var el = marked[i];
                    el.style.visibility = el.getAttribute('data-nova-cap-vis') || '';
                    el.removeAttribute('data-nova-cap-vis');
                }
            } catch(_) {}
        })();
    """
}
