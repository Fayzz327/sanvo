package com.sanvo.app.reader

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.input.InputManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.*
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager.LayoutParams
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.sanvo.app.R
import kotlin.math.min
import kotlin.math.roundToInt

internal data class Subtitle(val bubble: Bubble, val dialogue: Dialogue)

/** Each caption is a separate pass-through window. A secure full-screen window
 * would black out the entire source on devices sharing the whole display. */
internal class LiveCaptions(service: Context, private val demo: FrameLayout? = null) {
    private val context = if (demo == null && Build.VERSION.SDK_INT >= 30) {
        val display = service.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        service.createDisplayContext(display).createWindowContext(LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    } else service
    private val wm = context.getSystemService(WindowManager::class.java)
    private val density get() = context.resources.displayMetrics.density
    private fun dp(n: Int) = (n * density).roundToInt()
    private data class Label(val view: View, val box: Region, val bounds: Region)
    private val labels = mutableListOf<Label>()
    private var blankHint: TextView? = null
    private var scale = 1f
    private var offset = 0f
    private var viewport = Region(0, 0, 0, 0)
    private var avoid: Region? = null

    private fun card(line: Dialogue, maxWidth: Int): View {
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.rgb(5, 19, 24))
                setStroke(dp(1), Color.rgb(73, 164, 135))
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(10), dp(5), dp(10), dp(5))
        }
        fun addText(text: String, english: Boolean) {
            content.addView(TextView(context).apply {
                this.text = text
                textSize = if (english) 13f else 15f
                setTextColor(if (english) Color.rgb(144, 255, 202) else Color.WHITE)
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                gravity = Gravity.CENTER
                includeFontPadding = false
                setPadding(0, 0, 0, dp(3))
            }, WRAP_CONTENT, WRAP_CONTENT)
        }
        if (line.original != null) addText(line.english, true)
        addText(line.indonesian, false)
        if (demo == null) content.addView(ImageView(context).apply {
            setImageResource(R.drawable.google_translate)
            contentDescription = "Powered by Google Translate"
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, dp(121), dp(11))
        // The logo has a fixed width. Let longer text determine the width too,
        // then measure wrapping at the exact width passed to WindowManager.
        val freeHeight = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        content.measure(View.MeasureSpec.makeMeasureSpec(maxWidth, View.MeasureSpec.AT_MOST), freeHeight)
        content.measure(View.MeasureSpec.makeMeasureSpec(content.measuredWidth, View.MeasureSpec.EXACTLY), freeHeight)
        return content
    }

    @Suppress("DEPRECATION")
    private fun screen(): Region {
        if (demo != null) return Region(0, 0, demo.width, demo.height)
        val m = DisplayMetrics()
        wm.defaultDisplay.getRealMetrics(m)
        return Region(0, 0, m.widthPixels, m.heightPixels)
    }

    // Convert OCR coordinates only once. The captured app may exclude system bars.
    fun render(width: Int, height: Int, allText: List<Region>, subtitles: List<Subtitle>, mascot: Region?) {
        clear()
        val screen = screen()
        if (screen.width < dp(150) || screen.height <= 0) return
        scale = min(screen.width.toFloat() / width, screen.height.toFloat() / height)
        val x0 = (screen.width - width * scale) / 2
        val y0 = (screen.height - height * scale) / 2
        fun map(area: Region) = Region((x0 + area.left * scale).roundToInt(),
            (y0 + area.top * scale).roundToInt(), (x0 + area.right * scale).roundToInt(),
            (y0 + area.bottom * scale).roundToInt())
        val edge = if (demo == null) dp(38) else dp(5)
        viewport = Region(dp(6), edge, screen.width - dp(6), screen.height - edge)
        avoid = mascot
        val obstacles = allText.map { map(it).pad(dp(4)) }.toMutableList()
        mascot?.let { obstacles.add(it) }
        for ((bubble, dialogue) in subtitles) {
            val anchor = map(bubble.bounds)
            val maxWidth = min(viewport.width, maxOf(dp(178), anchor.width + dp(46)).coerceAtMost(dp(300)))
            val card = card(dialogue, maxWidth)
            val tail = (y0 + bubble.tail * scale).roundToInt()
            val box = below(anchor, tail, card.measuredWidth, card.measuredHeight,
                viewport, obstacles, dp(6)) ?: continue
            obstacles.add(box.pad(dp(3)))
            val item = Label(card, box, anchor)
            show(item, box, true)
            labels.add(item)
        }
    }

    private fun show(item: Label, box: Region, first: Boolean) {
        if (demo != null) {
            if (first) demo.addView(item.view, FrameLayout.LayoutParams(box.width, box.height))
            item.view.translationX = box.left.toFloat()
            item.view.translationY = box.top.toFloat()
            return
        }
        if (first) {
            val flags = LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCHABLE or
                LayoutParams.FLAG_SECURE or LayoutParams.FLAG_LAYOUT_IN_SCREEN
            val layout = LayoutParams(box.width, box.height, LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags, PixelFormat.TRANSLUCENT).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                if (Build.VERSION.SDK_INT >= 30) setFitInsetsTypes(0)
                if (Build.VERSION.SDK_INT >= 28) {
                    layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                alpha = if (Build.VERSION.SDK_INT >= 31)
                    min(0.79f, context.getSystemService(InputManager::class.java).maximumObscuringOpacityForTouch)
                else 0.94f
                x = box.left
                y = box.top
            }
            wm.addView(item.view, layout)
        } else {
            val layout = item.view.layoutParams as LayoutParams
            layout.y = box.top
            wm.updateViewLayout(item.view, layout)
        }
    }

    // Android suppresses background Toasts when notifications are disabled.
    // Show this only on a sustained blank frame. Drop it on the first change.
    fun showBlankHint() {
        if (demo != null || blankHint != null) return
        val hint = TextView(context).apply {
            text = "Savi menerima layar hitam. Halaman ini mungkin dilindungi."
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.rgb(8, 31, 35))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.rgb(120, 236, 195))
            }
        }
        val layout = LayoutParams(min(dp(310), screen().width - dp(20)), WRAP_CONTENT,
            LayoutParams.TYPE_APPLICATION_OVERLAY, LayoutParams.FLAG_NOT_FOCUSABLE or
                LayoutParams.FLAG_NOT_TOUCHABLE or LayoutParams.FLAG_SECURE, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(32)
            title = "Savi blank screen"
            alpha = if (Build.VERSION.SDK_INT >= 31)
                min(0.79f, context.getSystemService(InputManager::class.java).maximumObscuringOpacityForTouch)
            else 0.94f
        }
        runCatching { wm.addView(hint, layout) }.onSuccess {
            blankHint = hint
            hint.postDelayed({ if (blankHint === hint) hideHint() }, 4500)
        }
    }

    private fun hideHint() {
        blankHint?.let { remove(it) }
        blankHint = null
    }

    fun shift(dy: Int?) {
        hideHint()
        if (dy == null) return clear()
        offset += dy * scale
        val delta = offset.roundToInt()
        val items = labels.iterator()
        while (items.hasNext()) {
            val item = items.next()
            val box = item.box.move(delta)
            if (box.top < viewport.top || box.bottom > viewport.bottom ||
                !item.bounds.move(delta).touches(viewport) || avoid?.touches(box) == true) {
                remove(item.view)
                items.remove()
            } else show(item, box, false)
        }
    }

    private fun remove(view: View) {
        if (demo != null) demo.removeView(view)
        else runCatching { wm.removeViewImmediate(view) }
    }

    fun clear() {
        hideHint()
        labels.forEach { remove(it.view) }
        labels.clear()
        offset = 0f
    }
}
