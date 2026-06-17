package com.example.sudoku

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// Bold Typography Aesthetic Color Scheme
class SudokuColors(val isDark: Boolean) {
    val background = if (isDark) Color(0xFF121214) else Color(0xFFFEF7FF)
    val onBackground = if (isDark) Color(0xFFE6E1E5) else Color(0xFF1D1B20)
    val surface = if (isDark) Color(0xFF1D1B20) else Color(0xFFFFFFFF)
    val onSurface = if (isDark) Color(0xFFE6E1E5) else Color(0xFF1D1B20)
    
    val primary = if (isDark) Color(0xFFD0BCFF) else Color(0xFF6750A4)
    val onPrimary = if (isDark) Color(0xFF381E72) else Color(0xFFFFFFFF)
    
    val primaryContainer = if (isDark) Color(0xFF4F378B) else Color(0xFFEADDFF)
    val onPrimaryContainer = if (isDark) Color(0xFFEADDFF) else Color(0xFF21005D)
    
    val borderMedium = if (isDark) Color(0xFF49454F) else Color(0xFFCAC4D0)
    val textMuted = if (isDark) Color(0xFFD0BCFF) else Color(0xFF6750A4)
    
    val accentBlue = if (isDark) Color(0xFF38BDF8) else Color(0xFF0061A4)
    val containerBlue = if (isDark) Color(0xFF004977) else Color(0xFFD3E3FD)
    val onContainerBlue = if (isDark) Color(0xFFD3E3FD) else Color(0xFF001C38)
    
    val correctGreen = if (isDark) Color(0xFF10B981) else Color(0xFF00875A)
    val errorRed = if (isDark) Color(0xFFEF4444) else Color(0xFFB3261E)
    
    // Grid Lines & Board Layout
    val majorDivider = if (isDark) Color(0xFFD0BCFF) else Color(0xFF1D1B20)
    val cellBorder = if (isDark) Color(0x33D0BCFF) else Color(0x336750A4)
    val cellEmpty = if (isDark) Color(0xFF1D1B20) else Color(0xFFFFFFFF)
    
    // Selection Highlights
    val cellSelection = if (isDark) Color(0xFF4F378B) else Color(0xFFEADDFF)
    val cellSameValue = if (isDark) Color(0x40F3E5F5) else Color(0x40E1BEE7)
    val cellScannerMatch = if (isDark) Color(0x0CFFFFFF) else Color(0x0C1D1B20)
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun SudokuApp(viewModel: SudokuViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cells by viewModel.cells.collectAsStateWithLifecycle()
    val selectedIdx by viewModel.selectedCellIndex.collectAsStateWithLifecycle()
    val isPencilMode by viewModel.isPencilMode.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val savedGame by viewModel.activeSavedGame.collectAsStateWithLifecycle()
    val stats by viewModel.allStats.collectAsStateWithLifecycle()

    val colors = remember(isDarkMode) { SudokuColors(isDarkMode) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background,
        contentColor = colors.onBackground
    ) {
        AnimatedContent(
            targetState = uiState,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
            },
            label = "ScreenTransition"
        ) { targetState ->
            when (targetState) {
                is GameUiState.Welcome -> {
                    MainMenuScreen(
                        isDarkMode = isDarkMode,
                        colors = colors,
                        savedGame = savedGame,
                        onToggleTheme = { viewModel.toggleDarkMode() },
                        onNewGame = { diff -> viewModel.startNewGame(diff) },
                        onResumeGame = { resumeData -> viewModel.resumeGame(resumeData) },
                        onViewStats = { viewModel.goToStats() }
                    )
                }
                is GameUiState.Playing -> {
                    SudokuGamePlayScreen(
                        isDarkMode = isDarkMode,
                        colors = colors,
                        difficulty = targetState.difficulty,
                        mistakes = targetState.mistakes,
                        elapsedSeconds = targetState.elapsedSeconds,
                        isPaused = targetState.isPaused,
                        gameWon = targetState.gameWon,
                        gameOver = targetState.gameOver,
                        maxMistakes = targetState.maxMistakes,
                        cells = cells,
                        selectedIdx = selectedIdx,
                        isPencilMode = isPencilMode,
                        onToggleTheme = { viewModel.toggleDarkMode() },
                        onCellSelect = { idx -> viewModel.selectCell(idx) },
                        onNumberInput = { num -> viewModel.inputNumber(num) },
                        onErase = { viewModel.eraseCell() },
                        onUndo = { viewModel.performUndo() },
                        onHint = { viewModel.useHint() },
                        onTogglePause = { viewModel.togglePlayPause() },
                        onTogglePencil = { viewModel.togglePencilMode() },
                        onBack = { viewModel.goToMenu() }
                    )
                }
                is GameUiState.StatsView -> {
                    StatsSummaryScreen(
                        colors = colors,
                        statsList = stats,
                        onClearStats = { viewModel.clearStats() },
                        onBack = { viewModel.goToMenu() }
                    )
                }
            }
        }
    }
}

