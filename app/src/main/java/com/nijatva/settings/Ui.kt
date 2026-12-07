package com.nijatva.settings

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

/** The component set: every screen is built from these five shapes. */
object Ui {

    fun dp(c: Context, v: Int): Int =
        Math.round(c.resources.displayMetrics.density * v)

    private fun sp(c: Context, v: Int): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v.toFloat(), c.resources.displayMetrics)

    fun rounded(c: Context, fill: Int, radiusDp: Int, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = dp(c, radiusDp).toFloat()
            setColor(fill)
            if (stroke != null) setStroke(dp(c, 1), stroke)
        }

    fun topBar(c: Context, p: Palette, title: String, onBack: (() -> Unit)?): LinearLayout {
        val bar = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(c, 8), dp(c, 8), dp(c, 16), dp(c, 8))
            minimumHeight = dp(c, 64)
        }
        if (onBack != null) {
            bar.addView(iconButton(c, p, "‹", onBack))
        } else {
            bar.addView(View(c).also { it.layoutParams = LinearLayout.LayoutParams(dp(c, 12), 0) })
        }
        bar.addView(TextView(c).apply {
            text = title
            setTextColor(p.text)
            textSize = 22f
            setTypeface(Typeface.DEFAULT, Typeface.NORMAL)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        return bar
    }

    fun iconButton(c: Context, p: Palette, glyph: String, onClick: () -> Unit): TextView =
        TextView(c).apply {
            text = glyph
            setTextColor(p.text)
            textSize = 22f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(c, 44), dp(c, 44))
            background = rounded(c, p.surface, 999)
            setOnClickListener { onClick() }
        }

    fun sectionLabel(c: Context, p: Palette, text: String): TextView =
        TextView(c).apply {
            this.text = text.uppercase()
            setTextColor(p.muted)
            textSize = 10.5f
            letterSpacing = 0.14f
            setPadding(dp(c, 8), dp(c, 18), dp(c, 8), dp(c, 6))
        }

    fun card(c: Context, p: Palette): LinearLayout =
        LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(c, p.surface, 16, p.outline)
            setPadding(0, dp(c, 4), 0, dp(c, 4))
        }

    fun row(
        c: Context,
        p: Palette,
        iconRes: Int?,
        title: String,
        subtitle: String = "",
        value: String = "",
        showChevron: Boolean = true,
        onClick: (() -> Unit)? = null,
    ): LinearLayout {
        val row = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(c, 64)
            setPadding(dp(c, 16), 0, dp(c, 16), 0)
        }
        if (iconRes != null) {
            val tile = LinearLayout(c).apply {
                background = rounded(c, blend(p.surface, p.accent, 0.14f), 11)
                layoutParams = LinearLayout.LayoutParams(dp(c, 34), dp(c, 34))
                gravity = Gravity.CENTER
            }
            tile.addView(android.widget.ImageView(c).apply {
                setImageResource(iconRes)
                layoutParams = LinearLayout.LayoutParams(dp(c, 18), dp(c, 18))
            })
            row.addView(tile)
            row.addView(View(c).also { it.layoutParams = LinearLayout.LayoutParams(dp(c, 14), 0) })
        }
        val texts = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(TextView(c).apply {
            text = title
            setTextColor(p.text)
            textSize = 15f
        })
        if (subtitle.isNotEmpty()) texts.addView(TextView(c).apply {
            text = subtitle
            setTextColor(p.muted)
            textSize = 12.5f
            setPadding(0, dp(c, 2), 0, 0)
        })
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (value.isNotEmpty()) row.addView(TextView(c).apply {
            text = value
            setTextColor(p.muted)
            textSize = 13f
        })
        if (showChevron) row.addView(TextView(c).apply {
            text = "›"
            setTextColor(p.muted)
            textSize = 18f
            setPadding(dp(c, 8), 0, 0, 0)
        })
        if (onClick != null) row.setOnClickListener { onClick() }
        return row
    }

    fun divider(c: Context, p: Palette): View =
        View(c).apply {
            setBackgroundColor(p.outline)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1))
        }

    fun switchRow(c: Context, p: Palette, title: String, subtitle: String, checked: Boolean,
                  onChange: (Boolean) -> Unit): LinearLayout {
        val row = row(c, p, null, title, subtitle, showChevron = false)
        val sw = Switch(c).apply {
            isChecked = checked
            setOnCheckedChangeListener { _, isOn -> onChange(isOn) }
        }
        row.addView(sw)
        return row
    }

    fun chip(c: Context, p: Palette, text: String, selected: Boolean, onClick: () -> Unit): TextView =
        TextView(c).apply {
            this.text = text
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(dp(c, 16), dp(c, 9), dp(c, 16), dp(c, 9))
            setTextColor(if (selected) p.accent else p.muted)
            background = rounded(
                c,
                if (selected) blend(p.surface, p.accent, 0.16f) else p.surface,
                999,
                if (selected) null else p.outline,
            )
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(c, 8) }
        }

    fun searchBar(c: Context, p: Palette, hint: String): EditText =
        EditText(c).apply {
            this.hint = hint
            textSize = 15f
            setSingleLine(true)
            setTextColor(p.text)
            setHintTextColor(p.muted)
            setPadding(dp(c, 18), dp(c, 14), dp(c, 18), dp(c, 14))
            background = rounded(c, p.surface, 999, p.outline)
        }

    fun note(c: Context, p: Palette, text: String): TextView =
        TextView(c).apply {
            this.text = text
            setTextColor(p.muted)
            textSize = 11.5f
            gravity = Gravity.CENTER
            setPadding(dp(c, 24), dp(c, 18), dp(c, 24), dp(c, 8))
        }

    /** Flat tint of accent over surface — the prototype's primary-soft. */
    fun blend(base: Int, over: Int, amount: Float): Int {
        val r = (android.graphics.Color.red(base) * (1 - amount) + android.graphics.Color.red(over) * amount).toInt()
        val g = (android.graphics.Color.green(base) * (1 - amount) + android.graphics.Color.green(over) * amount).toInt()
        val b = (android.graphics.Color.blue(base) * (1 - amount) + android.graphics.Color.blue(over) * amount).toInt()
        return android.graphics.Color.rgb(r, g, b)
    }
}
