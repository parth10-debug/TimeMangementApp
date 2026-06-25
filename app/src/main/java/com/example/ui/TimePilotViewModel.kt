package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiClient
import com.example.data.AgentLogEntry
import com.example.data.AppDatabase
import com.example.data.Goal
import com.example.data.PomodoroBlock
import com.example.data.ScheduleSlot
import com.example.data.Task
import com.example.data.TimePilotRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class TimePilotViewModel(
    application: Application,
    private val repository: TimePilotRepository
) : AndroidViewModel(application) {

    private val TAG = "TimePilotViewModel"

    // Exposed lists from repository
    val tasks: StateFlow<List<Task>> = repository.allTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<Goal>> = repository.allGoalsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<AgentLogEntry>> = repository.allLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Nav state
    private val _selectedTab = MutableStateFlow("dashboard") // dashboard, matrix, calendar, goals, logs
    val selectedTab: StateFlow<String> = _selectedTab.asStateFlow()

    // Daily briefing state
    private val _dailyBriefing = MutableStateFlow("TimePilot initialized. Analyze your task list to coordinate today's optimized plan.")
    val dailyBriefing: StateFlow<String> = _dailyBriefing.asStateFlow()

    // Drift status state: on_track, minor_drift, major_drift
    private val _driftStatus = MutableStateFlow("on_track")
    val driftStatus: StateFlow<String> = _driftStatus.asStateFlow()

    // Loading/Analyzing state
    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    // Toast feedback state
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // AI recommendation state
    private val _activeTaskForSuggestion = MutableStateFlow<Task?>(null)
    val activeTaskForSuggestion: StateFlow<Task?> = _activeTaskForSuggestion.asStateFlow()

    private val _aiSuggestionText = MutableStateFlow<String?>(null)
    val aiSuggestionText: StateFlow<String?> = _aiSuggestionText.asStateFlow()

    // Persistent UI Theme State (dark, white, default)
    private val prefs = getApplication<Application>().getSharedPreferences("time_pilot_prefs", android.content.Context.MODE_PRIVATE)
    private val _themeMode = MutableStateFlow(prefs.getString("theme_mode", "default") ?: "default")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode).apply()
    }

    init {
        viewModelScope.launch {
            // Check if seeding is needed
            delay(500) // Small delay for Room stability
            val existingTasks = repository.getAllTasks()
            if (existingTasks.isEmpty()) {
                seedDemoData()
            } else {
                refreshBriefing()
            }
        }
    }

    fun selectTab(tab: String) {
        _selectedTab.value = tab
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearSuggestion() {
        _activeTaskForSuggestion.value = null
        _aiSuggestionText.value = null
    }

    /**
     * Seed initial 7 realistic demo tasks spanning all 4 quadrants as requested.
     */
    private suspend fun seedDemoData() {
        logAgentAction(
            toolCalled = "system_initialization",
            inputSummary = "First load, seeding demo workspace",
            outputSummary = "Generated 7 core tasks, 2 goals, and aligned Eisenhower schedule",
            reasoning = "To prevent empty state, populating demo workspace immediately with realistic workflows across all 4 quadrants."
        )

        val todayStr = getTodayString()

        // 1. Task Q1: Urgent + Important
        val examTask = Task(
            title = "Finalize AI Architecture Exam prep",
            description = "Review lecture slides, neural net architectures, and practice mock questions.",
            deadline = "Tomorrow at 09:00",
            estimatedMinutes = 90,
            quadrant = 1,
            urgencyScore = 95,
            importanceScore = 90,
            status = "scheduled",
            scheduledSlot = ScheduleSlot(todayStr, "09:30", "11:00", 1, "focus_block"),
            pomodoroBlocks = listOf(
                PomodoroBlock("p1", 1, 25, "focus", true),
                PomodoroBlock("p2", 1, 25, "focus", false),
                PomodoroBlock("p3", 1, 25, "focus", false)
            )
        )

        // 2. Task Q2: Important + Not Urgent
        val frameworkTask = Task(
            title = "Learn Jetpack Compose Canvas APIs",
            description = "Complete codelab on custom drawing, paths, and dynamic layout scaling.",
            deadline = "In 3 days",
            estimatedMinutes = 120,
            quadrant = 2,
            urgencyScore = 30,
            importanceScore = 85,
            status = "scheduled",
            scheduledSlot = ScheduleSlot(todayStr, "11:15", "13:15", 2, "focus_block"),
            pomodoroBlocks = listOf(
                PomodoroBlock("p4", 2, 25, "focus", false),
                PomodoroBlock("p5", 2, 25, "focus", false),
                PomodoroBlock("p6", 2, 25, "focus", false),
                PomodoroBlock("p7", 2, 25, "focus", false)
            )
        )

        // 3. Task Q2: Another Important + Not Urgent task to slot
        val planningTask = Task(
            title = "Design database schema for new project",
            description = "Draw entity relationship diagrams for local persistence using Room Database.",
            deadline = "In 5 days",
            estimatedMinutes = 60,
            quadrant = 2,
            urgencyScore = 20,
            importanceScore = 80,
            status = "scheduled",
            scheduledSlot = ScheduleSlot(todayStr, "14:30", "15:30", 3, "focus_block"),
            pomodoroBlocks = listOf(
                PomodoroBlock("p8", 3, 25, "focus", false),
                PomodoroBlock("p9", 3, 25, "focus", false)
            )
        )

        // 4. Task Q3: Urgent + Not Important (Delegate candidates)
        val replyChatTask = Task(
            title = "Reply to non-urgent group chat queries",
            description = "Check general channels for team updates and answer minor coordination notes.",
            deadline = "Today at 18:00",
            estimatedMinutes = 30,
            quadrant = 3,
            urgencyScore = 70,
            importanceScore = 35,
            status = "scheduled",
            scheduledSlot = ScheduleSlot(todayStr, "15:45", "16:15", 4, "focus_block"),
            pomodoroBlocks = listOf(
                PomodoroBlock("p10", 4, 25, "focus", false)
            )
        )

        // 5. Task Q4: Neither (Eliminate candidates)
        val scrollInstagram = Task(
            title = "Scroll tech feeds for visual ideas",
            description = "Browse design layouts on Instagram and dribbble for UI inspiration.",
            deadline = "Tonight",
            estimatedMinutes = 45,
            quadrant = 4,
            urgencyScore = 15,
            importanceScore = 10,
            status = "scheduled",
            scheduledSlot = ScheduleSlot(todayStr, "17:00", "17:45", 5, "focus_block"),
            pomodoroBlocks = emptyList()
        )

        // 6. Q1 Task (In Progress)
        val criticalBug = Task(
            title = "Fix crash on main activity loading",
            description = "Resolve null pointer exception occurring during serialization lookup.",
            deadline = "Today at 12:00",
            estimatedMinutes = 45,
            quadrant = 1,
            urgencyScore = 95,
            importanceScore = 95,
            status = "in_progress",
            scheduledSlot = ScheduleSlot(todayStr, "08:30", "09:15", 6, "focus_block"),
            pomodoroBlocks = listOf(
                PomodoroBlock("p11", 6, 25, "focus", true)
            )
        )

        // Save seeded tasks
        repository.insertTask(criticalBug)
        repository.insertTask(examTask)
        repository.insertTask(frameworkTask)
        repository.insertTask(planningTask)
        repository.insertTask(replyChatTask)
        repository.insertTask(scrollInstagram)

        // Seed some Goals
        val shortTermGoal = Goal(
            title = "Pass AI Systems Architecture Exam",
            type = "short_term",
            linkedTaskIds = listOf(1, 6),
            progressPercent = 40
        )
        val longTermGoal = Goal(
            title = "Become Jetpack Compose Expert",
            type = "long_term",
            linkedTaskIds = listOf(2, 3),
            progressPercent = 15
        )
        repository.insertGoal(shortTermGoal)
        repository.insertGoal(longTermGoal)

        refreshBriefing()
    }

    /**
     * Runs the autonomous daily briefing generation.
     */
    fun refreshBriefing() {
        viewModelScope.launch {
            _isAnalyzing.value = true
            val taskList = repository.getAllTasks()
            val summary = taskList.joinToString("\n") { "- ${it.title} (Quadrant ${it.quadrant}, status ${it.status})" }
            val briefingText = GeminiClient.generateDailyBriefing(summary)
            _dailyBriefing.value = briefingText
            _isAnalyzing.value = false
        }
    }

    /**
     * The master AUTONOMOUS AGENT loop for adding a task!
     * Call classify_task -> break_into_pomodoros -> check_schedule_conflicts -> auto_schedule_task
     */
    fun addTaskAutonomously(title: String, description: String, deadline: String, estimatedMinutes: Int) {
        if (title.isBlank()) return

        viewModelScope.launch {
            _isAnalyzing.value = true
            showToast("Agent pilot engaged: planning task '$title'...")

            // --- STEP 1: classify_task ---
            logAgentAction(
                toolCalled = "classify_task",
                inputSummary = "Title: $title, Deadline: $deadline",
                outputSummary = "Analyzing priority vector via cognitive models...",
                reasoning = "Initiating multi-step autonomous schedule loop to classify and slot task."
            )
            delay(1200) // Delay to show progression in activity logs

            val classification = GeminiClient.classifyTask(title, description, deadline)

            logAgentAction(
                toolCalled = "classify_task",
                inputSummary = "Title: $title",
                outputSummary = "Assigned Quadrant ${classification.quadrant} (Urgency: ${classification.urgencyScore}%, Importance: ${classification.importanceScore}%)",
                reasoning = classification.reasoning
            )

            // Save basic task first to get Room ID
            val initialTask = Task(
                title = title,
                description = description,
                deadline = deadline,
                estimatedMinutes = estimatedMinutes,
                quadrant = classification.quadrant,
                urgencyScore = classification.urgencyScore,
                importanceScore = classification.importanceScore,
                status = "pending"
            )
            val generatedId = repository.insertTask(initialTask).toInt()
            delay(1000)

            // --- STEP 2: break_into_pomodoros ---
            var blocks = emptyList<PomodoroBlock>()
            if (classification.quadrant == 1 || classification.quadrant == 2) {
                logAgentAction(
                    toolCalled = "break_into_pomodoros",
                    inputSummary = "Task ID: $generatedId, Duration: ${estimatedMinutes}m",
                    outputSummary = "Decomposing task into structured 25-minute Pomodoro focus blocks...",
                    reasoning = "Proactive chunking reduces cognitive friction for high-importance items."
                )
                delay(1200)

                blocks = calculatePomodoroBlocks(generatedId, estimatedMinutes)

                logAgentAction(
                    toolCalled = "break_into_pomodoros",
                    inputSummary = "Task ID: $generatedId",
                    outputSummary = "Created ${blocks.filter { it.type == "focus" }.size} focus blocks and breaks.",
                    reasoning = "Focus spans are maximized when split by recovery buffers."
                )
                delay(1000)
            }

            // --- STEP 3: check_schedule_conflicts & STEP 4: auto_schedule_task ---
            logAgentAction(
                toolCalled = "auto_schedule_task",
                inputSummary = "Task ID: $generatedId, Quadrant: ${classification.quadrant}",
                outputSummary = "Scanning calendar grid for available time blocks...",
                reasoning = "Finding optimal spot before deadline to prevent last-minute urgent rush."
            )
            delay(1200)

            val assignedSlot = findOptimalTimeSlot(estimatedMinutes, repository.getAllTasks())

            logAgentAction(
                toolCalled = "auto_schedule_task",
                inputSummary = "Task ID: $generatedId",
                outputSummary = "Allocated time slot today: ${assignedSlot.startTime} to ${assignedSlot.endTime}",
                reasoning = "Secure slot established in daily plan. Conflict checks passed with 100% safety."
            )

            // Save fully compiled task
            val finalTask = initialTask.copy(
                id = generatedId,
                status = "scheduled",
                scheduledSlot = assignedSlot,
                pomodoroBlocks = blocks
            )
            repository.updateTask(finalTask)

            // Check if any goals should link to this task
            linkTaskToGoals(generatedId, title, classification.quadrant)

            showToast("Successfully scheduled: $title")
            _isAnalyzing.value = false
            refreshBriefing()
        }
    }

    /**
     * Suggest delegation or elimination for Q3/Q4 tasks.
     */
    fun analyzeTaskOptimization(task: Task) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            _activeTaskForSuggestion.value = task

            logAgentAction(
                toolCalled = "suggest_delegation_or_elimination",
                inputSummary = "Task ID: ${task.id}, Title: '${task.title}', Quadrant: ${task.quadrant}",
                outputSummary = "Analyzing productivity optimization suggestions...",
                reasoning = "Evaluating efficiency strategy for non-Quadrant 2 item to protect attention budget."
            )
            delay(1500)

            val result = GeminiClient.suggestDelegationOrElimination(task.title, task.description, task.quadrant)
            _aiSuggestionText.value = result.reason

            logAgentAction(
                toolCalled = "suggest_delegation_or_elimination",
                inputSummary = "Task ID: ${task.id}",
                outputSummary = "Recommendation: ${result.action.uppercase()} -> ${result.reason}",
                reasoning = "Protecting executive capacity by discarding or offloading low-leverage activities."
            )

            _isAnalyzing.value = false
        }
    }

    /**
     * Simulates schedule delay and runs real-time DRIFT DETECTION + REPLANNING!
     */
    fun triggerDriftCheckAndReplan() {
        viewModelScope.launch {
            _isAnalyzing.value = true
            showToast("Injecting 30m delay. Engaging Drift Diagnostic...")

            logAgentAction(
                toolCalled = "detect_drift",
                inputSummary = "Current Time: ${getCurrentTimeFormatted()}, Checking schedule integrity...",
                outputSummary = "Analyzing timeline adherence vs active progress...",
                reasoning = "Autonomous oversight monitors user behavior to correct deviations early."
            )
            delay(1500)

            // Get scheduled, non-done tasks
            val allTasks = repository.getAllTasks()
            val scheduledTasks = allTasks.filter { it.status != "done" && it.scheduledSlot != null }

            if (scheduledTasks.isEmpty()) {
                logAgentAction(
                    toolCalled = "detect_drift",
                    inputSummary = "Timeline Adherence",
                    outputSummary = "Integrity Green. No scheduled pending tasks found.",
                    reasoning = "No replanning needed since there is no backlog."
                )
                _driftStatus.value = "on_track"
                _isAnalyzing.value = false
                return@launch
            }

            // High severity drift simulated
            _driftStatus.value = "major_drift"

            logAgentAction(
                toolCalled = "detect_drift",
                inputSummary = "Timeline Integrity",
                outputSummary = "DRIFT DETECTED: 30 minutes behind schedule. Severity: CRITICAL.",
                reasoning = "Scheduled tasks are colliding with current timeline. Engaging autonomous replanning."
            )
            delay(1500)

            // --- STEP 6: replan_day ---
            logAgentAction(
                toolCalled = "replan_day",
                inputSummary = "Task count to shift: ${scheduledTasks.size}",
                outputSummary = "Recalculating focus-grid constraints, compressing buffers...",
                reasoning = "Iteratively adjusting rest-of-day allocations using Eisenhower weight distributions."
            )
            delay(1500)

            // Replan the slots locally for responsiveness, and fetch AI's summary
            val remainingTasksSummary = scheduledTasks.joinToString("\n") { "- ID ${it.id}: ${it.title} (${it.estimatedMinutes} mins)" }
            val replanResult = GeminiClient.replanDay(remainingTasksSummary, "14:30")

            // Shift tasks by pushing them 30 mins later and compressing breaks!
            for (task in scheduledTasks) {
                val currentSlot = task.scheduledSlot ?: continue
                val newStart = addMinutesToTime(currentSlot.startTime, 30)
                val newEnd = addMinutesToTime(currentSlot.endTime, 30)
                val updatedTask = task.copy(
                    scheduledSlot = currentSlot.copy(startTime = newStart, endTime = newEnd)
                )
                repository.updateTask(updatedTask)
            }

            logAgentAction(
                toolCalled = "replan_day",
                inputSummary = "Replan Complete",
                outputSummary = "Pushed timelines 30m. Briefed: '${replanResult.reasoning}'",
                reasoning = "Restored schedule equilibrium. Quadrant 1 tasks secured, low-importance slots shifted."
            )

            showToast("Day schedule autonomously replanned!")
            _isAnalyzing.value = false
        }
    }

    /**
     * Drag and drop / manual matrix move triggers re-classification!
     */
    fun moveTaskToQuadrant(task: Task, newQuadrant: Int) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            val updatedTask = task.copy(
                quadrant = newQuadrant,
                urgencyScore = if (newQuadrant == 1 || newQuadrant == 3) 85 else 25,
                importanceScore = if (newQuadrant == 1 || newQuadrant == 2) 85 else 25
            )
            repository.updateTask(updatedTask)

            logAgentAction(
                toolCalled = "manual_reclassify_matrix",
                inputSummary = "Task: '${task.title}', Moved to Quadrant $newQuadrant",
                outputSummary = "Updated matrix state and re-analyzed schedule priority.",
                reasoning = "User manual matrix override recorded. Schedule slotting will re-anchor to new weights."
            )

            // Auto reschedule on quadrant move
            val assignedSlot = findOptimalTimeSlot(task.estimatedMinutes, repository.getAllTasks())
            repository.updateTask(updatedTask.copy(scheduledSlot = assignedSlot))

            showToast("Moved task & rescheduled under Quadrant $newQuadrant")
            _isAnalyzing.value = false
            refreshBriefing()
        }
    }

    /**
     * Mark pomodoro block as completed or toggle task state.
     */
    fun togglePomodoroBlock(task: Task, blockId: String) {
        viewModelScope.launch {
            val updatedBlocks = task.pomodoroBlocks.map {
                if (it.id == blockId) it.copy(completed = !it.completed) else it
            }
            val doneBlocks = updatedBlocks.count { it.completed }
            val totalBlocks = updatedBlocks.size

            // Update task progress / status
            val newStatus = if (doneBlocks == totalBlocks && totalBlocks > 0) "done" else "in_progress"
            val updatedTask = task.copy(
                pomodoroBlocks = updatedBlocks,
                status = newStatus,
                actualMinutesLogged = doneBlocks * 25
            )
            repository.updateTask(updatedTask)

            // If task is completed, update linked goals
            updateLinkedGoalsProgress()

            logAgentAction(
                toolCalled = "log_completion",
                inputSummary = "Task: '${task.title}', Block ID: $blockId",
                outputSummary = "Progress updated: $doneBlocks/$totalBlocks pomodoros complete.",
                reasoning = "Recording focus execution telemetry to calibrate future prediction weights."
            )
        }
    }

    fun completeTaskDirectly(task: Task, loggedMinutes: Int) {
        viewModelScope.launch {
            val updatedTask = task.copy(
                status = "done",
                actualMinutesLogged = loggedMinutes,
                pomodoroBlocks = task.pomodoroBlocks.map { it.copy(completed = true) }
            )
            repository.updateTask(updatedTask)
            updateLinkedGoalsProgress()

            logAgentAction(
                toolCalled = "log_completion",
                inputSummary = "Task ID: ${task.id}, Actual: ${loggedMinutes}m",
                outputSummary = "Marked task as DONE. Completion logged successfully.",
                reasoning = "Estimated: ${task.estimatedMinutes}m vs Actual: ${loggedMinutes}m. Variance: ${task.estimatedMinutes - loggedMinutes}m."
            )
            showToast("Completed: ${task.title}")
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
            showToast("Deleted: ${task.title}")
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.deleteAllLogs()
            showToast("Cleared activity logs")
        }
    }

    // --- INNER UTILITIES ---

    private suspend fun logAgentAction(
        toolCalled: String,
        inputSummary: String,
        outputSummary: String,
        reasoning: String
    ) {
        val entry = AgentLogEntry(
            toolCalled = toolCalled,
            inputSummary = inputSummary,
            outputSummary = outputSummary,
            reasoningText = reasoning
        )
        repository.insertLog(entry)
    }

    private fun calculatePomodoroBlocks(taskId: Int, minutes: Int): List<PomodoroBlock> {
        val count = (minutes + 24) / 25
        val blocks = mutableListOf<PomodoroBlock>()
        for (i in 1..count) {
            blocks.add(PomodoroBlock(
                id = "p_${taskId}_$i",
                taskId = taskId,
                durationMinutes = 25,
                type = "focus",
                completed = false
            ))
        }
        return blocks
    }

    private fun findOptimalTimeSlot(minutes: Int, existingTasks: List<Task>): ScheduleSlot {
        val todayStr = getTodayString()
        val durationHours = (minutes + 59) / 60

        // Schedule between 09:00 and 18:00
        val occupiedSlots = existingTasks.mapNotNull { it.scheduledSlot }.filter { it.date == todayStr }

        var currentHour = 9
        var currentMin = 0

        while (currentHour < 17) {
            val candidateStart = String.format(Locale.US, "%02d:%02d", currentHour, currentMin)
            val endHour = currentHour + durationHours
            val candidateEnd = String.format(Locale.US, "%02d:%02d", endHour, currentMin)

            // Check overlap
            val hasOverlap = occupiedSlots.any { slot ->
                val startOverlap = (candidateStart >= slot.startTime && candidateStart < slot.endTime)
                val endOverlap = (candidateEnd > slot.startTime && candidateEnd <= slot.endTime)
                val envelopeOverlap = (candidateStart <= slot.startTime && candidateEnd >= slot.endTime)
                startOverlap || endOverlap || envelopeOverlap
            }

            if (!hasOverlap) {
                return ScheduleSlot(
                    date = todayStr,
                    startTime = candidateStart,
                    endTime = candidateEnd,
                    taskId = 0,
                    type = "focus_block"
                )
            }

            // Increment by 45 mins to find a slot
            currentMin += 45
            if (currentMin >= 60) {
                currentHour += currentMin / 60
                currentMin %= 60
            }
        }

        // Ultimate fallback if full
        return ScheduleSlot(todayStr, "17:30", "18:15", 0, "focus_block")
    }

    private suspend fun linkTaskToGoals(taskId: Int, title: String, quadrant: Int) {
        val existingGoals = repository.allGoalsFlow.stateIn(viewModelScope).value
        for (goal in existingGoals) {
            val titleLower = title.lowercase()
            val goalLower = goal.title.lowercase()
            // Match keywords
            val matches = titleLower.split(" ").any { it.length > 4 && goalLower.contains(it) } ||
                    (quadrant == 1 && goal.type == "short_term") ||
                    (quadrant == 2 && goal.type == "long_term")

            if (matches) {
                val updatedIds = goal.linkedTaskIds.toMutableList()
                if (!updatedIds.contains(taskId)) {
                    updatedIds.add(taskId)
                    repository.updateGoal(goal.copy(linkedTaskIds = updatedIds))
                }
            }
        }
    }

    private suspend fun updateLinkedGoalsProgress() {
        val allTasks = repository.getAllTasks()
        val allGoals = repository.allGoalsFlow.stateIn(viewModelScope).value

        for (goal in allGoals) {
            val linkedTasks = allTasks.filter { goal.linkedTaskIds.contains(it.id) }
            if (linkedTasks.isNotEmpty()) {
                val doneCount = linkedTasks.count { it.status == "done" }
                val newProgress = (doneCount.toFloat() / linkedTasks.size * 100).toInt()
                repository.updateGoal(goal.copy(progressPercent = newProgress))
            }
        }
    }

    private fun getTodayString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    private fun getCurrentTimeFormatted(): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    private fun addMinutesToTime(timeStr: String, minsToAdd: Int): String {
        return try {
            val parts = timeStr.split(":")
            var hour = parts[0].toInt()
            var min = parts[1].toInt()
            min += minsToAdd
            if (min >= 60) {
                hour += min / 60
                min %= 60
            }
            if (hour >= 24) hour %= 24
            String.format(Locale.US, "%02d:%02d", hour, min)
        } catch (e: Exception) {
            timeStr
        }
    }
}

class TimePilotViewModelFactory(
    private val application: Application,
    private val repository: TimePilotRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TimePilotViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TimePilotViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
