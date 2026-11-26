package com.info421.svegliananna

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Ui {
    val BG = Color.parseColor("#0B0F1A")
    val BLUE = Color.parseColor("#2563EB")
    val RED = Color.parseColor("#DC2626")
    val GREY = Color.parseColor("#334155")
    val TEXT = Color.parseColor("#F1F5F9")
    val MUTED = Color.parseColor("#94A3B8")
    val ACCENT = Color.parseColor("#FBBF24")

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    fun column(c: Context): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(BG)
        val p = dp(c, 18)
        setPadding(p, p, p, p)
    }

    fun text(c: Context, s: String, sizeSp: Float, color: Int, bold: Boolean = false): TextView =
        TextView(c).apply {
            text = s
            textSize = sizeSp
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    fun button(c: Context, label: String, sizeSp: Float, bg: Int, onClick: () -> Unit): Button =
        Button(c).apply {
            text = label
            textSize = sizeSp
            setTextColor(Color.WHITE)
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            stateListAnimator = null
            val shape = GradientDrawable().apply {
                setColor(bg)
                cornerRadius = dp(c, 28).toFloat()
            }
            background = RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), shape, null)
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                onClick()
            }
        }

    fun lp(c: Context, heightDp: Int, weight: Float = 0f, topDp: Int = 0): LinearLayout.LayoutParams {
        val h = if (heightDp < 0) LinearLayout.LayoutParams.WRAP_CONTENT else dp(c, heightDp)
        return LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h, weight).apply {
            topMargin = dp(c, topDp)
        }
    }

    fun hhmm(t: Long): String = SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(t))

    fun duration(minutes: Int): String {
        if (minutes < 60) return "$minutes min"
        val h = minutes / 60
        val m = minutes % 60
        return if (m == 0) "$h h" else "$h h $m min"
    }

    fun countdown(ms: Long): String {
        val s = (if (ms < 0) 0L else ms) / 1000
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) String.format(Locale.ITALY, "%d:%02d:%02d", h, m, sec)
        else String.format(Locale.ITALY, "%02d:%02d", m, sec)
    }
}
