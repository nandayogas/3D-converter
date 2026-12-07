package com.nl.converter3d.viewer

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nl.converter3d.converter.ThreeJsBridge
import com.nl.converter3d.utils.GlbValidator
import com.nl.converter3d.utils.formatSize

@Composable
fun HtmlSceneScreen(onBack: () -> Unit) {
    var html by remember { mutableStateOf<String?>(null) }
    val current = html
    if (current == null) {
        HtmlInputPane(onBack = onBack, onRender = { html = it })
    } else {
        HtmlRenderPane(html = current, onBack = { html = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HtmlInputPane(onBack: () -> Unit, onRender: (String) -> Unit) {
    val context = LocalContext.current
    var source by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Import HTML three.js") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = source,
                onValueChange = { source = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = { Text("Tempel HTML three.js di sini") }
            )
            Button(
                onClick = {
                    if (source.isBlank()) {
                        Toast.makeText(context, "HTML masih kosong.", Toast.LENGTH_SHORT).show()
                    } else {
                        onRender(source)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Render")
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HtmlRenderPane(html: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pendingGlb by remember { mutableStateOf<ByteArray?>(null) }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("model/gltf-binary")
    ) { uri ->
        val bytes = pendingGlb
        pendingGlb = null
        if (uri != null && bytes != null) {
            try {
                val stream = context.contentResolver.openOutputStream(uri)
                if (stream != null) {
                    stream.use { it.write(bytes) }
                    Toast.makeText(
                        context,
                        "Tersimpan (${formatSize(bytes.size.toLong())}), sudah tervalidasi GLB.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(context, "Tidak bisa membuka lokasi simpan.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal menyimpan: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val bridge = remember {
        ThreeJsBridge.Bridge(
            onGlb = { bytes, meshCount ->
                mainHandler.post {
                    when (val result = GlbValidator.validate(bytes)) {
                        is GlbValidator.Result.Valid -> {
                            pendingGlb = bytes
                            Toast.makeText(
                                context,
                                "Export valid ($meshCount mesh). Pilih lokasi simpan.",
                                Toast.LENGTH_LONG
                            ).show()
                            saveLauncher.launch("scene.glb")
                        }
                        is GlbValidator.Result.Invalid -> {
                            Toast.makeText(
                                context,
                                "GLB tidak valid: ${result.reason}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            },
            onFail = { message ->
                mainHandler.post {
                    Toast.makeText(context, "Gagal: $message", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scene") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
                actions = {
                    TextButton(
                        onClick = {
                            webView?.evaluateJavascript("window.__nlExport && window.__nlExport();", null)
                        }
                    ) {
                        Text("Export GLB")
                    }
                }
            )
        }
    ) { padding ->
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.domStorageEnabled = false
                    webViewClient = object : WebViewClient() {
                        // Blokir navigasi ke halaman lain; hanya dokumen yang dimuat aplikasi.
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = true
                    }
                    addJavascriptInterface(bridge, ThreeJsBridge.JS_INTERFACE_NAME)
                    loadDataWithBaseURL(
                        ThreeJsBridge.BASE_URL,
                        ThreeJsBridge.buildDocument(html),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webView = this
                }
            }
        )
    }
}
