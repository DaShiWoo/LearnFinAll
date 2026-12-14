package com.example.ui.visuals

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
 * Security hardening:
 * - Zero network requests (`blockNetworkLoads = true`, `shouldInterceptRequest` -> 403 for all non-main-frame/non-data URLs)
 * - Zero file/content URI access (`allowFileAccess = false`, `allowContentAccess = false`)
 * - Zero URL navigation (`shouldOverrideUrlLoading` -> true)
 * - Zero `addJavascriptInterface` native bridge exposure
 * - Strict inline-only CSP injected by [ArtifactHtmlSanitizer]
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun ArtifactWebStage(
    spec: VisualSpec,
    activeStepIndex: Int,
    isPlaying: Boolean,
    speedMultiplier: Float,
    stageHeight: Dp = 360.dp,
    onUnavailable: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewInitFailed by remember { mutableStateOf(false) }

    LaunchedEffect(webViewInitFailed) {
        if (webViewInitFailed) onUnavailable()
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
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    if (!webViewInitFailed) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(stageHeight)
                .clip(RoundedCornerShape(16.dp))
                .testTag("visual_artifact_canvas_${spec.archetype}")
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stageHeight),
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
                                    // Allow ONLY the initial main-frame data: HTML document loaded via loadDataWithBaseURL
                                    if (request != null && isAllowedSandboxRequest(request.isForMainFrame, request.url?.scheme)) {
                                        return null
                                    }
                                    // Deny all external, file, content, and sub-resource requests inside the offline sandbox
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
                                    val safeSpeed = speedMultiplier.coerceIn(0.5f, 2.0f)
                                    val js = "if (window.__finStageSync) { window.__finStageSync($activeStepIndex, $isPlaying, $safeSpeed); }"
                                    runCatching { view?.evaluateJavascript(js, null) }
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
