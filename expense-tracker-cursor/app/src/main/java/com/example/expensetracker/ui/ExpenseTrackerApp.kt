package com.example.expensetracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseTrackerApp(viewModel: ExpenseTrackerViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Group Expense Tracker") }
            )
        }
    ) { paddingValues ->
        ExpenseTrackerScreen(
            state = state,
            onAddMember = viewModel::addMember,
            onAddExpense = viewModel::addExpense,
            modifier = Modifier.padding(paddingValues)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseTrackerScreen(
    state: ExpenseTrackerUiState,
    onAddMember: (String) -> Boolean,
    onAddExpense: (NewExpenseInput) -> AddExpenseResult,
    modifier: Modifier = Modifier
) {
    var memberName by rememberSaveable { mutableStateOf("") }
    var memberError by rememberSaveable { mutableStateOf<String?>(null) }

    var description by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var selectedPayerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedParticipants by remember { mutableStateOf(setOf<Long>()) }
    var expenseError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.members) {
        if (selectedPayerId !in state.members.map { it.id }) {
            selectedPayerId = state.members.firstOrNull()?.id
        }
        selectedParticipants = selectedParticipants.filterTo(mutableSetOf()) { id ->
            state.members.any { it.id == id }
        }
        if (selectedParticipants.isEmpty()) {
            selectedPayerId?.let { selectedParticipants = setOf(it) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().semantics { testTag = "expenseList" },
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ElevatedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Members", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (state.members.isEmpty()) "Add members to start tracking." else state.members.joinToString { it.name },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(0.75f),
                            value = memberName,
                            onValueChange = {
                                memberName = it
                                memberError = null
                            },
                            label = { Text("Add member") },
                            singleLine = true
                        )
                        TextButton(
                            onClick = {
                                val added = onAddMember(memberName)
                                if (added) {
                                    memberName = ""
                                    memberError = null
                                } else {
                                    memberError = "Use a unique, non-empty name."
                                }
                            }
                        ) {
                            Text("Add")
                        }
                    }
                    if (memberError != null) {
                        Text(
                            text = memberError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            ElevatedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Add Expense", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = description,
                        onValueChange = {
                            description = it
                            expenseError = null
                        },
                        label = { Text("What was this for?") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = amount,
                        onValueChange = {
                            amount = it
                            expenseError = null
                        },
                        label = { Text("Amount (USD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text("Paid by", style = MaterialTheme.typography.labelLarge)
                    MemberDropdown(
                        members = state.members,
                        selectedId = selectedPayerId,
                        onSelect = {
                            selectedPayerId = it
                            expenseError = null
                        }
                    )

                    Text("Split with", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.members.forEach { member ->
                            val isSelected = member.id in selectedParticipants
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedParticipants = if (isSelected) {
                                        selectedParticipants - member.id
                                    } else {
                                        selectedParticipants + member.id
                                    }
                                    expenseError = null
                                },
                                label = { Text(member.name) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            when (
                                val result = onAddExpense(
                                    NewExpenseInput(
                                        description = description,
                                        amountInput = amount,
                                        paidById = selectedPayerId,
                                        participantIds = selectedParticipants
                                    )
                                )
                            ) {
                                is AddExpenseResult.Success -> {
                                    description = ""
                                    amount = ""
                                    expenseError = null
                                }

                                is AddExpenseResult.Error -> expenseError = result.message
                            }
                        },
                        enabled = state.members.isNotEmpty()
                    ) {
                        Text("Save Expense")
                    }

                    if (expenseError != null) {
                        Text(
                            text = expenseError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            ElevatedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Balances", style = MaterialTheme.typography.titleMedium)
                    if (state.balances.isEmpty()) {
                        Text("No balances yet.")
                    } else {
                        state.balances.forEach { balance ->
                            val color = when {
                                balance.netCents > 0 -> Color(0xFF0D7A3A)
                                balance.netCents < 0 -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(balance.member.name)
                                Text(
                                    text = formatCents(balance.netCents),
                                    color = color,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Expense History", style = MaterialTheme.typography.titleMedium)
        }

        if (state.expenses.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Text(
                        text = "No expenses yet. Add your first shared purchase above.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.expenses, key = { it.id }) { expense ->
                ExpenseRow(expense = expense, members = state.members)
            }
        }
    }
}

@Composable
private fun MemberDropdown(
    members: List<Member>,
    selectedId: Long?,
    onSelect: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = members.firstOrNull { it.id == selectedId }?.name ?: "Select member"

    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = members.isNotEmpty()) {
            Text(selectedName)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            members.forEach { member ->
                DropdownMenuItem(
                    text = { Text(member.name) },
                    onClick = {
                        expanded = false
                        onSelect(member.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun ExpenseRow(expense: Expense, members: List<Member>) {
    val payerName = members.firstOrNull { it.id == expense.paidById }?.name ?: "Unknown"
    val splitNames = expense.participantIds.mapNotNull { id ->
        members.firstOrNull { it.id == id }?.name
    }

    ElevatedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = expense.description, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "${formatCents(expense.amountCents)} paid by $payerName",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Split with: ${splitNames.joinToString()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun formatCents(cents: Long): String {
    val currency = NumberFormat.getCurrencyInstance(Locale.US)
    val absolute = kotlin.math.abs(cents).toDouble() / 100.0
    return if (cents < 0) {
        "-${currency.format(absolute)}"
    } else {
        currency.format(absolute)
    }
}

@Preview(showBackground = true)
@Composable
private fun ExpenseTrackerPreview() {
    val previewState = ExpenseTrackerUiState(
        members = listOf(
            Member(id = 1, name = "Alex"),
            Member(id = 2, name = "Sam"),
            Member(id = 3, name = "Taylor")
        ),
        expenses = listOf(
            Expense(
                id = 1,
                description = "Groceries",
                amountCents = 8_450,
                paidById = 1,
                participantIds = listOf(1, 2, 3)
            )
        ),
        balances = listOf(
            Balance(Member(1, "Alex"), 5_634),
            Balance(Member(2, "Sam"), -2_817),
            Balance(Member(3, "Taylor"), -2_817)
        )
    )

    ExpenseTrackerScreen(
        state = previewState,
        onAddMember = { true },
        onAddExpense = { AddExpenseResult.Success }
    )
}
