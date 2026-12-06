package com.example.todolist.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todolist.R
import com.example.todolist.data.TodoEntity
import com.example.todolist.ui.components.AddTodoBar
import com.example.todolist.ui.components.EditTodoDialog
import com.example.todolist.ui.components.EmptyState
import com.example.todolist.ui.components.GroupHeader
import com.example.todolist.ui.components.TodoDatePickerDialog
import com.example.todolist.ui.components.TodoRow
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: TodoViewModel,
    onOpenCompleted: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var reschedulingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var showInputDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is TodoEvent.Deleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.deleted),
                        actionLabel = context.getString(R.string.undo),
                        withDismissAction = true,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.restore(event.todo)
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.main_title)) },
                actions = {
                    TextButton(onClick = onOpenCompleted) {
                        Text(stringResource(R.string.completed_entry))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings),
                        )
                    }
                },
            )
        },
        bottomBar = {
            AddTodoBar(
                text = state.inputText,
                date = state.inputDate,
                today = state.today,
                onTextChange = viewModel::onInputChange,
                onDateClick = { showInputDatePicker = true },
                onAdd = viewModel::addTodo,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when {
            state.loading -> Unit
            !state.hasAnyTodos -> EmptyState(
                text = stringResource(R.string.empty_todos),
                modifier = Modifier.padding(innerPadding),
            )
            state.groups.isEmpty() -> EmptyState(
                text = stringResource(R.string.all_done),
                modifier = Modifier.padding(innerPadding),
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                state.groups.forEach { group ->
                    item(key = "header-${group.date}") {
                        GroupHeader(group = group, today = state.today)
                    }
                    items(items = group.items, key = { it.id }) { todo ->
                        TodoRow(
                            todo = todo,
                            today = state.today,
                            isOverdue = group.isOverdue,
                            onToggle = { viewModel.toggleCompleted(todo) },
                            onClick = { editingTodo = todo },
                            onDateClick = { reschedulingTodo = todo },
                            onDelete = { viewModel.delete(todo) },
                        )
                    }
                }
            }
        }
    }

    if (showInputDatePicker) {
        TodoDatePickerDialog(
            initialDate = state.inputDate,
            onDismiss = { showInputDatePicker = false },
            onConfirm = {
                viewModel.onInputDateChange(it)
                showInputDatePicker = false
            },
        )
    }

    reschedulingTodo?.let { todo ->
        TodoDatePickerDialog(
            initialDate = LocalDate.ofEpochDay(todo.scheduledDate),
            onDismiss = { reschedulingTodo = null },
            onConfirm = {
                viewModel.reschedule(todo, it)
                reschedulingTodo = null
            },
        )
    }

    editingTodo?.let { todo ->
        EditTodoDialog(
            todo = todo,
            today = state.today,
            onDismiss = { editingTodo = null },
            onSave = { title, date ->
                viewModel.updateTodo(todo, title, date)
                editingTodo = null
            },
            onDelete = {
                viewModel.delete(todo)
                editingTodo = null
            },
        )
    }
}
