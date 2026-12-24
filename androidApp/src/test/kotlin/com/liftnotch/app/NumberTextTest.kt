package com.liftnotch.app

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NumberTextTest {

    @Test
    fun usesTheDecimalSeparatorOfTheLanguage() {
        assertEquals("62.5", 62.5.toInputText(Locale.US))
        assertEquals("62,5", 62.5.toInputText(Locale.GERMANY))
    }

    @Test
    fun leavesOutUnneededDecimalsAndGrouping() {
        assertEquals("60", 60.0.toInputText(Locale.US))
        assertEquals("0", 0.0.toInputText(Locale.US))
        assertEquals("1000", 1000.0.toInputText(Locale.US))
        assertEquals("0.3", (0.1 + 0.2).toInputText(Locale.US))
        assertEquals("1.25", 1.25.toInputText(Locale.US))
    }

    @Test
    fun understandsBothDecimalSeparators() {
        assertEquals(62.5, "62.5".toWeightOrNull())
        assertEquals(62.5, "62,5".toWeightOrNull())
        assertEquals(60.0, "60".toWeightOrNull())
    }

    @Test
    fun rejectsTextThatIsNotAPlainNumber() {
        for (text in listOf("", " ", ".", "6 0", "1e5", "NaN", "Infinity", "1.2.3", "-5", "5f")) {
            assertNull(text.toWeightOrNull(), "\"$text\"")
        }
    }
}
