package org.kde.kdeconnect.glasslink

import android.content.Context
import org.kde.kdeconnect.KdeConnect
import java.net.InetAddress

/**
 * Where each paired device was last reached. When the phone announces itself it also sends the
 * announcement straight there, because a single Wi-Fi broadcast can get lost (mesh systems
 * often drop broadcasts between access points).
 */
object LastKnownHosts {
    private const val PREFS = "glasslink_last_hosts"

    fun remember(context: Context, deviceId: String, host: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(deviceId, null) != host) {
            prefs.edit().putString(deviceId, host).apply()
            android.util.Log.i("GlassLinkHosts", "Remembered where a paired device is")
        }
    }

    /** Addresses of paired devices that aren't connected right now. Call off the main thread. */
    fun ofMissingDevices(context: Context): List<InetAddress> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val devices = runCatching { KdeConnect.getInstance().devices }.getOrNull() ?: return emptyList()
        return devices.values
            .filter { it.isPaired && !it.isReachable }
            .mapNotNull { prefs.getString(it.deviceId, null) }
            .mapNotNull { runCatching { InetAddress.getByName(it) }.getOrNull() }
            .also { if (it.isNotEmpty()) android.util.Log.i("GlassLinkHosts", "Announcing straight to ${it.size} missing device(s)") }
    }
}
