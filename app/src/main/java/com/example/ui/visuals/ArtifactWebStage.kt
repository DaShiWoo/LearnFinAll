package com.example.ui.visuals

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Build
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.VisualSpec
import java.io.ByteArrayInputStream

/**
 * Maps bundled lesson titles / archetypes to handcrafted offline interactive SVG/HTML5
 * scribing & sandbox scenes, falling back to the universal procedural SVG whiteboard.
 */
internal fun resolveArtifactAssetForSpec(spec: VisualSpec): String {
    if (ArtifactHtmlSanitizer.isSafeBundledAssetPath(spec.artifactAsset)) {
        return spec.artifactAsset!!
    }
    val haystack = "${spec.title} ${spec.subtitle.orEmpty()}".lowercase()
    return when {
        haystack.contains("першої події") || haystack.contains("пдв") -> "artifacts/vat_first_event.html"
        haystack.contains("left join") || haystack.contains("merge") || haystack.contains("множить") -> "artifacts/join_explosion.html"
        haystack.contains("p&l") || haystack.contains("касовий") || haystack.contains("ccc") || haystack.contains("грошей немає") -> "artifacts/profit_vs_cash.html"
        haystack.contains("маржа") || haystack.contains("націнка") || haystack.contains("знижка") || haystack.contains("average") -> "artifacts/margin_vs_markup.html"
        haystack.contains("фоп") || haystack.contains("консолідац") || haystack.contains("елімінац") || haystack.contains("бос-файт") -> "artifacts/tov_fop_consolidation.html"
        haystack.contains("fifo") || haystack.contains("середньозваж") -> "artifacts/fifo_conveyor.html"
        haystack.contains("folding") || haystack.contains("4026") || haystack.contains("1с") ||
            haystack.contains("зірка") || haystack.contains("bronze") || haystack.contains("єдрпоу") -> "artifacts/sql_pipeline_lab.html"
        else -> "artifacts/universal_canvas.html"
    }
}

