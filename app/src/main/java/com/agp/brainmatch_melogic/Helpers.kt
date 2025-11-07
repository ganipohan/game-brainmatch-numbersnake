package com.agp.brainmatch_melogic

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

// ===== DATA CLASSES =====
data class MatchCard(
    val id: Int,
    val emoji: String,
    val pairId: Int,
    val type: String,
    var isMatched: Boolean = false,
    var isFlipped: Boolean = false
)

// ===== AD MANAGER =====
class AdManager(val context: Context) {
    companion object {
        const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
        const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    }

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false

    fun loadInterstitialAd() {
        if (isLoadingInterstitial || interstitialAd != null) return

        isLoadingInterstitial = true
        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            context,
            TEST_INTERSTITIAL_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    Log.d("AdMob", "Interstitial loaded")
                    interstitialAd = ad
                    isLoadingInterstitial = false

                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            interstitialAd = null
                            loadInterstitialAd()
                        }
                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            interstitialAd = null
                        }
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e("AdMob", "Failed: ${error.message}")
                    interstitialAd = null
                    isLoadingInterstitial = false
                }
            }
        )
    }

    fun showInterstitialAd(activity: Activity, onAdClosed: () -> Unit) {
        if (interstitialAd != null) {
            interstitialAd?.show(activity)
            interstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    onAdClosed()
                    loadInterstitialAd()
                }
                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    onAdClosed()
                }
            }
        } else {
            onAdClosed()
            loadInterstitialAd()
        }
    }
}

// ===== SHARED PREFERENCES =====
class GamePreferences(context: Context, gameType: String) {
    private val prefs = context.getSharedPreferences("${gameType}_Prefs", Context.MODE_PRIVATE)

    fun saveHighScore(score: Int) {
        val currentHigh = getHighScore()
        if (score > currentHigh) {
            prefs.edit().putInt("high_score", score).apply()
        }
    }

    fun getHighScore(): Int = prefs.getInt("high_score", 0)

    fun saveCurrentLevel(level: Int) {
        prefs.edit().putInt("current_level", level).apply()
    }

    fun getCurrentLevel(): Int = prefs.getInt("current_level", 1)

    fun saveCurrentScore(score: Int) {
        prefs.edit().putInt("current_score", score).apply()
    }

    fun getCurrentScore(): Int = prefs.getInt("current_score", 0)

    fun resetProgress() {
        prefs.edit()
            .putInt("current_level", 1)
            .putInt("current_score", 0)
            .apply()
    }

    fun incrementGamesPlayed(): Int {
        val count = prefs.getInt("games_played", 0) + 1
        prefs.edit().putInt("games_played", count).apply()
        return count
    }
}

// ===== GENERATE CARDS FUNCTION =====
fun generateMatchCards(pairCount: Int): List<MatchCard> {
    val allEmojis = listOf(
        "🐶" to "🦴", "🐱" to "🐟", "🐰" to "🥕", "🐮" to "🥛",
        "🐷" to "🌽", "🐔" to "🥚", "🐤" to "🐣", "🐘" to "🌿",
        "🦒" to "🌳", "🐼" to "🎋", "🐧" to "❄️", "🐢" to "🌴",
        "🐠" to "🌊", "🐬" to "💦", "🐝" to "🌻", "🦋" to "🌸",
        "🐞" to "🍃", "🦊" to "🌲", "🦁" to "👑", "🐴" to "🏇",
        "🌞" to "🌻", "🌧️" to "☂️", "🌙" to "⭐", "🌈" to "☁️",
        "❄️" to "⛄", "🌋" to "🔥", "🌊" to "🏖️", "🌳" to "🍎",
        "🌻" to "🐝", "🌺" to "🦋", "🌵" to "🐍", "⚽" to "🥅",
        "🏀" to "⛹️", "🎯" to "🏹", "🎨" to "🖌️", "🎹" to "🎵",
        "🎸" to "🎶", "📚" to "✏️", "🧩" to "🎯", "🎂" to "🎈",
        "🎁" to "🎉", "🧸" to "💖", "🚲" to "🛴", "🪁" to "🌤️",
        "🚗" to "⛽", "🚕" to "🛣️", "🚌" to "🏫", "🚒" to "🔥",
        "🚑" to "🏥", "🚜" to "🌾", "✈️" to "🧳", "🚀" to "🌌",
        "🚤" to "🌊", "🚂" to "🚉", "🍎" to "🍏", "🍌" to "🐒",
        "🍉" to "🍈", "🍞" to "🥐", "🥕" to "🐰", "🍕" to "🥤",
        "🍦" to "🍫", "🍓" to "🧃", "🍔" to "🍟", "🌽" to "🧈",
        "🥚" to "🍳", "🍯" to "🐝", "🍪" to "🥛", "🍇" to "🍷"
    )

    val selectedPairs = allEmojis.shuffled().take(pairCount)
    val cards = mutableListOf<MatchCard>()

    selectedPairs.forEachIndexed { index, (main, shadow) ->
        cards.add(MatchCard(cards.size, main, index, "main"))
        cards.add(MatchCard(cards.size, shadow, index, "shadow"))
    }

    return cards.shuffled()
}