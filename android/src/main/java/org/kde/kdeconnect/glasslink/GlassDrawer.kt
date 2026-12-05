/*
 * SPDX-FileCopyrightText: 2026 Atikul Munna
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.glasslink

import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.color.MaterialColors
import com.google.android.material.navigation.NavigationView
import org.kde.kdeconnect.ui.compose.glass.LiquidGlassDrawable

/**
 * The menu as a compact panel of soft glass that drops down from under the menu button, only as
 * tall as its items.
 *
 * Geometry, so everything lines up: the panel is inset [PANEL_START] from the screen edge and
 * leaves [SHADOW] on its right and bottom for the shadow. Its corners match the home screen's
 * tiles. Inside it, the selected item's highlight, the divider and the content all keep [PAD]
 * from the panel's edges, and the highlight's radius is the panel's less [PAD], so the corners
 * nest.
 */
object GlassDrawer {
    private const val PANEL_START = 10f
    private const val SHADOW = 16f
    private const val PAD = 8f
    private const val CAPSULE_V = 4f       // capsule inset above and below within each 48dp row
    private const val PANEL_RADIUS = 24f   // the same corners as the home screen's tiles
    private const val CAPSULE_RADIUS = PANEL_RADIUS - PAD

    private fun isDark(nav: NavigationView) =
        (nav.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    fun style(nav: NavigationView, drawer: DrawerLayout?) {
        val dark = isDark(nav)
        val dp = nav.resources.displayMetrics.density
        drawer?.setScrimColor(if (dark) 0x8C000000.toInt() else 0x40000000)
        drawer?.drawerElevation = 0f
        nav.elevation = 0f
        // Five items need no header: hide it (it stays inflated for the code that fills it in).
        nav.getHeaderView(0)?.visibility = View.GONE

        val accent = MaterialColors.getColor(nav, androidx.appcompat.R.attr.colorPrimary)
        // Items are laid out inside the panel (the view's padding, set below), so PAD on each side.
        val start = (PAD * dp).toInt()
        val end = (PAD * dp).toInt()
        fun capsule(alpha: Int) = InsetDrawable(
            LiquidGlassDrawable(cornerPx = CAPSULE_RADIUS * dp, dark = dark, tint = ColorUtils.setAlphaComponent(accent, alpha), shadow = false),
            start, (CAPSULE_V * dp).toInt(), end, (CAPSULE_V * dp).toInt(),
        )
        nav.itemBackground = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_checked), capsule(if (dark) 0x3D else 0x33))
            addState(intArrayOf(android.R.attr.state_pressed), capsule(if (dark) 0x1F else 0x1A))
            addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        }

        val panel = LiquidGlassDrawable(
            cornerPx = PANEL_RADIUS * dp,
            dark = dark,
            // Solid, so what's behind never shows through as clutter.
            base = if (dark) 0xFF141418.toInt() else 0xFFFFFFFF.toInt(),
        )
        nav.background = InsetDrawable(panel, (PANEL_START * dp).toInt(), 0, (SHADOW * dp).toInt(), (SHADOW * dp).toInt())
        // A background's insets become the view's padding; set it explicitly so the items sit
        // inside the panel, with PAD (less the capsule's own inset) under the last row.
        nav.setPadding((PANEL_START * dp).toInt(), 0, (SHADOW * dp).toInt(), ((SHADOW + PAD - CAPSULE_V) * dp).toInt())
    }

    /** Drops the panel down from just under the toolbar. */
    fun placeBelowToolbar(nav: NavigationView, statusBarTop: Int) {
        val tv = TypedValue()
        val toolbar = if (nav.context.theme.resolveAttribute(androidx.appcompat.R.attr.actionBarSize, tv, true))
            TypedValue.complexToDimensionPixelSize(tv.data, nav.resources.displayMetrics) else 0
        val lp = nav.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val top = statusBarTop + toolbar
        if (lp.topMargin != top) {
            lp.topMargin = top
            nav.layoutParams = lp
        }
    }
}
