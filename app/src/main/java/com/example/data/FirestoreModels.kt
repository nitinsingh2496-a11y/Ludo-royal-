package com.example.data

import androidx.annotation.Keep
import com.example.game.PlayerColor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "RoyalPlayer",
    val avatar: String = "👑",
    val preferredColor: String = PlayerColor.RED.name,
    val coins: Long = 12_500L,
    val xp: Long = 2_400L,
    val gamesPlayed: Long = 0L,
    val ludoWins: Long = 0L,
    val saanpWins: Long = 0L,
    val tokensCaptured: Long = 0L,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val dailySpinsLeft: Long = 3L,
    val lastSpinDay: Long = 0L,
    val lastChestClaimDay: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPlayerProfile(): PlayerProfile {
        val colorEnum = PlayerColor.entries.firstOrNull { it.name == preferredColor } ?: PlayerColor.RED
        return PlayerProfile(
            name = displayName.ifBlank { "RoyalPlayer" },
            avatar = avatar.ifBlank { "👑" },
            preferredColor = colorEnum,
            coins = coins.toInt().coerceAtLeast(0),
            xp = xp.toInt().coerceAtLeast(0),
            gamesPlayed = gamesPlayed.toInt().coerceAtLeast(0),
            ludoWins = ludoWins.toInt().coerceAtLeast(0),
            saanpWins = saanpWins.toInt().coerceAtLeast(0),
            tokensCaptured = tokensCaptured.toInt().coerceAtLeast(0),
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            dailySpinsLeft = dailySpinsLeft.toInt().coerceIn(0, 3),
            lastSpinDay = lastSpinDay,
            lastChestClaimDay = lastChestClaimDay
        )
    }
}

@Keep
@IgnoreExtraProperties
data class MatchHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "PASS_AND_PLAY",
    val playerColor: String = PlayerColor.RED.name,
    val won: Boolean = false,
    val winnerName: String = "",
    val coinsDelta: Long = 0L,
    val captures: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = "PUBLIC",
    val displayName: String = "RoyalPlayer",
    val avatar: String = "👑",
    val preferredColor: String = PlayerColor.RED.name,
    val level: Long = 12L,
    val totalWins: Long = 0L,
    val coins: Long = 12_500L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
