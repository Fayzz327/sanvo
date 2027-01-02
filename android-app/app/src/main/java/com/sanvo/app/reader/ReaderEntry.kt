package com.sanvo.app.reader

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.sanvo.app.R
import com.sanvo.app.data.AppLanguage
import com.sanvo.app.data.SpeechHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val mint = Color(0xFF83F3BD)
private val muted = Color(0xFFBDCFC9)

@Composable
internal fun ReaderEntry() {
    var open by rememberSaveable { mutableStateOf(false) }
    val active = ComicService.active
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF143D33), Color(0xFF112323))))
            .border(1.dp, Color(0xFF2B594C), RoundedCornerShape(20.dp))
            .clickable { open = true }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(painterResource(R.drawable.ic_savi), null, Modifier.size(48.dp))
        Column(Modifier.weight(1f)) {
            Text("Terjemahkan komik & video", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(if (active == null) "Savi  ·  Komik dan subtitle video" else "Aktif  ·  ${active.route}",
                color = mint, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, "Buka penerjemah layar", tint = mint)
    }
    if (open) ReaderSheet { open = false }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReaderSheet(dismiss: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("savi", Context.MODE_PRIVATE) }
    val active = ComicService.active
    var code by rememberSaveable { mutableStateOf(prefs.getString("language", null) ?: "ko") }
    var hideMeaning by rememberSaveable { mutableStateOf(prefs.getBoolean("hideMeaning", false)) }
    var example by rememberSaveable { mutableStateOf(false) }
    var automatic by rememberSaveable { mutableStateOf(false) }
    var mode by rememberSaveable { mutableStateOf(ReaderMode.COMIC) }
    var focus by rememberSaveable { mutableStateOf(prefs.getBoolean("focus", true)) }
    var crop by rememberSaveable { mutableStateOf(false) }
    var top by rememberSaveable { mutableStateOf(false) }
    val film = mode != ReaderMode.COMIC
    var demo by rememberSaveable { mutableStateOf(false) }
    val language = if (film) ComicLanguage.ENGLISH
        else ComicLanguage.entries.firstOrNull { it.code == code } ?: ComicLanguage.KOREAN
    val preparation = mode.name + language.code
    val scope = rememberCoroutineScope()
    var preparing by remember { mutableStateOf(false) }
    var prepared by rememberSaveable { mutableStateOf<String?>(null) }
    var canDraw by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var message by remember { mutableStateOf<String?>(null) }
    var audioAllowed by remember { mutableStateOf(
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    ) }
    val audioRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        audioAllowed = it
        message = if (it) null else "Izin audio diperlukan untuk suara film. Kamu tetap bisa memilih teks di layar."
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        canDraw = Settings.canDrawOverlays(context)
        message = if (canDraw) null else "Aktifkan izin tampil di atas aplikasi lain untuk ${context.applicationInfo.loadLabel(context.packageManager)}."
    }
    val projection = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null && Settings.canDrawOverlays(context)) {
            prefs.edit().putString("language", code).putBoolean("focus", focus)
                .putBoolean("hideMeaning", hideMeaning).apply()
            runCatching {
                ContextCompat.startForegroundService(context,
                    ComicService.startIntent(context, data, language, automatic, mode, focus, crop, top))
            }.onSuccess { dismiss() }.onFailure { message = "Sesi gagal dimulai. Coba lagi dari Sanvo." }
        } else {
            canDraw = Settings.canDrawOverlays(context)
            message = "Izin belum diberikan. Sesi belum dimulai."
        }
    }
    ModalBottomSheet(
        onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF101B1E)
    ) {
        Column(
            Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Image(painterResource(R.drawable.ic_savi), null, Modifier.size(64.dp))
                Column {
                    Text("Savi", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("Komik dan video", color = mint)
                }
            }
            if (active != null) {
                Text("Sesi aktif  ·  ${active.route}", fontWeight = FontWeight.Bold)
                Text(if (ComicService.automatic) {
                    if (ComicService.paused) "Dijeda. Ketuk Lanjut di panel Savi."
                    else "Ketuk Savi untuk menjeda dan melihat pilihan. Tahan untuk berhenti."
                } else "Buka komik lalu ketuk Savi untuk menerjemahkan. Geser Savi agar tidak menutupi gambar. Tahan Savi untuk berhenti.", color = muted)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !film, enabled = !preparing, onClick = {
                        mode = ReaderMode.COMIC
                        message = null
                    }, label = { Text("Komik") })
                    FilterChip(selected = film, enabled = !preparing, onClick = {
                        mode = ReaderMode.SUBTITLE
                        message = null
                    }, label = { Text("Video") })
                }
                if (film) {
                    Text("Sumber bahasa Inggris", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = mode == ReaderMode.SUBTITLE, enabled = !preparing,
                            onClick = { mode = ReaderMode.SUBTITLE; message = null },
                            label = { Text("Teks di layar") })
                        FilterChip(selected = mode == ReaderMode.SPEECH, enabled = !preparing && Build.VERSION.SDK_INT >= 29,
                            onClick = { mode = ReaderMode.SPEECH; message = null },
                            label = { Text("Suara film") })
                    }
                    if (mode == ReaderMode.SPEECH) {
                        Text("Savi menampilkan ucapan Inggris dan arti Indonesia. Model suara Vosk perlu unduhan awal sekitar 41 MB.", color = mint)
                        Text("Android meminta izin mikrofon untuk berbagi audio. Savi hanya membaca media yang diputar, termasuk dari aplikasi lain yang mengizinkan. Matikan pemutar lain dulu. Suara diproses di HP tanpa disimpan.", color = muted)
                    } else {
                        Text("Buka video, lalu ketuk Savi. Bingkai hanya subtitle Inggris. Savi menambahkan arti Indonesia di luar bingkai.", color = mint)
                    }
                    if (Build.VERSION.SDK_INT < 29) Text("Suara film memerlukan Android 10 atau lebih baru.", color = muted)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Utamakan tepi atas", Modifier.weight(1f))
                        Switch(checked = top, onCheckedChange = { top = it })
                    }
                    Text("Ketuk Savi untuk jeda. Tahan untuk berhenti. Sebagian pemutar melindungi gambar atau suara.", color = muted)
                } else {
                    Text("Bahasa komik", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ComicLanguage.entries.forEach { option ->
                            FilterChip(selected = language == option, enabled = !preparing,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = mint, selectedLabelColor = Color(0xFF0B3227)
                                ),
                                onClick = { code = option.code; message = null },
                                label = { Text(option.label) })
                        }
                    }
                    Text(language.route, color = mint, fontWeight = FontWeight.Medium)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Otomatis saat digulir", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Switch(checked = automatic, onCheckedChange = { automatic = it },
                            modifier = Modifier.semantics { contentDescription = "Mode otomatis" })
                    }
                    if (!automatic) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Tebak arti dulu", Modifier.weight(1f))
                            Switch(checked = hideMeaning, onCheckedChange = { hideMeaning = it },
                                modifier = Modifier.semantics { contentDescription = "Tebak arti dulu" })
                        }
                        OutlinedButton(onClick = { example = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Coba latihan tanpa berbagi layar")
                        }
                    } else {
                        Text("Arti muncul di bawah dialog jika ada ruang. Halaman yang memblokir tangkapan layar tidak terbaca. Ketuk Savi untuk jeda atau lanjut. Tahan untuk berhenti.",
                            color = muted, fontSize = 14.sp, lineHeight = 20.sp)
                        OutlinedButton(onClick = { demo = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Coba komik bergulir")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Pilih area baca dulu", Modifier.weight(1f))
                        Switch(checked = crop, onCheckedChange = { crop = it },
                            modifier = Modifier.semantics { contentDescription = "Pilih area baca dulu" })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Saring menu dan efek suara", Modifier.weight(1f))
                        Switch(checked = focus, onCheckedChange = { focus = it })
                    }
                    Text(if (crop) "Ketuk Savi di halaman komik, geser tepi bingkai, lalu pilih Pakai."
                        else "Ketuk Savi saat membaca untuk melihat dialog lengkap atau pilih Atur area.", color = muted)
                    HorizontalDivider(color = Color(0xFF2B4142))
                    if (!automatic) Text("Ketuk Savi untuk menerjemahkan dengan Google. Tahan Savi untuk berhenti.", color = muted, fontSize = 14.sp, lineHeight = 20.sp)
                    Text("Google menerjemahkan di HP. Sanvo tidak menyimpan atau mengunggah gambar.", color = muted, fontSize = 14.sp, lineHeight = 20.sp)
                    Text("Bagikan aplikasi komik saja jika tersedia. Saat berbagi seluruh layar, data pribadi juga bisa terbaca.", color = muted, fontSize = 14.sp, lineHeight = 20.sp)
                }
                if (prepared != preparation) {
                    Text("Unduhan pertama sekitar 30 MB per bahasa. Gunakan Wi-Fi untuk menghemat kuota.", color = muted, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (active != null) {
                Button(onClick = {
                    context.stopService(Intent(context, ComicService::class.java))
                    dismiss()
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Hentikan sesi") }
            } else {
                message?.let { Text(it, color = Color(0xFFFFC39B)) }
                if (preparing) LinearProgressIndicator(Modifier.fillMaxWidth())
                Button(enabled = !preparing, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    onClick = {
                        message = null
                        when {
                            prepared != preparation -> {
                                preparing = true
                                scope.launch {
                                    try {
                                        ComicTranslator(language).use { it.prepare() }
                                        if (mode == ReaderMode.SPEECH) MovieSpeech.prepare(context.applicationContext)
                                        prepared = preparation
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        message = "Model belum siap. Periksa koneksi dan ruang penyimpanan lalu coba lagi."
                                    } finally { preparing = false }
                                }
                            }
                            mode == ReaderMode.SPEECH && !audioAllowed ->
                                audioRequest.launch(Manifest.permission.RECORD_AUDIO)
                            !Settings.canDrawOverlays(context) -> {
                                canDraw = false
                                runCatching {
                                    permission.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")))
                                }.onFailure { message = "Buka Pengaturan dan izinkan Sanvo tampil di atas aplikasi lain." }
                            }
                            else -> runCatching {
                                val manager = context.getSystemService(MediaProjectionManager::class.java)
                                projection.launch(manager.createScreenCaptureIntent())
                            }.onFailure { message = "Berbagi layar tidak tersedia di perangkat ini." }
                        }
                    }) {
                    Text(when {
                        preparing -> "Menyiapkan bahasa…"
                        prepared != preparation -> "Siapkan bahasa ${language.label}"
                        mode == ReaderMode.SPEECH && !audioAllowed -> "Izinkan audio media"
                        !canDraw -> "Izinkan Savi tampil di layar"
                        film -> "Mulai subtitle video"
                        automatic -> "Mulai terjemahan otomatis"
                        else -> "Mulai sesi baca"
                    }, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (example) PracticeDialog(language) { example = false }
    if (demo) ScrollDemo { demo = false }
}

@Composable
private fun PracticeDialog(language: ComicLanguage, dismiss: () -> Unit) {
    val context = LocalContext.current
    val speaker = remember(context) { lazy { SpeechHelper(context) } }
    DisposableEffect(speaker) {
        onDispose { if (speaker.isInitialized()) speaker.value.shutdown() }
    }
    AlertDialog(
        onDismissRequest = dismiss,
        containerColor = Color(0xFF101B1E),
        title = { Text("Tebak arti dialog") },
        text = {
            AndroidView(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                factory = { viewContext ->
                    DialogueCard(viewContext, language.example(), language.route, hideMeaning = true,
                        speak = { speaker.value.speak(it, AppLanguage.EN) })
                }
            )
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Selesai") } }
    )
}
