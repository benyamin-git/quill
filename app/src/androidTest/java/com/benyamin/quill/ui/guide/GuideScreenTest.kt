package com.benyamin.quill.ui.guide

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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
        defaultSms: Boolean = false,
        sms: Boolean = false,
        notifications: Boolean = false,
        contacts: Boolean = true,
        battery: Boolean = false,
    ) = PermissionStatus(defaultSms, sms, notifications, contacts, battery)

    @Test
    fun firstRunListsFiveItemsInOrderAndReportsReadiness() {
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
        compose.onNodeWithText("Five things to set up.").assertIsDisplayed()
        compose.onNodeWithText("Reads messages here. Nothing is uploaded.").assertIsDisplayed()
        compose.onNodeWithText("1 of 5 ready").assertIsDisplayed()

        val rows = compose.onAllNodesWithTag("guide-item", useUnmergedTree = true)
        rows.assertCountEquals(5)
        listOf(
            "Default SMS app",
            "SMS access",
            "Notifications",
            "Contacts",
            "Unrestricted battery",
        ).forEachIndexed { index, title ->
            rows[index].assert(hasAnyDescendant(hasText(title)))
            rows[index].assertIsDisplayed()
        }

        compose.onAllNodesWithText("Allow").assertCountEquals(2)
        compose.onNodeWithText("Set default").assertExists()
        compose.onNodeWithText("Allowed").assertExists()
        compose.onNodeWithText("Settings").assertExists()

        compose.onNodeWithContentDescription("Set Quill as default SMS app").performClick()
        assertEquals(GuideItem.DEFAULT_SMS, requested)
        compose.onNodeWithContentDescription("Allow SMS access").performClick()
        assertEquals(GuideItem.SMS, requested)
        compose.onNodeWithContentDescription("Unrestricted battery settings").performClick()
        assertEquals(GuideItem.BATTERY, opened)
        compose.onNodeWithText("Continue anyway").assertIsDisplayed().performClick()
        assertTrue(continued)
    }

    @Test
    fun fromSettingsShowsABackArrow() {
        var backed = false
        compose.setContent {
            QuillTheme {
                GuideScreen(
                    status = status(
                        defaultSms = true,
                        sms = true,
                        notifications = true,
                        battery = true,
                    ),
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
                    status = status(
                        defaultSms = true,
                        sms = true,
                        notifications = true,
                        contacts = true,
                        battery = true,
                    ),
                    requested = emptySet(),
                    fromSettings = false,
                    onRequest = {},
                    onOpenSettings = {},
                    onContinue = {},
                    onBack = null,
                )
            }
        }

        compose.onNodeWithText("5 of 5 ready").assertIsDisplayed()
        compose.onAllNodesWithText("Allowed").assertCountEquals(5)
        compose.onAllNodesWithText("Allow").assertCountEquals(0)
        compose.onNodeWithText("Set default").assertDoesNotExist()
        compose.onNodeWithText("Settings").assertDoesNotExist()
    }
}
