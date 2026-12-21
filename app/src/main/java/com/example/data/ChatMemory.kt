package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model" or "system"
    val content: String,
    val language: String = "en",
    val actionSummary: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_facts")
data class MemoryFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fact: String,
    val category: String = "Personal",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dueLabel: String,
    val triggerTimeMillis: Long? = null,
    val isCompleted: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_commands")
data class CustomCommandEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val triggerPhrase: String,
    val actionType: String, // "OPEN_URL", "YOUTUBE_SEARCH", "APP_OPEN", "AI_PROMPT", "SYSTEM_SETTINGS"
    val actionPayload: String,
    val label: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface MemoryFactDao {
    @Query("SELECT * FROM memory_facts ORDER BY timestamp DESC")
    fun observeFacts(): Flow<List<MemoryFactEntity>>

    @Query("SELECT * FROM memory_facts ORDER BY timestamp DESC LIMIT 25")
    suspend fun getFactsSnapshot(): List<MemoryFactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(fact: MemoryFactEntity): Long

    @Delete
    suspend fun delete(fact: MemoryFactEntity)

    @Query("DELETE FROM memory_facts")
    suspend fun clearAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY timestamp DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun clearAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, timestamp DESC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Query("UPDATE reminders SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Delete
    suspend fun delete(reminder: ReminderEntity)

    @Query("DELETE FROM reminders")
    suspend fun clearAll()
}

@Dao
interface CustomCommandDao {
    @Query("SELECT * FROM custom_commands ORDER BY timestamp DESC")
    fun observeCommands(): Flow<List<CustomCommandEntity>>

    @Query("SELECT * FROM custom_commands")
    suspend fun getCommandsSnapshot(): List<CustomCommandEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(command: CustomCommandEntity): Long

    @Delete
    suspend fun delete(command: CustomCommandEntity)
}

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryFactEntity::class,
        NoteEntity::class,
        ReminderEntity::class,
        CustomCommandEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class IrisDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun memoryFactDao(): MemoryFactDao
    abstract fun noteDao(): NoteDao
    abstract fun reminderDao(): ReminderDao
    abstract fun customCommandDao(): CustomCommandDao

    companion object {
        @Volatile
        private var INSTANCE: IrisDatabase? = null

        fun getInstance(context: Context): IrisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IrisDatabase::class.java,
                    "iris_local_memory.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class ChatMemoryRepository(private val db: IrisDatabase) {
    val messages: Flow<List<ChatMessageEntity>> = db.chatMessageDao().observeMessages()
    val memoryFacts: Flow<List<MemoryFactEntity>> = db.memoryFactDao().observeFacts()
    val notes: Flow<List<NoteEntity>> = db.noteDao().observeNotes()
    val reminders: Flow<List<ReminderEntity>> = db.reminderDao().observeReminders()
    val customCommands: Flow<List<CustomCommandEntity>> = db.customCommandDao().observeCommands()

    suspend fun addMessage(
        role: String,
        content: String,
        language: String = "en",
        actionSummary: String? = null
    ): Long = db.chatMessageDao().insert(
        ChatMessageEntity(
            role = role,
            content = content,
            language = language,
            actionSummary = actionSummary
        )
    )

    suspend fun getRecentConversation(limit: Int = 18): List<ChatMessageEntity> =
        db.chatMessageDao().getRecentMessages(limit).reversed()

    suspend fun clearChat() = db.chatMessageDao().clearAll()

    suspend fun addMemoryFact(fact: String, category: String = "Personal") =
        db.memoryFactDao().insert(MemoryFactEntity(fact = fact.trim(), category = category))

    suspend fun getMemoryFactsSnapshot(): List<MemoryFactEntity> =
        db.memoryFactDao().getFactsSnapshot()

    suspend fun deleteMemoryFact(fact: MemoryFactEntity) = db.memoryFactDao().delete(fact)

    suspend fun addNote(title: String, body: String) =
        db.noteDao().insert(NoteEntity(title = title.trim(), body = body.trim()))

    suspend fun deleteNote(note: NoteEntity) = db.noteDao().delete(note)

    suspend fun addReminder(title: String, dueLabel: String, triggerTimeMillis: Long? = null) =
        db.reminderDao().insert(
            ReminderEntity(
                title = title.trim(),
                dueLabel = dueLabel.trim().ifBlank { "Today" },
                triggerTimeMillis = triggerTimeMillis
            )
        )

    suspend fun toggleReminder(id: Long, completed: Boolean) =
        db.reminderDao().setCompleted(id, completed)

    suspend fun deleteReminder(reminder: ReminderEntity) = db.reminderDao().delete(reminder)

    suspend fun addCustomCommand(
        triggerPhrase: String,
        actionType: String,
        actionPayload: String,
        label: String
    ) = db.customCommandDao().insert(
        CustomCommandEntity(
            triggerPhrase = triggerPhrase.trim().lowercase(),
            actionType = actionType,
            actionPayload = actionPayload.trim(),
            label = label.trim()
        )
    )

    suspend fun getCustomCommandsSnapshot(): List<CustomCommandEntity> =
        db.customCommandDao().getCommandsSnapshot()

    suspend fun deleteCustomCommand(command: CustomCommandEntity) =
        db.customCommandDao().delete(command)

    suspend fun clearAllLocalData() {
        db.chatMessageDao().clearAll()
        db.memoryFactDao().clearAll()
        db.noteDao().clearAll()
        db.reminderDao().clearAll()
    }
}