@Composable
fun MainMenuScreen(
    isDarkMode: Boolean,
    colors: SudokuColors,
    savedGame: ActiveGameData?,
    onToggleTheme: () -> Unit,
    onNewGame: (Difficulty) -> Unit,
    onResumeGame: (ActiveGameData) -> Unit,
    onViewStats: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .drawBehind {
                val circleColor = if (isDarkMode) Color(0x15D0BCFF) else Color(0x156750A4)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(circleColor, Color.Transparent),
                        center = center,
                        radius = size.minDimension * 0.7f
                    )
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Dynamic Quick Theme Toggle Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.borderMedium, CircleShape)
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Toggle Theme Mode",
                    tint = colors.primary
                )
            }
        }

        // Title Branding Area (High bold typographer styling)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .border(1.5.dp, colors.primary, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Grid4x4,
                    contentDescription = "Sudoku Logo",
                    tint = colors.primary,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "SUDOKU MASTER",
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                letterSpacing = 2.sp,
                color = colors.onBackground
            )

            Text(
                text = "PURE BOLD LOGIC EXPERIENCE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textMuted,
                modifier = Modifier.padding(top = 8.dp),
                letterSpacing = 1.5.sp
            )
        }

        // Continue Active game block card
        if (savedGame != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onResumeGame(savedGame) }
                    .border(2.dp, colors.primary, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = colors.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "CONTINUE ACTIVE SESSION",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textMuted,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${savedGame.difficulty.name} Mode",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = colors.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Timer: ${formatTime(savedGame.elapsedSeconds)}",
                            fontSize = 13.sp,
                            color = colors.onSurface.copy(0.7f)
                        )
                    }

                    // Floating Round Controller button matching bold aesthetic
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(colors.primaryContainer)
                            .border(1.5.dp, colors.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Continue",
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }

        // Playing Options Deck list
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "SELECT LEVEL CHALLENGE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onBackground.copy(alpha = 0.6f),
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            DifficultyTierButton(
                title = "EASY PUZZLES",
                subtitle = "Ideal core starter • 40-45 Clues",
                colors = colors,
                themeColor = colors.correctGreen,
                onClick = { onNewGame(Difficulty.EASY) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            DifficultyTierButton(
                title = "MEDIUM PUZZLES",
                subtitle = "Intermediate reasoning • 32-37 Clues",
                colors = colors,
                themeColor = colors.primary,
                onClick = { onNewGame(Difficulty.MEDIUM) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            DifficultyTierButton(
                title = "EXPERT PUZZLES",
                subtitle = "A genuine ultimate brain test • 24-28 Clues",
                colors = colors,
                themeColor = colors.errorRed,
                onClick = { onNewGame(Difficulty.HARD) }
            )
        }

        // Metrics triggers button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(
                onClick = onViewStats,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.primary)
            ) {
                Icon(
                    imageVector = Icons.Default.BarChart,
                    contentDescription = "Statistics icon",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CAREER METRICS",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }
        }
    }
}

@Composable
fun DifficultyTierButton(
    title: String,
    subtitle: String,
    colors: SudokuColors,
    themeColor: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .border(1.5.dp, colors.borderMedium, RoundedCornerShape(16.dp)),
        colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = colors.onSurface,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = colors.onSurface.copy(alpha = 0.6f)
                )
            }

            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(themeColor)
                    .border(2.dp, colors.surface, CircleShape)
            )
        }
    }
}

