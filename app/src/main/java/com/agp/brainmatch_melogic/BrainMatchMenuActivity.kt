package com.agp.brainmatch_melogic

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

class BrainMatchMenuActivity : ComponentActivity() {
    private lateinit var soundManager: SoundManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        WindowCompat.setDecorFitsSystemWindows(window, false)

        onBackPressedDispatcher.addCallback(this) {
            val intent = Intent(this@BrainMatchMenuActivity, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }

        soundManager = SoundManager(this)
        val gamePrefs = GamePreferences(this, "BrainMatch")
        val audioPrefs = AudioPreferences(this)

        soundManager.setSoundEnabled(audioPrefs.isSoundEnabled())
        soundManager.setMusicEnabled(audioPrefs.isMusicEnabled())
        soundManager.setSoundVolume(audioPrefs.getSoundVolume())
        soundManager.setMusicVolume(audioPrefs.getMusicVolume())

        setContent {
            BrainMatchTheme {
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
                    val context = LocalContext.current

                    BrainMatchLevelSelector(
                        gamePrefs = gamePrefs,
                        soundManager = soundManager,
                        onLevelSelect = { level ->
                            soundManager.playClick()
                            val intent = Intent(context, BrainMatchGameActivity::class.java)
                            intent.putExtra("LEVEL", level)
                            context.startActivity(intent)
                        },
                        onBack = {
                            soundManager.playClick()
                            finish()
                        },
                        onResetProgress = {
                            soundManager.playClick()
                            gamePrefs.resetProgress()
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        soundManager.release()
    }
}

@Composable
fun BrainMatchLevelSelector(
    gamePrefs: GamePreferences,
    soundManager: SoundManager,
    onLevelSelect: (Int) -> Unit,
    onBack: () -> Unit,
    onResetProgress: () -> Unit
) {
    val currentLevel = gamePrefs.getCurrentLevel()
    val highScore = gamePrefs.getHighScore()
    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Text("⬅️", fontSize = 28.sp)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "🎴 Memory Match",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF6B9D)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Stats Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.White.copy(alpha = 0.9f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem("🏆", "High Score", highScore.toString())
                StatItem("🎯", "Level Saat Ini", currentLevel.toString())
                StatItem("🔓", "Terbuka", currentLevel.toString())
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Level Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items((1..50).toList()) { level ->
                LevelButton(
                    level = level,
                    isUnlocked = level <= currentLevel,
                    isCurrent = level == currentLevel,
                    onClick = {
                        if (level <= currentLevel) {
                            onLevelSelect(level)
                        } else {
                            soundManager.playWrong()
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Buttons
        Row(
            modifier = Modifier.fillMaxWidth()
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(
                onClick = { onLevelSelect(currentLevel) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Text("▶️ Lanjutkan", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { showResetDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5722)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            ) {
                Text("🔄 Reset", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Reset Confirmation Dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Progress?") },
            text = { Text("Semua progress akan hilang dan kembali ke level 1. Yakin?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetProgress()
                        showResetDialog = false
                    }
                ) {
                    Text("Ya, Reset", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
fun StatItem(emoji: String, label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = emoji, fontSize = 24.sp)
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFF6B9D)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}

@Composable
fun LevelButton(
    level: Int,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(
                when {
                    isCurrent -> Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD700), Color(0xFFFFA500))
                    )
                    isUnlocked -> Brush.radialGradient(
                        colors = listOf(Color(0xFFFF6B9D), Color(0xFFFF1493))
                    )
                    else -> Brush.radialGradient(
                        colors = listOf(Color(0xFFBDBDBD), Color(0xFF757575))
                    )
                }
            )
            .clickable(enabled = isUnlocked) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (isUnlocked) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = level.toString(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (isCurrent) {
                    Text(
                        text = "▶",
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            }
        } else {
            Text(
                text = "🔒",
                fontSize = 20.sp
            )
        }
    }
}