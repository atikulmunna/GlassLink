/*
 * SPDX-FileCopyrightText: 2026 Atikul Munna
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * GlassLink's Liquid Glass, kept soft: a pane with a gentle tone, a hairline edge that catches the
 * light along the top, and a soft shadow underneath.
 *
 * Android 13+ shades it per pixel on the GPU (a runtime shader over the shape's distance field);
 * older phones get a drawn approximation. It's all static: nothing redraws while idle.
 */
object LiquidGlass {
    /** Whether the current theme is dark (the glass is tuned separately for each). */
    @Composable
    @ReadOnlyComposable
    fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

    /** Bright along the top-left, fading through the sides, a little light again at the bottom. */
    fun rim(dark: Boolean): Brush = Brush.linearGradient(
        if (dark) listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.10f))
        else listOf(Color.White, Color.White.copy(alpha = 0.4f), Color.Black.copy(alpha = 0.10f))
    )

    // A soft pane: a gentle top-to-bottom tone, a hairline edge that's lighter along the top, a
    // faint sheen just inside the top edge, and a soft shadow outside. Drawn from the shape's
    // signed distance field, so every edge is crisp and anti-aliased. The look comes in as
    // uniforms, tuned separately for light and dark.
    internal const val DROP_SHADER = """
        uniform float2 size;
        uniform float radius;
        uniform float pressed;
        uniform float shadowY;
        uniform float shadowBlur;
        uniform float shadowK;
        uniform float bodyTop;
        uniform float bodyBottom;
        uniform float pressK;
        uniform float rimHigh;
        uniform float rimLow;
        uniform float edgeW;
        uniform float sheenK;
        uniform float sheenW;
        uniform float shadeK;
        uniform half4 tint;

        float sdRoundRect(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r);
            return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        }

        half4 main(float2 fc) {
            float2 b = size * 0.5;
            float2 p = fc - b;
            float r = min(radius, min(b.x, b.y));
            float d = sdRoundRect(p, b, r);
            float coverage = clamp(0.5 - d, 0.0, 1.0);

            // The soft shadow, outside the pane only.
            float ds = sdRoundRect(p - float2(0.0, shadowY), b, r);
            float s = 1.0 - smoothstep(-shadowBlur * 0.25, shadowBlur, ds);
            float shadowA = s * s * shadowK * (1.0 - coverage);
            if (coverage <= 0.0) return half4(0.0, 0.0, 0.0, shadowA);

            float e = 0.75;
            float2 g = float2(sdRoundRect(p + float2(e, 0.0), b, r) - sdRoundRect(p - float2(e, 0.0), b, r),
                              sdRoundRect(p + float2(0.0, e), b, r) - sdRoundRect(p - float2(0.0, e), b, r));
            float2 n = g / max(length(g), 0.0001);
            float up = clamp(-n.y, 0.0, 1.0);
            float down = clamp(n.y, 0.0, 1.0);
            float inside = -d;
            float hair = 1.0 - smoothstep(0.0, edgeW, inside);
            float sheen = (1.0 - smoothstep(0.0, sheenW, inside)) * up;

            float t = clamp(fc.y / size.y, 0.0, 1.0);
            float white = clamp(mix(bodyTop, bodyBottom, t) + pressed * pressK
                        + hair * mix(rimLow, rimHigh, up) + sheen * sheenK, 0.0, 1.0);
            float black = hair * down * shadeK;

            half4 c = half4(half3(white), white + black * (1.0 - white));
            c = half4(tint.rgb * tint.a, tint.a) + c * (1.0 - tint.a);
            c *= coverage;
            return c + half4(0.0, 0.0, 0.0, shadowA) * (1.0 - c.a);
        }
    """

    /** How the glass looks in one theme. */
    internal class Look(
        val bodyTop: Float, val bodyBottom: Float, val pressK: Float, val rimHigh: Float, val rimLow: Float,
        val edgeWDp: Float, val sheenK: Float, val sheenWDp: Float, val shadeK: Float,
        val shadowK: Float, val shadowYDp: Float, val shadowBlurDp: Float,
    )

    internal val LIGHT = Look(bodyTop = 0.60f, bodyBottom = 0.44f, pressK = -0.10f, rimHigh = 0.95f, rimLow = 0.35f,
        edgeWDp = 1.2f, sheenK = 0.16f, sheenWDp = 14f, shadeK = 0.06f, shadowK = 0.07f, shadowYDp = 8f, shadowBlurDp = 24f)
    internal val DARK = Look(bodyTop = 0.065f, bodyBottom = 0.04f, pressK = 0.05f, rimHigh = 0.13f, rimLow = 0.04f,
        edgeWDp = 1.2f, sheenK = 0.03f, sheenWDp = 14f, shadeK = 0f, shadowK = 0.42f, shadowYDp = 6f, shadowBlurDp = 22f)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    internal fun configure(
        shader: RuntimeShader, width: Float, height: Float, radiusPx: Float, density: Float,
        dark: Boolean, pressed: Boolean, tint: Int, shadow: Boolean = true,
    ): Float {
        val look = if (dark) DARK else LIGHT
        val shadowY = if (shadow) look.shadowYDp * density else 0f
        val blur = if (shadow) look.shadowBlurDp * density else 0.001f
        shader.setFloatUniform("size", width, height)
        shader.setFloatUniform("radius", radiusPx)
        shader.setFloatUniform("pressed", if (pressed) 1f else 0f)
        shader.setFloatUniform("shadowY", shadowY)
        shader.setFloatUniform("shadowBlur", blur)
        shader.setFloatUniform("shadowK", if (shadow) look.shadowK else 0f)
        shader.setFloatUniform("bodyTop", look.bodyTop)
        shader.setFloatUniform("bodyBottom", look.bodyBottom)
        shader.setFloatUniform("pressK", look.pressK)
        shader.setFloatUniform("rimHigh", look.rimHigh)
        shader.setFloatUniform("rimLow", look.rimLow)
        shader.setFloatUniform("edgeW", look.edgeWDp * density)
        shader.setFloatUniform("sheenK", look.sheenK)
        shader.setFloatUniform("sheenW", look.sheenWDp * density)
        shader.setFloatUniform("shadeK", look.shadeK)
        shader.setFloatUniform("tint", android.graphics.Color.red(tint) / 255f, android.graphics.Color.green(tint) / 255f,
            android.graphics.Color.blue(tint) / 255f, android.graphics.Color.alpha(tint) / 255f)
        return if (shadow) shadowY + blur else 0f
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    internal object Drop {
        // One instance shared by every pane: each draw sets its uniforms and is recorded at once.
        val shader by lazy { RuntimeShader(DROP_SHADER) }
    }

    internal fun DrawScope.drawDrop(corner: Dp, dark: Boolean, pressed: Boolean, tint: Color) {
        val radius = corner.toPx()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val shader = Drop.shader
            val argb = if (tint.isSpecified) tint.toArgb() else 0
            val pad = configure(shader, size.width, size.height, radius, density, dark, pressed, argb)
            drawRect(ShaderBrush(shader), topLeft = Offset(-pad, -pad), size = Size(size.width + 2 * pad, size.height + 2 * pad))
        } else {
            // Older phones: a soft body, a light-catching rim and a gentle sheen at the top.
            val r = CornerRadius(minOf(radius, size.minDimension / 2))
            val look = if (dark) DARK else LIGHT
            drawRoundRect(Color.Black.copy(alpha = look.shadowK * 0.5f), topLeft = Offset(0f, look.shadowYDp * density / 2), size = size, cornerRadius = r)
            drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = look.bodyTop), Color.White.copy(alpha = look.bodyBottom))), cornerRadius = r)
            if (tint.isSpecified) drawRoundRect(tint, cornerRadius = r)
            drawRoundRect(Brush.verticalGradient(0f to Color.White.copy(alpha = if (dark) 0.05f else 0.3f), 0.35f to Color.Transparent), cornerRadius = r)
            drawRoundRect(rim(dark), cornerRadius = r, style = Stroke(1.dp.toPx()))
        }
    }
}

/**
 * Draws a drop of Liquid Glass behind this element; [corner] is its corner radius (a large value
 * makes a circle or a capsule). Nothing is clipped, so the shadow can fall outside it.
 */
fun Modifier.liquidGlass(
    corner: Dp,
    dark: Boolean,
    pressed: Boolean = false,
    tint: Color = Color.Unspecified,
): Modifier = drawBehind { with(LiquidGlass) { drawDrop(corner, dark, pressed, tint) } }

/** A drop of Liquid Glass holding [content]. */
@Composable
fun GlassPanel(
    corner: Dp,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.liquidGlass(corner, LiquidGlass.isDark(), tint = tint), content = content)
}
