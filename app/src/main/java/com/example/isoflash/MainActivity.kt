package com.example.isoflash

import android.app.DownloadManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Screen() } }
    }

    @Composable
    fun Screen() {
        val scope = rememberCoroutineScope()
        val writer = remember { UsbWriter(this) }
        var iso by remember { mutableStateOf<Uri?>(null) }
        var progress by remember { mutableStateOf(0f) }
        var status by remember { mutableStateOf("Choisis ou télécharge un ISO") }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            iso = it; status = it?.lastPathSegment ?: status
        }

        Column(Modifier.padding(16.dp).fillMaxSize()) {
            Text("IsoFlash", style = MaterialTheme.typography.headlineMedium)
            Text(status)
            LazyColumn(Modifier.weight(1f)) {
                items(catalog) { e ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${e.name} · ${e.os}", style = MaterialTheme.typography.titleMedium)
                            if (e.note.isNotEmpty()) Text(e.note, style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { download(e) }) {
                                Text(if (e.directDownload) "Télécharger" else "Ouvrir la page officielle")
                            }
                        }
                    }
                }
            }
            if (progress > 0f) LinearProgressIndicator(progress = { progress }, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Choisir un ISO") }
                Button(enabled = iso != null, onClick = {
                    val dev = writer.findDevice()
                    if (dev == null) { status = "Aucune clé USB (OTG) détectée"; return@Button }
                    writer.requestPermission(dev)
                    scope.launch {
                        runCatching { writer.write(iso!!, dev) { progress = it } }
                            .onSuccess { status = "Terminé ✅" }
                            .onFailure { status = "Erreur : ${it.message}" }
                    }
                }) { Text("Écrire sur USB") }
            }
        }
    }

    private fun download(e: IsoEntry) {
        if (!e.directDownload) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(e.url))); return
        }
        val req = DownloadManager.Request(Uri.parse(e.url))
            .setTitle(e.name)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, e.url.substringAfterLast('/'))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
    }
}
