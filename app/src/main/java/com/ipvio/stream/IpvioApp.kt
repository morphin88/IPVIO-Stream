package com.ipvio.stream

import android.app.Application
import android.content.Context

/**
 * T-737: the only work of this class: the kill switch is in force before the first request of a process, also when WorkManager,
 * an alarm or a boot receiver starts it without [MainActivity]. In [attachBaseContext], so it is there before the content
 * providers (WorkManager starts from one). Reads two plain values, no key store. Also runs in the small `:restart` process.
 */
class IpvioApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        NetGate.install()
        val prefs = base.getSharedPreferences("ipvio_vpn", Context.MODE_PRIVATE)
        NetGate.configure(prefs.getBoolean("kill", false), prefs.contains("cfg"))
    }
}
