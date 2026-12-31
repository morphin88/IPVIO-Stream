package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnLogicTest {
    private val ok = """
        [Interface]
        PrivateKey = AAAA
        Address = 10.0.0.2/32
        DNS = 10.0.0.1

        [Peer]
        PublicKey = BBBB
        AllowedIPs = 0.0.0.0/0
        Endpoint = vpn.example.net:51820
    """.trimIndent()

    @Test fun validConfigPasses() = assertNull(VpnLogic.check(ok))
    @Test fun emptyAndHugeAreRejected() {
        assertNotNull(VpnLogic.check("")); assertNotNull(VpnLogic.check(null))
        assertNotNull(VpnLogic.check("x".repeat(VpnLogic.MAX_BYTES + 1)))
    }
    @Test fun missingPartsAreNamed() {
        assertNotNull(VpnLogic.check(ok.replace("[Peer]", "[Other]")))
        assertNotNull(VpnLogic.check(ok.replace("[Interface]", "[Nope]")))
        assertNotNull(VpnLogic.check(ok.replace("PrivateKey", "Key")))
        assertNotNull(VpnLogic.check(ok.replace("Endpoint", "Ep")))
    }
    @Test fun keysAreCaseInsensitive() = assertNull(VpnLogic.check(ok.replace("PrivateKey", "privatekey").replace("[Peer]", "[peer]")))
    @Test fun serverNameWithoutPort() {
        assertEquals("vpn.example.net", VpnLogic.serverName(ok))
        assertEquals("2001:db8::1", VpnLogic.serverName(ok.replace("vpn.example.net:51820", "[2001:db8::1]:51820")))
        assertNull(VpnLogic.serverName("[Interface]\nPrivateKey = A"))
    }

    private fun at(
        switchOn: Boolean = true, stored: Boolean = true, permitted: Boolean = true,
        busy: Boolean = false, tried: Boolean = false, stoppedByHand: Boolean = false,
    ) = VpnLogic.atStart(switchOn, stored, permitted, busy, tried, stoppedByHand)

    @Test fun connectsAtStartWhenEverythingIsThere() = assertEquals(VpnLogic.AtStart.CONNECT, at())

    @Test fun nothingHappensWithoutSwitchOrFileOrTwice() {
        assertEquals(VpnLogic.AtStart.SKIP, at(switchOn = false))
        assertEquals(VpnLogic.AtStart.SKIP, at(stored = false))
        assertEquals(VpnLogic.AtStart.SKIP, at(busy = true))
        assertEquals(VpnLogic.AtStart.SKIP, at(tried = true))
        assertEquals(VpnLogic.AtStart.SKIP, at(stoppedByHand = true))
        assertEquals(VpnLogic.AtStart.SKIP, at(switchOn = false, permitted = false))
    }

    @Test fun withoutPermissionItOnlySaysSo() = assertEquals(VpnLogic.AtStart.NOT_POSSIBLE, at(permitted = false))

    @Test fun theLoadWaitsAtMostEightSeconds() {
        assertTrue(VpnLogic.keepWaiting(true, 0))
        assertTrue(VpnLogic.keepWaiting(true, 7_999))
        assertFalse(VpnLogic.keepWaiting(true, 8_000))
        assertFalse(VpnLogic.keepWaiting(false, 0))
    }

    // T-736

    @Test fun onlyADropWithoutTheUserIsReported() {
        assertTrue(VpnLogic.droppedByItself(wanted = true, connected = true))
        // "Disconnect" and removing the file clear "wanted" before the tunnel goes down
        assertFalse(VpnLogic.droppedByItself(wanted = false, connected = true))
        // a connect or reconnect of the app is running, or the drop was reported already
        assertFalse(VpnLogic.droppedByItself(wanted = true, connected = false))
    }

    /** Feeds readings (seconds, rx, tx, handshake) to a connection made at second 0. */
    private fun feed(vararg r: LongArray, from: VpnLogic.Health = VpnLogic.Health(0)): VpnLogic.Health =
        r.fold(from) { h, a -> VpnLogic.health(h, VpnLogic.Sample(a[0] * 1000, a[1], a[2], a[3])) }

    private fun r(sec: Long, rx: Long, tx: Long, handshake: Long) = longArrayOf(sec, rx, tx, handshake)

    @Test fun aServerThatNeverAnswersIsSilentAfterTwentySeconds() {
        val early = feed(r(5, 0, 148, 0), r(10, 0, 296, 0), r(15, 0, 444, 0))
        assertFalse(early.silent)
        assertTrue(feed(r(20, 0, 592, 0), from = early).silent)
    }

    @Test fun nothingSentIsNotSilence() =
        assertFalse(feed(r(5, 0, 0, 0), r(20, 0, 0, 0), r(35, 0, 0, 0), r(50, 0, 0, 0)).silent)

    @Test fun theFirstPacketLongAfterConnectingGetsTimeForItsAnswer() {
        val h = feed(r(5, 0, 0, 0), r(20, 0, 0, 0), r(35, 0, 0, 0), r(50, 0, 148, 0))
        assertFalse(h.silent)
        assertFalse(feed(r(65, 92, 240, 7), from = h).silent)
    }

    /** A handshake at the start, then the server is gone while data is sent. */
    private fun dying(until: Long): VpnLogic.Health {
        var h = feed(r(5, 100, 100, 7))
        var t = 20L
        while (t <= until) { h = feed(r(t, 100, 100 + t * 10, 7), from = h); t += 15 }
        return h
    }

    @Test fun anOldHandshakeWithUnansweredDataIsSilent() {
        assertFalse(dying(200).silent)
        assertTrue(dying(215).silent)
    }

    @Test fun answersEndTheSilence() {
        val h = feed(r(230, 500, 3000, 7), from = dying(215))
        assertFalse(h.silent)
        assertTrue(h.answered)
    }

    @Test fun anIdleHourIsNotSilence() {
        var h = feed(r(5, 100, 100, 7))
        for (t in 20L..3600L step 15) h = feed(r(t, 100, 100, 7), from = h)
        assertFalse(h.silent)
        // the first packet after that: the handshake is old, the answer is still on its way
        h = feed(r(3615, 100, 250, 7), from = h)
        assertFalse(h.silent)
        assertFalse(feed(r(3630, 200, 300, 8), from = h).silent)
    }

    @Test fun keepalivesWithARenewedHandshakeAreFine() {
        var h = feed(r(5, 100, 100, 7))
        for (t in 20L..1200L step 15) h = feed(r(t, 100, 100 + t, 7 + t / 135), from = h)
        assertFalse(h.silent)
    }

    @Test fun noWarningRightAfterStandby() {
        val night = 8L * 3600
        var h = feed(r(night, 100, 900, 7), from = dying(20))
        assertFalse(h.silent)
        h = feed(r(night + 15, 100, 1100, 7), from = h)
        assertFalse(h.silent)
        // still nothing after the waiting time: now it is silent
        h = feed(r(night + 30, 100, 1200, 7), r(night + 45, 100, 1300, 7), from = h)
        assertTrue(h.silent)
    }

    @Test fun afterStandbyWithoutAHandshakeTheTwentySecondsStartAnew() {
        val h = feed(r(5, 0, 148, 0), r(1000, 0, 296, 0))
        assertFalse(h.silent)
        assertFalse(feed(r(1005, 0, 444, 0), r(1010, 0, 592, 0), from = h).silent)
        assertTrue(feed(r(1005, 0, 444, 0), r(1010, 0, 592, 0), r(1020, 0, 700, 0), from = h).silent)
    }

    @Test fun checksFasterUntilTheFirstHandshake() {
        assertEquals(VpnLogic.CHECK_FIRST_MS, VpnLogic.nextCheckMs(VpnLogic.Health(0), 5_000))
        assertEquals(VpnLogic.CHECK_MS, VpnLogic.nextCheckMs(VpnLogic.Health(0), 25_000))
        assertEquals(VpnLogic.CHECK_MS, VpnLogic.nextCheckMs(feed(r(5, 100, 100, 7)), 5_000))
    }
}
