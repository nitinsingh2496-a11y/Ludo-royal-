package com.example.data

import android.content.Context
import com.example.R
import com.example.game.GameModeType
import com.example.game.PlayerColor
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class LudoFirestoreRepository(
    private val dbProvider: () -> FirebaseFirestore,
    private val authProvider: () -> FirebaseAuth? = { runCatching { Firebase.auth }.getOrNull() }
) {
    constructor(context: Context) : this(
        dbProvider = {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        }
    )

    private val db: FirebaseFirestore by lazy { dbProvider() }
    private val auth: FirebaseAuth? get() = authProvider()

    fun currentEpochDay(): Long = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())

    private fun requireUserId(): String {
        return auth?.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private suspend fun ensureUserDocExists(uid: String, defaultDisplayName: String? = null) {
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        if (!snap.exists()) {
            val cleanName = (defaultDisplayName ?: auth?.currentUser?.displayName ?: "RoyalPlayer")
                .trim().take(20).ifEmpty { "RoyalPlayer" }
            val profilePayload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "avatar" to "👑",
                "preferredColor" to PlayerColor.RED.name,
                "coins" to 12_500L,
                "xp" to 2_400L,
                "gamesPlayed" to 0L,
                "ludoWins" to 0L,
                "saanpWins" to 0L,
                "tokensCaptured" to 0L,
                "soundEnabled" to true,
                "hapticsEnabled" to true,
                "dailySpinsLeft" to 3L,
                "lastSpinDay" to 0L,
                "lastChestClaimDay" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(profilePayload).await()
        }
    }

    suspend fun ensureProfileInitialized(defaultDisplayName: String?): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        val lbPath = "leaderboard/$uid"
        return try {
            ensureUserDocExists(uid, defaultDisplayName)

            val userRef = db.collection("users").document(uid)
            val cleanName = (defaultDisplayName ?: "RoyalPlayer").trim().take(20).ifEmpty { "RoyalPlayer" }
            val existingProfile = userRef.get().await()
                .toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toPlayerProfile() ?: PlayerProfile(name = cleanName)

            syncLeaderboard(
                uid = uid,
                displayName = existingProfile.name,
                avatar = existingProfile.avatar,
                preferredColor = existingProfile.preferredColor,
                level = existingProfile.level,
                totalWins = existingProfile.totalWins,
                coins = existingProfile.coins
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$userPath | $lbPath")
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<PlayerProfile> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toPlayerProfile() ?: PlayerProfile()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchHistoryRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "users/$userId/match_history"
        emitAll(
            db.collection("users").document(userId).collection("match_history")
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchHistoryRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<LeaderboardEntry> { it.totalWins }
                            .thenByDescending { it.coins }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfilePreferences(
        name: String,
        avatar: String,
        preferredColor: PlayerColor,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(20).ifEmpty { "RoyalPlayer" }
            val cleanAvatar = avatar.trim().take(12).ifEmpty { "👑" }
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            ensureUserDocExists(uid, cleanName)

            userRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "avatar" to cleanAvatar,
                    "preferredColor" to preferredColor.name,
                    "soundEnabled" to soundEnabled,
                    "hapticsEnabled" to hapticsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboard(
                uid = uid,
                displayName = cleanName,
                avatar = cleanAvatar,
                preferredColor = preferredColor,
                level = currentProfile.level,
                totalWins = currentProfile.totalWins,
                coins = currentProfile.coins
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSound(enabled: Boolean): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            ensureUserDocExists(uid)
            userRef.update(
                mapOf(
                    "soundEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun spendCoins(amount: Int, currentProfile: PlayerProfile): Result<Boolean> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            if (amount <= 0) return Result.success(true)
            if (currentProfile.coins < amount) return Result.success(false)
            val newCoins = (currentProfile.coins - amount).coerceIn(0, 10_000_000)
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            ensureUserDocExists(uid, currentProfile.name)

            userRef.update(
                mapOf(
                    "coins" to newCoins.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboard(
                uid = uid,
                displayName = currentProfile.name,
                avatar = currentProfile.avatar,
                preferredColor = currentProfile.preferredColor,
                level = currentProfile.level,
                totalWins = currentProfile.totalWins,
                coins = newCoins
            )
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordSpinReward(rewardCoins: Int, currentProfile: PlayerProfile): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val today = currentEpochDay()
            val spinsLeft = currentProfile.effectiveSpinsLeft(today)
            if (spinsLeft <= 0) return Result.success(Unit)

            val newSpins = (spinsLeft - 1).coerceIn(0, 3)
            val newCoins = (currentProfile.coins + rewardCoins).coerceIn(0, 10_000_000)
            val newXp = (currentProfile.xp + 25).coerceIn(0, 10_000_000)
            val newLevel = (newXp / 200).coerceAtLeast(1)

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            ensureUserDocExists(uid, currentProfile.name)
            userRef.update(
                mapOf(
                    "coins" to newCoins.toLong(),
                    "xp" to newXp.toLong(),
                    "dailySpinsLeft" to newSpins.toLong(),
                    "lastSpinDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboard(
                uid = uid,
                displayName = currentProfile.name,
                avatar = currentProfile.avatar,
                preferredColor = currentProfile.preferredColor,
                level = newLevel,
                totalWins = currentProfile.totalWins,
                coins = newCoins
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyChest(currentProfile: PlayerProfile, rewardCoins: Int = 500): Result<Boolean> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val today = currentEpochDay()
            if (currentProfile.isChestClaimedToday(today)) return Result.success(false)

            val newCoins = (currentProfile.coins + rewardCoins).coerceIn(0, 10_000_000)
            val newXp = (currentProfile.xp + 40).coerceIn(0, 10_000_000)
            val newLevel = (newXp / 200).coerceAtLeast(1)

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            ensureUserDocExists(uid, currentProfile.name)
            userRef.update(
                mapOf(
                    "coins" to newCoins.toLong(),
                    "xp" to newXp.toLong(),
                    "lastChestClaimDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboard(
                uid = uid,
                displayName = currentProfile.name,
                avatar = currentProfile.avatar,
                preferredColor = currentProfile.preferredColor,
                level = newLevel,
                totalWins = currentProfile.totalWins,
                coins = newCoins
            )
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun awardBonusCoins(
        rewardCoins: Int,
        currentProfile: PlayerProfile,
        xpGain: Int = 20
    ): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            if (rewardCoins <= 0) return Result.success(Unit)
            val uid = requireUserId()
            val newCoins = (currentProfile.coins + rewardCoins).coerceIn(0, 10_000_000)
            val newXp = (currentProfile.xp + xpGain).coerceIn(0, 10_000_000)
            val newLevel = (newXp / 200).coerceAtLeast(1)

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            ensureUserDocExists(uid, currentProfile.name)
            userRef.update(
                mapOf(
                    "coins" to newCoins.toLong(),
                    "xp" to newXp.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboard(
                uid = uid,
                displayName = currentProfile.name,
                avatar = currentProfile.avatar,
                preferredColor = currentProfile.preferredColor,
                level = newLevel,
                totalWins = currentProfile.totalWins,
                coins = newCoins
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        mode: GameModeType,
        playerColor: PlayerColor,
        humanWon: Boolean,
        winnerName: String,
        coinsWon: Int,
        capturesMade: Int,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val newGames = (currentProfile.gamesPlayed + 1).coerceIn(0, 100_000)
            val newLudoWins = (currentProfile.ludoWins + if (humanWon && !mode.isSaanpSeedhi) 1 else 0).coerceIn(0, 100_000)
            val newSaanpWins = (currentProfile.saanpWins + if (humanWon && mode.isSaanpSeedhi) 1 else 0).coerceIn(0, 100_000)
            val newCaptures = (currentProfile.tokensCaptured + capturesMade.coerceAtLeast(0)).coerceIn(0, 500_000)
            val newCoins = (currentProfile.coins + coinsWon).coerceIn(0, 10_000_000)
            val newXp = (currentProfile.xp + if (humanWon) 120 else 35).coerceIn(0, 10_000_000)
            val newLevel = (newXp / 200).coerceAtLeast(1)

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            ensureUserDocExists(uid, currentProfile.name)
            userRef.update(
                mapOf(
                    "gamesPlayed" to newGames.toLong(),
                    "ludoWins" to newLudoWins.toLong(),
                    "saanpWins" to newSaanpWins.toLong(),
                    "tokensCaptured" to newCaptures.toLong(),
                    "coins" to newCoins.toLong(),
                    "xp" to newXp.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val historyRef = userRef.collection("match_history").document()
            docPath = historyRef.path
            val safeWinner = winnerName.trim().take(30).ifEmpty { "Royal Champion" }
            val matchPayload = mapOf(
                "userId" to uid,
                "mode" to mode.name,
                "playerColor" to playerColor.name,
                "won" to humanWon,
                "winnerName" to safeWinner,
                "coinsDelta" to coinsWon.toLong().coerceIn(-100_000L, 100_000L),
                "captures" to capturesMade.toLong().coerceIn(0L, 100L),
                "createdAt" to FieldValue.serverTimestamp()
            )
            historyRef.set(matchPayload).await()

            syncLeaderboard(
                uid = uid,
                displayName = currentProfile.name,
                avatar = currentProfile.avatar,
                preferredColor = currentProfile.preferredColor,
                level = newLevel,
                totalWins = newLudoWins + newSaanpWins,
                coins = newCoins
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncLeaderboard(
        uid: String,
        displayName: String,
        avatar: String,
        preferredColor: PlayerColor,
        level: Int,
        totalWins: Int,
        coins: Int
    ) {
        val lbRef = db.collection("leaderboard").document(uid)
        val snap = lbRef.get().await()
        val safeName = displayName.trim().take(20).ifEmpty { "RoyalPlayer" }
        val safeAvatar = avatar.trim().take(12).ifEmpty { "👑" }
        if (snap.exists()) {
            lbRef.update(
                mapOf(
                    "displayName" to safeName,
                    "avatar" to safeAvatar,
                    "preferredColor" to preferredColor.name,
                    "level" to level.toLong().coerceIn(1L, 50_000L),
                    "totalWins" to totalWins.toLong().coerceIn(0L, 200_000L),
                    "coins" to coins.toLong().coerceIn(0L, 10_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            lbRef.set(
                mapOf(
                    "userId" to uid,
                    "visibility" to "PUBLIC",
                    "displayName" to safeName,
                    "avatar" to safeAvatar,
                    "preferredColor" to preferredColor.name,
                    "level" to level.toLong().coerceIn(1L, 50_000L),
                    "totalWins" to totalWins.toLong().coerceIn(0L, 200_000L),
                    "coins" to coins.toLong().coerceIn(0L, 10_000_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    /**
     * Deletes all cloud data belonging to the signed-in user (match history, profile, and leaderboard entry)
     * in accordance with Google Play's Account & Data Deletion policy.
     */
    suspend fun deleteAllUserData(): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path

            // Delete match history subcollection documents
            val historyDocs = userRef.collection("match_history").get().await()
            for (doc in historyDocs.documents) {
                doc.reference.delete().await()
            }

            // Delete leaderboard entry if present
            val lbRef = db.collection("leaderboard").document(uid)
            runCatching { lbRef.delete().await() }

            // Delete main user profile document
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
