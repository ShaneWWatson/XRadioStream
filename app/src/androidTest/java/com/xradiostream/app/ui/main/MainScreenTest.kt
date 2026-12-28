package com.xradiostream.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.xradiostream.app.R
import com.xradiostream.app.theme.XRadioStreamTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Instrumented UI tests for [MainScreen] without a playback service connection. */
class MainScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun disconnectedState_displaysHeaderStatusAndDisabledPlayButton() {
        composeTestRule.setContent {
            XRadioStreamTheme {
                MainScreen(mediaController = null)
            }
        }

        val activity = composeTestRule.activity
        composeTestRule.onNodeWithText(activity.getString(R.string.app_name)).assertIsDisplayed()
        composeTestRule.onNodeWithText(activity.getString(R.string.status_disconnected)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(activity.getString(R.string.cd_play)).assertIsNotEnabled()
    }

    @Test
    fun settingsButton_invokesOnOpenSetup() {
        var openedSetup = false
        composeTestRule.setContent {
            XRadioStreamTheme {
                MainScreen(
                    mediaController = null,
                    onOpenSetup = { openedSetup = true },
                )
            }
        }

        val changeServerLabel = composeTestRule.activity.getString(R.string.cd_change_server)
        composeTestRule.onNodeWithContentDescription(changeServerLabel).performClick()
        assertTrue(openedSetup)
    }
}
