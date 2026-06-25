package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PomodoroBlock(
    val id: String,
    val taskId: Int,
    val durationMinutes: Int,
    val type: String, // "focus", "break", "buffer"
    val completed: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ScheduleSlot(
    val date: String, // YYYY-MM-DD
    val startTime: String, // HH:MM
    val endTime: String, // HH:MM
    val taskId: Int,
    val type: String // "focus_block", "break", "buffer"
)

@Entity(tableName = "tasks")
@JsonClass(generateAdapter = true)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val deadline: String,
    val estimatedMinutes: Int,
    val quadrant: Int = 1, // 1: Do Now, 2: Schedule, 3: Delegate, 4: Eliminate
    val urgencyScore: Int = 0,
    val importanceScore: Int = 0,
    val status: String = "pending", // "pending", "scheduled", "in_progress", "done"
    val scheduledSlot: ScheduleSlot? = null,
    val pomodoroBlocks: List<PomodoroBlock> = emptyList(),
    val actualMinutesLogged: Int = 0
)

@Entity(tableName = "goals")
@JsonClass(generateAdapter = true)
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val type: String, // "short_term", "long_term"
    val linkedTaskIds: List<Int> = emptyList(),
    val progressPercent: Int = 0
)

@Entity(tableName = "agent_logs")
@JsonClass(generateAdapter = true)
data class AgentLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val toolCalled: String,
    val inputSummary: String,
    val outputSummary: String,
    val reasoningText: String
)
