package com.nl.converter3d.viewer

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HtmlSceneScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var source by remember { mutableStateOf("") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var rendered by remember { mutableStateOf(false) }
    var pendingGlb by remember { mutableStateOf<ByteArray?>(null) }
    var status by remember { mutableStateOf("Tempel HTML three.js, lalu tekan Render.") }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("model/gltf-binary")
    ) { uri ->
        val bytes = pendingGlb
        pendingGlb = null
        if (uri == null || bytes == null) {
            status = "Penyimpanan dibatalkan."
        } else {
            try {
                val stream = context.contentResolver.openOutputStream(uri)
                if (stream == null) {
                    status = "Tidak bisa membuka lokasi simpan."
                } else {
                    stream.use { it.write(bytes) }
                    status = "Tersimpan (${formatSize(bytes.size.toLong())}), sudah tervalidasi sebagai GLB."
                }
            } catch (e: Exception) {
                status = "Gagal menyimpan: ${e.message}"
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
                            status = "Export valid ($meshCount mesh, ${formatSize(bytes.size.toLong())}). Pilih lokasi simpan."
                            saveLauncher.launch("scene.glb")
                        }
                        is GlbValidator.Result.Invalid -> {
                            status = "Hasil GLB tidak valid: ${result.reason}"
                        }
                    }
                }
            },
            onFail = { message ->
                mainHandler.post { status = "Gagal: $message" }
            }
        )
    }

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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = source,
                onValueChange = { source = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                label = { Text("Tempel HTML three.js di sini") }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        if (source.isBlank()) {
                            status = "HTML masih kosong."
                        } else {
                            rendered = true
                            webView?.loadDataWithBaseURL(
                                ThreeJsBridge.BASE_URL,
                                ThreeJsBridge.buildDocument(source),
                                "text/html",
                                "UTF-8",
                                null
                            )
                            status = "Scene dimuat. Tekan Export GLB setelah scene tampil."
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Render")
                }
                Button(
                    onClick = {
                        if (!rendered) {
                            status = "Tekan Render dulu."
                        } else {
                            status = "Mengekspor..."
                            webView?.evaluateJavascript("window.__nlExport && window.__nlExport();", null)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Export GLB")
                }
            }

            Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant)

            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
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
                        webView = this
                    }
                }
            )
        }
    }
}
