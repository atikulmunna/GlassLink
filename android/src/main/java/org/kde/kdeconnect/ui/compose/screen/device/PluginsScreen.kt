/*
 * SPDX-FileCopyrightText: 2024 KDE Connect contributors
 * SPDX-FileCopyrightText: 2026 GlassLink contributors
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.device

import androidx.compose.animation.core.Spring
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ripple
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import org.kde.kdeconnect.ui.compose.glass.liquidGlass
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.kde.kdeconnect.DeviceType
import org.kde.kdeconnect.extensions.safeDrawingBottomPadding
import org.kde.kdeconnect.plugins.Plugin
import org.kde.kdeconnect.plugins.clipboard.ClipboardPlugin
import org.kde.kdeconnect.plugins.mpris.MprisPlugin
import org.kde.kdeconnect.plugins.ping.PingPlugin
import org.kde.kdeconnect.plugins.presenter.PresenterPlugin
import org.kde.kdeconnect.plugins.runcommand.RunCommandPlugin
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.components.KdeThemePreviews
import org.kde.kdeconnect_tp.R

@Composable
fun PluginsScreen(
    pluginsWithButtons: List<Plugin.PluginUiButton>,
    pluginsNeedPermissions: List<Plugin>,
    pluginsNeedOptionalPermissions: List<Plugin>,
    onButtonClick: (Plugin.PluginUiButton) -> Unit,
    actionNeedPermissions: (plugin: Plugin) -> Unit,
    actionNeedOptionalPermissions: (plugin: Plugin) -> Unit,
    deviceName: String = "",
    deviceType: DeviceType = DeviceType.LAPTOP,
) {
    PluginsScreenContent(
        pluginsWithButtons = pluginsWithButtons,
        pluginsNeedPermissions = pluginsNeedPermissions,
        pluginsNeedOptionalPermissions = pluginsNeedOptionalPermissions,
        onButtonClick = onButtonClick,
        actionNeedPermissions = actionNeedPermissions,
        actionNeedOptionalPermissions = actionNeedOptionalPermissions,
        deviceName = deviceName,
        deviceType = deviceType,
    )
}

@Composable
private fun PluginsScreenContent(
    pluginsWithButtons: List<Plugin.PluginUiButton>,
    pluginsNeedPermissions: List<Plugin>,
    pluginsNeedOptionalPermissions: List<Plugin>,
    onButtonClick: (Plugin.PluginUiButton) -> Unit,
    actionNeedPermissions: (plugin: Plugin) -> Unit,
    actionNeedOptionalPermissions: (plugin: Plugin) -> Unit,
    deviceName: String = "",
    deviceType: DeviceType = DeviceType.LAPTOP,
) {
    val bottomPadding = safeDrawingBottomPadding().calculateBottomPadding()
    val scheme = MaterialTheme.colorScheme
    // Transparent: the Liquid Glass backdrop (the window background) shows behind the glass.
    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
        // The actions sit at the bottom, within reach of a thumb; the Mac floats centred in the
        // space above them. When there's more than fits, the page simply scrolls.
        androidx.compose.foundation.layout.BoxWithConstraints {
            val viewport = maxHeight
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(state = rememberScrollState())
                    .heightIn(min = viewport)
                    .padding(top = 8.dp, bottom = bottomPadding + 16.dp)
            ) {
                Spacer(Modifier.height(0.dp))
                if (deviceName.isNotEmpty()) {
                    GlassLinkHero(
                        deviceName = deviceName,
                        deviceType = deviceType,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                Column {
                val numColumns = LocalResources.current.getInteger(R.integer.plugins_columns)
                PluginButtons(
                    buttons = pluginsWithButtons,
                    numColumns = numColumns,
                    onButtonClick = onButtonClick
                )
                if (pluginsNeedPermissions.isNotEmpty()) {
                    Spacer(modifier = Modifier.padding(vertical = 8.dp))
                    PluginsWithoutPermissions(
                        title = stringResource(id = R.string.glasslink_finish_setup),
                        plugins = pluginsNeedPermissions,
                        subtitle = stringResource(R.string.glasslink_needs_permission),
                        action = actionNeedPermissions,
                    )
                }
                if (pluginsNeedOptionalPermissions.isNotEmpty()) {
                    Spacer(modifier = Modifier.padding(vertical = 8.dp))
                    PluginsWithoutPermissions(
                        title = stringResource(id = R.string.glasslink_optional_extras),
                        plugins = pluginsNeedOptionalPermissions,
                        subtitle = stringResource(R.string.glasslink_optional_permission),
                        action = actionNeedOptionalPermissions
                    )
                }
                }
            }
        }
    }
}

/**
 * The actions as a bento of soft glass tiles: the two big ones (send files, mirror) as large tiles
 * with a line saying what they do, the clipboard pair as one split capsule, the rest as small
 * tiles three to a row.
 */
