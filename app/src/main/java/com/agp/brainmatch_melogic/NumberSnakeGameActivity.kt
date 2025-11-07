package com.agp.brainmatch_melogic

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

data class NumberBubble(
    val number: Int,
    val x: Float,
    val y: Float,
    var isCollected: Boolean = false,
    var isHighlighted: Boolean = false,
    val id: Int = Random.nextInt()
)

data class LevelConfig(
    val count: Int,
    val startNumber: Int,
    val bubbleSize: Int,
    val minDistance: Float
)

fun getLevelConfig(level: Int, seed: Long = level * 12345L): LevelConfig {
    val random = Random(seed)
    return when {
        level <= 5 -> LevelConfig(
            count = 8 + (level - 1),
            startNumber = 1,
            bubbleSize = 65,
            minDistance = 0.20f
        )
        level <= 10 -> LevelConfig(
            count = 10 + ((level - 6) / 2),
            startNumber = random.nextInt(10, 50),
            bubbleSize = 58,
            minDistance = 0.18f
        )
        level <= 15 -> LevelConfig(
            count = 12 + ((level - 11) / 2),
            startNumber = random.nextInt(30, 80),
            bubbleSize = 52,
            minDistance = 0.16f
        )
        else -> LevelConfig(
            count = minOf(14 + ((level - 16) / 3), 16),
            startNumber = random.nextInt(50, 150),
            bubbleSize = 48,
            minDistance = 0.15f
        )
    }
}

class NumberSnakeGameActivity : ComponentActivity() {
    private lateinit var soundManager: SoundManager
    private lateinit var adManager: AdManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        WindowCompat.setDecorFitsSystemWindows(window, false)

        onBackPressedDispatcher.addCallback(this) {
            val intent = Intent(this@NumberSnakeGameActivity, NumberSnakeMenuActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }

        soundManager = SoundManager(this)
        adManager = AdManager(this)

        val gamePrefs = GamePreferences(this, "NumberSnake")
        val audioPrefs = AudioPreferences(this)

        val startLevel = intent.getIntExtra("LEVEL", gamePrefs.getCurrentLevel())

        soundManager.setSoundEnabled(audioPrefs.isSoundEnabled())
        soundManager.setMusicEnabled(audioPrefs.isMusicEnabled())
        soundManager.setSoundVolume(audioPrefs.getSoundVolume())
        soundManager.setMusicVolume(audioPrefs.getMusicVolume())

        adManager.loadInterstitialAd()

        setContent {
            BrainMatchTheme {
                NumberSnakeGameScreen(
                    startLevel = startLevel,
                    gamePrefs = gamePrefs,
                    soundManager = soundManager,
                    adManager = adManager,
                    onBackToMenu = {
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        soundManager.release()
    }
}

@Composable
fun NumberSnakeGameScreen(
    startLevel: Int,
    gamePrefs: GamePreferences,
    soundManager: SoundManager,
    adManager: AdManager,
    onBackToMenu: () -> Unit
) {
    var level by remember { mutableStateOf(startLevel) }
    var score by remember { mutableStateOf(gamePrefs.getCurrentScore()) }
    var gameState by remember { mutableStateOf<SnakeGameState>(SnakeGameState.Playing) }
    val levelConfig = remember(level) { getLevelConfig(level, level * 12345L) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFE8F5E9),
                        Color(0xFFFFF9C4),
                        Color(0xFFE1F5FE)
                    )
                )
            )
    ) {
        when (gameState) {
            is SnakeGameState.Playing -> {
                SnakePlayingScreen(
                    level = level,
                    score = score,
                    config = levelConfig,
                    soundManager = soundManager,
                    onLevelComplete = { earnedScore ->
                        soundManager.playWin()
                        score += earnedScore
                        gamePrefs.saveCurrentScore(score)
                        gamePrefs.saveHighScore(score)
                        gameState = SnakeGameState.Win(earnedScore)
                    },
                    onGameOver = {
                        soundManager.playGameOver()
                        gamePrefs.saveHighScore(score)
                        gameState = SnakeGameState.GameOver
                    }
                )
            }
            is SnakeGameState.Win -> {
                val earnedScore = (gameState as SnakeGameState.Win).earnedScore
                SnakeWinScreen(
                    level = level,
                    score = score,
                    earnedScore = earnedScore,
                    soundManager = soundManager,
                    onNextLevel = {
                        level++
                        if (level > gamePrefs.getCurrentLevel()) {
                            gamePrefs.saveCurrentLevel(level)
                        }

                        // Show ad every 4 levels
                        if (level % 4 == 1 && level > 1) {
                            adManager.showInterstitialAd(adManager.context as Activity) {
                                gamePrefs.incrementGamesPlayed()
                                gameState = SnakeGameState.Playing
                            }
                        } else {
                            gamePrefs.incrementGamesPlayed()
                            gameState = SnakeGameState.Playing
                        }
                    },
                    onBackToMenu = onBackToMenu
                )
            }
            is SnakeGameState.GameOver -> {
                SnakeGameOverScreen(
                    level = level,
                    score = score,
                    highScore = gamePrefs.getHighScore(),
                    soundManager = soundManager,
                    onRetry = {
                        soundManager.playClick()
                        gameState = SnakeGameState.Playing
                    },
                    onBackToMenu = onBackToMenu
                )
            }
        }
    }
}

