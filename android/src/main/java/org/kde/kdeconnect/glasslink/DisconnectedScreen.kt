/*
 * SPDX-FileCopyrightText: 2026 GlassLink contributors
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.glasslink

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer as LayoutSpacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.preference.PreferenceManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.kde.kdeconnect_tp.R

/**
 * The Mac's page while it isn't connected: the same hero as when it is (dimmed, with its state),
 * then one clear next step: Reconnect after Disconnect, or a hint and Try again while looking.
 */
@Composable
fun MacHome(
    deviceName: String,
    deviceType: org.kde.kdeconnect.DeviceType,
    disconnected: Boolean,
    onReconnect: () -> Unit,
    onTryAgain: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
            .padding(top = 12.dp, bottom = 24.dp),
    ) {
        org.kde.kdeconnect.ui.compose.screen.device.GlassLinkHero(
            deviceName = deviceName,
            deviceType = deviceType,
            status = if (disconnected) org.kde.kdeconnect.ui.compose.screen.device.HeroStatus.Disconnected
                     else org.kde.kdeconnect.ui.compose.screen.device.HeroStatus.Searching,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(28.dp))
        if (disconnected) {
            Button(
                onClick = onReconnect,
                modifier = Modifier.padding(horizontal = 32.dp).fillMaxWidth().height(52.dp),
            ) { Text(stringResource(R.string.glasslink_reconnect), style = MaterialTheme.typography.titleMedium) }
        } else {
            Text(
                stringResource(R.string.glasslink_searching_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 40.dp),
            )
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.TextButton(onClick = onTryAgain) { Text(stringResource(R.string.glasslink_try_again)) }
        }
    }
}

/** Whether the user has disconnected GlassLink, kept up to date wherever it's changed. */
@Composable
fun rememberDisconnected(): Boolean {
    val context = LocalContext.current
    var off by remember { mutableStateOf(ConnectionSwitch.isDisconnected(context)) }
    DisposableEffect(Unit) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == ConnectionSwitch.KEY_DISCONNECTED) off = p.getBoolean(key, false)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return off
}

/** One quiet line at the top of the device list after Disconnect, with Reconnect. */
@Composable
fun DisconnectedBanner(onReconnect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
        LayoutSpacer(Modifier.width(12.dp))
        Text(stringResource(R.string.glasslink_disconnected_title), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        androidx.compose.material3.TextButton(onClick = onReconnect) { Text(stringResource(R.string.glasslink_reconnect)) }
    }
}
