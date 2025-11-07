package com.agp.brainmatch_melogic

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.ads.*

class MainActivity : ComponentActivity() {
    private lateinit var soundManager: SoundManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        MobileAds.initialize(this) {
            Log.d("AdMob", "SDK Initialized")
        }

        soundManager = SoundManager(this)
        val audioPrefs = AudioPreferences(this)

        // Load audio settings
        soundManager.setSoundEnabled(audioPrefs.isSoundEnabled())
        soundManager.setMusicEnabled(audioPrefs.isMusicEnabled())
        soundManager.setSoundVolume(audioPrefs.getSoundVolume())
        soundManager.setMusicVolume(audioPrefs.getMusicVolume())
        soundManager.startBackgroundMusic()

        setContent {
            BrainMatchTheme {
                MainMenuScreen(
                    soundManager = soundManager,
                    onNavigateToBrainMatch = {
                        soundManager.playClick()
                        startActivity(Intent(this, BrainMatchMenuActivity::class.java))
                    },
                    onNavigateToNumberSnake = {
                        soundManager.playClick()
                        startActivity(Intent(this, NumberSnakeMenuActivity::class.java))
                    },
                    onNavigateToSettings = {
                        soundManager.playClick()
                        startActivity(Intent(this, SettingsActivity::class.java))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        soundManager.resumeBackgroundMusic()
    }

    override fun onPause() {
        super.onPause()
        soundManager.pauseBackgroundMusic()
    }

    override fun onDestroy() {
        super.onDestroy()
        soundManager.release()
    }
}

@Composable
fun BrainMatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFFFF6B9D),
            secondary = Color(0xFFFFA500),
            background = Color(0xFFFFF8DC)
        ),
        content = content
    )
}

@Composable
fun MainMenuScreen(
    soundManager: SoundManager,
    onNavigateToBrainMatch: () -> Unit,
    onNavigateToNumberSnake: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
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
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Brain Games",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFF1493)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Permainan Asah Otak untuk Anak",
                fontSize = 18.sp,
                color = Color(0xFF666666),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Game Mode Cards
            GameModeCard(
                emoji = "🎴",
                title = "Memory Match",
                description = "Cocokkan emoji dengan\nbayangannya!",
                color = Color(0xFFFF6B9D),
                onClick = onNavigateToBrainMatch
            )

            Spacer(modifier = Modifier.height(24.dp))

            GameModeCard(
                emoji = "🐍",
                title = "Number Snake",
                description = "Hubungkan angka dari\n1 sampai 10 berurutan!",
                color = Color(0xFF4CAF50),
                onClick = onNavigateToNumberSnake
            )

            Spacer(modifier = Modifier.height(32.dp))

            AnimatedButton(
                text = "⚙️ Pengaturan Audio",
                onClick = onNavigateToSettings,
                bgColor = Color(0xFF9370DB)
            )
        }
    }
}

@Composable
fun GameModeCard(
    emoji: String,
    title: String,
    description: String,
    color: Color,
    onClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .width(320.dp)
            .scale(if (isPressed) 0.95f else 1f)
            .clickable {
                isPressed = true
                onClick()
            },
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.2f)
        ),
        elevation = CardDefaults.cardElevation(8.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = emoji,
                fontSize = 64.sp,
                modifier = Modifier.padding(end = 20.dp)
            )
            Column {
                Text(
                    text = title,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 14.sp,
                    color = Color.Gray,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun AnimatedButton(
    text: String,
    onClick: () -> Unit,
    bgColor: Color = Color(0xFFFF6B9D)
) {
    var isPressed by remember { mutableStateOf(false) }

    Button(
        onClick = {
            isPressed = true
            onClick()
        },
        modifier = Modifier
            .padding(8.dp)
            .scale(if (isPressed) 0.95f else 1f),
        colors = ButtonDefaults.buttonColors(containerColor = bgColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}