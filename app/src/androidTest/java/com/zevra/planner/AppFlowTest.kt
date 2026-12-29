package com.zevra.planner

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Runs on a phone or emulator: ./gradlew connectedDebugAndroidTest */
@RunWith(AndroidJUnit4::class)
class AppFlowTest {
    private val compose = createAndroidComposeRule<MainActivity>()

    /** Skips the introduction, which has to happen before the app opens. */
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putBoolean("onboarded", true).commit()
        }
    }).around(compose)

    private fun waitFor(text: String) = compose.waitUntil(8_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test fun everyMainPageOpens() {
        waitFor("Needs attention")
        listOf("Events" to "Coming up", "Calendar" to "Month", "Team" to "All events", "Profile" to "Look and colours", "Home" to "Needs attention").forEach { (tab, sign) ->
            compose.onAllNodesWithText(tab).onFirst().performClick()
            waitFor(sign)
        }
    }

    @Test fun createEventChecksTheFormFirst() {
        waitFor("Needs attention")
        compose.onNodeWithContentDescription("Add event").performClick()
        waitFor("What are you planning?")
        compose.onNodeWithText("Continue").performClick()
        compose.onNodeWithText("Choose what you're planning").assertIsDisplayed()
        compose.onNodeWithText("Birthday").performClick()
        compose.onNodeWithText("Continue").performClick()
        waitFor("The basics")
        compose.onNode(hasSetTextAction() and hasText("Event name")).performTextInput("Test party")
        compose.onNodeWithText("Continue").performClick()
        waitFor("Choose a date")
    }
}
