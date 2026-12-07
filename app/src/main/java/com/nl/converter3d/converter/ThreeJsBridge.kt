package com.nl.converter3d.converter

import android.util.Base64
import android.webkit.JavascriptInterface

/**
 * Menjalankan HTML three.js di WebView, lalu mengekspor scene-nya ke GLB.
 * Scene harus tersedia sebagai window.scene (atau window.__scene) di HTML pengguna.
 */
object ThreeJsBridge {

    const val THREE_VERSION = "0.176.0"
    const val BASE_URL = "https://nl3d.local/"
    const val JS_INTERFACE_NAME = "NLBridge"

    private const val CDN = "https://cdn.jsdelivr.net/npm/three@$THREE_VERSION"

    private val IMPORT_MAP = """<script type="importmap">{"imports":{"three":"$CDN/build/three.module.js","three/addons/":"$CDN/examples/jsm/"}}</script>"""

    private val EXPORT_SCRIPT = """
<script>
window.__nlExport = async function () {
  try {
    const scene = window.scene || window.__scene;
    if (!scene || !scene.isScene) {
      throw new Error("Scene tidak ditemukan. Tambahkan baris 'window.scene = scene;' di HTML Anda.");
    }
    let meshCount = 0;
    scene.traverse(function (obj) { if (obj.isMesh) meshCount++; });
    if (meshCount === 0) {
      throw new Error("Scene tidak memiliki mesh. Export dibatalkan.");
    }
    const mod = await import("three/addons/exporters/GLTFExporter.js");
    const exporter = new mod.GLTFExporter();
    const buffer = await exporter.parseAsync(scene, { binary: true });
    const bytes = new Uint8Array(buffer);
    let binary = "";
    const CHUNK = 0x8000;
    for (let i = 0; i < bytes.length; i += CHUNK) {
      binary += String.fromCharCode.apply(null, bytes.subarray(i, i + CHUNK));
    }
    NLBridge.onGlbReady(btoa(binary), meshCount);
  } catch (e) {
    NLBridge.onError(String((e && e.message) ? e.message : e));
  }
};
</script>""".trimIndent()

    /** Menyisipkan importmap (jika belum ada) dan skrip export tepat setelah <head>. */
    fun buildDocument(userHtml: String): String {
        val hasImportMap = Regex("""type\s*=\s*["']importmap["']""", RegexOption.IGNORE_CASE)
            .containsMatchIn(userHtml)
        val injected = (if (hasImportMap) "" else IMPORT_MAP) + EXPORT_SCRIPT
        val headOpen = Regex("<head[^>]*>", RegexOption.IGNORE_CASE).find(userHtml)
        return if (headOpen != null) {
            val cut = headOpen.range.last + 1
            userHtml.substring(0, cut) + injected + userHtml.substring(cut)
        } else {
            injected + userHtml
        }
    }

    /** Jembatan JavaScript → Kotlin. Nama parameter sengaja berbeda dari nama metode. */
    class Bridge(
        private val onGlb: (ByteArray, Int) -> Unit,
        private val onFail: (String) -> Unit
    ) {
        @JavascriptInterface
        fun onGlbReady(base64: String, meshCount: Int) {
            onGlb(Base64.decode(base64, Base64.DEFAULT), meshCount)
        }

        @JavascriptInterface
        fun onError(message: String) {
            onFail(message)
        }
    }
}
