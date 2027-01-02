package com.sanvo.app.reader

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.roundToInt

/** A temporary touchable layer. After applying it the reader becomes pass-through again. */
internal class FrameAdjuster(
    context: Context, private val imageWidth: Int, private val imageHeight: Int,
    initial: ReadingArea
) : View(context) {
    var selection = initial
        private set
    private val dp = resources.displayMetrics.density
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private lateinit var app: Region
    private lateinit var box: Region
    private lateinit var start: Region
    private var downX = 0
    private var downY = 0
    private var sideX = 0
    private var sideY = 0

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        if (w < 1 || h < 1) return
        app = sharedFrame(w, h, imageWidth, imageHeight)
        reset(selection)
    }

    fun reset(next: ReadingArea) {
        selection = next
        if (!::app.isInitialized) return
        box = next.pixels(app.width, app.height).translate(app.left, app.top)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (!::box.isInitialized) return
        val x1 = box.left.toFloat()
        val x2 = box.right.toFloat()
        val y1 = box.top.toFloat()
        val y2 = box.bottom.toFloat()
        ink.style = Paint.Style.FILL
        ink.color = 0xA6051014.toInt()
        canvas.drawRect(0f, 0f, width.toFloat(), y1, ink)
        canvas.drawRect(0f, y2, width.toFloat(), height.toFloat(), ink)
        canvas.drawRect(0f, y1, x1, y2, ink)
        canvas.drawRect(x2, y1, width.toFloat(), y2, ink)
        ink.style = Paint.Style.STROKE
        ink.strokeWidth = 2 * dp
        ink.color = 0xFF68FFC1.toInt()
        canvas.drawRect(x1, y1, x2, y2, ink)
        ink.style = Paint.Style.FILL
        for (x in listOf(x1, x2, (x1 + x2) / 2)) for (y in listOf(y1, y2, (y1 + y2) / 2)) {
            if ((x == x1 || x == x2) || y == y1 || y == y2) {
                ink.color = 0xFF082520.toInt()
                canvas.drawCircle(x, y, 9 * dp, ink)
                ink.color = 0xFF68FFC1.toInt()
                canvas.drawCircle(x, y, 6 * dp, ink)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x.roundToInt()
        val y = event.y.roundToInt()
        fun edge(p: Int, a: Int, b: Int): Int = when {
            abs(p - a) < 28 * dp -> -1
            abs(p - b) < 28 * dp -> 1
            else -> 0
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = x
                downY = y
                start = box
                sideX = edge(x, box.left, box.right)
                sideY = edge(y, box.top, box.bottom)
            }
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                if (!::start.isInitialized) return true
                box = start.adjust(app, sideX, sideY, x - downX, y - downY, (64 * dp).roundToInt())
                selection = ReadingArea.from(box, app)
                invalidate()
            }
        }
        return true
    }
}
