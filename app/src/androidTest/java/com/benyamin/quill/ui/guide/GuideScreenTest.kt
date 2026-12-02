package com.benyamin.quill.ui.guide

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.permissions.PermissionStatus
import com.benyamin.quill.ui.theme.QuillTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GuideScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun status(
        sms: Boolean = false,
        notifications: Boolean = false,
        contacts: Boolean = true,
        battery: Boolean = false,
    ) = PermissionStatus(sms, notifications, contacts, battery)

    @Test
    fun firstRunListsFourItemsAndReportsReadiness() {
        var requested: GuideItem? = null
        var opened: GuideItem? = null
        var continued = false
        compose.setContent {
            QuillTheme {
                GuideScreen(
                    status = status(),
                    requested = emptySet(),
                    fromSettings = false,
                    onRequest = { requested = it },
                    onOpenSettings = { opened = it },
                    onContinue = { continued = true },
                    onBack = null,
                )
            }
        }

        compose.onNodeWithText("FIRST RUN").assertIsDisplayed()
        compose.onNodeWithText("Four things before Quill can work.").assertIsDisplayed()
        compose.onNodeWithText("1 of 4 ready").assertIsDisplayed()
        compose.onNodeWithText("SMS access").assertIsDisplayed()
        compose.onNodeWithText("Notifications").assertIsDisplayed()
        compose.onNodeWithText("Contacts").assertIsDisplayed()
        compose.onNodeWithText("Unrestricted battery").assertIsDisplayed()
        compose.onAllNodesWithText("Allow").assertCountEquals(2)
        compose.onNodeWithText("Allowed").assertExists()
        compose.onNodeWithText("Settings").assertExists()

        compose.onNodeWithContentDescription("Allow SMS access").performClick()
        assertEquals(GuideItem.SMS, requested)
        compose.onNodeWithContentDescription("Unrestricted battery settings").performClick()
        assertEquals(GuideItem.BATTERY, opened)
        compose.onNodeWithText("Continue anyway").performClick()
        assertTrue(continued)
    }

    @Test
    fun fromSettingsShowsABackArrow() {
        var backed = false
        compose.setContent {
            QuillTheme {
                GuideScreen(
                    status = status(sms = true, notifications = true, battery = true),
                    requested = emptySet(),
                    fromSettings = true,
                    onRequest = {},
                    onOpenSettings = {},
                    onContinue = {},
                    onBack = { backed = true },
                )
            }
        }

        compose.onNodeWithText("SETUP").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").performClick()
        assertTrue(backed)
    }

    @Test
    fun grantedItemsShowTheCheckState() {
        compose.setContent {
            QuillTheme {
                GuideScreen(
                    status = status(sms = true, notifications = true, contacts = true, battery = true),
                    requested = emptySet(),
                    fromSettings = false,
                    onRequest = {},
                    onOpenSettings = {},
                    onContinue = {},
                    onBack = null,
                )
            }
        }

        compose.onNodeWithText("4 of 4 ready").assertIsDisplayed()
        compose.onAllNodesWithText("Allowed").assertCountEquals(4)
        compose.onAllNodesWithText("Allow").assertCountEquals(0)
        compose.onNodeWithText("Settings").assertDoesNotExist()
    }
}
