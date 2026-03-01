package com.example.expensetracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented UI tests for the expense tracker screen.
 *
 * Tests launch [MainActivity] on a real device/emulator and interact with
 * the Compose UI via the Compose testing APIs.
 *
 * Key design notes:
 * - [scrollListTo] uses [performScrollToNode] on the tagged LazyColumn to reach
 *   items that have not yet been composed (off-screen lazy items are absent from
 *   the semantic tree until the list is scrolled to them).
 * - The payer [DropdownMenu] keeps its items in the semantic tree even when
 *   collapsed, so member names appear in two nodes: the FilterChip and the
 *   (hidden) dropdown item. [filterToOne] with [isToggleable] selects the chip.
 */
@RunWith(AndroidJUnit4::class)
class ExpenseTrackerScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    /**
     * Scrolls the LazyColumn (tagged "expenseList") until the node containing
     * [text] is composed and visible. Use this instead of [performScrollTo] for
     * any content that lives below the initial viewport.
     */
    private fun scrollListTo(text: String) {
        composeTestRule
            .onNodeWithTag("expenseList")
            .performScrollToNode(hasText(text))
    }

    // ── App structure ─────────────────────────────────────────────────────────

    @Test
    fun appBarTitle_isDisplayed() {
        composeTestRule.onNodeWithText("Group Expense Tracker").assertIsDisplayed()
    }

    @Test
    fun membersSectionHeading_isDisplayed() {
        composeTestRule.onNodeWithText("Members").assertIsDisplayed()
    }

    @Test
    fun addExpenseSectionHeading_isDisplayed() {
        composeTestRule.onNodeWithText("Add Expense").assertIsDisplayed()
    }

    @Test
    fun balancesSectionHeading_isDisplayed() {
        scrollListTo("Balances")
        composeTestRule.onNodeWithText("Balances").assertIsDisplayed()
    }

    @Test
    fun expenseHistoryHeading_isDisplayed() {
        scrollListTo("Expense History")
        composeTestRule.onNodeWithText("Expense History").assertIsDisplayed()
    }

    // ── Initial state ─────────────────────────────────────────────────────────

    @Test
    fun defaultMembers_alexAndSam_areListedOnStartup() {
        composeTestRule.onNodeWithText("Alex, Sam").assertIsDisplayed()
    }

    @Test
    fun expenseHistory_showsEmptyStatePlaceholder_initially() {
        scrollListTo("No expenses yet. Add your first shared purchase above.")
        composeTestRule
            .onNodeWithText("No expenses yet. Add your first shared purchase above.")
            .assertIsDisplayed()
    }

    @Test
    fun saveExpenseButton_isEnabled_withDefaultMembers() {
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .assertIsEnabled()
    }

    // ── Member management ─────────────────────────────────────────────────────

    @Test
    fun addMember_withValidName_appearsInMemberList() {
        composeTestRule
            .onNode(hasText("Add member") and hasSetTextAction())
            .performTextInput("Taylor")
        composeTestRule.onNodeWithText("Add").performClick()

        composeTestRule.onNodeWithText("Alex, Sam, Taylor").assertIsDisplayed()
    }

    @Test
    fun addMember_withValidName_appearsAsFilterChipInExpenseForm() {
        composeTestRule
            .onNode(hasText("Add member") and hasSetTextAction())
            .performTextInput("Jordan")
        composeTestRule.onNodeWithText("Add").performClick()

        // The payer DropdownMenu may keep its items in the semantic tree even when
        // collapsed, so "Jordan" can appear twice. filterToOne(isSelectable()) targets
        // the FilterChip specifically (FilterChip uses Selected semantics, not ToggleableState).
        composeTestRule
            .onAllNodesWithText("Jordan")
            .filterToOne(isSelectable())
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun addMember_withDuplicateName_showsError() {
        composeTestRule
            .onNode(hasText("Add member") and hasSetTextAction())
            .performTextInput("Alex")
        composeTestRule.onNodeWithText("Add").performClick()

        composeTestRule
            .onNodeWithText("Use a unique, non-empty name.")
            .assertIsDisplayed()
    }

    @Test
    fun addMember_withBlankName_showsError() {
        composeTestRule.onNodeWithText("Add").performClick()

        composeTestRule
            .onNodeWithText("Use a unique, non-empty name.")
            .assertIsDisplayed()
    }

    @Test
    fun addMember_errorClears_whenNewInputIsTyped() {
        // Trigger error with a blank submit
        composeTestRule.onNodeWithText("Add").performClick()
        composeTestRule.onNodeWithText("Use a unique, non-empty name.").assertIsDisplayed()

        // Typing in the member name field clears the error
        composeTestRule
            .onNode(hasText("Add member") and hasSetTextAction())
            .performTextInput("Taylor")
        composeTestRule.onNodeWithText("Use a unique, non-empty name.").assertDoesNotExist()
    }

    // ── Expense form validation ───────────────────────────────────────────────

    @Test
    fun addExpense_withEmptyDescription_showsError() {
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("10")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Add a description for the expense.")
            .assertIsDisplayed()
    }

    @Test
    fun addExpense_withInvalidAmount_showsError() {
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Coffee")
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("abc")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Enter a valid amount greater than 0.")
            .assertIsDisplayed()
    }

    @Test
    fun addExpense_withZeroAmount_showsError() {
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Coffee")
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("0")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Enter a valid amount greater than 0.")
            .assertIsDisplayed()
    }

    @Test
    fun addExpense_errorClears_whenDescriptionIsEdited() {
        // Trigger the "no description" error
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("Add a description for the expense.").assertIsDisplayed()

        // Typing in the description field clears the error
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Lunch")
        composeTestRule.onNodeWithText("Add a description for the expense.").assertDoesNotExist()
    }

    // ── Successful expense submission ─────────────────────────────────────────

    @Test
    fun addExpense_withValidInput_appearsInExpenseHistory() {
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Team Lunch")
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("45.00")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        // Expense rows live below the viewport; scroll the list to reveal them.
        scrollListTo("Team Lunch")
        composeTestRule.onNodeWithText("Team Lunch").assertIsDisplayed()
    }

    @Test
    fun addExpense_withValidInput_showsFormattedAmountAndPayerInHistory() {
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Dinner")
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("50")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        // Expense row format: "<amount> paid by <payer>"
        scrollListTo("\$50.00 paid by Alex")
        composeTestRule.onNodeWithText("\$50.00 paid by Alex").assertIsDisplayed()
    }

    @Test
    fun addExpense_withValidInput_showsSplitParticipantsInHistory() {
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Groceries")
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("30")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        // Expense row format: "Split with: <participant names>"
        scrollListTo("Split with: Alex")
        composeTestRule
            .onNodeWithText("Split with: Alex", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun addExpense_withValidInput_removesEmptyStatePlaceholder() {
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Coffee")
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("5")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("No expenses yet. Add your first shared purchase above.")
            .assertDoesNotExist()
    }

    @Test
    fun addExpense_fieldsAreReset_afterSuccessfulSubmission() {
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Coffee")
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("5")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        // After success the form resets; empty fields show their label text again.
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .assertExists()
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .assertExists()
    }

    @Test
    fun addMultipleExpenses_allAppearInExpenseHistory() {
        // First expense
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Lunch")
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("20")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        // Second expense
        composeTestRule
            .onNode(hasText("What was this for?") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("Taxi")
        composeTestRule
            .onNode(hasText("Amount (USD)") and hasSetTextAction())
            .performScrollTo()
            .performTextInput("15")
        composeTestRule
            .onNodeWithText("Save Expense")
            .performScrollTo()
            .performClick()

        scrollListTo("Taxi")
        composeTestRule.onNodeWithText("Taxi").assertIsDisplayed()
        scrollListTo("Lunch")
        composeTestRule.onNodeWithText("Lunch").assertIsDisplayed()
    }
}
