package com.example.expensetracker.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseTrackerViewModelTest {

    private lateinit var viewModel: ExpenseTrackerViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = ExpenseTrackerViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ── Initial state ──

    @Test
    fun initialState_hasDefaultMembers() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        val state = viewModel.uiState.value
        assertEquals(2, state.members.size)
        assertEquals("Alex", state.members[0].name)
        assertEquals(1L, state.members[0].id)
        assertEquals("Sam", state.members[1].name)
        assertEquals(2L, state.members[1].id)
        job.cancel()
    }

    @Test
    fun initialState_hasNoExpenses() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        assertTrue(viewModel.uiState.value.expenses.isEmpty())
        job.cancel()
    }

    @Test
    fun initialState_hasZeroBalances() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        val balances = viewModel.uiState.value.balances
        assertEquals(2, balances.size)
        balances.forEach { assertEquals(0L, it.netCents) }
        job.cancel()
    }

    // ── addMember ──

    @Test
    fun addMember_blankName_returnsFalse() {
        assertFalse(viewModel.addMember(""))
    }

    @Test
    fun addMember_whitespaceOnly_returnsFalse() {
        assertFalse(viewModel.addMember("   "))
    }

    @Test
    fun addMember_duplicateExactCase_returnsFalse() {
        assertFalse(viewModel.addMember("Alex"))
    }

    @Test
    fun addMember_duplicateDifferentCase_returnsFalse() {
        assertFalse(viewModel.addMember("alex"))
        assertFalse(viewModel.addMember("ALEX"))
    }

    @Test
    fun addMember_validUniqueName_returnsTrue() {
        assertTrue(viewModel.addMember("Taylor"))
    }

    @Test
    fun addMember_trimsWhitespace() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        assertTrue(viewModel.addMember("  Taylor  "))
        val member = viewModel.uiState.value.members.find { it.name == "Taylor" }
        assertEquals("Taylor", member?.name)
        job.cancel()
    }

    @Test
    fun addMember_addsToState() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addMember("Taylor")
        val members = viewModel.uiState.value.members
        assertEquals(3, members.size)
        assertEquals("Taylor", members[2].name)
        job.cancel()
    }

    @Test
    fun addMember_trimmedDuplicate_returnsFalse() {
        assertFalse(viewModel.addMember("  Alex  "))
    }

    @Test
    fun addMember_multipleUniqueMembers_allAdded() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        assertTrue(viewModel.addMember("Taylor"))
        assertTrue(viewModel.addMember("Jordan"))
        assertTrue(viewModel.addMember("Casey"))
        assertEquals(5, viewModel.uiState.value.members.size)
        job.cancel()
    }

    @Test
    fun addMember_assignsIncrementingIds() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addMember("Taylor")
        viewModel.addMember("Jordan")
        val members = viewModel.uiState.value.members
        assertEquals(3L, members[2].id)
        assertEquals(4L, members[3].id)
        job.cancel()
    }

    // ── addExpense – validation errors ──

    @Test
    fun addExpense_blankDescription_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "", amountInput = "10", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("Add a description for the expense.", (result as AddExpenseResult.Error).message)
    }

    @Test
    fun addExpense_whitespaceOnlyDescription_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "   ", amountInput = "10", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Error)
    }

    @Test
    fun addExpense_blankAmount_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("Enter a valid amount greater than 0.", (result as AddExpenseResult.Error).message)
    }

    @Test
    fun addExpense_nonNumericAmount_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "abc", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("Enter a valid amount greater than 0.", (result as AddExpenseResult.Error).message)
    }

    @Test
    fun addExpense_zeroAmount_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "0", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("Enter a valid amount greater than 0.", (result as AddExpenseResult.Error).message)
    }

    @Test
    fun addExpense_negativeAmount_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "-5", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("Enter a valid amount greater than 0.", (result as AddExpenseResult.Error).message)
    }

    @Test
    fun addExpense_nullPayer_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "10", paidById = null, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("Select who paid.", (result as AddExpenseResult.Error).message)
    }

    @Test
    fun addExpense_emptyParticipants_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "10", paidById = 1L, participantIds = emptySet())
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("Choose at least one participant.", (result as AddExpenseResult.Error).message)
    }

    @Test
    fun addExpense_nonExistentPayer_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "10", paidById = 999L, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("One or more selected members no longer exist.", (result as AddExpenseResult.Error).message)
    }

    @Test
    fun addExpense_nonExistentParticipant_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "10", paidById = 1L, participantIds = setOf(1L, 999L))
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("One or more selected members no longer exist.", (result as AddExpenseResult.Error).message)
    }

    // ── addExpense – success cases ──

    @Test
    fun addExpense_validInput_returnsSuccess() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "20.00", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Success)
    }

    @Test
    fun addExpense_validInput_addsExpenseToState() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "Dinner", amountInput = "50.00", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        val expenses = viewModel.uiState.value.expenses
        assertEquals(1, expenses.size)
        assertEquals("Dinner", expenses[0].description)
        assertEquals(5000L, expenses[0].amountCents)
        assertEquals(1L, expenses[0].paidById)
        assertEquals(listOf(1L, 2L), expenses[0].participantIds)
        job.cancel()
    }

    @Test
    fun addExpense_descriptionIsTrimmed() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "  Groceries  ", amountInput = "30", paidById = 1L, participantIds = setOf(1L))
        )
        assertEquals("Groceries", viewModel.uiState.value.expenses[0].description)
        job.cancel()
    }

    @Test
    fun addExpense_amountWithCommas_works() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Rent", amountInput = "1,000.50", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        assertTrue(result is AddExpenseResult.Success)
        assertEquals(100_050L, viewModel.uiState.value.expenses[0].amountCents)
        job.cancel()
    }

    @Test
    fun addExpense_amountRoundsToTwoDecimals() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "Snack", amountInput = "10.555", paidById = 1L, participantIds = setOf(1L))
        )
        assertEquals(1056L, viewModel.uiState.value.expenses[0].amountCents)
        job.cancel()
    }

    @Test
    fun addExpense_wholeNumberAmount_works() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "Coffee", amountInput = "5", paidById = 1L, participantIds = setOf(1L))
        )
        assertEquals(500L, viewModel.uiState.value.expenses[0].amountCents)
        job.cancel()
    }

    @Test
    fun addExpense_overflowAmount_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(
                description = "Huge",
                amountInput = "99999999999999999999",
                paidById = 1L,
                participantIds = setOf(1L)
            )
        )
        assertTrue(result is AddExpenseResult.Error)
        assertEquals("Enter a valid amount greater than 0.", (result as AddExpenseResult.Error).message)
    }

    @Test
    fun addExpense_participantsAreSorted() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "Trip", amountInput = "100", paidById = 1L, participantIds = setOf(2L, 1L))
        )
        assertEquals(listOf(1L, 2L), viewModel.uiState.value.expenses[0].participantIds)
        job.cancel()
    }

    @Test
    fun addExpense_assignsIncrementingIds() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "First", amountInput = "10", paidById = 1L, participantIds = setOf(1L))
        )
        viewModel.addExpense(
            NewExpenseInput(description = "Second", amountInput = "20", paidById = 1L, participantIds = setOf(1L))
        )
        val expenses = viewModel.uiState.value.expenses
        assertEquals(2, expenses.size)
        val ids = expenses.map { it.id }.toSet()
        assertTrue(ids.contains(1L))
        assertTrue(ids.contains(2L))
        job.cancel()
    }

    @Test
    fun addExpense_whitespaceOnlyAmount_returnsError() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "   ", paidById = 1L, participantIds = setOf(1L))
        )
        assertTrue(result is AddExpenseResult.Error)
    }

    // ── Balance computation ──

    @Test
    fun balances_evenSplit_twoMembers() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "100", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        val balances = viewModel.uiState.value.balances
        assertEquals(2, balances.size)
        val alexBalance = balances.first { it.member.name == "Alex" }
        val samBalance = balances.first { it.member.name == "Sam" }
        assertEquals(5000L, alexBalance.netCents)
        assertEquals(-5000L, samBalance.netCents)
        job.cancel()
    }

    @Test
    fun balances_unevenSplit_remainder() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addMember("Taylor")
        viewModel.addExpense(
            NewExpenseInput(description = "Dinner", amountInput = "100", paidById = 1L, participantIds = setOf(1L, 2L, 3L))
        )
        val balances = viewModel.uiState.value.balances
        val alexBalance = balances.first { it.member.name == "Alex" }
        val samBalance = balances.first { it.member.name == "Sam" }
        val taylorBalance = balances.first { it.member.name == "Taylor" }
        // 10000 cents / 3 = 3333 remainder 1 → first participant gets 3334
        // Alex paid 10000, owes 3334 → net = 10000 - 3334 = 6666
        assertEquals(6666L, alexBalance.netCents)
        assertEquals(-3333L, samBalance.netCents)
        assertEquals(-3333L, taylorBalance.netCents)
        job.cancel()
    }

    @Test
    fun balances_payerNotInParticipants() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "Gift", amountInput = "50", paidById = 1L, participantIds = setOf(2L))
        )
        val balances = viewModel.uiState.value.balances
        val alexBalance = balances.first { it.member.name == "Alex" }
        val samBalance = balances.first { it.member.name == "Sam" }
        // Alex paid 5000, not a participant → net = +5000
        assertEquals(5000L, alexBalance.netCents)
        // Sam owes entire 5000 → net = -5000
        assertEquals(-5000L, samBalance.netCents)
        job.cancel()
    }

    @Test
    fun balances_multipleExpenses_accumulate() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "100", paidById = 1L, participantIds = setOf(1L, 2L))
        )
        viewModel.addExpense(
            NewExpenseInput(description = "Dinner", amountInput = "60", paidById = 2L, participantIds = setOf(1L, 2L))
        )
        val balances = viewModel.uiState.value.balances
        val alexBalance = balances.first { it.member.name == "Alex" }
        val samBalance = balances.first { it.member.name == "Sam" }
        // Expense 1: Alex paid 10000, split 5000 each → Alex: +5000, Sam: -5000
        // Expense 2: Sam paid 6000, split 3000 each → Alex: -3000, Sam: +3000
        // Net: Alex = 5000 - 3000 = 2000, Sam = -5000 + 3000 = -2000
        assertEquals(2000L, alexBalance.netCents)
        assertEquals(-2000L, samBalance.netCents)
        job.cancel()
    }

    @Test
    fun balances_sortedByNetCentsDescending() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "Lunch", amountInput = "100", paidById = 2L, participantIds = setOf(1L, 2L))
        )
        val balances = viewModel.uiState.value.balances
        assertTrue(balances[0].netCents >= balances[1].netCents)
        assertEquals("Sam", balances[0].member.name)
        assertEquals("Alex", balances[1].member.name)
        job.cancel()
    }

    @Test
    fun balances_singleParticipantSameAsPayer_zeroNet() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "Personal", amountInput = "25", paidById = 1L, participantIds = setOf(1L))
        )
        val balances = viewModel.uiState.value.balances
        val alexBalance = balances.first { it.member.name == "Alex" }
        // Paid 2500, owes 2500 → net = 0
        assertEquals(0L, alexBalance.netCents)
        job.cancel()
    }

    // ── Expenses ordering in state ──

    @Test
    fun expenses_sortedByCreatedAtDescending() = runTest {
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        viewModel.addExpense(
            NewExpenseInput(description = "First", amountInput = "10", paidById = 1L, participantIds = setOf(1L))
        )
        Thread.sleep(10)
        viewModel.addExpense(
            NewExpenseInput(description = "Second", amountInput = "20", paidById = 1L, participantIds = setOf(1L))
        )
        val expenses = viewModel.uiState.value.expenses
        assertEquals(2, expenses.size)
        assertEquals("Second", expenses[0].description)
        assertEquals("First", expenses[1].description)
        job.cancel()
    }

    // ── Data class verification ──

    @Test
    fun member_dataClass_equality() {
        val m1 = Member(id = 1L, name = "Alex")
        val m2 = Member(id = 1L, name = "Alex")
        assertEquals(m1, m2)
        assertEquals(m1.hashCode(), m2.hashCode())
    }

    @Test
    fun member_dataClass_copy() {
        val m1 = Member(id = 1L, name = "Alex")
        val m2 = m1.copy(name = "Sam")
        assertEquals(1L, m2.id)
        assertEquals("Sam", m2.name)
    }

    @Test
    fun expense_dataClass_equality() {
        val ts = System.currentTimeMillis()
        val e1 = Expense(id = 1L, description = "Lunch", amountCents = 1000L, paidById = 1L, participantIds = listOf(1L, 2L), createdAtMillis = ts)
        val e2 = Expense(id = 1L, description = "Lunch", amountCents = 1000L, paidById = 1L, participantIds = listOf(1L, 2L), createdAtMillis = ts)
        assertEquals(e1, e2)
    }

    @Test
    fun expense_defaultCreatedAtMillis() {
        val before = System.currentTimeMillis()
        val expense = Expense(id = 1L, description = "Test", amountCents = 100L, paidById = 1L, participantIds = listOf(1L))
        val after = System.currentTimeMillis()
        assertTrue(expense.createdAtMillis in before..after)
    }

    @Test
    fun balance_dataClass_properties() {
        val member = Member(id = 1L, name = "Alex")
        val balance = Balance(member = member, netCents = 5000L)
        assertEquals(member, balance.member)
        assertEquals(5000L, balance.netCents)
    }

    @Test
    fun expenseTrackerUiState_defaultValues() {
        val state = ExpenseTrackerUiState()
        assertTrue(state.members.isEmpty())
        assertTrue(state.expenses.isEmpty())
        assertTrue(state.balances.isEmpty())
    }

    @Test
    fun newExpenseInput_properties() {
        val input = NewExpenseInput(
            description = "Test",
            amountInput = "10",
            paidById = 1L,
            participantIds = setOf(1L, 2L)
        )
        assertEquals("Test", input.description)
        assertEquals("10", input.amountInput)
        assertEquals(1L, input.paidById)
        assertEquals(setOf(1L, 2L), input.participantIds)
    }

    @Test
    fun newExpenseInput_nullPayer() {
        val input = NewExpenseInput(
            description = "Test",
            amountInput = "10",
            paidById = null,
            participantIds = setOf(1L)
        )
        assertEquals(null, input.paidById)
    }

    @Test
    fun addExpenseResult_success_isSingleton() {
        val a = AddExpenseResult.Success
        val b = AddExpenseResult.Success
        assertTrue(a === b)
    }

    @Test
    fun addExpenseResult_error_properties() {
        val error = AddExpenseResult.Error("Something went wrong")
        assertEquals("Something went wrong", error.message)
    }

    @Test
    fun addExpenseResult_error_equality() {
        val e1 = AddExpenseResult.Error("msg")
        val e2 = AddExpenseResult.Error("msg")
        assertEquals(e1, e2)
    }

    // ── Edge: amount with leading/trailing whitespace ──

    @Test
    fun addExpense_amountWithWhitespace_works() {
        val result = viewModel.addExpense(
            NewExpenseInput(description = "Taxi", amountInput = "  25.00  ", paidById = 1L, participantIds = setOf(1L))
        )
        assertTrue(result is AddExpenseResult.Success)
    }

    // ── uiState initial value before collection ──

    @Test
    fun uiState_initialValueBeforeCollection_isEmpty() {
        val state = viewModel.uiState.value
        assertTrue(state.members.isEmpty())
        assertTrue(state.expenses.isEmpty())
        assertTrue(state.balances.isEmpty())
    }
}
