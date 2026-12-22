package com.xradiostream.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Instrumented UI tests for [MainScreen] without a playback service connection. */
class MainScreenTest {

    @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setup() {
        composeTestRule.setContent { MainScreen(mediaController = null) }
    }

    /** The app name header is shown even when no controller is connected. */
    @Test
    fun appName_exists() {
        composeTestRule.onNodeWithText("XRadioStream").assertExists()
    }

    /** The disconnected status is shown when no controller is connected. */
    @Test
    fun disconnectedStatus_exists() {
        composeTestRule.onNodeWithText("Disconnected").assertExists()
    }
}
