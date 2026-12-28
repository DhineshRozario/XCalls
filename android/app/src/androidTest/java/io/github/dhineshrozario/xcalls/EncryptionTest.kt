package io.github.dhineshrozario.xcalls

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Uses the real Android Keystore. */
class EncryptionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("rules", Context.MODE_PRIVATE)
    private val rule = Rule(RuleType.EXACT, "07700900123")

    @Before @After fun clean() = RuleStore(context).reset()

    @Test fun savedDataIsNotReadableInTheFile() {
        val store = RuleStore(context)
        store.save(listOf(rule))
        store.log(CallEntry("07700900999", CallAction.RING, 1))
        assertEquals(setOf("sealed"), prefs.all.keys)
        assertFalse(prefs.all.values.any { "07700900" in it.toString() })
        // Not from memory: really decrypted.
        assertTrue("07700900123" in Vault.decrypt(prefs.getString("sealed", null)!!))
        assertEquals(listOf(rule), RuleStore(context).load())
    }

    @Test fun dataFromTheFirstReleaseIsEncryptedAndKept() {
        prefs.edit().putString("cc", "91")
            .putString("rules", """[{"type":"EXACT","value":"07700900123","end":""}]""").commit()
        assertEquals(listOf(rule), RuleStore(context).load())
        assertEquals("91", RuleStore(context).countryCode)
        assertEquals(setOf("sealed"), prefs.all.keys)
    }

    @Test fun theSameDataLooksDifferentEachTime() = assertNotEquals(Vault.seal("same"), Vault.seal("same"))

    @Test fun withoutThisPhonesKeyNothingOpensAndNothingIsOverwritten() {
        RuleStore(context).save(listOf(rule))
        val sealed = prefs.getString("sealed", null)
        Vault.forget()
        assertTrue(runCatching { RuleStore(context).load() }.isFailure)
        assertTrue(runCatching { RuleStore(context).save(emptyList()) }.isFailure)
        assertEquals(sealed, prefs.getString("sealed", null))
        RuleStore(context).reset()
        assertEquals(emptyList<Rule>(), RuleStore(context).load())
    }
}
