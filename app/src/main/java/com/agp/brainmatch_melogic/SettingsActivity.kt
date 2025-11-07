package com.agp.brainmatch_melogic

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

class SettingsActivity : ComponentActivity() {
    private lateinit var soundManager: SoundManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        WindowCompat.setDecorFitsSystemWindows(window, false)

        soundManager = SoundManager(this)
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
                    SettingsScreen(
                        audioPrefs = audioPrefs,
                        soundManager = soundManager,
                        onBack = {
                            soundManager.playClick()
                            finish()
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
fun SettingsScreen(
    audioPrefs: AudioPreferences,
    soundManager: SoundManager,
    onBack: () -> Unit
) {
    var soundEnabled by remember { mutableStateOf(audioPrefs.isSoundEnabled()) }
    var musicEnabled by remember { mutableStateOf(audioPrefs.isMusicEnabled()) }
    var soundVolume by remember { mutableStateOf(audioPrefs.getSoundVolume()) }
    var musicVolume by remember { mutableStateOf(audioPrefs.getMusicVolume()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Text("⬅️", fontSize = 28.sp)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Pengaturan",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFF1493)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Sound Effects Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "🔊 Efek Suara",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Flip, match, dan efek lainnya",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { enabled ->
                            soundEnabled = enabled
                            soundManager.setSoundEnabled(enabled)
                            audioPrefs.setSoundEnabled(enabled)
                            if (enabled) soundManager.playClick()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Sound Volume Slider
                if (soundEnabled) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Volume Efek",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${(soundVolume * 100).toInt()}%",
                                fontSize = 16.sp,
                                color = Color(0xFFFF6B9D)
                            )
                        }
                        Slider(
                            value = soundVolume,
                            onValueChange = { volume ->
                                soundVolume = volume
                                soundManager.setSoundVolume(volume)
                            },
                            onValueChangeFinished = {
                                audioPrefs.setSoundVolume(soundVolume)
                                soundManager.playClick()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Divider()
                Spacer(modifier = Modifier.height(24.dp))

                // Background Music Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "🎵 Musik Latar",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Musik background saat bermain",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                    Switch(
                        checked = musicEnabled,
                        onCheckedChange = { enabled ->
                            musicEnabled = enabled
                            soundManager.setMusicEnabled(enabled)
                            audioPrefs.setMusicEnabled(enabled)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Music Volume Slider
                if (musicEnabled) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Volume Musik",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${(musicVolume * 100).toInt()}%",
                                fontSize = 16.sp,
                                color = Color(0xFFFF6B9D)
                            )
                        }
                        Slider(
                            value = musicVolume,
                            onValueChange = { volume ->
                                musicVolume = volume
                                soundManager.setMusicVolume(volume)
                            },
                            onValueChangeFinished = {
                                audioPrefs.setMusicVolume(musicVolume)
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Test Sound Button
        AnimatedButton(
            text = "🎵 Test Suara",
            onClick = {
                soundManager.playMatch()
            },
            bgColor = Color(0xFF90EE90)
        )
    }
}