@Composable
private fun PluginButtons(
    buttons: List<Plugin.PluginUiButton>,
    numColumns: Int,
    onButtonClick: (Plugin.PluginUiButton) -> Unit
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val featured = buttons.filter { it.iconRes == R.drawable.glasslink_sym_share || it.iconRes == R.drawable.glasslink_sym_mirror }
    val getClip = buttons.find { it.iconRes == R.drawable.glasslink_sym_mac_clipboard }
    val sendClip = buttons.find { it.iconRes == R.drawable.glasslink_sym_send_clipboard }
    val clipboard = if (getClip != null && sendClip != null) listOf(getClip, sendClip) else emptyList()
    val rest = buttons.filter { it !in featured && it !in clipboard }
    val smallPerRow = maxOf(3, numColumns - 1)
    var index = 0
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        featured.chunked(2).forEach { row ->
            // Equal heights, whatever each hint's length.
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                row.forEach { button ->
                    val hint = when (button.iconRes) {
                        R.drawable.glasslink_sym_share -> stringResource(R.string.glasslink_send_files_hint)
                        R.drawable.glasslink_sym_mirror -> stringResource(R.string.glasslink_mirror_hint)
                        else -> null
                    }
                    LargeTile(button, hint, index++, appeared, Modifier.weight(1f).fillMaxHeight()) { onButtonClick(button) }
                }
            }
        }
        if (clipboard.isNotEmpty()) {
            ClipboardCapsule(clipboard[0], clipboard[1], index, appeared, onButtonClick)
            index += 2
        }
        rest.chunked(smallPerRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { button ->
                    SmallTile(button, index++, appeared, Modifier.weight(1f)) { onButtonClick(button) }
                }
            }
        }
    }
}

/** Staggered entrance: each tile arrives a beat after the previous one, and all end fully visible. */
private fun Modifier.entrance(enter: Float, index: Int): Modifier = graphicsLayer {
    val delayed = ((enter * (1f + index * 0.12f)) - index * 0.12f).coerceIn(0f, 1f)
    alpha = delayed
    scaleX = 0.92f + 0.08f * delayed
    scaleY = 0.92f + 0.08f * delayed
    translationY = (1f - delayed) * 16.dp.toPx()
}

/**
 * Tap feedback that always shows, however quick the tap. Inside a scrolling page Android holds
 * back the "pressed" state for a moment, so a quick tap never showed one: each tap now plays a
 * press-in and a springy bounce back, and the icon pops.
 */
private class TapFeedback {
    val bounce = Animatable(1f)
    val pop = Animatable(1f)

    fun play(scope: kotlinx.coroutines.CoroutineScope, then: () -> Unit) {
        scope.launch {
            bounce.animateTo(0.94f, androidx.compose.animation.core.tween(90))
            bounce.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        }
        scope.launch {
            pop.animateTo(1.2f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessHigh))
            pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
        }
        // Let the bounce start before the action opens another screen over it.
        scope.launch {
            kotlinx.coroutines.delay(110)
            then()
        }
    }
}

/** A pressable soft-glass tile with a ripple, a press-in while held, and [TapFeedback]. */
@Composable
private fun GlassTile(
    corner: androidx.compose.ui.unit.Dp,
    index: Int,
    appeared: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.BoxScope.(tap: TapFeedback) -> Unit,
) {
    val dark = org.kde.kdeconnect.ui.compose.glass.LiquidGlass.isDark()
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hold by animateFloatAsState(if (pressed) 0.965f else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "hold")
    val enter by animateFloatAsState(if (appeared) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow), label = "enter")
    val tap = remember { TapFeedback() }
    val scope = rememberCoroutineScope()
    Box(
        modifier = modifier
            .entrance(enter, index)
            .graphicsLayer {
                val s = hold * tap.bounce.value
                scaleX = s
                scaleY = s
            }
            .liquidGlass(corner, dark, pressed)
            .clip(RoundedCornerShape(corner))
            .clickable(interactionSource = interaction, indication = ripple(color = if (dark) Color.White else scheme.primary)) {
                tap.play(scope, onClick)
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
            },
        content = { content(tap) },
    )
}

/** The action's icon on a soft accent circle; it pops when tapped. */
@Composable
private fun IconBadge(iconRes: Int, size: androidx.compose.ui.unit.Dp, iconSize: androidx.compose.ui.unit.Dp, tap: TapFeedback) {
    val scheme = MaterialTheme.colorScheme
    val dark = org.kde.kdeconnect.ui.compose.glass.LiquidGlass.isDark()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .background(scheme.primary.copy(alpha = if (dark) 0.16f else 0.12f), CircleShape),
    ) {
        Icon(
            painterResource(id = iconRes), contentDescription = null, tint = scheme.primary,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = tap.pop.value
                    scaleY = tap.pop.value
                },
        )
    }
}

