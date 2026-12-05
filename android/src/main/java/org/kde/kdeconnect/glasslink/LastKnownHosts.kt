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
    private const val KINDS = "glasslink_peer_kinds"

    /** Notes whether a paired device is a GlassLink Mac (it speaks glasslink.* packets). */
    fun rememberKind(context: Context, deviceId: String, capabilities: Set<String>?) {
        if (capabilities.isNullOrEmpty()) return
        val kind = if (capabilities.any { it.startsWith("glasslink.") }) "glasslink" else "other"
        val prefs = context.getSharedPreferences(KINDS, Context.MODE_PRIVATE)
        if (prefs.getString(deviceId, null) != kind) prefs.edit().putString(deviceId, kind).apply()
    }

    /**
     * Whether mDNS (discovering and announcing) can help. GlassLink for Mac doesn't use it: it finds
     * the phone by UDP broadcast and direct announcements. Both hold Wi-Fi's multicast lock (Android
     * takes it for us while we announce), which makes the radio wake for every discovery packet on
     * the network. So use mDNS only before anything is paired, or when some paired device is a KDE
     * Connect desktop or hasn't connected since this was added.
     */
    fun mdnsUseful(context: Context): Boolean {
        val prefs = context.getSharedPreferences(KINDS, Context.MODE_PRIVATE)
        val devices = runCatching { KdeConnect.getInstance().devices }.getOrNull() ?: return true
        val paired = devices.values.filter { it.isPaired }
        return paired.isEmpty() || paired.any { prefs.getString(it.deviceId, null) != "glasslink" }
    }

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
