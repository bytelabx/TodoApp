package com.example.todolist.ui

import com.example.todolist.data.SettingsRepository
import com.example.todolist.data.TodoEntity
import com.example.todolist.data.TodoRepository
import com.example.todolist.domain.CompletedMode
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModelTest {
    private val dispatcher: TestDispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-11-29T08:00:00Z"), ZoneOffset.UTC)
    private lateinit var repository: FakeRepository
    private lateinit var settings: FakeSettings
    private lateinit var viewModel: TodoViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeRepository()
        settings = FakeSettings()
        viewModel = TodoViewModel(repository, settings, clock)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun collectState(): Pair<Job, MutableList<MainUiState>> {
        val states = mutableListOf<MainUiState>()
        val job = CoroutineScope(dispatcher + SupervisorJob()).launch {
            viewModel.uiState.toList(states)
        }
        return job to states
    }

    @Test
    fun addTrimsAndClearsInput() = runTest(dispatcher) {
        val (job, states) = collectState()
        runCurrent()

        viewModel.onInputChange("  buy milk  ")
        runCurrent()
        viewModel.addTodo()
        runCurrent()

        val latest = states.last()
        assertEquals("", latest.inputText)
        assertEquals("buy milk", latest.groups.single().items.single().title)
        assertEquals(LocalDate.of(2026, 11, 29), latest.inputDate)
        job.cancel()
    }

    @Test
    fun blankInputDoesNotAdd() = runTest(dispatcher) {
        val (job, states) = collectState()
        runCurrent()

        viewModel.onInputChange("   ")
        runCurrent()
        viewModel.addTodo()
        runCurrent()

        assertTrue(states.last().groups.isEmpty())
        assertEquals("   ", states.last().inputText)
        job.cancel()
    }

    @Test
    fun rescheduleMovesItemToNewGroup() = runTest(dispatcher) {
        val (job, states) = collectState()
        runCurrent()

        viewModel.onInputChange("task")
        runCurrent()
        viewModel.addTodo()
        runCurrent()
        val todo = states.last().groups.single().items.single()

        viewModel.reschedule(todo, LocalDate.of(2026, 12, 1))
        runCurrent()

        val groups = states.last().groups
        assertEquals(1, groups.size)
        assertEquals(LocalDate.of(2026, 12, 1), groups.single().date)
        job.cancel()
    }

    @Test
    fun deleteEmitsRestorableEvent() = runTest(dispatcher) {
        val (job, states) = collectState()
        runCurrent()

        viewModel.onInputChange("task")
        runCurrent()
        viewModel.addTodo()
        runCurrent()
        val todo = states.last().groups.single().items.single()

        val events = mutableListOf<TodoEvent>()
        val eventJob = launch { viewModel.events.collect { events += it } }
        runCurrent()

        viewModel.delete(todo)
        runCurrent()

        assertTrue(events.single() is TodoEvent.Deleted)
        assertEquals(todo, (events.single() as TodoEvent.Deleted).todo)

        viewModel.restore(todo)
        runCurrent()
        assertEquals("task", states.last().groups.single().items.single().title)

        eventJob.cancel()
        job.cancel()
    }

    @Test
    fun setCompletedModeHidesCompletedItemsInMoveMode() = runTest(dispatcher) {
        val (job, states) = collectState()
        runCurrent()

        viewModel.onInputChange("task")
        runCurrent()
        viewModel.addTodo()
        runCurrent()
        val todo = states.last().groups.single().items.single()

        viewModel.toggleCompleted(todo)
        runCurrent()
        assertTrue(states.last().groups.isEmpty())

        viewModel.setCompletedMode(CompletedMode.KEEP_INLINE)
        runCurrent()
        val group = states.last().groups.single()
        assertEquals(1, group.items.size)
        assertNotNull(group.items.single().completedAt)
        job.cancel()
    }

    @Test
    fun refreshTodayUpdatesInputDateWhenItWasToday() = runTest(dispatcher) {
        val mutableClock = MutableClock(clock.instant(), ZoneOffset.UTC)
        val vm = TodoViewModel(repository, settings, mutableClock)
        val states = mutableListOf<MainUiState>()
        val scope = CoroutineScope(dispatcher + SupervisorJob())
        val job = scope.launch { vm.uiState.toList(states) }
        runCurrent()

        mutableClock.advance(Duration.ofDays(1))
        vm.refreshToday()
        runCurrent()

        assertEquals(LocalDate.of(2026, 11, 30), states.last().today)
        assertEquals(LocalDate.of(2026, 11, 30), states.last().inputDate)
        job.cancel()
        scope.cancel()
    }
}

private class FakeRepository : TodoRepository {
    private val items = MutableStateFlow<List<TodoEntity>>(emptyList())
    private var nextId = 1L

    override val todos: Flow<List<TodoEntity>> = items

    override suspend fun add(title: String, scheduledDate: LocalDate) {
        items.value = items.value + TodoEntity(
            id = nextId++,
            title = title,
            scheduledDate = scheduledDate.toEpochDay(),
            createdAt = nextId * 1000L,
        )
    }

    override suspend fun updateContent(todo: TodoEntity, title: String, scheduledDate: LocalDate) {
        items.value = items.value.map {
            if (it.id == todo.id) {
                it.copy(title = title, scheduledDate = scheduledDate.toEpochDay())
            } else {
                it
            }
        }
    }

    override suspend fun reschedule(todo: TodoEntity, scheduledDate: LocalDate) {
        items.value = items.value.map {
            if (it.id == todo.id) it.copy(scheduledDate = scheduledDate.toEpochDay()) else it
        }
    }

    override suspend fun setCompleted(todo: TodoEntity, completed: Boolean) {
        items.value = items.value.map {
            if (it.id == todo.id) {
                it.copy(completedAt = if (completed) 1234L else null)
            } else {
                it
            }
        }
    }

    override suspend fun delete(todo: TodoEntity) {
        items.value = items.value.filterNot { it.id == todo.id }
    }

    override suspend fun restore(todo: TodoEntity) {
        items.value = items.value + todo.copy(id = nextId++)
    }

    override suspend fun clearCompleted() {
        items.value = items.value.filter { it.completedAt == null }
    }
}

private class FakeSettings(
    initial: CompletedMode = CompletedMode.MOVE_TO_LIST,
) : SettingsRepository {
    private val mode = MutableStateFlow(initial)
    override val completedMode: Flow<CompletedMode> = mode

    override suspend fun setCompletedMode(mode: CompletedMode) {
        this.mode.value = mode
    }
}

private class MutableClock(
    private var current: Instant,
    private val zone: ZoneId,
) : Clock() {
    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = MutableClock(current, zone)

    override fun instant(): Instant = current

    fun advance(duration: Duration) {
        current = current.plus(duration)
    }
}
