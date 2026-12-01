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

    @Test fun balanceVisibilitySurvivesActivityRecreation() {
        compose.waitUntil(30_000) {
            compose.onAllNodesWithContentDescription("Hide balances").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Hide balances").performClick()
        compose.onNodeWithText("Balance hidden").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(15_000) {
            compose.onAllNodesWithContentDescription("Show balances").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Balance hidden").assertIsDisplayed()
        compose.onNodeWithContentDescription("Show balances").performClick()
        compose.onNodeWithText("Balance hidden").assertDoesNotExist()
    }

    @Test fun browsesPlanningAndUtilityScreensAndEditors() {
        compose.waitUntil(30_000) {
            compose.onAllNodesWithContentDescription("Add transaction").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Budgets").performClick()
        compose.onNodeWithText("Monthly overview").assertIsDisplayed()
        compose.onNodeWithContentDescription("New budget").performClick()
        compose.onNodeWithText("Custom dates").performScrollTo().performClick()
        compose.onNodeWithText("Start (YYYY-MM-DD)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("More").performClick()

        val screens = listOf(
            Triple("Wallets", "New wallet", "Opening balance (PHP)"),
            Triple("Categories", "New category", "Color"),
            Triple("Savings goals", "New goal", "Target amount (PHP)"),
            Triple("Bills & subscriptions", "Schedule payment", "Next due (YYYY-MM-DD)"),
            Triple("Financial calendar", null, null),
            Triple("Reports & backup", null, null),
            Triple("Settings", null, null)
        )
        for ((title, editor, field) in screens) {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(title))
            compose.onNodeWithText(title).performClick()
            compose.onNodeWithText(title).assertIsDisplayed()
            if (editor != null && field != null) {
                compose.onNodeWithContentDescription(editor).performClick()
                compose.onNodeWithText(field).performScrollTo().assertIsDisplayed()
                compose.onNodeWithText("Cancel").performClick()
            }
            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithText("Manage your money").assertIsDisplayed()
        }
    }
}
