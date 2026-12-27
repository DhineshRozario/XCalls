package io.github.dhineshrozario.xcalls

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule as TestRule
import org.junit.Test

/** Google Play requires the privacy policy to be reachable from inside the app. */
class PrivacyPolicyTest {
    @get:TestRule
    val screen = createComposeRule()

    @Test fun settingsOpensThePrivacyPolicy() {
        val opened = mutableListOf<String>()
        val links = object : UriHandler {
            override fun openUri(uri: String) { opened += uri }
        }
        screen.setContent {
            CompositionLocalProvider(LocalUriHandler provides links) {
                XCallsApp(UiState(), onEnable = {}, onAllowContacts = {}, onRules = {}, onCountryCode = {}, onClearCalls = {})
            }
        }
        screen.onNodeWithText("Test").performClick()
        screen.onNodeWithText("Privacy policy").performScrollTo().performClick()
        assertEquals(listOf(PRIVACY_POLICY_URL), opened)
    }
}
