package com.northfield.slabyard.ui

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SlabYardUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun coldStartRendersTakeoffWorkspaceAndNavigatesAcrossTabs() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SlabYardViewModel(app)

        composeRule.setContent {
            SlabYardApp(viewModel = viewModel)
        }

        composeRule.onNodeWithTag("dispatch_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("monolithic_rebar_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("order_yards_value").assertIsDisplayed()

        // Switch to Sonotube Pier shape and verify pier controls appear
        composeRule.onNodeWithTag("shape_SONOTUBE_PIER").performScrollTo().performClick()
        composeRule.onNodeWithTag("sonotube_bell_toggle").performScrollTo().assertIsDisplayed()

        // Open gloved feet-inch keypad and apply a custom pier depth
        composeRule.onNodeWithTag("dim_pier_depth_tile").performScrollTo().performClick()
        composeRule.onNodeWithTag("feet_inch_keypad_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("keypad_apply_button").performClick()

        // Navigate to Bid Ledger & Mix & AI tabs
        composeRule.onNodeWithTag("nav_ledger").performClick()
        composeRule.onNodeWithTag("bid_ledger_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_mix_ai").performClick()
        composeRule.onNodeWithTag("mix_ai_screen").assertIsDisplayed()

        // Navigate to Sync & Pro tab, toggle Pro Preview, and verify PRO ACTIVE badge
        composeRule.onNodeWithTag("nav_sync_pro").performClick()
        composeRule.onNodeWithTag("settings_sync_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_pro_preview_switch").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("PRO ACTIVE").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("PRO ACTIVE").assertIsDisplayed()

        // Open Paywall bottom sheet from top badge
        composeRule.onNodeWithTag("top_pro_badge_button").performClick()
        composeRule.onNodeWithTag("pro_upgrade_sheet").assertIsDisplayed()
    }
}
