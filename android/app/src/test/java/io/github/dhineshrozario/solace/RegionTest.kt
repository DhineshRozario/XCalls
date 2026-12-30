package io.github.dhineshrozario.solace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

class RegionTest {
    @Before fun english() = Locale.setDefault(Locale.UK)

    private fun rule(value: String, region: String? = null, type: RuleType = RuleType.EXACT) = Rule(type, value, region = region)

    @Test fun indianNumbersWorkInEveryWayPeopleWriteThem() {
        listOf("98765 43210", "098765 43210", "+91 98765 43210", "0091 98765 43210", "919876543210").forEach { written ->
            assertEquals(written, "+919876543210", Numbers.normalise(written, "91"))
            assertTrue(written, Matcher.matches(rule(written), "+919876543210", "91"))
        }
        // The same digits mean something else in the UK, and stay as they were.
        assertEquals("+9876543210", Numbers.normalise("9876543210", "44"))
        assertEquals("+447700900123", Numbers.normalise("447700900123", "44"))
    }

    @Test fun italianNumbersKeepTheirZero() {
        assertEquals("+390612345678", Numbers.normalise("06 1234 5678", "39"))
        assertEquals("+393123456789", Numbers.normalise("312 345 6789", "39"))
        assertTrue(Matcher.matches(rule("06.*", type = RuleType.REGEX), "+390612345678", "39"))
    }

    @Test fun aRuleKeepsItsOwnRegionWhateverTheMainOneIs() {
        val british = rule("07700900123", "44")
        listOf("44", "91").forEach { main ->
            assertTrue(main, Matcher.matches(british, "+447700900123", main))
            assertFalse(main, Matcher.matches(british, "+917700900123", main))
        }
        // A call without a country code belongs to the main region.
        assertTrue(Matcher.matches(british, "07700900123", "44"))
        assertFalse(Matcher.matches(british, "07700900123", "91"))
    }

    @Test fun everyRuleTypeUsesTheRegionOfTheRule() {
        val number = "+919876543210"
        listOf(
            Rule(RuleType.RANGE, "9876543000", "9876543999", region = "91"),
            rule("09876", "91", RuleType.PREFIX),
            rule("98765.*", "91", RuleType.REGEX),
            rule("098765.*", "91", RuleType.REGEX),
        ).forEach {
            assertTrue("$it", Matcher.matches(it, number, "44"))
            assertFalse("$it", Matcher.matches(it.copy(region = null), number, "44"))
        }
    }

    @Test fun onlyNumbersWithoutACountryCodeNeedARegion() {
        listOf("+447700900123", "00447700900123").forEach { assertFalse(it, rule(it).needsRegion) }
        assertTrue(rule("07700900123").needsRegion)
        assertTrue(Rule(RuleType.RANGE, "+442079460000", "02079460999").needsRegion)
        assertFalse(rule("\\+44.*", type = RuleType.REGEX).needsRegion)
        assertTrue(rule("0845.*", type = RuleType.REGEX).needsRegion)
    }

    @Test fun countriesAreFoundByNameOrCode() {
        assertEquals("India +91", Regions.label("91"))
        assertEquals("United States, Canada +1", Regions.label("1"))
        // Any code could be typed before regions had names.
        assertEquals("+999", Regions.label("999"))
        assertEquals(listOf("91"), Regions.search("+91"))
        assertEquals(listOf("91"), Regions.search("india"))
        assertEquals(listOf("44"), Regions.search("United King"))
        assertEquals(emptyList<String>(), Regions.search(" "))
        assertEquals("91", Regions.codeOf("in"))
        assertEquals("1", Regions.codeOf("CA"))
        assertEquals(null, Regions.codeOf(""))
    }
}
