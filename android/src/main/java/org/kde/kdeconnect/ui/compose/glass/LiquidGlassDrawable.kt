/*
 * SPDX-FileCopyrightText: 2026 Atikul Munna
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.glass

import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.AttributeSet
import org.kde.kdeconnect_tp.R
import org.xmlpull.v1.XmlPullParser

/**
 * The same Liquid Glass drop as [liquidGlass], for classic views: the side drawer, its selected
 * item and popup menus. [base] is an ARGB fill under the glass for panels that sit over other
 * content and need a calmer body to stay readable; [shadow] false leaves the soft shadow out.
 *
 * Usable from XML on Android 13+ (see drawable-v33/glasslink_glass_menu.xml).
 */
class LiquidGlassDrawable(
    private var cornerPx: Float = 0f,
    private var dark: Boolean = true,
    private var base: Int = Color.TRANSPARENT,
    private var tint: Int = Color.TRANSPARENT,
    private var shadow: Boolean = true,
    private var paddingPx: Int = 0,
) : Drawable() {

    /** Needed for inflating from XML. */
    constructor() : this(0f)

    private val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rect = RectF()

    override fun inflate(r: Resources, parser: XmlPullParser, attrs: AttributeSet, theme: Resources.Theme?) {
        super.inflate(r, parser, attrs, theme)
        val a = theme?.obtainStyledAttributes(attrs, R.styleable.LiquidGlassDrawable, 0, 0)
            ?: r.obtainAttributes(attrs, R.styleable.LiquidGlassDrawable)
        try {
            cornerPx = a.getDimension(R.styleable.LiquidGlassDrawable_glassCorner, cornerPx)
            base = a.getColor(R.styleable.LiquidGlassDrawable_glassBase, base)
            shadow = a.getBoolean(R.styleable.LiquidGlassDrawable_glassShadow, shadow)
            paddingPx = a.getDimensionPixelSize(R.styleable.LiquidGlassDrawable_glassPadding, paddingPx)
        } finally {
            a.recycle()
        }
        dark = (r.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        rect.set(b)
        val radius = minOf(cornerPx, b.width() / 2f, b.height() / 2f)
        val density = Resources.getSystem().displayMetrics.density
        if (Color.alpha(base) > 0) {
            basePaint.color = base
            canvas.drawRoundRect(rect, radius, radius, basePaint)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val shader = LiquidGlass.Drop.shader
            val pad = LiquidGlass.configure(shader, b.width().toFloat(), b.height().toFloat(), radius, density,
                dark, isPressed(), tint, shadow)
            shaderPaint.shader = shader
            canvas.save()
            canvas.translate(b.left.toFloat(), b.top.toFloat())
            canvas.drawRect(-pad, -pad, b.width() + pad, b.height() + pad, shaderPaint)
            canvas.restore()
        } else {
            if (Color.alpha(tint) > 0) {
                basePaint.color = tint
                canvas.drawRoundRect(rect, radius, radius, basePaint)
            }
            rimPaint.strokeWidth = density
            rimPaint.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                intArrayOf(Color.argb(if (dark) 60 else 255, 255, 255, 255), Color.argb(if (dark) 10 else 100, 255, 255, 255)),
                null, Shader.TileMode.CLAMP)
            rect.inset(density / 2, density / 2)
            canvas.drawRoundRect(rect, radius, radius, rimPaint)
        }
    }

    private fun isPressed() = state.contains(android.R.attr.state_pressed)

    override fun isStateful() = true

    override fun onStateChange(state: IntArray): Boolean {
        invalidateSelf()
        return true
    }

    override fun getOutline(outline: Outline) {
        val b = bounds
        outline.setRoundRect(b, minOf(cornerPx, b.width() / 2f, b.height() / 2f))
    }

    override fun getPadding(padding: Rect): Boolean {
        padding.set(0, paddingPx, 0, paddingPx)
        return paddingPx > 0
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    // NavigationView gives each item its own copy of the item background through this.
    override fun getConstantState(): ConstantState = State(cornerPx, dark, base, tint, shadow, paddingPx)

    private class State(
        val cornerPx: Float, val dark: Boolean, val base: Int, val tint: Int, val shadow: Boolean, val paddingPx: Int,
    ) : ConstantState() {
        override fun newDrawable() = LiquidGlassDrawable(cornerPx, dark, base, tint, shadow, paddingPx)
        override fun getChangingConfigurations() = 0
    }
}
