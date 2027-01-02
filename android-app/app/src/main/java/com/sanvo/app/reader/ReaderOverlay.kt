package com.sanvo.app.reader

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.*
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager.LayoutParams
import android.widget.*
import com.sanvo.app.R
import kotlin.math.abs
import kotlin.math.roundToInt

internal class ReaderOverlay(
    service: Context,
    private val language: ComicLanguage,
    private val translate: () -> Unit,
    private val stop: () -> Unit,
    private val adjust: (() -> Unit)?,
    private val speak: (String) -> Unit
) : AutoCloseable {
    private val hideMeaning = service.getSharedPreferences("savi", Context.MODE_PRIVATE)
        .getBoolean("hideMeaning", false)
    private val context = if (Build.VERSION.SDK_INT >= 30) {
        val display = service.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        service.createDisplayContext(display).createWindowContext(LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    } else service
    private val wm = context.getSystemService(WindowManager::class.java)
    private val metrics get() = context.resources.displayMetrics
    private val mint = Color.rgb(133, 247, 191)
    private val muted = Color.rgb(180, 201, 201)
    private fun dp(value: Int) = (value * metrics.density).roundToInt()
    private val size = dp(64)
    private var x = metrics.widthPixels - size - dp(12)
    private var y = metrics.heightPixels / 3
    private var current: View? = null
    private var float: ObjectAnimator? = null
    private var panelAtTop = false
    private var mascotVisible = false
    private var blankHint: TextView? = null
    private var auto = false
    private var paused = false
    private var editing = false

    fun setLiveState(isPaused: Boolean) {
        auto = true
        paused = isPaused
        if (mascotVisible) updateMascot(checkNotNull(current))
    }

    fun mascotBounds(): Region? {
        val icon = current ?: return null
        if (!mascotVisible) return null
        val pos = IntArray(2)
        icon.getLocationOnScreen(pos)
        return Region(pos[0], pos[1], pos[0] + size, pos[1] + size).pad(dp(5))
    }

    private fun updateMascot(icon: View) {
        if (!auto) return
        icon.alpha = if (paused) 0.6f else 1f
        val action = if (paused) "Lanjutkan" else "Jeda"
        icon.contentDescription = "Savi. $action terjemahan otomatis. Tekan lama untuk berhenti."
    }

    private fun params(w: Int, h: Int, position: Int) = LayoutParams(w, h,
        LayoutParams.TYPE_APPLICATION_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL or LayoutParams.FLAG_SECURE,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = position }

    private fun attach(view: View, layout: LayoutParams): Boolean {
        hide()
        return try {
            wm.addView(view, layout)
            current = view
            true
        } catch (_: RuntimeException) {
            stop()
            false
        }
    }

    fun hide() {
        editing = false
        hideBlankHint()
        float?.cancel()
        float = null
        current?.let { runCatching { wm.removeViewImmediate(it) } }
        current = null
        mascotVisible = false
    }

    @SuppressLint("ClickableViewAccessibility", "RtlHardcoded")
    fun showMascot() {
        val icon = FrameLayout(context).apply {
            addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_savi)
                setPadding(dp(3), dp(4), dp(3), dp(4))
            }, MATCH_PARENT, MATCH_PARENT)
            contentDescription = "Savi. Terjemahkan dengan Google. Tekan lama untuk menghentikan sesi."
            setOnClickListener { translate() }
            setOnLongClickListener { stop(); true }
        }
        val layout = params(size, size, Gravity.TOP or Gravity.LEFT)
        fun place(left: Int, top: Int) {
            x = left.coerceIn(0, (metrics.widthPixels - size).coerceAtLeast(0))
            y = top.coerceIn(0, (metrics.heightPixels - size - dp(44)).coerceAtLeast(0))
            layout.x = x
            layout.y = y
        }
        place(x, y)
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        var held = false
        val slop = ViewConfiguration.get(context).scaledTouchSlop
        val longPress = Runnable { held = true; icon.performLongClick() }
        icon.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = x
                    startY = y
                    dragging = false
                    held = false
                    v.postDelayed(longPress, ViewConfiguration.getLongPressTimeout().toLong())
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (abs(dx) > slop || abs(dy) > slop) dragging = true
                    if (dragging && !held) {
                        v.removeCallbacks(longPress)
                        place(startX + dx.roundToInt(), startY + dy.roundToInt())
                        runCatching { wm.updateViewLayout(v, layout) }.onFailure { stop() }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.removeCallbacks(longPress)
                    if (event.actionMasked == MotionEvent.ACTION_UP && !dragging && !held) v.performClick()
                }
            }
            true
        }
        updateMascot(icon)
        if (attach(icon, layout)) {
            mascotVisible = true
            if (ValueAnimator.areAnimatorsEnabled()) {
                float = ObjectAnimator.ofFloat(icon, View.TRANSLATION_Y, 0f, -dp(3).toFloat()).apply {
                    duration = 1450
                    repeatCount = ValueAnimator.INFINITE
                    repeatMode = ValueAnimator.REVERSE
                    start()
                }
            }
        }
    }

    // Stay inside the draggable mascot. On a blank capture we have no safe
    // way to locate the original text, and Android may suppress Toasts.
    fun showBlankHint() {
        val icon = current as? FrameLayout ?: return
        if (!mascotVisible || blankHint != null) return
        val hint = label("Layar\nhitam", 13f, mint, true).apply {
            background = shape(Color.rgb(8, 31, 35), 22).apply {
                setStroke(dp(1), Color.rgb(120, 236, 195))
            }
            gravity = Gravity.CENTER
            setAutoSizeTextTypeUniformWithConfiguration(8, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            contentDescription = "Savi menerima layar hitam. Halaman ini mungkin dilindungi."
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        blankHint = hint
        icon.addView(hint, MATCH_PARENT, MATCH_PARENT)
        icon.postDelayed({ if (blankHint === hint) hideBlankHint() }, 4500)
    }

    fun hideBlankHint() {
        val hint = blankHint ?: return
        (hint.parent as? FrameLayout)?.removeView(hint)
        blankHint = null
    }

    private fun label(value: String, sp: Float, tint: Int, bold: Boolean = false) = TextView(context).apply {
        text = value
        textSize = sp
        setTextColor(tint)
        if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        setLineSpacing(dp(2).toFloat(), 1f)
    }

    private fun shape(fill: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
    }

    private fun action(title: String, primary: Boolean = false, click: () -> Unit) = Button(context).apply {
        text = title
        isAllCaps = false
        textSize = 14f
        setTextColor(if (primary) Color.rgb(6, 40, 29) else mint)
        minWidth = dp(48)
        minimumHeight = dp(48)
        background = if (primary) shape(mint, 16) else shape(Color.TRANSPARENT, 16)
        setPadding(dp(6), 0, dp(6), 0)
        setOnClickListener { click() }
    }

    fun busy() = panel("Membaca dialog…", null, false, true)
    fun pausedResults(lines: List<Dialogue>, limited: Boolean) = panel(
        if (lines.isEmpty()) "Dijeda. Atur bingkai agar Savi hanya membaca bagian yang kamu pilih."
        else "Dijeda · ${lines.size} dialog, termasuk yang tidak muat di layar.",
        lines.takeIf { it.isNotEmpty() }, limited, false)

    fun selectArea(width: Int, height: Int, initial: ReadingArea, apply: (ReadingArea) -> Unit) {
        val frame = FrameAdjuster(context, width, height, initial)
        val toolbar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = shape(Color.rgb(10, 34, 35), 18)
            addView(label("Geser tepi bingkai atau pindahkan bagian tengah.", 13f, Color.WHITE).apply {
                gravity = Gravity.CENTER
            })
            addView(LinearLayout(context).apply {
                fun slot() = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
                addView(action("Batal") { apply(initial) }, slot())
                addView(action("Penuh") { frame.reset(ReadingArea.full) }, slot())
                addView(action("Pakai", true) { apply(frame.selection) }, slot())
            })
        }
        val root = FrameLayout(context).apply {
            addView(frame, MATCH_PARENT, MATCH_PARENT)
            val gravity = if (initial.top + initial.bottom > 1f) Gravity.TOP else Gravity.BOTTOM
            addView(toolbar, FrameLayout.LayoutParams(minOf(metrics.widthPixels - dp(24), dp(390)),
                WRAP_CONTENT, gravity or Gravity.CENTER_HORIZONTAL).apply {
                topMargin = dp(36)
                bottomMargin = dp(36)
            })
            toolbar.setOnClickListener {
                val lp = toolbar.layoutParams as FrameLayout.LayoutParams
                lp.gravity = Gravity.CENTER_HORIZONTAL or
                    (if (lp.gravity and Gravity.VERTICAL_GRAVITY_MASK == Gravity.TOP) Gravity.BOTTOM else Gravity.TOP)
                toolbar.layoutParams = lp
            }
        }
        val layout = params(MATCH_PARENT, MATCH_PARENT, Gravity.TOP or Gravity.START).apply {
            flags = flags or LayoutParams.FLAG_LAYOUT_IN_SCREEN
            if (Build.VERSION.SDK_INT >= 30) setFitInsetsTypes(0)
            if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        editing = attach(root, layout)
    }
    fun message(text: String) = panel(text, null, false, false)
    fun showResults(lines: List<Dialogue>, limited: Boolean) = panel(null, lines, limited, false)

    private fun panel(info: String?, lines: List<Dialogue>?, limited: Boolean, busy: Boolean) {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(12))
            background = shape(Color.rgb(13, 27, 31), 24).apply {
                setStroke(dp(1), Color.rgb(55, 92, 86))
            }
            elevation = dp(8).toFloat()
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        fun weight() = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        val header = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply { setImageResource(R.drawable.ic_savi) }, dp(38), dp(38))
            addView(label(language.route, 15f, mint, true).apply {
                setPadding(dp(10), 0, 0, 0)
            }, weight())
            if (!busy) addView(action(if (auto) "Lanjut" else "Tutup") {
                if (auto) translate() else showMascot()
            })
        }
        box.addView(header)
        if (info != null) {
            box.addView(label(info, 15f, Color.WHITE).apply { setPadding(0, dp(6), 0, dp(8)) })
        }
        if (lines != null) {
            val text = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                lines.forEachIndexed { index, line ->
                    addView(DialogueCard(context, line, "Dialog ${index + 1}", hideMeaning, speak) {
                        if (box === current) placePanel(box)
                    })
                    addView(View(context).apply { setBackgroundColor(Color.rgb(41, 63, 65)) }, MATCH_PARENT, dp(1))
                }
                if (limited) addView(label("Menampilkan ${MAX_BLOCKS} bagian pertama. Perbesar komik untuk membaca sisanya.", 14f, muted))
            }
            box.addView(ScrollView(context).apply { addView(text) },
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1f))
            box.addView(ImageView(context).apply {
                setImageResource(R.drawable.google_translate)
                contentDescription = "Powered by Google Translate"
                scaleType = ImageView.ScaleType.FIT_START
                setPadding(0, dp(8), 0, dp(8))
            }, MATCH_PARENT, dp(32))
        }
        val footer = LinearLayout(context).apply {
            addView(action("Hentikan") { stop() }, weight())
            if (!busy) {
                addView(action(if (panelAtTop) "Ke bawah" else "Ke atas") {
                    panelAtTop = !panelAtTop
                    placePanel(box)
                }, weight())
                if (adjust != null) addView(action("Atur area", true, adjust), weight())
            }
        }
        box.addView(footer)
        if (!auto && !busy) box.addView(action("Baca lagi", true) { translate() }, MATCH_PARENT, WRAP_CONTENT)
        placePanel(box)
    }

    private fun placePanel(box: View) {
        val width = minOf(metrics.widthPixels - dp(20), dp(460))
        val maxHeight = minOf((metrics.heightPixels * 0.70f).roundToInt(), dp(520))
        box.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST))
        val gravity = Gravity.CENTER_HORIZONTAL or (if (panelAtTop) Gravity.TOP else Gravity.BOTTOM)
        val layout = params(width, box.measuredHeight, gravity).apply { y = dp(10) }
        if (box === current) {
            runCatching { wm.updateViewLayout(box, layout) }.onFailure { stop() }
        } else attach(box, layout)
    }

    fun onRotate() {
        if (editing) adjust?.invoke() else if (mascotVisible) showMascot() else current?.let { placePanel(it) }
    }

    override fun close() = hide()
}
