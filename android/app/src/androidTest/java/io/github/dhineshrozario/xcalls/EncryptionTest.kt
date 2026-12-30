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
import java.time.DayOfWeek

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
            .putString("rules", """[{"type":"EXACT","value":"07700900123","end":""},
                {"type":"RANGE","value":"02079460000","end":"02079460999"},{"type":"REGEX","value":"0845.*","end":""}]""")
            .putString("calls", """[{"number":"07700900123","blocked":true,"time":2},
                {"number":"07700900999","blocked":false,"time":1}]""").commit()
        assertEquals(listOf(rule, Rule(RuleType.RANGE, "02079460000", "02079460999"), Rule(RuleType.REGEX, "0845.*")),
            RuleStore(context).load())
        assertEquals(listOf(CallEntry("07700900123", CallAction.BLOCK, 2), CallEntry("07700900999", CallAction.RING, 1)),
            RuleStore(context).calls())
        assertEquals(listOf("91"), RuleStore(context).regions)
        assertTrue("not asked again", RuleStore(context).regionChosen)
        assertEquals(setOf("sealed"), prefs.all.keys)
    }

    /** r1.0 saved a country code only if the user changed it. */
    @Test fun rulesFromTheFirstReleaseFollowTheFirstChosenRegion() {
        prefs.edit().putString("rules", """[{"type":"EXACT","value":"9876543210","end":""}]""").commit()
        fun blocks() = RuleStore(context).run { Matcher.match(load(), "+919876543210", countryCode) } != null
        assertFalse(blocks())
        RuleStore(context).regions = listOf("91")
        assertTrue(blocks())
        // A later change no longer touches it.
        RuleStore(context).regions = listOf("44")
        assertTrue(blocks())
    }

    @Test fun changingTheMainRegionKeepsTheMeaningOfOldRules() {
        val store = RuleStore(context)
        assertFalse(store.regionChosen)
        assertEquals(listOf("44"), store.regions)
        val indian = Rule(RuleType.EXACT, "9876543210", region = "91")
        store.save(listOf(rule, indian))

        store.regions = listOf("44", "91")
        assertTrue(store.regionChosen)
        assertEquals("the main region is the same, so nothing is written down", listOf(rule, indian), store.load())

        store.regions = listOf("91", "44")
        assertEquals(listOf("91", "44"), RuleStore(context).regions)
        assertEquals(listOf(rule.copy(region = "44"), indian), RuleStore(context).load())
        store.regions = listOf("1")
        assertEquals(listOf(rule.copy(region = "44"), indian), RuleStore(context).load())
    }

    @Test fun dataFromR2FollowsThePhonesAppearance() {
        prefs.edit().putString("sealed", Vault.seal("""{"cc":"44","notifyCalls":true}""")).commit()
        assertEquals(AppSettings(notifyCalls = true, appearance = Appearance.PHONE), RuleStore(context).settings)
    }

    /** r2.0 had no exception list; "Ring" was an action of a rule. None may be lost, and a rule that was off stays off. */
    @Test fun rulesFromR2ThatAlwaysRingBecomeExceptions() {
        prefs.edit().putString("sealed", Vault.seal("""{"cc":"44","rules":"[{\"type\":\"EXACT\",\"value\":\"07700900123\",\"end\":\"\",\"active\":false,\"action\":\"RING\"},{\"type\":\"PREFIX\",\"value\":\"0845\",\"end\":\"\",\"active\":true,\"action\":\"SILENCE\"}]"}""")).commit()
        val expected = listOf(
            Rule(RuleType.EXACT, "07700900123", active = false, action = CallAction.RING, exception = true),
            Rule(RuleType.PREFIX, "0845", action = CallAction.SILENCE))
        assertEquals(expected, RuleStore(context).load())
        RuleStore(context).save(expected + Rule(RuleType.EXACT, "07700900555", exception = true, name = "Test Friend"))
        assertEquals(expected + Rule(RuleType.EXACT, "07700900555", exception = true, name = "Test Friend"), RuleStore(context).load())
        assertTrue(RuleStore(context).settings.useExceptions)
    }

    @Test fun collapsedSectionsAreRemembered() {
        val settings = AppSettings(closedSections = setOf(Section.RULES, Section.APP))
        RuleStore(context).settings = settings
        assertEquals(settings, RuleStore(context).settings)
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

    @Test fun hoursOfARuleAreRemembered() {
        val rules = listOf(rule, rule.copy(hours = Hours(22 * 60, 0)))
        RuleStore(context).save(rules)
        assertEquals(rules, RuleStore(context).load())
    }

    @Test fun schedulesAndWhatUsesThemAreRemembered() {
        val settings = AppSettings(unknownCallers = CallAction.SILENCE, unknownSchedules = setOf(7), weekStart = DayOfWeek.SATURDAY, hiddenSchedules = setOf(7, 8),
            schedules = listOf(Schedule(7, "Night, \"quiet\"", DayOfWeek.entries.toSet(), Hours(22 * 60, 9 * 60)),
                Schedule(8, "Weekend", setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), active = false)))
        val rules = listOf(rule.copy(schedules = setOf(7, 8)), rule)
        RuleStore(context).settings = settings
        RuleStore(context).save(rules)
        assertEquals(settings, RuleStore(context).settings)
        assertEquals(rules, RuleStore(context).load())
    }
}
