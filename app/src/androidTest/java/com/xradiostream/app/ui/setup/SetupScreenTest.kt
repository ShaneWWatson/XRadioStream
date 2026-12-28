package com.xradiostream.app.ui.setup

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.xradiostream.app.R
import com.xradiostream.app.data.StreamConfig
import com.xradiostream.app.theme.XRadioStreamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** Instrumented UI tests for [SetupScreen] validation, preview, and saving. */
class SetupScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun submittingEmptyForm_showsValidationErrorsAndDoesNotSave() {
        var savedConfig: StreamConfig? = null
        composeTestRule.setContent {
            XRadioStreamTheme {
                SetupScreen(onSave = { savedConfig = it })
            }
        }

        val activity = composeTestRule.activity
        composeTestRule.onNodeWithText(activity.getString(R.string.setup_save_button)).performClick()

        composeTestRule.onNodeWithText(activity.getString(R.string.setup_address_error)).assertIsDisplayed()
        composeTestRule.onNodeWithText(activity.getString(R.string.setup_port_error)).assertIsDisplayed()
        assertNull(savedConfig)
    }

    @Test
    fun enteringValidConfig_showsPreviewAndSavesTrimmedConfig() {
        var savedConfig: StreamConfig? = null
        composeTestRule.setContent {
            XRadioStreamTheme {
                SetupScreen(onSave = { savedConfig = it })
            }
        }

        val activity = composeTestRule.activity
        composeTestRule.onNodeWithText(activity.getString(R.string.setup_address_placeholder))
            .performTextInput("radio.example.com")
        composeTestRule.onNodeWithText(activity.getString(R.string.setup_port_placeholder))
            .performTextInput("8443")

        composeTestRule.onNodeWithText("https://radio.example.com:8443/stream").assertIsDisplayed()
        composeTestRule.onNodeWithText(activity.getString(R.string.setup_save_button)).performClick()

        assertEquals(
            StreamConfig(
                useHttps = true,
                host = "radio.example.com",
                port = "8443",
                mountPath = "stream",
            ),
            savedConfig,
        )
    }
}
