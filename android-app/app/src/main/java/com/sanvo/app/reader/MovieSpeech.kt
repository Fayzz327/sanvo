package com.sanvo.app.reader

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.os.SystemClock
import androidx.annotation.RequiresApi
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

internal enum class ReaderMode { COMIC, SUBTITLE, SPEECH }

internal object MovieSpeech {
    private const val directory = "vosk-model-small-en-us-0.15"
    private const val digest = "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"
    private val download = Mutex()
    private fun model(context: Context) = File(context.noBackupFilesDir, directory)

    // Download only after an explicit request. Only unpack the expected, verified archive.
    suspend fun prepare(context: Context) = withContext(Dispatchers.IO) {
        download.withLock {
            val target = model(context)
            if (File(target, "am/final.mdl").isFile) return@withLock
            val tmp = File.createTempFile("speech", ".zip", context.cacheDir)
            val staging = File(context.noBackupFilesDir, "$directory.tmp")
            try {
                val sha = MessageDigest.getInstance("SHA-256")
                URL("https://alphacephei.com/vosk/models/$directory.zip").openConnection().apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                }.getInputStream().use { source ->
                    tmp.outputStream().use { file ->
                        val buf = ByteArray(65536)
                        var total = 0
                        while (true) {
                            ensureActive()
                            val count = source.read(buf)
                            if (count < 0) break
                            total += count
                            check(total <= 42_000_000)
                            sha.update(buf, 0, count)
                            file.write(buf, 0, count)
                        }
                    }
                }
                check(sha.digest().joinToString("") { "%02x".format(it) } == digest)
                staging.deleteRecursively()
                ZipInputStream(tmp.inputStream().buffered()).use { zip ->
                    while (true) {
                        ensureActive()
                        val entry = zip.nextEntry ?: break
                        if (entry.isDirectory) continue
                        check(entry.name.startsWith("$directory/"))
                        val output = File(staging, entry.name.removePrefix("$directory/"))
                        check(output.canonicalPath.startsWith(staging.canonicalPath + File.separator))
                        output.parentFile?.mkdirs()
                        output.outputStream().use { zip.copyTo(it) }
                    }
                }
                check(File(staging, "am/final.mdl").isFile && staging.renameTo(target))
            } finally {
                tmp.delete()
                staging.deleteRecursively()
            }
        }
    }

    // AudioPlaybackCapture uses media playback only. Never fall back to the microphone.
    @RequiresApi(29)
    suspend fun listen(context: Context, projection: MediaProjection, onLine: (String) -> Unit,
                       onSilence: () -> Unit) = withContext(Dispatchers.IO) {
        check(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
        val rate = 16000
        val config = AudioPlaybackCaptureConfiguration.Builder(projection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA).build()
        val format = AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO).setSampleRate(rate).build()
        Model(model(context).absolutePath).use { model ->
            Recognizer(model, rate.toFloat()).use { recognizer ->
                ensureActive()
                val recorder = AudioRecord.Builder().setAudioFormat(format)
                    .setBufferSizeInBytes(rate * 2)
                    .setAudioPlaybackCaptureConfig(config).build()
                try {
                    recorder.startRecording()
                    val samples = ShortArray(3200)
                    var previous = ""
                    var last = 0L
                    var audioAt = SystemClock.elapsedRealtime()
                    var warned = false
                    while (isActive) {
                        val count = recorder.read(samples, 0, samples.size, AudioRecord.READ_NON_BLOCKING)
                        check(count >= 0)
                        if (count == 0) { delay(45); continue }
                        val now = SystemClock.elapsedRealtime()
                        if ((0 until count).any { samples[it].toInt() !in -5..5 }) audioAt = now
                        if (!warned && now - audioAt > 9000) {
                            warned = true
                            withContext(Dispatchers.Main) { onSilence() }
                        }
                        val complete = recognizer.acceptWaveForm(samples, count)
                        if (!complete && now - last < 550) continue
                        last = now
                        val text = if (complete) JSONObject(recognizer.result).optString("text")
                            else JSONObject(recognizer.partialResult).optString("partial")
                        if (text.isNotBlank() && text != previous) {
                            previous = text
                            withContext(Dispatchers.Main) { onLine(text.split(' ').takeLast(16).joinToString(" ")) }
                        }
                        if (complete) previous = ""
                    }
                } finally {
                    runCatching { recorder.stop() }
                    recorder.release()
                }
            }
        }
    }
}
