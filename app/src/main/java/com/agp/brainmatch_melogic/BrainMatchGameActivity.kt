package com.agp.brainmatch_melogic

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import com.google.android.gms.ads.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class BrainMatchGameActivity : ComponentActivity() {
    private lateinit var soundManager: SoundManager
    private lateinit var adManager: AdManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        WindowCompat.setDecorFitsSystemWindows(window, false)

        onBackPressedDispatcher.addCallback(this) {
            val intent = Intent(this@BrainMatchGameActivity, BrainMatchMenuActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }

        soundManager = SoundManager(this)
        adManager = AdManager(this)

        val gamePrefs = GamePreferences(this, "BrainMatch")
        val audioPrefs = AudioPreferences(this)

        val startLevel = intent.getIntExtra("LEVEL", gamePrefs.getCurrentLevel())

        soundManager.setSoundEnabled(audioPrefs.isSoundEnabled())
        soundManager.setMusicEnabled(audioPrefs.isMusicEnabled())
        soundManager.setSoundVolume(audioPrefs.getSoundVolume())
        soundManager.setMusicVolume(audioPrefs.getMusicVolume())

        adManager.loadInterstitialAd()

        setContent {
            BrainMatchTheme {
                BrainMatchGameScreen(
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
fun BrainMatchGameScreen(
    startLevel: Int,
    gamePrefs: GamePreferences,
    soundManager: SoundManager,
    adManager: AdManager,
    onBackToMenu: () -> Unit
) {
    var level by remember { mutableStateOf(startLevel) }
    var score by remember { mutableStateOf(gamePrefs.getCurrentScore()) }
    var gameState by remember { mutableStateOf<GameState>(GameState.Playing) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFE5EC),
                        Color(0xFFFFF8DC),
                        Color(0xFFE0F7FA)
                    )
                )
            )
    ) {
        when (gameState) {
            is GameState.Playing -> {
                MatchPlayingScreen(
                    level = level,
                    score = score,
                    soundManager = soundManager,
                    onLevelComplete = { earnedScore ->
                        soundManager.playWin()
                        score += earnedScore
                        gamePrefs.saveCurrentScore(score)
                        gamePrefs.saveHighScore(score)
                        gameState = GameState.Win(earnedScore)
                    },
                    onGameOver = {
                        soundManager.playGameOver()
                        gamePrefs.saveHighScore(score)
                        gameState = GameState.GameOver
                    }
                )
            }
            is GameState.Win -> {
                val earnedScore = (gameState as GameState.Win).earnedScore
                MatchWinScreen(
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
                                gameState = GameState.Playing
                            }
                        } else {
                            gamePrefs.incrementGamesPlayed()
                            gameState = GameState.Playing
                        }
                    },
                    onBackToMenu = onBackToMenu
                )
            }
            is GameState.GameOver -> {
                MatchGameOverScreen(
                    level = level,
                    score = score,
                    highScore = gamePrefs.getHighScore(),
                    soundManager = soundManager,
                    onRetry = {
                        soundManager.playClick()
                        gameState = GameState.Playing
                    },
                    onBackToMenu = onBackToMenu
                )
            }
        }
    }
}

sealed class GameState {
    object Playing : GameState()
    data class Win(val earnedScore: Int) : GameState()
    object GameOver : GameState()
}

@Composable
fun MatchPlayingScreen(
    level: Int,
    score: Int,
    soundManager: SoundManager,
    onLevelComplete: (Int) -> Unit,
    onGameOver: () -> Unit
) {
    val pairCount = minOf(4 + level, 8)
    val timeLimit = 50 + (pairCount * 5)

    val gameKey = remember { mutableStateOf(0) }
    val cards = remember(level, gameKey.value) { generateMatchCards(pairCount) }

    var selectedCard by remember(gameKey.value) { mutableStateOf<MatchCard?>(null) }
    var canClick by remember(gameKey.value) { mutableStateOf(true) }
    var matchedCount by remember(gameKey.value) { mutableStateOf(0) }
    var timeLeft by remember(gameKey.value) { mutableStateOf(timeLimit) }
    var isGameActive by remember(gameKey.value) { mutableStateOf(true) }

    val scope = rememberCoroutineScope()

    LaunchedEffect(timeLeft) {
        if (timeLeft in 1..5) {
            soundManager.playCountdown()
        }
    }

    LaunchedEffect(isGameActive, gameKey.value) {
        if (isGameActive) {
            while (timeLeft > 0 && isGameActive) {
                delay(1000)
                timeLeft--
            }
            if (timeLeft == 0 && isGameActive) {
                isGameActive = false
                onGameOver()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StatusCard("⭐ Skor: $score", Color(0xFFFFD700))
            StatusCard("🎯 Level: $level", Color(0xFF87CEEB))
            StatusCard(
                "⏱️ ${timeLeft}s",
                if (timeLeft <= 10) Color(0xFFFF4444) else Color(0xFF90EE90)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxHeight(0.9f)
                    .widthIn(max = 500.dp)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cards, key = { it.id }) { card ->
                    CardItem(
                        card = card,
                        isSelected = selectedCard?.id == card.id,
                        onClick = {
                            if (!canClick || card.isMatched || card.isFlipped) return@CardItem

                            soundManager.playCardFlip()
                            card.isFlipped = true

                            if (selectedCard == null) {
                                selectedCard = card
                            } else {
                                val first = selectedCard!!
                                canClick = false

                                scope.launch {
                                    delay(600)

                                    if (first.pairId == card.pairId) {
                                        soundManager.playMatch()
                                        first.isMatched = true
                                        card.isMatched = true
                                        matchedCount += 2

                                        if (matchedCount == cards.size) {
                                            isGameActive = false
                                            val earnedScore = timeLeft * 10
                                            onLevelComplete(earnedScore)
                                        }
                                    } else {
                                        soundManager.playWrong()
                                        first.isFlipped = false
                                        card.isFlipped = false
                                    }

                                    selectedCard = null
                                    canClick = true
                                }
                            }
                        }
                    )
                }
            }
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
fun StatusCard(text: String, bgColor: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor.copy(alpha = 0.3f)),
        modifier = Modifier.padding(4.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun CardItem(
    card: MatchCard,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    card.isMatched -> Color(0xFF90EE90).copy(alpha = 0.5f)
                    card.isFlipped -> Color.White
                    else -> Color(0xFFFF6B9D).copy(alpha = 0.8f)
                }
            )
            .border(
                width = if (isSelected) 4.dp else 2.dp,
                color = if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = !card.isMatched) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (card.isFlipped || card.isMatched) {
            Text(text = card.emoji, fontSize = 32.sp)
        } else {
            Text(text = "❓", fontSize = 32.sp)
        }
    }
}

@Composable
fun MatchWinScreen(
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
            color = Color(0xFFFF1493)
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
            onClick = onNextLevel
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
fun MatchGameOverScreen(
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
            onClick = onRetry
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
fun BannerAdView(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            com.google.android.gms.ads.AdView(context).apply {
                setAdSize(com.google.android.gms.ads.AdSize.BANNER)
                adUnitId = AdManager.TEST_BANNER_ID

                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        Log.d("AdMob", "Banner loaded")
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.e("AdMob", "Banner failed: ${error.message}")
                    }
                }

                loadAd(AdRequest.Builder().build())
            }
        }
    )
}