package com.sanvo.app.reader

import android.content.Context
import android.graphics.*
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ScrollView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color as UiColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.doOnLayout
import com.sanvo.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private val phrases = listOf(
    "Wait for me!" to "Tunggu aku!",
    "Where are we going?" to "Kita mau ke mana?",
    "To the moon!" to "Ke bulan!",
    "Look at the stars!" to "Lihat bintang-bintang itu!"
)

// Draw only our own sample. ML Kit locates the speech; the four meanings are built in.
private fun sample(context: Context, width: Int, height: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val c = Canvas(bitmap)
    c.scale(width / 400f, height / 1250f)
    val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    ink.shader = LinearGradient(0f, 0f, 0f, 1250f,
        intArrayOf(0xFFF1A876.toInt(), 0xFF835E99.toInt(), 0xFF214362.toInt(), 0xFF0A1D32.toInt()),
        null, Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, 400f, 1250f, ink)
    ink.shader = null
    val rng = Random(123)
    repeat(180) {
        ink.color = 0xFFE3F3F8.toInt()
        c.drawCircle(rng.nextFloat() * 400, rng.nextFloat() * 1250, rng.nextFloat() * 1.3f, ink)
    }
    ink.color = 0xFFFFECC1.toInt()
    c.drawCircle(335f, 81f, 46f, ink)
    for (i in 0..19) {
        val left = i * 22f
        val roof = 290f - rng.nextInt(20, 90)
        ink.color = 0xFF26334F.toInt()
        c.drawRect(left, roof, left + 22, 300f, ink)
        ink.color = 0xFFF5D39E.toInt()
        for (y in roof.toInt() + 5..283 step 10) if (rng.nextBoolean()) {
            c.drawRect(left + 7, y.toFloat(), left + 13, y + 4f, ink)
        }
    }
    ink.color = 0xFF0B2331.toInt()
    c.drawRect(0f, 298f, 400f, 306f, ink)
    val savi = checkNotNull(context.getDrawable(R.drawable.ic_savi))
    phrases.forEachIndexed { index, (source, _) ->
        val cx = if (index % 2 == 0) 130f else 265f
        val cy = 75f + index * 300f
        val avatar = if (index % 2 == 0) 267 else 24
        savi.setBounds(avatar, cy.toInt() + 42, avatar + 104, cy.toInt() + 146)
        savi.draw(c)
        ink.color = 0xFF101C2B.toInt()
        c.drawOval(cx - 121, cy - 49, cx + 121, cy + 49, ink)
        ink.color = Color.WHITE
        c.drawOval(cx - 118, cy - 46, cx + 118, cy + 46, ink)
        ink.color = 0xFF121827.toInt()
        ink.typeface = Typeface.DEFAULT_BOLD
        ink.textAlign = Paint.Align.CENTER
        ink.textSize = 19f
        c.drawText(source, cx, cy + 6f, ink)
    }
    return bitmap
}

@Composable
internal fun ScrollDemo(dismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var area by remember { mutableStateOf(ReadingArea.full) }
    var editing by remember { mutableStateOf(false) }
    var selector by remember { mutableStateOf<FrameAdjuster?>(null) }
    var status by remember { mutableStateOf("Mencari dialog…") }
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(UiColor(0xFF0C191E)).systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Contoh komik", color = UiColor.White, fontSize = 18.sp, modifier = Modifier.weight(1f))
                if (editing) {
                    TextButton(onClick = { selector?.reset(ReadingArea.full) }) { Text("Penuh") }
                    TextButton(onClick = {
                        area = selector?.selection ?: area
                        selector = null
                        editing = false
                        status = "Mencari dialog…"
                    }) { Text("Pakai") }
                } else {
                    TextButton(onClick = { editing = true }) { Text("Atur area") }
                    TextButton(onClick = dismiss) { Text("Tutup contoh") }
                }
            }
            if (editing) {
                AndroidView(modifier = Modifier.fillMaxWidth().weight(1f), factory = { context ->
                    FrameLayout(context).apply {
                        addView(ImageView(context).apply {
                            setImageBitmap(sample(context, 400, 1250))
                            scaleType = ImageView.ScaleType.FIT_CENTER
                        }, MATCH_PARENT, MATCH_PARENT)
                        addView(FrameAdjuster(context, 400, 1250, area).apply {
                            contentDescription = "Bingkai contoh"
                            selector = this
                        }, MATCH_PARENT, MATCH_PARENT)
                    }
                })
            } else AndroidView(modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds(), factory = { context ->
                val page = FrameLayout(context)
                ScrollView(context).apply {
                    isVerticalScrollBarEnabled = false
                    addView(page, MATCH_PARENT, 1)
                    doOnLayout { viewport ->
                        val w = viewport.width
                        val h = (w * 1250f / 400f).roundToInt()
                        page.layoutParams = page.layoutParams.apply { height = h }
                        val art = sample(context, w, h)
                        page.addView(ImageView(context).apply {
                            setImageBitmap(art)
                            contentDescription = "Empat dialog contoh berbahasa Inggris"
                        }, MATCH_PARENT, MATCH_PARENT)
                        page.doOnLayout {
                            scope.launch {
                                try {
                                    val detected = ComicLanguage.ENGLISH.recognizer().use { ocr ->
                                        readPage(art.copy(Bitmap.Config.ARGB_8888, false), ocr, "en", area)
                                    }
                                    val subtitles = detected.bubbles.mapNotNull { bubble ->
                                        val pair = phrases.firstOrNull { (original, _) ->
                                            original.filter(Char::isLetter).equals(bubble.text.filter(Char::isLetter), true)
                                        } ?: return@mapNotNull null
                                        Subtitle(bubble, Dialogue(null, pair.first, pair.second))
                                    }
                                    LiveCaptions(context, page).render(w, h, detected.lines, subtitles, null, area)
                                    status = if (subtitles.isEmpty()) "Contoh belum terbaca."
                                        else "Gulir untuk membaca · Arti contoh sudah disiapkan"
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    status = "Contoh belum terbaca. Tutup lalu coba lagi."
                                }
                            }
                        }
                    }
                }
            })
            Text(if (editing) "Geser tepi bingkai untuk memilih area baca." else status, color = UiColor(0xFFAEF4D4), fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().background(UiColor(0xFF0C191E)).padding(14.dp))
        }
    }
}
