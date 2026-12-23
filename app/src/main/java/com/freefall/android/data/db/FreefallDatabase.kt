package com.freefall.android.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val command: String,
    val mode: String,
    val providerUsed: String,
    val status: String, // RUNNING, COMPLETED, FAILED, DRY_RUN, CANCELLED, BLOCKED
    val summary: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val completedAtMs: Long? = null
)

@Entity(tableName = "task_steps")
data class TaskStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val stepIndex: Int,
    val actionType: String,
    val description: String,
    val safetyDecision: String,
    val verified: Boolean,
    val outcome: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // USER, ASSISTANT, SYSTEM
    val content: String,
    val providerUsed: String = "",
    val mode: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_routines")
data class AutomationRoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val voiceTrigger: String,
    val commandPrompt: String,
    val preferredMode: String,
    val enabled: Boolean = true
)

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdAtMs DESC LIMIT 100")
    fun observeRecentTasks(): Flow<List<TaskEntity>>

    @Insert
    suspend fun insertTask(task: TaskEntity): Long

    @Query("UPDATE tasks SET status = :status, summary = :summary, completedAtMs = :completedAtMs WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: Long, status: String, summary: String, completedAtMs: Long = System.currentTimeMillis())

    @Insert
    suspend fun insertStep(step: TaskStepEntity): Long

    @Query("SELECT * FROM task_steps WHERE taskId = :taskId ORDER BY stepIndex ASC")
    fun observeStepsForTask(taskId: Long): Flow<List<TaskStepEntity>>

    @Query("DELETE FROM tasks")
    suspend fun clearAllTasks()

    @Query("DELETE FROM task_steps")
    suspend fun clearAllSteps()
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestampMs ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM automation_routines ORDER BY id ASC")
    fun observeRoutines(): Flow<List<AutomationRoutineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: AutomationRoutineEntity): Long

    @Query("DELETE FROM automation_routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)
}

@Database(
    entities = [
        TaskEntity::class,
        TaskStepEntity::class,
        ChatMessageEntity::class,
        AutomationRoutineEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FreefallDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun chatDao(): ChatDao
    abstract fun routineDao(): RoutineDao

    companion object {
        @Volatile
        private var INSTANCE: FreefallDatabase? = null

        fun getInstance(context: Context): FreefallDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FreefallDatabase::class.java,
                    "freefall_android_ai.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
