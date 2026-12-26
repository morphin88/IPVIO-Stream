package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.net.InetAddress
import java.net.SocketTimeoutException

/** T-544: the A answer of the own DNS server survives a failed AAAA question. */
class DnsQueryLogicTest {
    private val v4 = DnsLogic.Answer(listOf(ip("192.0.2.1"), ip("192.0.2.2")), 1800)
    private val v6 = DnsLogic.Answer(listOf(ip("2001:db8::1")), 900)
    private val asked = ArrayList<String>()
    private var time = 1_000_000L
    private var a: () -> DnsLogic.Answer? = { v4 }
    private var aaaa: () -> DnsLogic.Answer? = { v6 }
    private val timeout: () -> DnsLogic.Answer? = { throw SocketTimeoutException() }
    private val logic = DnsQueryLogic({ time }) { server, host, type ->
        asked.add("$server $host $type")
        if (type == DnsLogic.TYPE_A) a() else aaaa()
    }

    private fun ip(s: String) = InetAddress.getByName(s)
    private fun aaaaAsked() = asked.count { it.endsWith(" ${DnsLogic.TYPE_AAAA}") }

    @Test fun bothAnswersKeepIpv4FirstAndTheShorterTime() {
        val r = logic.query("s1", "x")!!
        assertEquals(v4.addresses + v6.addresses, r.addresses)
        assertEquals(900, r.ttlSec)
        assertEquals(listOf("s1 x 1", "s1 x 28"), asked)
    }

    @Test fun theAnswerForAIsKeptWhenAaaaTimesOut() {
        aaaa = timeout
        val r = logic.query("s1", "x")!!
        assertEquals(v4.addresses, r.addresses)
        assertEquals(300, r.ttlSec)     // asked again soon, so IPv6 comes back
    }

    @Test fun aFailedAaaaIsNotWaitedForWithEveryName() {
        aaaa = timeout
        repeat(20) { assertEquals(v4.addresses, logic.query("s1", "host$it")!!.addresses) }
        assertEquals(1, aaaaAsked())
        time += DnsQueryLogic.PAUSE_MS
        logic.query("s1", "later")
        assertEquals(2, aaaaAsked())
    }

    @Test fun ipv6IsBackAfterThePause() {
        aaaa = timeout
        logic.query("s1", "x")
        aaaa = { v6 }
        time += DnsQueryLogic.PAUSE_MS
        repeat(2) { assertEquals(v4.addresses + v6.addresses, logic.query("s1", "x")!!.addresses) }
    }

    @Test fun thePauseBelongsToOneServer() {
        aaaa = timeout
        logic.query("s1", "x")
        aaaa = { v6 }
        assertEquals(3, logic.query("s2", "x")!!.addresses.size)
    }

    @Test fun clearEndsThePause() {
        aaaa = timeout
        logic.query("s1", "x")
        aaaa = { v6 }
        logic.clear()
        assertEquals(3, logic.query("s1", "x")!!.addresses.size)
    }

    @Test fun aClockSetBackDoesNotMakeThePauseLonger() {
        aaaa = timeout
        logic.query("s1", "x")
        time -= 86_400_000L
        logic.query("s1", "y")
        assertEquals(2, aaaaAsked())
    }

    @Test fun aReplyWithoutIpv6IsNoFailure() {
        aaaa = { null }
        repeat(2) {
            val r = logic.query("s1", "x")!!
            assertEquals(v4.addresses, r.addresses)
            assertEquals(1800, r.ttlSec)
        }
        assertEquals(2, aaaaAsked())
    }

    @Test fun aNameWithIpv6OnlyIsAskedDuringThePauseToo() {
        aaaa = timeout
        logic.query("s1", "x")
        a = { null }
        aaaa = { v6 }
        assertEquals(v6.addresses, logic.query("s1", "only6")!!.addresses)
    }

    @Test fun noAnswerAtAll() {
        a = { null }; aaaa = { null }
        assertNull(logic.query("s1", "x"))
    }

    /** As before: a server that does not reply to A costs one time-out, not two; the caller goes on with the next server. */
    @Test fun aServerThatDoesNotReplyToAIsLeftAtOnce() {
        a = timeout
        assertThrows(SocketTimeoutException::class.java) { logic.query("s1", "x") }
        assertEquals(0, aaaaAsked())
    }
}
