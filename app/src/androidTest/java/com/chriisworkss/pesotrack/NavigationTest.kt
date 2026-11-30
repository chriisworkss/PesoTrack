package com.chriisworkss.pesotrack

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun addsExpenseAndNavigatesThroughCoreTabs() {
        val title = "QA expense ${com.chriisworkss.pesotrack.data.newId().take(6)}"
        compose.waitUntil(30_000) { compose.onAllNodesWithContentDescription("Add transaction").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Add transaction").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Enter a title.").assertIsDisplayed()
        compose.onNodeWithText("Title").performScrollTo().performTextInput(title)
        compose.onNodeWithText("Amount (PHP)").performTextInput("42.15")
        compose.onNodeWithText("Select category").performScrollTo().performClick()
        compose.onNodeWithText("Food and dining").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Save").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Transactions").performClick()
        compose.onNodeWithText(title).assertIsDisplayed().performClick()
        compose.onNodeWithText("Edit").assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Budgets").performClick()
        compose.onNodeWithContentDescription("New budget").assertIsDisplayed()
        compose.onNodeWithText("Insights").performClick()
        compose.onNodeWithText("Income vs. expenses").assertIsDisplayed()
        compose.onNodeWithText("More").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Financial calendar"))
        compose.onNodeWithText("Financial calendar").performClick()
        compose.onNodeWithText("Financial calendar").assertIsDisplayed()
    }
}
