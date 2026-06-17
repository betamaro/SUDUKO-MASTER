package com.example.sudoku

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// Active Game state entity (Max 1 record)
@Entity(tableName = "active_game")
data class ActiveGameEntity(
    @PrimaryKey val id: Int = 1,
    val difficulty: String,
    val elapsedSeconds: Long,
    val mistakes: Int,
    val gridValues: String,       // "1,0,3,..." size 81
    val gridClues: String,        // "1,0,0,..." size 81
    val gridSolutions: String,    // "1,9,3,..." size 81
    val pencilNotes: String,      // "1,2|3,5|||..." size 81 elements separated by |
    val lastPlayedTime: Long = System.currentTimeMillis()
)

// Statistics entity per difficulty
@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val difficulty: String, // "EASY", "MEDIUM", "HARD"
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val bestTimeSeconds: Long = 0L,
    val totalTimeSeconds: Long = 0L,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Dao
interface SudokuDao {
    @Query("SELECT * FROM active_game WHERE id = 1")
    fun getActiveGame(): Flow<ActiveGameEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveActiveGame(game: ActiveGameEntity)

    @Query("DELETE FROM active_game WHERE id = 1")
    suspend fun deleteActiveGame()

    @Query("SELECT * FROM user_stats")
    fun getAllStats(): Flow<List<UserStatsEntity>>

    @Query("SELECT * FROM user_stats WHERE difficulty = :diff")
    suspend fun getStatsForDifficulty(diff: String): UserStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveStats(stats: UserStatsEntity)

    @Query("DELETE FROM user_stats")
    suspend fun clearAllStats()
}

@Database(entities = [ActiveGameEntity::class, UserStatsEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sudokuDao(): SudokuDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sudoku_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
