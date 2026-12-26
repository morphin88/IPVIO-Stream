package com.ipvio.stream

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-508 (#478): a provider that refuses the VLC identifier for streams is asked once more with Android's own. */
class DeviceUaLogicTest {
    private val agent = "Dalvik/2.1.0 (Linux; U; Android 14)"
    private val sources = listOf(
        PlayerUaLogic.Source("http://provider.example:8080/get.php?username=u&password=p", false),
        PlayerUaLogic.Source("stalker:http://portal.example/c/#mac=00:1A:79:00:00:01", false)
    )

    @Before fun reset() { BrowserUa.clearAll(); DeviceUaLogic.clear() }
    @After fun after() = reset()

    private fun tries(
        status: Int = 403, host: String? = "provider.example", stream: String? = host, own: Boolean = false, now: Long = 1_000L
    ) = DeviceUaLogic.shouldTry(status, host, stream, own, sources, now)

    @Test fun refusedStreamOfTheProvider_isTriedAgain() {
        assertTrue(tries())
        assertTrue(tries(host = "PROVIDER.example"))
    }

    @Test fun otherAnswersAndOtherServers_areNot() {
        assertFalse(tries(status = 401))
        assertFalse(tries(status = 404))
        assertFalse(tries(host = "cdn.third.example"))
        assertFalse(tries(host = null))
    }

    @Test fun partOfAProviderStreamOnAnotherServer_isTriedAgain() =
        assertTrue(tries(host = "edge.example", stream = "provider.example"))

    @Test fun identifierFromThePlaylist_isKept() = assertFalse(tries(own = true))

    @Test fun stalkerPortal_keepsTheIdentifierOfItsBox() = assertFalse(tries(host = "portal.example"))

    @Test fun identifierThatWorked_isRememberedForTheHost() {
        DeviceUaLogic.worked("Provider.example", agent)
        assertEquals(agent, BrowserUa.get("provider.example"))
        assertFalse(tries())
        assertEquals("device default", StreamAccessLogic.uaSource(false, "provider.example", true))
    }

    @Test fun secondRefusal_pausesTheRepeatAndChangesNoIdentifier() {
        DeviceUaLogic.refused("provider.example", 1_000L)
        assertNull(BrowserUa.get("provider.example"))
        assertFalse(tries(now = 1_000L + DeviceUaLogic.PAUSE_MS - 1))
        assertTrue(tries(now = 1_000L + DeviceUaLogic.PAUSE_MS))
    }

    @Test fun value_onlyWhatAHeaderCanCarry() {
        assertEquals(agent, DeviceUaLogic.value(" $agent "))
        assertNull(DeviceUaLogic.value(null))
        assertNull(DeviceUaLogic.value(""))
        assertNull(DeviceUaLogic.value("Dalvik\nX: y"))
        assertNull(DeviceUaLogic.value("Dalvik (Fernseher \u00e4)"))
    }
}