@Composable
fun SudokuGamePlayScreen(
    isDarkMode: Boolean,
    colors: SudokuColors,
    difficulty: Difficulty,
    mistakes: Int,
    elapsedSeconds: Long,
    isPaused: Boolean,
    gameWon: Boolean,
    gameOver: Boolean,
    maxMistakes: Int,
    cells: List<Cell>,
    selectedIdx: Int?,
    isPencilMode: Boolean,
    onToggleTheme: () -> Unit,
    onCellSelect: (Int) -> Unit,
    onNumberInput: (Int) -> Unit,
    onErase: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onTogglePause: () -> Unit,
    onTogglePencil: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back icon",
                        tint = colors.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "SUDOKU MASTER",
                    fontWeight = FontWeight.Black,
                    fontSize = 19.sp,
                    color = colors.onBackground,
                    letterSpacing = 1.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Theme option Toggle",
                            tint = colors.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = onTogglePause) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = "Pause button controller",
                            tint = colors.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        },
        containerColor = colors.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            
            // Bold Info Metrics HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tier Level
                Column {
                    Text(
                        text = "DIFFICULTY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = difficulty.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = colors.onBackground
                    )
                }

                // Mistakes Count Tracker
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "MISTAKES",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "$mistakes / $maxMistakes",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = if (mistakes >= maxMistakes) colors.errorRed else colors.onBackground
                    )
                }

                // Clock timer
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "ELAPSED",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = formatTime(elapsedSeconds),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = colors.onBackground
                    )
                }
            }

            // Grid Play Space Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(2.5.dp, colors.majorDivider, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (isPaused) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.surface)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PauseCircle,
                            contentDescription = "Overlay Paused",
                            tint = colors.primary,
                            modifier = Modifier.size(68.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "GAME PAUSED",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = colors.onSurface,
                            letterSpacing = 1.5.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onTogglePause,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                "Resume Play",
                                fontWeight = FontWeight.Black,
                                color = colors.onPrimary
                            )
                        }
                    }
                } else if (cells.isNotEmpty()) {
                    SudokuGrid(
                        colors = colors,
                        cells = cells,
                        selectedIdx = selectedIdx,
                        onCellSelect = onCellSelect
                    )
                }
            }

            // Secondary functional button toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolbarActionItem(
                    colors = colors,
                    label = "Undo",
                    icon = Icons.Default.Undo,
                    onClick = onUndo
                )

                ToolbarActionItem(
                    colors = colors,
                    label = "Erase",
                    icon = Icons.Default.Clear,
                    onClick = onErase
                )

                ToolbarActionItem(
                    colors = colors,
                    label = "Notes",
                    icon = Icons.Default.Edit,
                    isActive = isPencilMode,
                    onClick = onTogglePencil
                )

                ToolbarActionItem(
                    colors = colors,
                    label = "Hint",
                    icon = Icons.Default.Lightbulb,
                    onClick = onHint
                )
            }

            // Primary 1 to 9 Dock Pad Selector Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .border(1.5.dp, colors.borderMedium, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (num in 1..9) {
                        val isUsedUp = checkIfDigitIsUsedUp(num, cells)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.72f) // Custom height ratio for premium board tile feels
                                .padding(horizontal = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isUsedUp) colors.background else colors.primaryContainer
                                )
                                .border(
                                    1.dp,
                                    if (isUsedUp) Color.Transparent else colors.primary,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = !isPaused) { onNumberInput(num) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = num.toString(),
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isUsedUp) colors.onSurface.copy(0.2f) else colors.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal alerts for end state configurations
    if (gameWon) {
        SudokuEndDialog(
            colors = colors,
            title = "VICTORY ACHIEVED!",
            subText = "Outstanding reasoning skills! All cells solved.",
            buttonText = "Fantastic",
            isVictory = true,
            mistakes = mistakes,
            elapsedSeconds = elapsedSeconds,
            difficulty = difficulty,
            onAction = onBack
        )
    } else if (gameOver) {
        SudokuEndDialog(
            colors = colors,
            title = "PUZZLE FAILED",
            subText = "Maximum allowed mistakes reached.",
            buttonText = "Back to Menu",
            isVictory = false,
            mistakes = mistakes,
            elapsedSeconds = elapsedSeconds,
            difficulty = difficulty,
            onAction = onBack
        )
    }
}

// Check digit completion status on grid
private fun checkIfDigitIsUsedUp(num: Int, cells: List<Cell>): Boolean {
    if (cells.size < 81) return false
    var count = 0
    for (cell in cells) {
        if (cell.value == num && !cell.isError) {
            count++
        }
    }
    return count >= 9
}

