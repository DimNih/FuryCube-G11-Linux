package com.dimnih.furycubeg11

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class HubUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun canNavigateAllSixTabsWithoutCrash() {
        rule.onNodeWithText("FURYCUBE G11").assertIsDisplayed()
        listOf("Connect", "DPI", "Sensor", "Light", "Macros", "Buttons").forEach { tab ->
            rule.onNodeWithText(tab).performClick()
        }
        rule.onNodeWithText("Interactive Mouse Map").assertIsDisplayed()
    }
}

