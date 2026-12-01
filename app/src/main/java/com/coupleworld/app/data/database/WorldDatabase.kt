package com.coupleworld.app.data.database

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

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey val id: String,
    val text: String,
    val mood: String,
    val createdAtMillis: Long,
)

@Entity(tableName = "diary_drafts")
data class DiaryDraftEntity(
    @PrimaryKey val slot: Int = 1,
    val id: String,
    val text: String,
    val mood: String,
)

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries ORDER BY createdAtMillis DESC, id DESC")
    fun observeEntries(): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_drafts WHERE slot = 1")
    suspend fun readDraft(): DiaryDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: DiaryDraftEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntry(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_drafts WHERE id = :id")
    suspend fun deleteDraft(id: String)

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteEntry(id: String)
}

@Database(entities = [DiaryEntryEntity::class, DiaryDraftEntity::class], version = 1, exportSchema = true)
abstract class WorldDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao

    companion object {
        @Volatile private var instance: WorldDatabase? = null

        fun getInstance(context: Context): WorldDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, WorldDatabase::class.java, "little-world.db")
                .build().also { instance = it }
        }
    }
}
