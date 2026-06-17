package com.example.sudoku

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SudokuRepository(private val dao: SudokuDao) {

    val activeGameFlow: Flow<ActiveGameData?> = dao.getActiveGame().map { entity ->
        entity?.let { decodeActiveGame(it) }
    }

    val allStatsFlow: Flow<List<UserStatsEntity>> = dao.getAllStats()

    suspend fun saveActiveGame(
        difficulty: Difficulty,
        elapsedSeconds: Long,
        mistakes: Int,
        cells: List<Cell>
    ) {
        val entity = ActiveGameEntity(
            difficulty = difficulty.name,
            elapsedSeconds = elapsedSeconds,
            mistakes = mistakes,
            gridValues = cells.joinToString(",") { it.value.toString() },
            gridClues = cells.joinToString(",") { it.startingValue.toString() },
            gridSolutions = cells.joinToString(",") { it.solutionValue.toString() },
            pencilNotes = cells.joinToString("|") { cell -> cell.pencilNotes.joinToString(",") }
        )
        dao.saveActiveGame(entity)
    }

    suspend fun deleteActiveGame() {
        dao.deleteActiveGame()
    }

    suspend fun updateStatsOnGamePlayed(difficulty: Difficulty) {
        val stats = dao.getStatsForDifficulty(difficulty.name) ?: UserStatsEntity(difficulty = difficulty.name)
        val updated = stats.copy(
            gamesPlayed = stats.gamesPlayed + 1,
            lastUpdated = System.currentTimeMillis()
        )
        dao.saveStats(updated)
    }

    suspend fun updateStatsOnVictory(difficulty: Difficulty, elapsedSeconds: Long) {
        val stats = dao.getStatsForDifficulty(difficulty.name) ?: UserStatsEntity(difficulty = difficulty.name)
        val newGamesPlayed = if (stats.gamesPlayed <= stats.gamesWon) stats.gamesPlayed + 1 else stats.gamesPlayed
        val newGamesWon = stats.gamesWon + 1
        val newBestTime = if (stats.bestTimeSeconds == 0L || elapsedSeconds < stats.bestTimeSeconds) {
            elapsedSeconds
        } else {
            stats.bestTimeSeconds
        }
        val newTotalTime = stats.totalTimeSeconds + elapsedSeconds
        val newStreak = stats.currentStreak + 1
        val newMaxStreak = maxOf(newStreak, stats.maxStreak)

        val updated = UserStatsEntity(
            difficulty = difficulty.name,
            gamesPlayed = newGamesPlayed,
            gamesWon = newGamesWon,
            bestTimeSeconds = newBestTime,
            totalTimeSeconds = newTotalTime,
            currentStreak = newStreak,
            maxStreak = newMaxStreak,
            lastUpdated = System.currentTimeMillis()
        )
        dao.saveStats(updated)
    }

    suspend fun updateStatsOnDefeat(difficulty: Difficulty) {
        val stats = dao.getStatsForDifficulty(difficulty.name) ?: UserStatsEntity(difficulty = difficulty.name)
        val updated = stats.copy(
            currentStreak = 0,
            lastUpdated = System.currentTimeMillis()
        )
        dao.saveStats(updated)
    }

    suspend fun clearStats() {
        dao.clearAllStats()
    }

    private fun decodeActiveGame(entity: ActiveGameEntity): ActiveGameData {
        val vals = entity.gridValues.split(",").map { it.toInt() }
        val clues = entity.gridClues.split(",").map { it.toInt() }
        val sols = entity.gridSolutions.split(",").map { it.toInt() }
        
        // Correctly handle empty parts or missing sections
        val rawPencilNotes = entity.pencilNotes.split("|")
        val notes = ArrayList<Set<Int>>()
        for (i in 0 until 81) {
            val part = rawPencilNotes.getOrNull(i).orEmpty()
            if (part.isEmpty()) {
                notes.add(emptySet())
            } else {
                notes.add(part.split(",").mapNotNull { it.toIntOrNull() }.toSet())
            }
        }

        val cells = ArrayList<Cell>()
        for (i in 0 until 81) {
            val row = i / 9
            val col = i % 9
            val valAtCell = vals[i]
            cells.add(
                Cell(
                    row = row,
                    col = col,
                    value = valAtCell,
                    startingValue = clues[i],
                    isClue = clues[i] != 0,
                    solutionValue = sols[i],
                    pencilNotes = notes.getOrElse(i) { emptySet() }
                )
            )
        }

        return ActiveGameData(
            difficulty = Difficulty.valueOf(entity.difficulty),
            elapsedSeconds = entity.elapsedSeconds,
            mistakes = entity.mistakes,
            cells = cells
        )
    }
}

data class ActiveGameData(
    val difficulty: Difficulty,
    val elapsedSeconds: Long,
    val mistakes: Int,
    val cells: List<Cell>
)
