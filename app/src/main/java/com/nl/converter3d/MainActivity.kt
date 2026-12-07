package com.nl.converter3d

import android.content.ContentResolver
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nl.converter3d.ui.theme.NL3DTheme
import com.nl.converter3d.utils.ModelFormat
import com.nl.converter3d.utils.formatSize
import com.nl.converter3d.viewer.HtmlSceneScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NL3DTheme {
                AppRoot(contentResolver)
            }
        }
    }
}

@Composable
fun AppRoot(resolver: ContentResolver) {
    var showScene by remember { mutableStateOf(false) }
    if (showScene) {
        HtmlSceneScreen(onBack = { showScene = false })
    } else {
        HomeScreen(resolver, onOpenScene = { showScene = true })
    }
}

data class ImportedModel(val name: String, val sizeBytes: Long?, val format: ModelFormat?)

private fun readModelInfo(resolver: ContentResolver, uri: Uri): ImportedModel {
    var name = uri.lastPathSegment ?: "unknown"
    var size: Long? = null
    resolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (nameIdx >= 0) cursor.getString(nameIdx)?.let { name = it }
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
        }
    }
    return ImportedModel(name, size, ModelFormat.fromFileName(name))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(resolver: ContentResolver, onOpenScene: () -> Unit) {
    var model by remember { mutableStateOf<ImportedModel?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) model = readModelInfo(resolver, uri)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("NL 3D CONVERTER") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = { picker.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Import 3D Model")
            }

            OutlinedButton(
                onClick = onOpenScene,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Paste HTML three.js → GLB")
            }

            model?.let { m ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(m.name, style = MaterialTheme.typography.titleMedium)
                        Text("Ukuran: ${formatSize(m.sizeBytes)}")
                        Text("Format: ${m.format?.name ?: "tidak dikenali"}")
                        Text(
                            if (m.format != null) "Format termasuk daftar impor."
                            else "Format ini tidak termasuk daftar impor yang didukung.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Tombol konversi file tetap nonaktif: pipeline untuk format ini belum diimplementasikan.
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Konversi ke GLB (belum tersedia)")
                }
            }
        }
    }
}
