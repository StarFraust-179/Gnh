package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.network.UrlCanonicalizer
import com.example.model.evaluateMoralPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class HiveDomainUnitTest {

    @Test
    fun `url canonicalizer strips tracking parameters and normalizes host`() {
        val raw = "HTTPS://www.Example.COM/docs/manual/?utm_source=x&fbclid=abc&id=42&gclid=99"
        val clean = UrlCanonicalizer.canonicalize(raw, stripTracking = true)
        assertEquals("https://example.com/docs/manual?id=42", clean)
        assertEquals("example.com", UrlCanonicalizer.extractDomain(clean))
    }

    @Test
    fun `moral policy thresholds map accurately across 0 to 100`() {
        val low = evaluateMoralPolicy(score = 0, quarantineUnverified = true)
        assertEquals(50, low.minConfidence)
        assertTrue(low.autoExpandsSearch)
        assertFalse(low.strictQuarantine)

        val mid = evaluateMoralPolicy(score = 50, quarantineUnverified = true)
        assertEquals(70, mid.minConfidence)
        assertFalse(mid.autoExpandsSearch)
        assertTrue(mid.strictQuarantine)

        val strict = evaluateMoralPolicy(score = 100, quarantineUnverified = false)
        assertEquals(90, strict.minConfidence)
        assertTrue(strict.strictQuarantine)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HiveUiRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `dashboard renders all tabs and subject search box`() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Hunt & Peck Hive").assertIsDisplayed()
        composeTestRule.onNodeWithTag("target_subject_input")
            .performScrollTo()
            .assertIsDisplayed()
            .performTextInput("solar inverter pdf")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hunt_action_button")
            .performScrollTo()
            .assertIsDisplayed()

        // Navigate across tabs
        composeTestRule.onNodeWithTag("nav_drop_zone").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_nmt_bundle_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_morals_pace").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("moral_meter_slider").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_audit").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("audit_registry_tab").assertIsDisplayed()
    }
}
