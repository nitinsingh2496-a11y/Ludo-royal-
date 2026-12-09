package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches Ludo Royal`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Ludo Royal", context.getString(R.string.app_name))
        assertEquals("Powered by Preeti", context.getString(R.string.powered_by_preeti))
    }

    @Test
    fun `splash shows Powered by Preeti then opens Start Menu with Login and playable Ludo match`() {
        // 1. Startup splash screen shows "Powered by Preeti"
        composeRule.onNodeWithTag("powered_by_preeti_badge").assertIsDisplayed()

        // 2. Tap splash to proceed immediately to Start Menu
        composeRule.onNodeWithTag("royal_splash_screen").performClick()
        composeRule.waitForIdle()

        // 3. Start Menu shows Pass & Play and direct Login button without blocking sign-in
        composeRule.onNodeWithTag("mode_pass_and_play").assertIsDisplayed()
        composeRule.onNodeWithTag("start_menu_login_button").performScrollTo().assertIsDisplayed()

        // 4. Open Pass & Play setup, choose Blue color, and start match
        composeRule.onNodeWithTag("mode_pass_and_play").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pick_color_blue").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_match_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 5. Ludo board and dice render and respond to tap cleanly
        composeRule.onNodeWithTag("ludo_board_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("royal_dice_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }
}
