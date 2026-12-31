package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnKillSwitchLogicTest {
    @Test fun blockedOnlyWithSwitchAndConfigurationAndNoTunnel() {
        for (on in listOf(false, true)) for (stored in listOf(false, true)) for (up in listOf(false, true)) for (lifted in listOf(false, true)) {
            assertEquals(on && stored && !up && !lifted, VpnLogic.blocked(on, stored, up, lifted))
        }
    }

    @Test fun privateNumbersAndTheDeviceItselfStayReachable() {
        for (h in listOf("localhost", "127.0.0.1", "10.0.0.5", "172.16.0.1", "172.31.255.255", "192.168.1.20", "169.254.3.4",
            "::1", "[::1]", "fe80::1%wlan0", "fd12:3456::1", "fc00::1", "::ffff:192.168.0.2")) assertTrue(h, VpnLogic.localHost(h))
    }

    @Test fun namesAndPublicAddressesAreNotLocal() {
        for (h in listOf(null, "", "example.com", "nas.local", "192.168.1.example.com", "8.8.8.8", "172.32.0.1", "100.64.0.1",
            "239.1.2.3", "010.0.0.1", "192.168.1", "3232235777", "2001:4860:4860::8888", "::ffff:8.8.8.8", "face.de", "a:b")) {
            assertFalse(h.toString(), VpnLogic.localHost(h))
        }
    }

    @Test fun sourcesOnTheDeviceAreNoNetwork() {
        for (s in listOf(null, "", "file", "content", "asset", "data", "rawresource", "android.resource", "tap", "FILE")) {
            assertFalse(s.toString(), VpnLogic.networkScheme(s))
        }
        for (s in listOf("http", "https", "udp", "rtp", "rtsp", "rtmp", "ftp")) assertTrue(s, VpnLogic.networkScheme(s))
    }

    /** A local server can redirect anywhere, and Media3 follows without asking: no http or https at all while blocked. */
    @Test fun mediaOverHttpIsRefusedAlsoForPrivateAddresses() {
        for (s in listOf("http", "https", "HTTP")) for (h in listOf("192.168.1.2", "127.0.0.1", "localhost", "example.com")) {
            assertTrue("$s $h", VpnLogic.mediaRefused(s, h))
        }
        assertFalse(VpnLogic.mediaRefused("udp", "192.168.1.2"))
        assertTrue(VpnLogic.mediaRefused("udp", "239.1.2.3"))
        assertFalse(VpnLogic.mediaRefused("file", null))
    }

    private fun conf(allowed: String, address: String = "10.2.0.2/32", dns: String = "10.2.0.1", extra: String = "", peers: Int = 1) =
        "[Interface]\nPrivateKey = x\nAddress = $address\nDNS = $dns\n$extra\n" +
            (1..peers).joinToString("") { "[Peer]\nPublicKey = y\nAllowedIPs = $allowed\nEndpoint = a.example:51820\n" }

    private fun covers(text: String) = VpnLogic.coversApp(text, "com.ipvio.stream")

    @Test fun aFullTunnelCoversTheApp() {
        assertTrue(covers(conf("0.0.0.0/0, ::/0")))
        assertTrue(covers(conf("0.0.0.0/0, ::/0", address = "10.2.0.2/32, fd00::2/128")))
        assertTrue(covers(conf("0.0.0.0/1, 128.0.0.0/1, ::/1, 8000::/1")))
        // One peer, IPv4 only and IPv6 not configured: Android blocks IPv6
        assertTrue(covers(conf("0.0.0.0/0")))
        assertTrue(covers(conf("0.0.0.0/0", dns = "10.2.0.1, corp.example")))
        assertTrue(covers(conf("0.0.0.0/0, ::/0", peers = 2)))
        assertTrue(covers(conf("0.0.0.0/0, ::/0", extra = "ExcludedApplications = org.other.app")))
        assertTrue(covers(conf("0.0.0.0/0, ::/0", extra = "IncludedApplications = org.other.app, com.ipvio.stream")))
    }

    @Test fun whatLeavesTrafficBesideTheTunnel() {
        assertFalse(covers(conf("10.0.0.0/8")))
        assertFalse(covers(conf("0.0.0.0/1")))
        assertFalse(covers(conf("::/0")))
        // Two halves are no default route for GoBackend: the unrouted family goes outside
        assertFalse(covers(conf("0.0.0.0/1, 128.0.0.0/1")))
        assertFalse(covers(conf("0.0.0.0/0", peers = 2)))
        // IPv6 configured but only partly routed
        assertFalse(covers(conf("0.0.0.0/0", address = "10.2.0.2/32, fd00::2/128")))
        assertFalse(covers(conf("0.0.0.0/0", dns = "10.2.0.1, fd00::1")))
        assertFalse(covers(conf("0.0.0.0/0, fd00::/8")))
        assertFalse(covers(conf("0.0.0.0/0, ::/0", extra = "ExcludedApplications = com.ipvio.stream")))
        assertFalse(covers(conf("0.0.0.0/0, ::/0", extra = "IncludedApplications = org.other.app")))
    }

    @Test fun windowOfTheBlockedAppComesBeforeTheWarning() {
        val gone = VpnLogic.Warning.GONE
        assertEquals(VpnLogic.Window.BLOCKED, VpnLogic.window(true, false, false, gone))
        assertEquals(VpnLogic.Window.BLOCKED, VpnLogic.window(true, false, false, null))
        assertEquals(VpnLogic.Window.NONE, VpnLogic.window(true, true, false, null))
        assertEquals(VpnLogic.Window.NONE, VpnLogic.window(true, false, true, gone))
        assertEquals(VpnLogic.Window.WARNING, VpnLogic.window(false, false, false, gone))
        assertEquals(VpnLogic.Window.NONE, VpnLogic.window(false, false, false, null))
    }
}
