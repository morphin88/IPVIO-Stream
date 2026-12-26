package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class AwakeReportLogicTest {
    @Test fun offIsShownAsOff() = assertEquals("aus", AwakeReportLogic.line("off", "an", "aus"))

    @Test fun onKeepsItsReasons() = assertEquals("an (player)", AwakeReportLogic.line("on (player)", "an", "aus"))
}
