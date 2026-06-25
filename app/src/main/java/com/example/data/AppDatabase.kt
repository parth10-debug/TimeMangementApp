package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

class Converters {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    @TypeConverter
    fun fromPomodoroBlocks(blocks: List<PomodoroBlock>): String {
        val type = Types.newParameterizedType(List::class.java, PomodoroBlock::class.java)
        return moshi.adapter<List<PomodoroBlock>>(type).toJson(blocks)
    }

    @TypeConverter
    fun toPomodoroBlocks(json: String): List<PomodoroBlock> {
        val type = Types.newParameterizedType(List::class.java, PomodoroBlock::class.java)
        return moshi.adapter<List<PomodoroBlock>>(type).fromJson(json) ?: emptyList()
    }

    @TypeConverter
    fun fromScheduleSlot(slot: ScheduleSlot?): String? {
        if (slot == null) return null
        return moshi.adapter(ScheduleSlot::class.java).toJson(slot)
    }

    @TypeConverter
    fun toScheduleSlot(json: String?): ScheduleSlot? {
        if (json.isNullOrEmpty()) return null
        return moshi.adapter(ScheduleSlot::class.java).fromJson(json)
    }

    @TypeConverter
    fun fromIntList(list: List<Int>): String {
        val type = Types.newParameterizedType(List::class.java, java.lang.Integer::class.java)
        return moshi.adapter<List<Int>>(type).toJson(list)
    }

    @TypeConverter
    fun toIntList(json: String): List<Int> {
        val type = Types.newParameterizedType(List::class.java, java.lang.Integer::class.java)
        return moshi.adapter<List<Int>>(type).fromJson(json) ?: emptyList()
    }
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY id DESC")
    fun getAllTasksFlow(): Flow<List<Task>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasks(): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Int): Task?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task): Long

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY id DESC")
    fun getAllGoalsFlow(): Flow<List<Goal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: Goal): Long

    @Update
    suspend fun updateGoal(goal: Goal)

    @Delete
    suspend fun deleteGoal(goal: Goal)

    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()
}

@Dao
interface AgentLogDao {
    @Query("SELECT * FROM agent_logs ORDER BY timestamp DESC")
    fun getAllLogsFlow(): Flow<List<AgentLogEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AgentLogEntry): Long

    @Query("DELETE FROM agent_logs")
    suspend fun deleteAllLogs()
}

@Database(entities = [Task::class, Goal::class, AgentLogEntry::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun goalDao(): GoalDao
    abstract fun agentLogDao(): AgentLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "timepilot_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
