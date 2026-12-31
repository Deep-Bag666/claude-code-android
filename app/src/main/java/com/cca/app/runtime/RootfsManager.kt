package com.cca.app.runtime

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import java.io.File

/**
 * Manages the ARM64 glibc rootfs lifecycle, DNS synchronization from Android
 * ConnectivityManager, and Claude Code Desktop binary discovery.
 */
class RootfsManager(private val context: Context) {

    val rootfsDir: File = File(context.filesDir, "rootfs")

    fun syncDnsConfig() {
        val etcDir = File(rootfsDir, "etc").apply { mkdirs() }
        val resolvFile = File(etcDir, "resolv.conf")
        val dnsServers = getActiveDnsServers().ifEmpty { listOf("8.8.8.8", "1.1.1.1") }
        val content = dnsServers.joinToString("\n") { "nameserver $it" } + "\n"
        resolvFile.writeText(content)
    }

    fun isClaudeDesktopInstalled(): Boolean {
        return File(rootfsDir, "opt/claude-desktop/claude-desktop").exists()
    }

    private fun getActiveDnsServers(): List<String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return emptyList()
        val network = cm.activeNetwork ?: return emptyList()
        val props: LinkProperties = cm.getLinkProperties(network) ?: return emptyList()
        return props.dnsServers.mapNotNull { it.hostAddress }
    }
}