@Composable
fun SudokuGrid(
    colors: SudokuColors,
    cells: List<Cell>,
    selectedIdx: Int?,
    onCellSelect: (Int) -> Unit
) {
    val selectedCell = selectedIdx?.let { cells.getOrNull(it) }
    val selVal = selectedCell?.value ?: 0
    val selRow = selectedCell?.row ?: -1
    val selCol = selectedCell?.col ?: -1
    val selBox = if (selRow != -1 && selCol != -1) (selRow / 3) * 3 + (selCol / 3) else -1

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(1.dp)
    ) {
        val totalWidth = maxWidth
        val cellSide = totalWidth / 9f

        // Highlight backdrops of scanning row & column
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (selectedIdx != null) {
                        // Horizontal background
                        drawRect(
                            color = colors.cellScannerMatch,
                            topLeft = androidx.compose.ui.geometry.Offset(0f, selRow * cellSide.toPx()),
                            size = androidx.compose.ui.geometry.Size(totalWidth.toPx(), cellSide.toPx())
                        )
                        // Vertical background
                        drawRect(
                            color = colors.cellScannerMatch,
                            topLeft = androidx.compose.ui.geometry.Offset(selCol * cellSide.toPx(), 0f),
                            size = androidx.compose.ui.geometry.Size(cellSide.toPx(), totalWidth.toPx())
                        )
                    }
                }
        )

        // Interactive individual grid items
        for (i in 0 until 81) {
            val cell = cells[i]
            val row = i / 9
            val col = i % 9
            val cellBoxIdx = (row / 3) * 3 + (col / 3)

            val isSelected = i == selectedIdx
            val isScannerMatch = (row == selRow || col == selCol || cellBoxIdx == selBox)
            val isSameValueMatch = (selVal != 0 && cell.value == selVal)

            Box(
                modifier = Modifier
                    .offset(
                        x = cellSide * col.toFloat(),
                        y = cellSide * row.toFloat()
                    )
                    .size(cellSide)
                    .clip(RectangleShape)
                    .background(
                        when {
                            isSelected -> colors.cellSelection
                            isSameValueMatch -> colors.cellSameValue
                            isScannerMatch -> colors.cellScannerMatch
                            else -> colors.cellEmpty
                        }
                    )
                    .border(
                        width = 0.5.dp,
                        color = colors.cellBorder
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = colors.primary),
                        onClick = { onCellSelect(i) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (cell.value != 0) {
                    Text(
                        text = cell.value.toString(),
                        fontSize = 22.sp,
                        fontWeight = if (cell.isClue) FontWeight.Black else FontWeight.Bold,
                        color = when {
                            cell.isError -> colors.errorRed
                            cell.isClue -> colors.onBackground
                            else -> colors.accentBlue
                        }
                    )
                } else if (cell.pencilNotes.isNotEmpty()) {
                    PencilNotesMiniGrid(notes = cell.pencilNotes, accentColor = colors.primary)
                }
            }
        }

        // Draw thick division separation gridlines on top
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val scaleFactor = cellSide.toPx()
                    for (i in 1..2) {
                        val pos = (i * 3).toFloat() * scaleFactor
                        // Draw Vertical bold borders
                        drawLine(
                            color = colors.majorDivider,
                            start = androidx.compose.ui.geometry.Offset(pos, 0f),
                            end = androidx.compose.ui.geometry.Offset(pos, size.height),
                            strokeWidth = 3.dp.toPx()
                        )
                        // Draw Horizontal bold borders
                        drawLine(
                            color = colors.majorDivider,
                            start = androidx.compose.ui.geometry.Offset(0f, pos),
                            end = androidx.compose.ui.geometry.Offset(size.width, pos),
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                }
        )
    }
}

