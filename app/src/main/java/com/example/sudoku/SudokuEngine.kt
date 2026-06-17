package com.example.sudoku

import kotlin.random.Random

enum class Difficulty {
    EASY, MEDIUM, HARD
}

data class Cell(
    val row: Int,
    val col: Int,
    val value: Int, // Current value: 1-9, or 0 if empty
    val startingValue: Int, // Valued provided as clue (0 if was empty)
    val solutionValue: Int, // Correct solution value (1-9)
    val isClue: Boolean, // True if this was an initial grid value
    val isError: Boolean = false, // True if input does not match solution or conflicts
    val pencilNotes: Set<Int> = emptySet() // User Pencil Notes/pencil drafts
)

object SudokuEngine {

    // Generates a new Sudoku board based on difficulty
    fun generateGame(difficulty: Difficulty): Pair<List<Cell>, List<Int>> {
        val solvedGrid = IntArray(81)
        fillDiagonalBoxes(solvedGrid)
        fillRemaining(solvedGrid, 0)

        val playableGrid = solvedGrid.clone()
        val cluesTarget = when (difficulty) {
            Difficulty.EASY -> Random.nextInt(40, 46)
            Difficulty.MEDIUM -> Random.nextInt(32, 38)
            Difficulty.HARD -> Random.nextInt(24, 29)
        }

        removeNumbers(playableGrid, cluesTarget)

        val cells = ArrayList<Cell>()
        for (i in 0 until 81) {
            val row = i / 9
            val col = i % 9
            val valAtCell = playableGrid[i]
            cells.add(
                Cell(
                    row = row,
                    col = col,
                    value = valAtCell,
                    startingValue = valAtCell,
                    solutionValue = solvedGrid[i],
                    isClue = valAtCell != 0
                )
            )
        }
        return Pair(cells, solvedGrid.toList())
    }

    private fun fillDiagonalBoxes(grid: IntArray) {
        for (box in 0..2) {
            val startRowCol = box * 3
            val numbers = (1..9).shuffled()
            var numIdx = 0
            for (r in 0..2) {
                for (c in 0..2) {
                    grid[(startRowCol + r) * 9 + (startRowCol + c)] = numbers[numIdx++]
                }
            }
        }
    }

    private fun fillRemaining(grid: IntArray, index: Int): Boolean {
        if (index == 81) return true

        val row = index / 9
        val col = index % 9

        if (grid[index] != 0) {
            return fillRemaining(grid, index + 1)
        }

        val numbers = (1..9).shuffled()
        for (num in numbers) {
            if (isSafeToPlace(grid, row, col, num)) {
                grid[index] = num
                if (fillRemaining(grid, index + 1)) {
                    return true
                }
                grid[index] = 0
            }
        }
        return false
    }

    private fun isSafeToPlace(grid: IntArray, row: Int, col: Int, num: Int): Boolean {
        // Row check
        for (c in 0..8) {
            if (grid[row * 9 + c] == num) return false
        }
        // Column check
        for (r in 0..8) {
            if (grid[r * 9 + col] == num) return false
        }
        // Box check
        val boxRowStart = (row / 3) * 3
        val boxColStart = (col / 3) * 3
        for (r in 0..2) {
            for (c in 0..2) {
                if (grid[(boxRowStart + r) * 9 + (boxColStart + c)] == num) return false
            }
        }
        return true
    }

    // Solves the grid and counts solutions (used to ensure uniqueness)
    private fun solveAndCountSolutions(grid: IntArray, countContainer: IntArray, limit: Int): Boolean {
        var unassignedIndex = -1
        for (i in 0 until 81) {
            if (grid[i] == 0) {
                unassignedIndex = i
                break
            }
        }

        if (unassignedIndex == -1) {
            countContainer[0]++
            return countContainer[0] >= limit
        }

        val row = unassignedIndex / 9
        val col = unassignedIndex % 9

        for (num in 1..9) {
            if (isSafeToPlace(grid, row, col, num)) {
                grid[unassignedIndex] = num
                if (solveAndCountSolutions(grid, countContainer, limit)) {
                    return true
                }
                grid[unassignedIndex] = 0
            }
        }
        return false
    }

    // Tries to make puzzle with unique solution and target clues
    private fun removeNumbers(grid: IntArray, targetClues: Int) {
        val indices = (0 until 81).shuffled().toMutableList()
        var currentClues = 81

        for (idx in indices) {
            if (currentClues <= targetClues) break

            val backup = grid[idx]
            grid[idx] = 0

            val countContainer = IntArray(1)
            solveAndCountSolutions(grid.clone(), countContainer, 2)

            if (countContainer[0] == 1) {
                currentClues--
            } else {
                grid[idx] = backup
            }
        }
    }

    // Utility: Checks for duplicate numbers in ongoing user entries (without resolving the full grid)
    fun detectConflicts(cells: List<Cell>): List<Cell> {
        val rowGroups = HashMap<Int, MutableList<Pair<Int, Int>>>() // Row -> List of (value, index)
        val colGroups = HashMap<Int, MutableList<Pair<Int, Int>>>() // Col -> List of (value, index)
        val boxGroups = HashMap<Int, MutableList<Pair<Int, Int>>>() // BoxIndex -> List of (value, index)

        for (i in 0 until 81) {
            val cell = cells[i]
            if (cell.value != 0) {
                val row = cell.row
                val col = cell.col
                val boxIndex = (row / 3) * 3 + (col / 3)
                rowGroups.getOrPut(row) { mutableListOf() }.add(Pair(cell.value, i))
                colGroups.getOrPut(col) { mutableListOf() }.add(Pair(cell.value, i))
                boxGroups.getOrPut(boxIndex) { mutableListOf() }.add(Pair(cell.value, i))
            }
        }

        val conflictIndices = HashSet<Int>()

        fun findConflicts(groups: Map<Int, List<Pair<Int, Int>>>) {
            for (list in groups.values) {
                val valCounts = list.groupBy { it.first }
                for (subList in valCounts.values) {
                    if (subList.size > 1) {
                        for (pair in subList) {
                            conflictIndices.add(pair.second)
                        }
                    }
                }
            }
        }

        findConflicts(rowGroups)
        findConflicts(colGroups)
        findConflicts(boxGroups)

        return cells.mapIndexed { index, cell ->
            val isIncorrect = (cell.value != 0 && cell.value != cell.solutionValue)
            cell.copy(isError = isIncorrect || conflictIndices.contains(index))
        }
    }
}
