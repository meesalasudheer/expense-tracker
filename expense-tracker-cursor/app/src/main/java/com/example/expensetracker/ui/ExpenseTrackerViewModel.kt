package com.example.expensetracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.math.RoundingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class Member(
    val id: Long,
    val name: String
)

data class Expense(
    val id: Long,
    val description: String,
    val amountCents: Long,
    val paidById: Long,
    val participantIds: List<Long>,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class Balance(
    val member: Member,
    val netCents: Long
)

data class ExpenseTrackerUiState(
    val members: List<Member> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val balances: List<Balance> = emptyList()
)

data class NewExpenseInput(
    val description: String,
    val amountInput: String,
    val paidById: Long?,
    val participantIds: Set<Long>
)

sealed interface AddExpenseResult {
    data object Success : AddExpenseResult
    data class Error(val message: String) : AddExpenseResult
}

class ExpenseTrackerViewModel : ViewModel() {
    private val members = MutableStateFlow(
        listOf(
            Member(id = 1L, name = "Alex"),
            Member(id = 2L, name = "Sam")
        )
    )
    private val expenses = MutableStateFlow(emptyList<Expense>())

    private var nextMemberId = 3L
    private var nextExpenseId = 1L

    val uiState: StateFlow<ExpenseTrackerUiState> = combine(members, expenses) { currentMembers, currentExpenses ->
        ExpenseTrackerUiState(
            members = currentMembers,
            expenses = currentExpenses.sortedByDescending { it.createdAtMillis },
            balances = computeBalances(currentMembers, currentExpenses)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseTrackerUiState()
    )

    fun addMember(name: String): Boolean {
        val normalized = name.trim()
        if (normalized.isBlank()) return false

        val exists = members.value.any { it.name.equals(normalized, ignoreCase = true) }
        if (exists) return false

        members.update { it + Member(id = nextMemberId++, name = normalized) }
        return true
    }

    fun addExpense(input: NewExpenseInput): AddExpenseResult {
        val description = input.description.trim()
        if (description.isBlank()) return AddExpenseResult.Error("Add a description for the expense.")

        val amountCents = parseAmountToCents(input.amountInput)
            ?: return AddExpenseResult.Error("Enter a valid amount greater than 0.")

        val payerId = input.paidById
            ?: return AddExpenseResult.Error("Select who paid.")

        if (input.participantIds.isEmpty()) {
            return AddExpenseResult.Error("Choose at least one participant.")
        }

        val memberIds = members.value.map { it.id }.toSet()
        if (payerId !in memberIds || input.participantIds.any { it !in memberIds }) {
            return AddExpenseResult.Error("One or more selected members no longer exist.")
        }

        val expense = Expense(
            id = nextExpenseId++,
            description = description,
            amountCents = amountCents,
            paidById = payerId,
            participantIds = input.participantIds.toList().sorted()
        )
        expenses.update { it + expense }
        return AddExpenseResult.Success
    }

    private fun parseAmountToCents(amountInput: String): Long? {
        val cleaned = amountInput.trim().replace(",", "")
        if (cleaned.isBlank()) return null

        return try {
            val decimal = cleaned.toBigDecimal().setScale(2, RoundingMode.HALF_UP)
            if (decimal <= java.math.BigDecimal.ZERO) return null
            decimal.movePointRight(2).longValueExact()
        } catch (_: NumberFormatException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    private fun computeBalances(currentMembers: List<Member>, currentExpenses: List<Expense>): List<Balance> {
        val running = currentMembers.associate { it.id to 0L }.toMutableMap()

        currentExpenses.forEach { expense ->
            if (expense.participantIds.isEmpty()) return@forEach

            val totalParticipants = expense.participantIds.size
            val split = expense.amountCents / totalParticipants
            val remainder = expense.amountCents % totalParticipants

            expense.participantIds.forEachIndexed { index, participantId ->
                val share = split + if (index < remainder) 1L else 0L
                running[participantId] = (running[participantId] ?: 0L) - share
            }

            running[expense.paidById] = (running[expense.paidById] ?: 0L) + expense.amountCents
        }

        return currentMembers
            .map { member -> Balance(member = member, netCents = running[member.id] ?: 0L) }
            .sortedByDescending { it.netCents }
    }
}