@Composable
private fun LargeTile(button: Plugin.PluginUiButton, hint: String?, index: Int, appeared: Boolean, modifier: Modifier, onClick: () -> Unit) {
    GlassTile(corner = TILE_CORNER, index = index, appeared = appeared, label = button.name, onClick = onClick, modifier = modifier) { tap ->
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            IconBadge(button.iconRes, 42.dp, 22.dp, tap)
            Spacer(Modifier.height(14.dp))
            Text(
                text = button.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (hint != null) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SmallTile(button: Plugin.PluginUiButton, index: Int, appeared: Boolean, modifier: Modifier, onClick: () -> Unit) {
    GlassTile(corner = TILE_CORNER, index = index, appeared = appeared, label = button.name, onClick = onClick, modifier = modifier) { tap ->
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBadge(button.iconRes, 40.dp, 20.dp, tap)
            Spacer(Modifier.height(10.dp))
            Text(
                text = button.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** One corner radius for every tile, so the grid's edges line up. */
private val TILE_CORNER = 24.dp

/** The clipboard pair as one tile split down the middle: copy from the Mac, copy to it. */
@Composable
private fun ClipboardCapsule(
    get: Plugin.PluginUiButton,
    send: Plugin.PluginUiButton,
    index: Int,
    appeared: Boolean,
    onButtonClick: (Plugin.PluginUiButton) -> Unit,
) {
    val dark = org.kde.kdeconnect.ui.compose.glass.LiquidGlass.isDark()
    val enter by animateFloatAsState(if (appeared) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow), label = "enter")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .entrance(enter, index)
            .liquidGlass(TILE_CORNER, dark),
    ) {
        CapsuleHalf(get, stringResource(R.string.glasslink_copy_from_mac), Modifier.weight(1f)) { onButtonClick(get) }
        Box(
            Modifier
                .width(1.dp)
                .height(28.dp)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
        )
        CapsuleHalf(send, stringResource(R.string.glasslink_copy_to_mac), Modifier.weight(1f)) { onButtonClick(send) }
    }
}

@Composable
private fun CapsuleHalf(button: Plugin.PluginUiButton, label: String, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = org.kde.kdeconnect.ui.compose.glass.LiquidGlass.isDark()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hold by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "hold")
    val tap = remember { TapFeedback() }
    val scope = rememberCoroutineScope()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(RoundedCornerShape(TILE_CORNER - 4.dp))
            .clickable(interactionSource = interaction, indication = ripple(color = if (dark) Color.White else scheme.primary)) {
                tap.play(scope, onClick)
            }
            .graphicsLayer {
                val s = hold * tap.bounce.value
                scaleX = s
                scaleY = s
            }
            .padding(horizontal = 8.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = button.name
            },
    ) {
        IconBadge(button.iconRes, 36.dp, 18.dp, tap)
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Features waiting on a permission, as one card with a row each. */
@Composable
private fun PluginsWithoutPermissions(
    title: String,
    subtitle: String,
    plugins: Collection<Plugin>,
    action: (plugin: Plugin) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = scheme.onSurfaceVariant,
        modifier = Modifier
            .padding(horizontal = 28.dp, vertical = 6.dp)
            .semantics { heading() }
    )
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .liquidGlass(26.dp, org.kde.kdeconnect.ui.compose.glass.LiquidGlass.isDark())
            .clip(RoundedCornerShape(26.dp))
    ) {
        plugins.forEach { plugin ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { action(plugin) }
                    .semantics { role = Role.Button }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHighest)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp),
                        tint = scheme.primary)
                }
                Column(modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp)) {
                    Text(text = plugin.displayName, fontSize = 16.sp, color = scheme.onSurface)
                    Text(text = subtitle, fontSize = 13.sp, color = scheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = scheme.onSurfaceVariant)
            }
        }
    }
}

@KdeThemePreviews
@Composable
private fun PluginsScreenPreview() {
    KdeTheme(context = LocalContext.current) {
        val mprisPlugin = MprisPlugin().also { it.setContext(LocalContext.current, null) }
        val runCommandPlugin = RunCommandPlugin().also { it.setContext(LocalContext.current, null) }
        val presenterPlugin = PresenterPlugin().also { it.setContext(LocalContext.current, null) }
        val pingPlugin = PingPlugin().also { it.setContext(LocalContext.current, null) }
        val clipboardPlugin = ClipboardPlugin().also { it.setContext(LocalContext.current, null) }

        val pluginsWithButtons = listOf(pingPlugin, mprisPlugin, presenterPlugin, runCommandPlugin)
        val pluginsWithoutPermissions = listOf(clipboardPlugin, presenterPlugin)
        val pluginsWithoutOptionalPermissions = listOf(mprisPlugin, presenterPlugin)

        PluginsScreenContent(
            pluginsWithButtons = pluginsWithButtons.flatMap { plugin -> plugin.getUiButtons() },
            pluginsNeedPermissions = pluginsWithoutPermissions,
            pluginsNeedOptionalPermissions = pluginsWithoutOptionalPermissions,
            onButtonClick = { /* Do nothing */ },
            actionNeedPermissions = { /* Do nothing */ },
            actionNeedOptionalPermissions = { /* Do nothing */ },
            deviceName = "MacBook Pro",
        )
    }
}
