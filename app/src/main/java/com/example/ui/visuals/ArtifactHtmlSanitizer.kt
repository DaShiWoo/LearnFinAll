package com.example.ui.visuals

import com.example.data.model.VisualSpec
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Security & offline-isolation layer for interactive SVG/HTML visual artifacts.
 *
 * Guarantees that both bundled artifacts and user-imported JSON `artifact_html` snippets run
 * strictly offline with zero external network access, zero frame embedding, zero meta redirects,
 * and a hardened Content-Security-Policy.
 */
object ArtifactHtmlSanitizer {
    const val MAX_ARTIFACT_BYTES = 180_000

    private const val STRICT_CSP =
        "default-src 'none'; " +
            "script-src 'unsafe-inline'; " +
            "style-src 'unsafe-inline'; " +
            "img-src data:; " +
            "font-src data:; " +
            "connect-src 'none'; " +
            "frame-src 'none'; " +
            "object-src 'none'; " +
            "media-src 'none'; " +
            "base-uri 'none'; " +
            "form-action 'none';"

    private val FORBIDDEN_TAG_PATTERNS = listOf(
        Regex("""(?is)<\s*iframe\b[^>]*>.*?<\s*/\s*iframe\s*>"""),
        Regex("""(?is)<\s*iframe\b[^>]*/?\s*>"""),
        Regex("""(?is)<\s*object\b[^>]*>.*?<\s*/\s*object\s*>"""),
        Regex("""(?is)<\s*embed\b[^>]*/?\s*>"""),
        Regex("""(?is)<\s*applet\b[^>]*>.*?<\s*/\s*applet\s*>"""),
        Regex("""(?is)<\s*base\b[^>]*/?\s*>"""),
        Regex("""(?is)<\s*meta\b[^>]*http-equiv\s*=\s*["']?refresh["']?[^>]*/?\s*>"""),
        Regex("""(?is)<\s*meta\b[^>]*http-equiv\s*=\s*["']?content-security-policy["']?[^>]*/?\s*>"""),
        Regex("""(?is)<\s*script\b[^>]*\bsrc\s*=\s*["']?[^"'\s>]+["']?[^>]*>.*?<\s*/\s*script\s*>"""),
        Regex("""(?is)<\s*link\b[^>]*\bhref\s*=\s*["']?[^"'\s>]+["']?[^>]*/?\s*>""")
    )

    private val ALLOWED_ASSET_PATH_REGEX = Regex("""^artifacts/[a-z0-9_]+\.html$""")

    private val moshi: Moshi by lazy {
        Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }

    /**
     * Validates that a bundled asset path stays strictly within `artifacts/<name>.html`
     * with no path traversal (`..`, leading `/`, or subdirectories).
     */
    fun isSafeBundledAssetPath(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        if (path.contains("..") || path.startsWith("/") || path.contains("\\")) return false
        return ALLOWED_ASSET_PATH_REGEX.matches(path)
    }

    /**
     * Sanitizes raw HTML (full document or fragment) and wraps it with a strict offline CSP header.
     * Returns null if input is blank or exceeds [MAX_ARTIFACT_BYTES].
     */
    fun buildSandboxedDocument(rawHtml: String, injectedPayloadJson: String? = null): String? {
        if (rawHtml.isBlank() || rawHtml.toByteArray(Charsets.UTF_8).size > MAX_ARTIFACT_BYTES) {
            return null
        }

        var cleaned = rawHtml
        FORBIDDEN_TAG_PATTERNS.forEach { pattern ->
            cleaned = pattern.replace(cleaned, "")
        }

        val cspMeta = """<meta http-equiv="Content-Security-Policy" content="$STRICT_CSP">"""
        val viewportMeta = """<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">"""
        val payloadScript = if (!injectedPayloadJson.isNullOrBlank()) {
            // Escape `</` so JSON strings can never prematurely terminate the inline script tag
            val safeJson = injectedPayloadJson.replace("</", "<\\/")
            """<script>window.__FIN_SPEC = $safeJson;</script>"""
        } else {
            ""
        }
        val baseGuardStyle = """
            <style>
              * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
              html, body {
                margin: 0; padding: 0; width: 100%; height: 100%;
                background: #060B16; color: #F8FAFC;
                font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                overflow-x: hidden;
              }
            </style>
        """.trimIndent()

        val viewportFitStyle = """
            <style id="fin-viewport-fit">
              html, body { width: 100%; height: 100%; overflow: hidden !important; }
              .wrap { width: 100%; height: 100%; min-height: 0; overflow: hidden; }
              .stage-box { flex: 1 1 0% !important; min-height: 0 !important; min-width: 0 !important; display: flex; align-items: center; justify-content: center; }
              .stage-box > svg, svg { width: 100% !important; height: 100% !important; max-width: 100%; max-height: 100%; display: block; }
              .controls { flex: 0 0 auto; }
              @media (max-height: 320px) {
                .wrap { padding: 4px 6px 6px !important; gap: 4px !important; }
                .controls { padding: 5px 8px !important; gap: 4px !important; }
                .pill { padding: 4px 5px !important; font-size: 10px !important; }
                .slider-row { font-size: 10px !important; }
                .slider-row input[type=range] { height: 18px !important; }
              }
            </style>
        """.trimIndent()

        val hasHead = Regex("""(?i)<\s*head\b[^>]*>""").containsMatchIn(cleaned)
        return if (hasHead) {
            var withHead = cleaned.replaceFirst(
                Regex("""(?i)<\s*head\b[^>]*>"""),
                "$0\n$cspMeta\n$viewportMeta\n$payloadScript"
            )
            val hasClosingHead = Regex("""(?i)<\s*/\s*head\s*>""").containsMatchIn(withHead)
            if (hasClosingHead) {
                withHead = withHead.replaceFirst(
                    Regex("""(?i)<\s*/\s*head\s*>"""),
                    "$viewportFitStyle\n$0"
                )
            }
            withHead
        } else {
            """
            <!DOCTYPE html>
            <html lang="uk">
            <head>
              <meta charset="UTF-8">
              $cspMeta
              $viewportMeta
              $baseGuardStyle
              $viewportFitStyle
              $payloadScript
            </head>
            <body>
              $cleaned
            </body>
            </html>
            """.trimIndent()
        }
    }

    /**
     * Serializes a [VisualSpec] without its heavy raw HTML field for injection into the
     * universal procedural SVG whiteboard canvas.
     */
    fun serializeSpecForCanvas(spec: VisualSpec): String {
        val lightweight = spec.copy(artifactHtml = null)
        return moshi.adapter(VisualSpec::class.java).toJson(lightweight)
    }
}