@Composable
fun PencilNotesMiniGrid(notes: Set<Int>, accentColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(1.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        for (row in 0..2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (col in 0..2) {
                    val value = row * 3 + col + 1
                    Text(
                        text = if (notes.contains(value)) value.toString() else " ",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = accentColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ToolbarActionItem(
    colors: SudokuColors,
    label: String,
    icon: ImageVector,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isActive) colors.primaryContainer else colors.surface
                )
                .border(
                    1.5.dp,
                    if (isActive) colors.primary else colors.borderMedium,
                    RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) colors.onPrimaryContainer else colors.onBackground,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            color = if (isActive) colors.primary else colors.onBackground.copy(0.7f),
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun StatsSummaryScreen(
    colors: SudokuColors,
    statsList: List<UserStatsEntity>,
    onClearStats: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .background(colors.background)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Headers Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Return to Menu",
                    tint = colors.onBackground
                )
            }

            Text(
                text = "CAREER METRICS",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = colors.onBackground,
                letterSpacing = 1.sp
            )

            IconButton(onClick = onClearStats) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Clear stats",
                    tint = colors.errorRed
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Large Stats scroll configuration
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val easyStats = statsList.find { it.difficulty == "EASY" } ?: UserStatsEntity("EASY")
            val mediumStats = statsList.find { it.difficulty == "MEDIUM" } ?: UserStatsEntity("MEDIUM")
            val hardStats = statsList.find { it.difficulty == "HARD" } ?: UserStatsEntity("HARD")

            StatsTierCard(title = "EASY PUZZLES", stats = easyStats, accentColor = colors.correctGreen, colors = colors)
            StatsTierCard(title = "MEDIUM PUZZLES", stats = mediumStats, accentColor = colors.primary, colors = colors)
            StatsTierCard(title = "EXPERT PUZZLES", stats = hardStats, accentColor = colors.errorRed, colors = colors)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .border(2.dp, colors.primary, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                "Back to Menu",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = colors.onPrimary
            )
        }
    }
}

@Composable
fun StatsTierCard(
    title: String,
    stats: UserStatsEntity,
    accentColor: Color,
    colors: SudokuColors
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, accentColor.copy(0.3f), RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = accentColor,
                    letterSpacing = 1.sp
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.TrendingUp,
                        contentDescription = "Streak Icon",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Streak: ${stats.currentStreak} (Max ${stats.maxStreak})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Played Grid Level
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYED",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface.copy(alpha = 0.6f),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = stats.gamesPlayed.toString(),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = colors.onSurface
                    )
                }

                // Solved Grid Level
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SOLVED",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface.copy(alpha = 0.6f),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = stats.gamesWon.toString(),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = colors.onSurface
                    )
                }

                // Efficiency Ratio Rate
                val winRatio = if (stats.gamesPlayed > 0) (stats.gamesWon * 100) / stats.gamesPlayed else 0
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "WIN RATE",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface.copy(alpha = 0.6f),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "$winRatio%",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = accentColor
                    )
                }

                // Custom Best timer score
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "BEST TIME",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface.copy(alpha = 0.6f),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = if (stats.bestTimeSeconds == 0L) "--:--" else formatTime(stats.bestTimeSeconds),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Black,
                        color = colors.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun SudokuEndDialog(
    colors: SudokuColors,
    title: String,
    subText: String,
    buttonText: String,
    isVictory: Boolean,
    mistakes: Int,
    elapsedSeconds: Long,
    difficulty: Difficulty,
    onAction: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .border(
                    width = 2.5.dp,
                    color = if (isVictory) colors.correctGreen else colors.errorRed,
                    shape = RoundedCornerShape(24.dp)
                ),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(
                            if (isVictory) colors.correctGreen.copy(0.12f) else colors.errorRed.copy(0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isVictory) Icons.Default.EmojiEvents else Icons.Default.SentimentVeryDissatisfied,
                        contentDescription = "Emblem status icon",
                        tint = if (isVictory) colors.correctGreen else colors.errorRed,
                        modifier = Modifier.size(46.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isVictory) colors.correctGreen else colors.errorRed,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = subText,
                    fontSize = 13.sp,
                    color = colors.onSurface.copy(0.7f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Stats Summary Metrics area
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.background)
                        .border(1.dp, colors.borderMedium, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "LEVEL",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                        Text(
                            text = difficulty.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = colors.onBackground
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "TIME SOLVED",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                        Text(
                            text = formatTime(elapsedSeconds),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = colors.onBackground
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "MISTAKES",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                        Text(
                            text = "$mistakes / 3",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = if (mistakes >= 3) colors.errorRed else colors.onBackground
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVictory) colors.correctGreen else colors.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .border(
                            1.dp,
                            if (isVictory) Color.Transparent else colors.borderMedium,
                            RoundedCornerShape(12.dp)
                        ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = buttonText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isVictory) colors.surface else colors.onPrimary
                    )
                }
            }
        }
    }
}

private fun formatTime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format("%02d:%02d:%02d", h, m, s)
    } else {
        String.format("%02d:%02d", m, s)
    }
}
