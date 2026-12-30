package io.github.dhineshrozario.xcalls

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule as TestRule
import org.junit.Test

class ThemeTest {
    @get:TestRule val screen = createComposeRule()

    /** Also covers the phone changing mode while Solace is open. */
    @Test fun lightAndDarkWinOverThePhoneAndPhoneFollowsIt() {
        var phoneDark by mutableStateOf(false)
        var choice by mutableStateOf(Appearance.PHONE)
        var darkColours = false
        var darkSheets = false
        screen.setContent {
            val phone = Configuration(LocalConfiguration.current).apply {
                uiMode = if (phoneDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(LocalConfiguration provides phone) {
                SolaceTheme(choice.isDark()) {
                    darkColours = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    darkSheets = isSystemInDarkTheme()
                }
            }
        }
        for (night in listOf(false, true)) for (picked in Appearance.entries) {
            screen.runOnIdle { phoneDark = night; choice = picked }
            screen.waitForIdle()
            val expected = when (picked) {
                Appearance.PHONE -> night
                Appearance.LIGHT -> false
                Appearance.DARK -> true
            }
            assertEquals("$picked on a phone with dark mode $night", expected to expected, darkColours to darkSheets)
        }
    }
}