internal fun loadBundledArtifactHtml(context: Context, assetPath: String): String? {
    if (!ArtifactHtmlSanitizer.isSafeBundledAssetPath(assetPath)) return null
    return runCatching {
        context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()
}

internal fun isAllowedSandboxRequest(isForMainFrame: Boolean, scheme: String?): Boolean {
    return isForMainFrame && scheme.equals("data", ignoreCase = true)
}

/**
 * Sandboxed offline interactive SVG/HTML5 motion-graphics & sandbox viewport.
 *
 * Security & stability hardening:
 * - Zero network requests (`blockNetworkLoads = true`, `shouldInterceptRequest` -> 403 for all non-main-frame/non-data URLs)
 * - Zero file/content URI access (`allowFileAccess = false`, `allowContentAccess = false`)
 * - Zero URL navigation (`shouldOverrideUrlLoading` -> true)
 * - Zero `addJavascriptInterface` native bridge exposure
 * - Strict inline-only CSP injected by [ArtifactHtmlSanitizer]
 * - Lifecycle-aware pause/resume + safe renderer recovery (`onRenderProcessGone`)
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun ArtifactWebStage(
    spec: VisualSpec,
    activeStepIndex: Int,
    isPlaying: Boolean,
    speedMultiplier: Float,
    stageHeight: Dp? = 360.dp,
    onUnavailable: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val documentHtml = remember(spec) {
        val rawHtml = when {
            !spec.artifactHtml.isNullOrBlank() -> spec.artifactHtml
            else -> {
                val assetPath = resolveArtifactAssetForSpec(spec)
                loadBundledArtifactHtml(context, assetPath)
                    ?: loadBundledArtifactHtml(context, "artifacts/universal_canvas.html")
            }
        }
        if (rawHtml.isNullOrBlank()) {
            null
        } else {
            val payloadJson = ArtifactHtmlSanitizer.serializeSpecForCanvas(spec)
            ArtifactHtmlSanitizer.buildSandboxedDocument(rawHtml, payloadJson)
        }
    }

    if (documentHtml == null) {
        LaunchedEffect(spec) { onUnavailable() }
        return
    }

    val latestStepIndex by rememberUpdatedState(activeStepIndex)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestSpeed by rememberUpdatedState(speedMultiplier)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewInitFailed by remember { mutableStateOf(false) }

    LaunchedEffect(webViewInitFailed) {
        if (webViewInitFailed) onUnavailable()
    }

    // Pause WebView renderer when Activity is backgrounded to avoid OOM/lmkd renderer kills
    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching {
                    wv.evaluateJavascript("if (window.__finStageSync) { window.__finStageSync($latestStepIndex, false, 1); }", null)
                    wv.onPause()
                }
                Lifecycle.Event.ON_RESUME -> runCatching {
                    wv.onResume()
                    val safeSpeed = latestSpeed.coerceIn(0.5f, 2.0f)
                    wv.evaluateJavascript("if (window.__finStageSync) { window.__finStageSync($latestStepIndex, $latestIsPlaying, $safeSpeed); }", null)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Sync native player step, play/pause, and speed into the interactive SVG canvas
    LaunchedEffect(webViewRef, activeStepIndex, isPlaying, speedMultiplier) {
        val wv = webViewRef ?: return@LaunchedEffect
        val safeSpeed = speedMultiplier.coerceIn(0.5f, 2.0f)
        val js = "if (window.__finStageSync) { window.__finStageSync($activeStepIndex, $isPlaying, $safeSpeed); }"
        runCatching { wv.evaluateJavascript(js, null) }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                val wv = webViewRef
                webViewRef = null
                if (wv != null) {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.destroy()
                }
            }
        }
    }

    if (!webViewInitFailed) {
        val boxModifier = if (stageHeight != null) {
            modifier
                .fillMaxWidth()
                .height(stageHeight)
        } else {
            modifier.fillMaxSize()
        }
        Box(
            modifier = boxModifier
                .clip(RoundedCornerShape(16.dp))
                .testTag("visual_artifact_canvas_${spec.archetype}")
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    try {
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(AndroidColor.parseColor("#060B16"))
                            isVerticalScrollBarEnabled = false
                            isHorizontalScrollBarEnabled = false
                            overScrollMode = WebView.OVER_SCROLL_NEVER

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                            }

                            settings.apply {
                                javaScriptEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                                blockNetworkLoads = true
                                blockNetworkImage = true
                                domStorageEnabled = false
                                setGeolocationEnabled(false)
                                javaScriptCanOpenWindowsAutomatically = false
                                setSupportMultipleWindows(false)
                                builtInZoomControls = false
                                displayZoomControls = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                cacheMode = WebSettings.LOAD_NO_CACHE
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean = true

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    if (request != null && isAllowedSandboxRequest(request.isForMainFrame, request.url?.scheme)) {
                                        return null
                                    }
                                    return WebResourceResponse(
                                        "text/plain",
                                        "utf-8",
                                        403,
                                        "Blocked by FinData Offline Sandbox",
                                        emptyMap(),
                                        ByteArrayInputStream(ByteArray(0))
                                    )
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    val safeSpeed = latestSpeed.coerceIn(0.5f, 2.0f)
                                    val js = "if (window.__finStageSync) { window.__finStageSync($latestStepIndex, $latestIsPlaying, $safeSpeed); }"
                                    runCatching { view?.evaluateJavascript(js, null) }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        webViewInitFailed = true
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    runCatching {
                                        if (view != null) {
                                            (view.parent as? ViewGroup)?.removeView(view)
                                            view.destroy()
                                        }
                                    }
                                    webViewRef = null
                                    webViewInitFailed = true
                                    return true
                                }
                            }

                            tag = documentHtml.hashCode()
                            loadDataWithBaseURL(
                                null,
                                documentHtml,
                                "text/html",
                                "UTF-8",
                                null
                            )
                            webViewRef = this
                        }
                    } catch (_: Throwable) {
                        webViewInitFailed = true
                        android.view.View(ctx)
                    }
                },
                update = { view ->
                    if (view is WebView && view.tag != documentHtml.hashCode()) {
                        view.tag = documentHtml.hashCode()
                        view.loadDataWithBaseURL(
                            null,
                            documentHtml,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                }
            )
        }
    }
}
