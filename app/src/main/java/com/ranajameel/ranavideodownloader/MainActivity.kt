package com.ranajameel.ranavideodownloader

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.URL

private val Green = Color(0xFF16834A)
private val Pale = Color(0xFFEAF6EE)

class MainActivity : ComponentActivity() {
    private var sharedLink by mutableStateOf<String?>(null)

    private fun readSharedLink(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            sharedLink = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
        } else if (intent?.action == Intent.ACTION_VIEW) {
            sharedLink = intent.dataString
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readSharedLink(intent)
        setContent { RanaDownloaderApp(this, sharedLink) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readSharedLink(intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RanaDownloaderApp(context: Context, incomingLink: String?) {
    var link by remember { mutableStateOf(incomingLink.orEmpty()) }
    var status by remember { mutableStateOf(if (incomingLink.isNullOrBlank()) "Paste a direct video link to begin." else "Shared link received. Check whether this source allows downloading.") }
    var history by remember { mutableStateOf(listOf<String>()) }
    var urdu by remember { mutableStateOf(false) }
    var activeDownloadId by remember { mutableStateOf<Long?>(null) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadSpeed by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(incomingLink) {
        if (!incomingLink.isNullOrBlank()) {
            link = incomingLink
            status = if (urdu) "شیئر کیا گیا لنک موصول ہوگیا۔ ڈاؤنلوڈ کی اجازت چیک کریں۔" else "Shared link received. Check whether this source allows downloading."
        }
    }

    LaunchedEffect(activeDownloadId) {
        val id = activeDownloadId ?: return@LaunchedEffect
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        var previousBytes = 0L
        var previousTime = System.currentTimeMillis()
        while (true) {
            val cursor = manager.query(DownloadManager.Query().setFilterById(id))
            var bytes = 0L
            var total = -1L
            var state = -1
            cursor?.use {
                if (it.moveToFirst()) {
                    bytes = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    state = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                }
            }
            val now = System.currentTimeMillis()
            val seconds = ((now - previousTime).coerceAtLeast(1L)) / 1000.0
            val bps = ((bytes - previousBytes).coerceAtLeast(0L) / seconds).toLong()
            downloadSpeed = if (bps >= 1048576) String.format(Locale.US, "%.2f MB/s", bps / 1048576.0) else String.format(Locale.US, "%.0f KB/s", bps / 1024.0)
            if (total > 0) downloadProgress = (bytes.toFloat() / total).coerceIn(0f, 1f)
            previousBytes = bytes
            previousTime = now
            when (state) {
                DownloadManager.STATUS_SUCCESSFUL -> { downloadProgress = 1f; status = if (urdu) "ڈاؤنلوڈ مکمل ہوگیا۔" else "Download complete."; activeDownloadId = null; break }
                DownloadManager.STATUS_FAILED -> { status = if (urdu) "ڈاؤنلوڈ ناکام ہوگیا۔" else "Download failed. Check the link or network."; activeDownloadId = null; break }
            }
            delay(900)
        }
    }
    val title = if (urdu) "رعنا ویڈیو ڈاؤنلوڈر" else "Rana Video Downloader"
    MaterialTheme(colorScheme = lightColorScheme(primary = Green, secondary = Green, background = Color(0xFFF7FAF7))) {
        Scaffold(topBar = {
            TopAppBar(title = { Text(title, fontWeight = FontWeight.Bold) }, actions = {
                TextButton(onClick = { urdu = !urdu }) { Text(if (urdu) "English" else "اردو") }
            })
        }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(color = Pale, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Download, null, tint = Green, modifier = Modifier.size(52.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(if (urdu) "ویڈیو ڈاؤنلوڈ کریں" else "Download your video", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Green)
                        Text(if (urdu) "لنک پیسٹ کریں یا کسی ایپ سے شیئر کریں" else "Paste a link or share it here from another app", color = Color.DarkGray)
                    }
                }
                Spacer(Modifier.height(22.dp))
                OutlinedTextField(value = link, onValueChange = { link = it; status = "Ready to check link." }, modifier = Modifier.fillMaxWidth(), label = { Text(if (urdu) "ویڈیو لنک" else "Video link") }, minLines = 2, shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { clipboard.getText()?.text?.let { link = it } }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.ContentPaste, null); Spacer(Modifier.width(8.dp)); Text(if (urdu) "لنک پیسٹ کریں" else "Paste link")
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = {
                    val clean = link.trim()
                    val valid = try {
                        val u = URL(clean)
                        u.protocol == "https" && listOf(".mp4", ".m4v", ".mov", ".webm", ".3gp").any { u.path.lowercase().substringBefore("?").endsWith(it) }
                    } catch (_: Exception) { false }
                    if (!valid) {
                        status = if (urdu) "یہ لنک ابھی براہ راست ویڈیو فائل نہیں ہے یا اس کا ڈاؤنلوڈ سپورٹ نہیں ہوتا۔" else "This link is not a supported direct video-file URL. This app cannot bypass platform restrictions."
                        Toast.makeText(context, status, Toast.LENGTH_LONG).show()
                    } else {
                        try {
                            val request = DownloadManager.Request(Uri.parse(clean))
                                .setTitle("Rana Video Downloader")
                                .setDescription("Downloading video")
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "RanaVideo_${System.currentTimeMillis()}.mp4")
                                .setAllowedOverMetered(true).setAllowedOverRoaming(false)
                            activeDownloadId = (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                            downloadProgress = 0f
                            downloadSpeed = "Starting…"
                            history = (listOf(clean) + history).take(10)
                            status = if (urdu) "ڈاؤنلوڈ شروع ہو گیا ہے۔" else "Download started. Check your Downloads folder."
                            Toast.makeText(context, status, Toast.LENGTH_LONG).show()
                        } catch (e: Exception) {
                            status = "Could not start download: ${e.message}"
                        }
                    }
                }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Default.Download, null); Spacer(Modifier.width(8.dp)); Text(if (urdu) "ڈاؤنلوڈ" else "Download")
                }
                Spacer(Modifier.height(16.dp))
                Text(status, color = Green, fontWeight = FontWeight.Medium)
                if (activeDownloadId != null) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth())
                    Text((downloadProgress * 100).toInt().toString() + "%  •  " + downloadSpeed, color = Green, fontSize = 13.sp)
                }
                Spacer(Modifier.height(20.dp))
                OutlinedButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Rana Video Downloader") }
                    context.startActivity(Intent.createChooser(send, "Share app"))
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Share, null); Spacer(Modifier.width(8.dp)); Text(if (urdu) "ایپ شیئر کریں" else "Share app")
                }
                Spacer(Modifier.height(24.dp))
                Text(if (urdu) "حالیہ ڈاؤنلوڈ لنکس" else "Recent download links", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                if (history.isEmpty()) Text(if (urdu) "ابھی کوئی ڈاؤنلوڈ نہیں" else "No downloads yet", color = Color.Gray, modifier = Modifier.padding(12.dp))
                history.forEach { item -> Text(item, fontSize = 12.sp, color = Color.DarkGray, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) }
                Spacer(Modifier.height(20.dp))
                Text(if (urdu) "نوٹ: صرف براہ راست اور اجازت یافتہ ویڈیو فائل لنکس کام کرتے ہیں۔" else "Note: Shared links from TikTok, YouTube and Instagram can be received. Downloading is available only where the source permits it; protected or restricted content is not bypassed.", fontSize = 12.sp, color = Color.Gray)
                Text("RANA JAMEEL", color = Green, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp))
            }
        }
    }
}