sealed class SnakeGameState {
    object Playing : SnakeGameState()
    data class Win(val earnedScore: Int) : SnakeGameState()
    object GameOver : SnakeGameState()
}

@Composable
fun SnakePlayingScreen(
    level: Int,
    score: Int,
    config: LevelConfig,
    soundManager: SoundManager,
    onLevelComplete: (Int) -> Unit,
    onGameOver: () -> Unit
) {
    val startNumber = config.startNumber
    val endNumber = startNumber + config.count - 1
    val timeLimit = 30 + (config.count * 2)

    var currentTarget by remember { mutableStateOf(startNumber) }
    var timeLeft by remember { mutableStateOf(timeLimit) }
    var currentScore by remember { mutableStateOf(0) }
    var combo by remember { mutableStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }

    val bubbles = remember { mutableStateListOf<NumberBubble>() }
    val pathPoints = remember { mutableStateListOf<Offset>() }
    val snakeTrail = remember { mutableStateListOf<Int>() }

    val scope = rememberCoroutineScope()

    LaunchedEffect(level) {
        val numbers = (startNumber..endNumber).toList()
        val positions = generateOptimalPositions(
            count = numbers.size,
            minDistance = config.minDistance
        )

        bubbles.clear()
        numbers.forEachIndexed { index, num ->
            bubbles.add(
                NumberBubble(
                    number = num,
                    x = positions[index].first,
                    y = positions[index].second
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        while (timeLeft > 0) {
            delay(1000)
            timeLeft--

            if (timeLeft in 1..5) {
                soundManager.playCountdown()
            }
        }
        onGameOver()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameHeader(
            level = level,
            timeLeft = timeLeft,
            score = score + currentScore,
            combo = combo,
            currentTarget = currentTarget,
            startNumber = startNumber,
            endNumber = endNumber
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
                .navigationBarsPadding()
        ) {
            SnakeGameArea(
                bubbles = bubbles,
                currentTarget = currentTarget,
                pathPoints = pathPoints,
                snakeTrail = snakeTrail,
                isDragging = isDragging,
                bubbleSize = config.bubbleSize,
                onDragStart = {
                    isDragging = true
                    pathPoints.clear()
                },
                onDragMove = { position, canvasSize ->
                    pathPoints.add(position)

                    bubbles.forEach { bubble ->
                        if (!bubble.isCollected && bubble.number == currentTarget) {
                            val bubbleX = bubble.x * canvasSize.x
                            val bubbleY = bubble.y * canvasSize.y
                            val hitRadius = (config.bubbleSize / 2f) * 1.2f
                            val distance = sqrt(
                                (position.x - bubbleX).pow(2) +
                                        (position.y - bubbleY).pow(2)
                            )

                            if (distance < hitRadius) {
                                soundManager.playMatch()
                                bubble.isCollected = true
                                snakeTrail.add(bubble.number)
                                combo++
                                currentScore += 10 * combo
                                currentTarget++

                                if (currentTarget > endNumber) {
                                    scope.launch {
                                        delay(500)
                                        val earnedScore = timeLeft * 10 + (combo * 50) + currentScore
                                        onLevelComplete(earnedScore)
                                    }
                                }
                            }
                        }
                    }
                },
                onDragEnd = {
                    isDragging = false

                    if (currentTarget <= endNumber && snakeTrail.isNotEmpty()) {
                        soundManager.playWrong()
                        bubbles.forEach { it.isCollected = false }
                        currentTarget = startNumber
                        combo = 0
                        snakeTrail.clear()
                    }

                    pathPoints.clear()
                }
            )
        }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            BannerAdView(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            )
        }
    }
}

@Composable
fun GameHeader(
    level: Int,
    timeLeft: Int,
    score: Int,
    combo: Int,
    currentTarget: Int,
    startNumber: Int,
    endNumber: Int
) {
    val totalNumbers = endNumber - startNumber + 1
    val progress = ((currentTarget - startNumber).toFloat() / totalNumbers).coerceIn(0f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.9f)
        ),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HeaderItem("🎯", "Level $level", Color(0xFF4CAF50))
                HeaderItem("⏱️", "${timeLeft}s", if (timeLeft <= 10) Color(0xFFFF4444) else Color(0xFF2196F3))
                HeaderItem("⭐", score.toString(), Color(0xFFFFD700))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Target: $currentTarget",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                    Text(
                        text = "Akhir: $endNumber",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }

                if (combo > 1) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFF9800).copy(alpha = 0.3f)
                        )
                    ) {
                        Text(
                            text = "🔥 Combo x$combo",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF6F00),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF4CAF50),
                trackColor = Color(0xFFE0E0E0),
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun HeaderItem(emoji: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = emoji, fontSize = 20.sp)
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun SnakeGameArea(
    bubbles: List<NumberBubble>,
    currentTarget: Int,
    pathPoints: List<Offset>,
    snakeTrail: List<Int>,
    isDragging: Boolean,
    bubbleSize: Int,
    onDragStart: () -> Unit,
    onDragMove: (Offset, Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    var canvasSize by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.7f))
            .border(3.dp, Color(0xFF4CAF50).copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            val position = change.position

                            when {
                                change.pressed && !change.previousPressed -> {
                                    onDragStart()
                                    onDragMove(position, canvasSize)
                                    change.consume()
                                }
                                change.pressed -> {
                                    onDragMove(position, canvasSize)
                                    change.consume()
                                }
                                !change.pressed && change.previousPressed -> {
                                    onDragEnd()
                                    change.consume()
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates ->
                    canvasSize = Offset(
                        coordinates.size.width.toFloat(),
                        coordinates.size.height.toFloat()
                    )
                }
        ) {
            if (pathPoints.size > 1) {
                val path = Path()
                path.moveTo(pathPoints[0].x, pathPoints[0].y)
                for (i in 1 until pathPoints.size) {
                    path.lineTo(pathPoints[i].x, pathPoints[i].y)
                }

                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF4CAF50),
                            Color(0xFF8BC34A),
                            Color(0xFFCDDC39)
                        )
                    ),
                    style = Stroke(width = 20f, cap = StrokeCap.Round)
                )

                if (pathPoints.isNotEmpty()) {
                    val lastPoint = pathPoints.last()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFEB3B), Color(0xFFFFC107))
                        ),
                        radius = 15f,
                        center = lastPoint
                    )
                }
            }
        }

        bubbles.forEach { bubble ->
            if (!bubble.isCollected && canvasSize != Offset.Zero) {
                NumberBubbleView(
                    bubble = bubble,
                    canvasSize = canvasSize,
                    isTarget = bubble.number == currentTarget,
                    isNext = bubble.number == currentTarget + 1,
                    isInTrail = snakeTrail.contains(bubble.number),
                    bubbleSize = bubbleSize
                )
            }
        }

        if (!isDragging && snakeTrail.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF4CAF50).copy(alpha = 0.9f)
                    )
                ) {
                    Text(
                        text = "👆 Geser dan Tahan Jari!\nJangan Dilepas!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NumberBubbleView(
    bubble: NumberBubble,
    canvasSize: Offset,
    isTarget: Boolean,
    isNext: Boolean,
    isInTrail: Boolean,
    bubbleSize: Int
) {
    val scale by animateFloatAsState(
        targetValue = if (isTarget) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val bubbleDp = bubbleSize.dp
    val density = LocalDensity.current
    val bubbleSizePx = with(density) { bubbleDp.toPx() }
    val fontSize = (bubbleSize * 0.38f).sp

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (bubble.x * canvasSize.x - bubbleSizePx / 2).toInt(),
                    (bubble.y * canvasSize.y - bubbleSizePx / 2).toInt()
                )
            }
            .size(bubbleDp)
            .scale(if (isTarget) scale * pulseScale else scale)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    brush = when {
                        isTarget -> Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFF6B9D),
                                Color(0xFFFF1744)
                            )
                        )
                        isNext -> Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFD54F),
                                Color(0xFFFFB300)
                            )
                        )
                        else -> Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF81D4FA),
                                Color(0xFF039BE5)
                            )
                        )
                    }
                )
                .border(
                    width = if (isTarget) 3.dp else 2.dp,
                    color = Color.White,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = bubble.number.toString(),
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun SnakeWinScreen(
    level: Int,
    score: Int,
    earnedScore: Int,
    soundManager: SoundManager,
    onNextLevel: () -> Unit,
    onBackToMenu: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🎉 Hebat!",
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4CAF50)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Level $level Selesai!",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Skor Level: +$earnedScore",
            fontSize = 20.sp,
            color = Color(0xFF4CAF50)
        )

        Text(
            text = "Total Skor: $score",
            fontSize = 24.sp,
            color = Color(0xFFFF8C00)
        )

        Spacer(modifier = Modifier.height(48.dp))

        AnimatedButton(
            text = "🚀 Level ${level + 1}",
            onClick = onNextLevel,
            bgColor = Color(0xFF4CAF50)
        )

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedButton(
            text = "🏠 Menu",
            onClick = {
                soundManager.playClick()
                onBackToMenu()
            },
            bgColor = Color(0xFF87CEEB)
        )
    }
}

