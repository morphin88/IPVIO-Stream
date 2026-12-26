package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-470, T-490: a crash inside a library still names a place in Diagnostics, also in an optimized build. */
class CrashFramesLogicTest {
    private fun frame(cls: String, file: String, line: Int, method: String = "m") = StackTraceElement(cls, method, file, line)

    @Test
    fun appFramesArePreferred() {
        val trace = arrayOf(frame("androidx.compose.ui.Node", "Node.kt", 10), frame("com.ipvio.stream.Foo", "Foo.kt", 20, "load"))
        assertEquals("Foo.load:20", CrashFramesLogic.line(trace))
    }

    @Test
    fun withoutAppFramesTheTopFramesAreKept() {
        val trace = Array(5) { frame("androidx.compose.ui.Node", "Node.kt", it) }
        assertEquals("Node.m:0 < Node.m:1 < Node.m:2", CrashFramesLogic.line(trace))
    }

    @Test
    fun anOptimizedBuildNamesClassAndMethodAndTheMapIdOnce() {
        val id = "r8-map-id-1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d"
        val trace = arrayOf(frame("a.b", id, 3, "c"), frame("d", id, 157, "invoke"))
        assertEquals("b.c:3 < d.invoke:157 · r8 1a2b3c4d", CrashFramesLogic.line(trace))
    }

    @Test
    fun anEmptyTraceGivesNoText() {
        assertEquals("", CrashFramesLogic.line(emptyArray()))
    }
}
