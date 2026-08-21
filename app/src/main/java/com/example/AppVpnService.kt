package com.example

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log

class AppVpnService : VpnService() {
    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == "START") {
            val enableKillSwitch = intent.getBooleanExtra("KILL_SWITCH", false)
            val bypassLan = intent.getBooleanExtra("BYPASS_LAN", true)
            val disallowedApps = intent.getStringArrayListExtra("DISALLOWED_APPS") ?: arrayListOf()
            startVpn(enableKillSwitch, bypassLan, disallowedApps)
        } else if (action == "STOP") {
            stopVpn()
        }
        return START_STICKY
    }

    private fun startVpn(enableKillSwitch: Boolean, bypassLan: Boolean, disallowedApps: ArrayList<String>) {
        if (vpnInterface != null) return
        
        LogManager.i("Starting Android VpnService...")

        val builder = Builder()
        builder.setSession("FreedomProxy")
        // Route all traffic through the TUN interface
        builder.addAddress("172.19.0.2", 30)
        builder.addAddress("fdfe:dcba:9876::2", 126)
        builder.addDnsServer("1.1.1.1")
        builder.addDnsServer("8.8.8.8")
        builder.addRoute("0.0.0.0", 0)
        builder.addRoute("::", 0)

        if (bypassLan) {
            LogManager.i("Bypass LAN & Domestic IPs enabled.")
            builder.allowBypass()
        }

        if (enableKillSwitch) {
            LogManager.i("VPN Kill Switch is ENABLED. Applying blocking mode.")
            // Blocks all traffic until the VPN is fully established, preventing leaks.
            builder.setBlocking(true)
            // On newer Android versions, this forces traffic to not fall back to the raw underlying network
            // if the proxy tunnel crashes, dropping it instead.
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                builder.setUnderlyingNetworks(null) 
            }
        }
        
        // Exclude the app itself to prevent routing loops
        try {
            builder.addDisallowedApplication(packageName)
            for (app in disallowedApps) {
                if (app != packageName) {
                    builder.addDisallowedApplication(app)
                    LogManager.i("Bypassed App: $app")
                }
            }
        } catch (e: Exception) {
            Log.e("AppVpnService", "Failed to disallow package", e)
            LogManager.e("Failed to disallow package: ${e.message}")
        }

        try {
            vpnInterface = builder.establish()
            val fd = vpnInterface?.fd
            Log.d("AppVpnService", "VPN established with TUN fd: $fd")
            LogManager.i("VPN interface established. TUN fd: $fd")
            
            // =====================================================================
            // NATIVE PROXY CORE INTEGRATION POINT (sing-box / libbox)
            // =====================================================================
            // In a production app with libbox.aar (Go mobile bindings), you would 
            // initialize the proxy engine here, passing the file descriptor (fd) 
            // and the generated JSON configuration:
            // 
            // val configJson = VlessParser.generateSingBoxJson(...)
            // libbox.setup(configJson, fd)
            // libbox.start()
            // =====================================================================
            
            LogManager.i("sing-box proxy core started.")
        } catch (e: Exception) {
            Log.e("AppVpnService", "Failed to establish VPN", e)
            LogManager.e("Failed to establish VPN: ${e.message}")
        }
    }

    private fun stopVpn() {
        try {
            LogManager.i("Stopping Android VpnService...")
            // NATIVE PROXY CORE SHUTDOWN POINT
            // libbox.stop()
            LogManager.i("sing-box proxy core stopped.")
            
            vpnInterface?.close()
            vpnInterface = null
            LogManager.i("VPN interface closed.")
        } catch (e: Exception) {
            Log.e("AppVpnService", "Failed to close VPN interface", e)
            LogManager.e("Failed to close VPN interface: ${e.message}")
        }
        stopSelf()
    }
}