@Composable
fun SnakeGameOverScreen(
    level: Int,
    score: Int,
    highScore: Int,
    soundManager: SoundManager,
    onRetry: () -> Unit,
    onBackToMenu: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "⏰ Waktu Habis!",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFF4444)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Level: $level",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Skor: $score",
            fontSize = 20.sp,
            color = Color(0xFFFF8C00)
        )

        if (score == highScore && highScore > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "🏆 High Score Baru!",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFD700)
            )
        }

        Spacer(modifier = Modifier.height(48.dp))

        AnimatedButton(
            text = "🔄 Coba Lagi",
            onClick = onRetry,
            bgColor = Color(0xFF4CAF50)
        )

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedButton(
            text = "🏠 Menu",
            onClick = {
                soundManager.playClick()
                onBackToMenu()
            },
            bgColor = Color(0xFF87CEEB)
        )
    }
}

fun generateOptimalPositions(
    count: Int,
    minDistance: Float,
    maxAttempts: Int = 1000
): List<Pair<Float, Float>> {
    val positions = mutableListOf<Pair<Float, Float>>()
    val marginX = 0.12f
    val marginY = 0.15f
    val usableWidth = 1f - (marginX * 2)
    val usableHeight = 1f - (marginY * 2)

    var attempts = 0

    while (positions.size < count && attempts < maxAttempts) {
        val newX = marginX + Random.nextFloat() * usableWidth
        val newY = marginY + Random.nextFloat() * usableHeight

        var isValid = true

        for (pos in positions) {
            val distance = sqrt((newX - pos.first).pow(2) + (newY - pos.second).pow(2))
            if (distance < minDistance) {
                isValid = false
                break
            }
        }

        if (isValid) {
            positions.add(Pair(newX, newY))
        }

        attempts++
    }

    if (positions.size < count) {
        positions.clear()
        return generateAdaptiveGrid(count, minDistance, marginX, marginY, usableWidth, usableHeight)
    }

    return positions
}

fun generateAdaptiveGrid(
    count: Int,
    minDistance: Float,
    marginX: Float,
    marginY: Float,
    usableWidth: Float,
    usableHeight: Float
): List<Pair<Float, Float>> {
    val cols = when {
        count <= 9 -> 3
        count <= 12 -> 4
        count <= 16 -> 4
        else -> 5
    }
    val rows = (count + cols - 1) / cols

    val positions = mutableListOf<Pair<Float, Float>>()
    val spacingX = usableWidth / (cols + 1)
    val spacingY = usableHeight / (rows + 1)

    var index = 0
    for (row in 0 until rows) {
        for (col in 0 until cols) {
            if (index >= count) break

            val offsetX = (Random.nextFloat() - 0.5f) * minDistance * 0.3f
            val offsetY = (Random.nextFloat() - 0.5f) * minDistance * 0.3f

            val x = marginX + (col + 1) * spacingX + offsetX
            val y = marginY + (row + 1) * spacingY + offsetY

            positions.add(
                Pair(
                    x.coerceIn(marginX, marginX + usableWidth),
                    y.coerceIn(marginY, marginY + usableHeight)
                )
            )
            index++
        }
    }

    return positions.shuffled()
}