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
import androidx.core.graphics.ColorUtils
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.color.MaterialColors
import com.google.android.material.navigation.NavigationView
import org.kde.kdeconnect.ui.compose.glass.LiquidGlassDrawable

/**
 * The menu as a compact panel of soft glass: only as tall as its few items, floating at the
 * top-left under the menu button, rounded all round, with the selected item on a soft accent
 * capsule.
 */
object GlassDrawer {
    private fun isDark(nav: NavigationView) =
        (nav.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    fun style(nav: NavigationView, drawer: DrawerLayout?) {
        val dark = isDark(nav)
        val dp = nav.resources.displayMetrics.density
        drawer?.setScrimColor(if (dark) 0x8C000000.toInt() else 0x40000000)
        drawer?.drawerElevation = 0f
        nav.elevation = 0f
        val accent = MaterialColors.getColor(nav, androidx.appcompat.R.attr.colorPrimary)
        fun itemDrop(alpha: Int) = InsetDrawable(
            LiquidGlassDrawable(cornerPx = 100 * dp, dark = dark, tint = ColorUtils.setAlphaComponent(accent, alpha), shadow = false),
            (20 * dp).toInt(), (2 * dp).toInt(), (32 * dp).toInt(), (2 * dp).toInt(),
        )
        nav.itemBackground = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_checked), itemDrop(if (dark) 0x3D else 0x33))
            addState(intArrayOf(android.R.attr.state_pressed), itemDrop(if (dark) 0x1F else 0x1A))
            addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        }
        applyInsets(nav, top = 0, bottom = 0)
    }

    /** Keeps the panel below the status bar. [bottom] is unused: the panel never reaches it. */
    @Suppress("UNUSED_PARAMETER")
    fun applyInsets(nav: NavigationView, top: Int, bottom: Int) {
        val dark = isDark(nav)
        val dp = nav.resources.displayMetrics.density
        val panel = LiquidGlassDrawable(
            cornerPx = 34 * dp,
            dark = dark,
            base = if (dark) 0xF0121216.toInt() else 0xF2FFFFFF.toInt(),
        )
        nav.background = InsetDrawable(panel, (10 * dp).toInt(), top + (8 * dp).toInt(), (18 * dp).toInt(), (22 * dp).toInt())
        // Room inside the panel's bottom edge after the last item (the space below it holds the shadow).
        nav.getChildAt(0)?.let { it.setPadding(it.paddingLeft, it.paddingTop, it.paddingRight, (30 * dp).toInt()) }
    }
}
