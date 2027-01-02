package com.sanvo.app.reader

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

/** Shared by the floating reader and the in-app, permission-free practice example. */
internal class DialogueCard(
    context: Context,
    line: Dialogue,
    heading: String,
    hideMeaning: Boolean,
    speak: (String) -> Unit,
    onResize: () -> Unit = {}
) : LinearLayout(context) {
    private val mint = Color.rgb(131, 243, 189)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    private fun label(value: String, sp: Float, tint: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = sp
            setTextColor(tint)
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(0, 0, 0, dp(4))
        }

    private fun control(title: String) = Button(context).apply {
        text = title
        isAllCaps = false
        textSize = 14f
        setTextColor(mint)
        minWidth = 0
        minimumHeight = dp(48)
        setPadding(dp(4), 0, dp(4), 0)
        background = GradientDrawable().apply {
            setColor(Color.rgb(26, 58, 53))
            cornerRadius = dp(14).toFloat()
        }
    }

    init {
        orientation = VERTICAL
        setPadding(0, dp(10), 0, dp(12))
        addView(label(heading, 13f, mint, true))
        line.original?.takeUnless { it == line.indonesian }?.let { addView(label(it, 15f, Color.rgb(186, 205, 205))) }
        addView(label(line.english, 20f, Color.WHITE, true))
        val meaning = label(line.indonesian, 16f, Color.rgb(215, 230, 226)).apply {
            visibility = if (hideMeaning) View.GONE else View.VISIBLE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        addView(meaning)
        val play = control("Dengarkan").apply {
            contentDescription = "Dengarkan bahasa Inggris. ${line.english}"
            setOnClickListener { speak(line.english) }
        }
        val toggle = control(if (hideMeaning) "Lihat arti" else "Tutup arti").apply {
            setOnClickListener {
                val reveal = meaning.visibility != View.VISIBLE
                meaning.visibility = if (reveal) View.VISIBLE else View.GONE
                text = if (reveal) "Tutup arti" else "Lihat arti"
                onResize()
            }
        }
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, 0)
            addView(play, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
            addView(toggle, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        })
    }
}
