package com.example.sudoku

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Stack

sealed interface GameUiState {
    object Welcome : GameUiState
    data class Playing(
        val difficulty: Difficulty,
        val mistakes: Int,
        val elapsedSeconds: Long,
        val isPaused: Boolean,
        val gameWon: Boolean,
        val gameOver: Boolean,
        val maxMistakes: Int = 3
    ) : GameUiState
    object StatsView : GameUiState
}

class SudokuViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = SudokuRepository(db.sudokuDao())

    // UI Navigation State
    private val _uiState = MutableStateFlow<GameUiState>(GameUiState.Welcome)
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    // Board state
    private val _cells = MutableStateFlow<List<Cell>>(emptyList())
    val cells: StateFlow<List<Cell>> = _cells.asStateFlow()

    // Interactive states
    private val _selectedCellIndex = MutableStateFlow<Int?>(null)
    val selectedCellIndex: StateFlow<Int?> = _selectedCellIndex.asStateFlow()

    private val _isPencilMode = MutableStateFlow(false)
    val isPencilMode: StateFlow<Boolean> = _isPencilMode.asStateFlow()

    private val _isDarkMode = MutableStateFlow(true) // default premium dark experience
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    // Undo stack for user cells configuration
    private val undoStack = Stack<List<Cell>>()

    // Stats history from database
    val allStats: StateFlow<List<UserStatsEntity>> = repository.allStatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tracks if there is an active game saved that can be resumed
    val activeSavedGame = repository.activeGameFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Game Variables
    private var currentDifficulty: Difficulty = Difficulty.EASY
    private var elapsedSeconds = 0L
    private var mistakes = 0
    private var timerJob: Job? = null
    private var isPaused = false

    // Starts timer ticking
    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                if (!isPaused && _uiState.value is GameUiState.Playing) {
                    val state = _uiState.value as GameUiState.Playing
                    if (!state.gameWon && !state.gameOver) {
                        elapsedSeconds++
                        _uiState.value = state.copy(elapsedSeconds = elapsedSeconds)
                        // Periodically auto-save active state
                        if (elapsedSeconds % 5 == 0L) {
                            saveCurrentGameState()
                        }
                    }
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    // Navigates back to the main menu
    fun goToMenu() {
        stopTimer()
        _uiState.value = GameUiState.Welcome
    }

    // Navigates to stats screen
    fun goToStats() {
        _uiState.value = GameUiState.StatsView
    }

    // Triggers a new game generation
    fun startNewGame(difficulty: Difficulty) {
        viewModelScope.launch {
            currentDifficulty = difficulty
            elapsedSeconds = 0L
            mistakes = 0
            isPaused = false
            _selectedCellIndex.value = null
            _isPencilMode.value = false
            undoStack.clear()

            // Update stats play counter
            repository.updateStatsOnGamePlayed(difficulty)

            val (generatedCells, _) = SudokuEngine.generateGame(difficulty)
            _cells.value = generatedCells

            _uiState.value = GameUiState.Playing(
                difficulty = difficulty,
                mistakes = mistakes,
                elapsedSeconds = elapsedSeconds,
                isPaused = isPaused,
                gameWon = false,
                gameOver = false
            )
            startTimer()
            saveCurrentGameState()
        }
    }

    // Resumes existing saved game from DB
    fun resumeGame(saved: ActiveGameData) {
        currentDifficulty = saved.difficulty
        elapsedSeconds = saved.elapsedSeconds
        mistakes = saved.mistakes
        isPaused = false
        _selectedCellIndex.value = null
        _isPencilMode.value = false
        undoStack.clear()

        _cells.value = saved.cells

        _uiState.value = GameUiState.Playing(
            difficulty = saved.difficulty,
            mistakes = mistakes,
            elapsedSeconds = elapsedSeconds,
            isPaused = isPaused,
            gameWon = false,
            gameOver = false
        )
        startTimer()
    }

    private fun saveCurrentGameState() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state is GameUiState.Playing && !state.gameWon && !state.gameOver) {
                repository.saveActiveGame(
                    difficulty = currentDifficulty,
                    elapsedSeconds = elapsedSeconds,
                    mistakes = mistakes,
                    cells = _cells.value
                )
            }
        }
    }

    // Checks game variables
    fun togglePlayPause() {
        val state = _uiState.value
        if (state is GameUiState.Playing) {
            isPaused = !isPaused
            _uiState.value = state.copy(isPaused = isPaused)
        }
    }

    fun selectCell(index: Int) {
        val state = _uiState.value
        if (state is GameUiState.Playing && !state.isPaused && !state.gameWon && !state.gameOver) {
            _selectedCellIndex.value = index
        }
    }

    fun togglePencilMode() {
        _isPencilMode.value = !_isPencilMode.value
    }

    // User inputs a number (1-9)
    fun inputNumber(number: Int) {
        val state = _uiState.value as? GameUiState.Playing ?: return
        if (state.isPaused || state.gameWon || state.gameOver) return

        val selectedIdx = _selectedCellIndex.value ?: return
        val currentList = _cells.value.toMutableList()
        val targetCell = currentList[selectedIdx]

        if (targetCell.isClue) return // Cannot modify initial clues

        // Save current board for undo
        pushToUndo()

        if (_isPencilMode.value) {
            // Pencil Mode: Toggle candidate number in notes
            val currentNotes = targetCell.pencilNotes
            val updatedNotes = if (currentNotes.contains(number)) {
                currentNotes - number
            } else {
                currentNotes + number
            }
            currentList[selectedIdx] = targetCell.copy(
                value = 0, // Clear user value when editing pencil items
                pencilNotes = updatedNotes
            )
            _cells.value = SudokuEngine.detectConflicts(currentList)
        } else {
            // Norm Mode: Input value directly
            // If the user inputs the exact same number, clear it (convenient erase toggle)
            val newValue = if (targetCell.value == number) 0 else number
            var newMistakes = mistakes

            // Check if entered value is wrong (matches the static generated solution)
            if (newValue != 0 && newValue != targetCell.solutionValue) {
                newMistakes++
                mistakes = newMistakes
            }

            currentList[selectedIdx] = targetCell.copy(
                value = newValue,
                pencilNotes = emptySet(), // Inputting a solid value clears pencil notes
                isError = newValue != 0 && newValue != targetCell.solutionValue
            )

            // AutoConflict checks
            val recheckedList = SudokuEngine.detectConflicts(currentList)
            _cells.value = recheckedList

            val isCompleted = checkVictoryConditions(recheckedList)
            val isFailed = newMistakes >= 3

            _uiState.value = state.copy(
                mistakes = newMistakes,
                gameWon = isCompleted,
                gameOver = isFailed
            )

            if (isCompleted) {
                stopTimer()
                viewModelScope.launch {
                    repository.updateStatsOnVictory(currentDifficulty, elapsedSeconds)
                    repository.deleteActiveGame()
                }
            } else if (isFailed) {
                stopTimer()
                viewModelScope.launch {
                    repository.updateStatsOnDefeat(currentDifficulty)
                    repository.deleteActiveGame()
                }
            } else {
                saveCurrentGameState()
            }
        }
    }

    // User erases current selected cell
    fun eraseCell() {
        val state = _uiState.value as? GameUiState.Playing ?: return
        if (state.isPaused || state.gameWon || state.gameOver) return

        val selectedIdx = _selectedCellIndex.value ?: return
        val currentList = _cells.value.toMutableList()
        val targetCell = currentList[selectedIdx]

        if (targetCell.isClue) return

        pushToUndo()

        currentList[selectedIdx] = targetCell.copy(
            value = 0,
            pencilNotes = emptySet(),
            isError = false
        )
        _cells.value = SudokuEngine.detectConflicts(currentList)
        saveCurrentGameState()
    }

    // Grants direct assistance by completing the active selected cell
    fun useHint() {
        val state = _uiState.value as? GameUiState.Playing ?: return
        if (state.isPaused || state.gameWon || state.gameOver) return

        val selectedIdx = _selectedCellIndex.value ?: return
        val currentList = _cells.value.toMutableList()
        val targetCell = currentList[selectedIdx]

        if (targetCell.isClue || targetCell.value == targetCell.solutionValue) return

        pushToUndo()

        // Apply solution value cleanly
        currentList[selectedIdx] = targetCell.copy(
            value = targetCell.solutionValue,
            pencilNotes = emptySet(),
            isError = false
        )

        val recheckedList = SudokuEngine.detectConflicts(currentList)
        _cells.value = recheckedList

        val isCompleted = checkVictoryConditions(recheckedList)
        _uiState.value = state.copy(
            gameWon = isCompleted
        )

        if (isCompleted) {
            stopTimer()
            viewModelScope.launch {
                repository.updateStatsOnVictory(currentDifficulty, elapsedSeconds)
                repository.deleteActiveGame()
            }
        } else {
            saveCurrentGameState()
        }
    }

    // Reverts to the previous board configuration
    fun performUndo() {
        if (undoStack.isNotEmpty()) {
            _cells.value = undoStack.pop()
            saveCurrentGameState()
        }
    }

    private fun pushToUndo() {
        if (undoStack.size > 25) {
            undoStack.removeAt(0) // Maintain max undo bounds
        }
        undoStack.push(_cells.value.toList())
    }

    private fun checkVictoryConditions(list: List<Cell>): Boolean {
        for (cell in list) {
            if (cell.value == 0 || cell.value != cell.solutionValue) {
                return false
            }
        }
        return true
    }

    fun clearStats() {
        viewModelScope.launch {
            repository.clearStats()
        }
    }
}
