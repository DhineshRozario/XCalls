package io.github.dhineshrozario.xcalls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WidgetTextTest {
    private val calls = listOf(CallEntry("07700900111", CallAction.RING, 3), CallEntry("07700900123", CallAction.BLOCK, 2),
        CallEntry("07700900124", CallAction.SILENCE, 1))

    private fun text(roleHeld: Boolean = true, settings: AppSettings? = AppSettings(), calls: List<CallEntry> = this.calls) =
        WidgetText.of(roleHeld, settings, calls) { "time $it" }

    @Test fun saysWhenACallWasLastStopped() {
        assertEquals("Last call blocked: time 2", text().detail)
        assertEquals("Last call silenced: time 1", text(calls = calls.drop(2)).detail)
        assertEquals("Your rules are in use", text(calls = calls.take(1)).detail)
        assertEquals("Your rules are in use", text(calls = emptyList()).detail)
    }

    @Test fun theSwitchShowsTheStateOnlyWhenItCanChangeIt() {
        assertEquals(true, text().switch)
        assertEquals(false, text(settings = AppSettings(protection = false)).switch)
        assertEquals("Android has to be asked first", null, text(roleHeld = false).switch)
        assertEquals("the saved data cannot be opened", null, text(settings = null).switch)
    }

    @Test fun neverShowsANumber() = assertFalse(text().toString().contains("0770"))
}
