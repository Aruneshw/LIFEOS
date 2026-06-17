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

// --- Room Entities ---

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val isCompleted: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_capacity")
data class DailyCapacityEntity(
    @PrimaryKey val dateStr: String, // format: YYYY-MM-DD
    val availableHours: Double = 8.0,
    val workedHours: Double = 0.0
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val reward: Int,    // 1-10
    val learning: Int,  // 1-10
    val networking: Int, // 1-10
    val isSkipped: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// --- Room DAOs ---

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    fun getAllTasksFlow(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)
}

@Dao
interface DailyCapacityDao {
    @Query("SELECT * FROM daily_capacity WHERE dateStr = :dateStr LIMIT 1")
    fun getCapacityForDateFlow(dateStr: String): Flow<DailyCapacityEntity?>

    @Query("SELECT * FROM daily_capacity WHERE dateStr = :dateStr LIMIT 1")
    suspend fun getCapacityForDate(dateStr: String): DailyCapacityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateCapacity(capacity: DailyCapacityEntity)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY createdAt DESC")
    fun getAllEventsFlow(): Flow<List<EventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: EventEntity)

    @Update
    suspend fun updateEvent(event: EventEntity)

    @Delete
    suspend fun deleteEvent(event: EventEntity)
}

// --- Room Database ---

@Database(entities = [TaskEntity::class, DailyCapacityEntity::class, EventEntity::class], version = 1, exportSchema = false)
abstract class CapacityDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun dailyCapacityDao(): DailyCapacityDao
    abstract fun eventDao(): EventDao

    companion object {
        @Volatile
        private var INSTANCE: CapacityDatabase? = null

        fun getDatabase(context: Context): CapacityDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CapacityDatabase::class.java,
                    "capacity_pulse_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
