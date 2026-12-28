package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.DemoScenario
import com.example.model.AnalysisUiState
import com.example.model.ComparisonDelta
import com.example.model.EntitlementRecord
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LandingScreen
import com.example.ui.screens.PricingScreen
import com.example.ui.screens.PrivacySettingsScreen
import com.example.ui.screens.ProtectScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.ShadowMapScreen
import com.example.ui.screens.StrangerScreen
import com.example.ui.theme.DigitalGhostTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HackathonSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `demo before and after graph integrity and delta calculation`() {
        val before = DemoScenario.buildBeforeDemoAssessment()
        val after = DemoScenario.buildAfterDemoAssessment()

        val beforeNodeIds = before.nodes.map { it.id }.toSet()
        assertEquals("Duplicate demo before node IDs", before.nodes.size, beforeNodeIds.size)
        assertTrue(before.edges.all { it.sourceId in beforeNodeIds && it.targetId in beforeNodeIds })

        val afterNodeIds = after.nodes.map { it.id }.toSet()
        assertEquals("Duplicate demo after node IDs", after.nodes.size, afterNodeIds.size)
        assertTrue(after.edges.all { it.sourceId in afterNodeIds && it.targetId in afterNodeIds })

        val delta = ComparisonDelta(previous = before, current = after)
        assertTrue("Expected demo cleanup to reduce exposure score", delta.scoreDelta < 0)
        assertTrue("Expected improved categories", delta.improvedCategories.isNotEmpty())
    }

    @Test
    fun `landing screen renders cleanly`() {
        composeRule.setContent {
            DigitalGhostTheme { LandingScreen({}, {}, {}, {}) }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `dashboard screen renders cleanly`() {
        val demo = DemoScenario.buildBeforeDemoAssessment()
        composeRule.setContent {
            DigitalGhostTheme {
                DashboardScreen(demo, listOf(demo), null, {}, {}, {}, {}, {}, {})
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `scanner screen renders cleanly`() {
        composeRule.setContent {
            DigitalGhostTheme {
                ScannerScreen(
                    scanLabel = "",
                    bioInput = DemoScenario.BEFORE_BIO,
                    postsInput = DemoScenario.BEFORE_POSTS,
                    freeTextInput = "",
                    attachmentName = null,
                    screenshotBitmap = null,
                    aiConsentGranted = false,
                    isComparingMode = false,
                    previousScore = null,
                    analysisState = AnalysisUiState.Idle,
                    onLabelChange = {},
                    onBioChange = {},
                    onPostsChange = {},
                    onFreeTextChange = {},
                    onDocumentSelected = {},
                    onScreenshotSelected = {},
                    onRemoveDocument = {},
                    onRemoveScreenshot = {},
                    onConsentChange = {},
                    onFillDemoText = {},
                    onRunScan = {},
                    onClearDraft = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-mdpi")
    fun `shadow map renders on tablet width`() {
        val before = DemoScenario.buildBeforeDemoAssessment()
        composeRule.setContent {
            DigitalGhostTheme {
                ShadowMapScreen(before, before.nodes.first().id, null, {}, {}, {}, {})
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-mdpi")
    fun `stranger screen renders on tablet width`() {
        val before = DemoScenario.buildBeforeDemoAssessment()
        composeRule.setContent {
            DigitalGhostTheme {
                StrangerScreen(before, {}, {})
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-mdpi")
    fun `protect screen renders on tablet width`() {
        val before = DemoScenario.buildBeforeDemoAssessment()
        val after = DemoScenario.buildAfterDemoAssessment()
        val delta = ComparisonDelta(before, after)
        composeRule.setContent {
            DigitalGhostTheme {
                ProtectScreen(after, delta, {}, {}, {}, {}, {})
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-mdpi")
    fun `privacy and pricing screens render on tablet width`() {
        composeRule.setContent {
            DigitalGhostTheme {
                PrivacySettingsScreen(false, true, 2, null, EntitlementRecord(), {}, {}, {}, {})
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-mdpi")
    fun `pricing screen renders on tablet width`() {
        composeRule.setContent {
            DigitalGhostTheme {
                PricingScreen(null, EntitlementRecord(), emptyList(), false, false, null, {}, {}, {}, {}, {}, {})
            }
        }
        composeRule.waitForIdle()
    }
}
