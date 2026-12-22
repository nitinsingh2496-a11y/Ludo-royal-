package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.authStateFlow
import com.example.data.BoardTheme
import com.example.data.DailyQuestType
import com.example.data.DiceSkin
import com.example.data.LeaderboardEntry
import com.example.data.LudoFirestoreRepository
import com.example.data.MatchHistoryRecord
import com.example.data.PawnStyle
import com.example.data.PlayerProfile
import com.example.data.RoyalAvatarItem
import com.example.data.RoyalCupCatalog
import com.example.data.RoyalProgressState
import com.example.data.RoyalQuestsState
import com.example.data.ShopInventory
import com.example.data.SoundEffectsManager
import com.example.data.UserProfileRepository
import com.example.game.GameModeType
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerSlotConfig
import com.example.game.ScreenDestination
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class HomeOverlayState(
    val activeSetupMode: GameModeType? = null,
    val showDailySpin: Boolean = false,
    val showSettings: Boolean = false,
    val showLeaderboard: Boolean = false,
    val showShop: Boolean = false,
    val showQuests: Boolean = false,
    val showCup: Boolean = false,
    val showTrophies: Boolean = false,
    val snackbarMessage: String? = null
)

data class AuthUiState(
    val isSignedIn: Boolean = false,
    val userId: String? = null,
    val displayName: String? = null,
    val email: String? = null,
    val isSigningIn: Boolean = false,
    val authStatusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(
    private val localRepository: UserProfileRepository,
    private val firestoreRepository: LudoFirestoreRepository,
    val soundManager: SoundEffectsManager,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) : ViewModel() {

    private val currentUserFlow: StateFlow<FirebaseUser?> = (auth?.authStateFlow() ?: flowOf(null))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = auth?.currentUser
        )

    private val _authInteraction = MutableStateFlow(Pair(false, null as String?))

    val authState: StateFlow<AuthUiState> = kotlinx.coroutines.flow.combine(
        currentUserFlow,
        _authInteraction
    ) { user, (isSigningIn, message) ->
        AuthUiState(
            isSignedIn = user != null,
            userId = user?.uid,
            displayName = user?.displayName,
            email = user?.email,
            isSigningIn = isSigningIn,
            authStatusMessage = if (user != null) null else message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AuthUiState(
            isSignedIn = auth?.currentUser != null,
            userId = auth?.currentUser?.uid,
            displayName = auth?.currentUser?.displayName,
            email = auth?.currentUser?.email
        )
    )

    // Seamless switch: local DataStore when Guest, live Firestore when signed in with Google
    val profile: StateFlow<PlayerProfile> = currentUserFlow
        .flatMapLatest { user ->
            if (user == null) {
                localRepository.profileFlow
            } else {
                firestoreRepository.observeUserProfile(user.uid)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Profile stream error", firestoreError ?: error)
                        emit(PlayerProfile(name = user.displayName?.take(20) ?: "RoyalPlayer"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = PlayerProfile()
        )

    // Strictly gated behind Google Sign-In: never queries Firestore while signed out
    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = currentUserFlow
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                firestoreRepository.observeLeaderboard()
                    .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Leaderboard stream error", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load leaderboard"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    // Strictly gated behind Google Sign-In: never queries Firestore while signed out
    val matchHistoryState: StateFlow<UiState<List<MatchHistoryRecord>>> = currentUserFlow
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                firestoreRepository.observeMatchHistory(user.uid)
                    .map<List<MatchHistoryRecord>, UiState<List<MatchHistoryRecord>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Match history stream error", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load match history"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val shopInventory: StateFlow<ShopInventory> = localRepository.shopInventoryFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = ShopInventory()
        )

    val questsState: StateFlow<RoyalQuestsState> = localRepository.questsStateFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = RoyalQuestsState()
        )

    val royalProgress: StateFlow<RoyalProgressState> = localRepository.royalProgressFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = RoyalProgressState()
        )

    private val _screen = MutableStateFlow<ScreenDestination>(ScreenDestination.Home)
    val screen: StateFlow<ScreenDestination> = _screen.asStateFlow()

    private val _overlay = MutableStateFlow(HomeOverlayState())
    val overlay: StateFlow<HomeOverlayState> = _overlay.asStateFlow()

    private val _levelUpEvent = MutableStateFlow<Int?>(null)
    val levelUpEvent: StateFlow<Int?> = _levelUpEvent.asStateFlow()

    fun consumeLevelUpEvent() {
        _levelUpEvent.value = null
    }

    init {
        viewModelScope.launch {
            currentUserFlow.collect { user ->
                if (user != null) {
                    firestoreRepository.ensureProfileInitialized(user.displayName)
                }
            }
        }
        viewModelScope.launch {
            profile.collect { p ->
                soundManager.soundEnabled = p.soundEnabled
                soundManager.hapticsEnabled = p.hapticsEnabled
            }
        }
    }

    fun setAuthLoading(loading: Boolean) {
        _authInteraction.update { it.copy(first = loading, second = if (loading) null else it.second) }
    }

    fun setAuthStatusMessage(message: String?) {
        _authInteraction.update { Pair(false, message) }
    }

    fun onSignedInSuccess() {
        _authInteraction.value = Pair(false, null)
        _overlay.update { it.copy(snackbarMessage = "Signed in with Google! Cloud Sync is now active.") }
    }

    fun onSignedOutSuccess() {
        _authInteraction.value = Pair(false, null)
        _overlay.update { it.copy(snackbarMessage = "Signed out. Playing in Offline Guest Mode.") }
    }

    fun currentEpochDay(): Long = localRepository.currentEpochDay()

    fun openSetup(mode: GameModeType) {
        _overlay.update { it.copy(activeSetupMode = mode) }
    }

    fun dismissSetup() {
        _overlay.update { it.copy(activeSetupMode = null) }
    }

    fun openDailySpin() {
        _overlay.update { it.copy(showDailySpin = true) }
    }

    fun dismissDailySpin() {
        _overlay.update { it.copy(showDailySpin = false) }
    }

    fun openSettings() {
        _authInteraction.update { it.copy(second = null) }
        _overlay.update { it.copy(showSettings = true) }
    }

    fun dismissSettings() {
        _overlay.update { it.copy(showSettings = false) }
    }

    fun openLeaderboard() {
        _authInteraction.update { it.copy(second = null) }
        _overlay.update { it.copy(showLeaderboard = true) }
    }

    fun dismissLeaderboard() {
        _overlay.update { it.copy(showLeaderboard = false) }
    }

    fun openShop() {
        _overlay.update { it.copy(showShop = true) }
    }

    fun dismissShop() {
        _overlay.update { it.copy(showShop = false) }
    }

    fun openQuests() {
        _overlay.update { it.copy(showQuests = true) }
    }

    fun dismissQuests() {
        _overlay.update { it.copy(showQuests = false) }
    }

    fun openCup() {
        _overlay.update { it.copy(showCup = true) }
    }

    fun dismissCup() {
        _overlay.update { it.copy(showCup = false) }
    }

    fun openTrophies() {
        _overlay.update { it.copy(showTrophies = true) }
    }

    fun dismissTrophies() {
        _overlay.update { it.copy(showTrophies = false) }
    }

    fun startCupRound() {
        val progress = royalProgress.value
        val roundInfo = RoyalCupCatalog.roundInfo(progress.cupCurrentRound)
        val user = profile.value
        val aiNames = listOf("Duke Vikram", "Baron Arya", "Queen Maya")
        val aiAvatars = listOf("🦁", "🐯", "🦊")
        val orderedColors = buildList {
            add(user.preferredColor)
            PlayerColor.entries.forEach { if (it != user.preferredColor) add(it) }
        }
        val players = buildList {
            add(PlayerSlotConfig(orderedColors[0], user.name, user.avatar, isAi = false))
            for (i in 1 until roundInfo.playerCount) {
                add(
                    PlayerSlotConfig(
                        color = orderedColors[i],
                        name = aiNames[i - 1],
                        avatar = aiAvatars[i - 1],
                        isAi = true
                    )
                )
            }
        }
        val config = MatchConfig(
            mode = GameModeType.ROYAL_CUP,
            players = players,
            aiDifficulty = roundInfo.difficulty,
            entryStakeCoins = 0,
            prizeCoins = roundInfo.prizeCoins,
            tokensToWin = roundInfo.tokensToWin,
            startWithOneOut = roundInfo.round == 1,
            openOnOne = true,
            isTeamMode = false,
            isPowerUpMode = true,
            cupRound = roundInfo.round
        )
        _overlay.update { it.copy(showCup = false) }
        _screen.value = ScreenDestination.LudoGame(config)
    }

    fun resetCup() {
        viewModelScope.launch {
            localRepository.resetCupProgress()
            _overlay.update { it.copy(snackbarMessage = "Royal Cup reset to Quarterfinal (Round 1).") }
        }
    }

    fun showSnackbar(message: String) {
        _overlay.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _overlay.update { it.copy(snackbarMessage = null) }
    }

    fun startMatch(config: MatchConfig) {
        viewModelScope.launch {
            if (config.entryStakeCoins > 0) {
                val paid = if (auth?.currentUser != null) {
                    firestoreRepository.spendCoins(config.entryStakeCoins, profile.value).getOrDefault(false)
                } else {
                    localRepository.spendCoins(config.entryStakeCoins)
                }
                if (!paid) {
                    _overlay.update {
                        it.copy(snackbarMessage = "Not enough coins! Spin the Fortune Wheel or pick a lower stake.")
                    }
                    return@launch
                }
            }
            _overlay.update { it.copy(activeSetupMode = null) }
            _screen.value = if (config.mode.isSaanpSeedhi) {
                ScreenDestination.SaanpSeedhiGame(config)
            } else {
                ScreenDestination.LudoGame(config)
            }
        }
    }

    fun returnToHome() {
        _screen.value = ScreenDestination.Home
    }

    fun saveProfile(
        name: String,
        avatar: String,
        preferredColor: PlayerColor,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ) {
        viewModelScope.launch {
            localRepository.updateProfile(name, avatar, preferredColor, soundEnabled, hapticsEnabled)
            if (auth?.currentUser != null) {
                val result = firestoreRepository.updateProfilePreferences(
                    name = name,
                    avatar = avatar,
                    preferredColor = preferredColor,
                    soundEnabled = soundEnabled,
                    hapticsEnabled = hapticsEnabled,
                    currentProfile = profile.value
                )
                _overlay.update {
                    it.copy(
                        showSettings = false,
                        snackbarMessage = if (result.isSuccess) "Royal Profile Synced to Cloud!"
                        else "Saved locally — Cloud sync will retry shortly."
                    )
                }
            } else {
                _overlay.update {
                    it.copy(
                        showSettings = false,
                        snackbarMessage = "Royal Profile Updated!"
                    )
                }
            }
        }
    }

    fun toggleSoundQuick() {
        viewModelScope.launch {
            val next = !profile.value.soundEnabled
            localRepository.toggleSound(next)
            if (auth?.currentUser != null) {
                firestoreRepository.toggleSound(next)
            }
        }
    }

    fun recordSpinWin(coinsWon: Int) {
        viewModelScope.launch {
            val prevLevel = profile.value.level
            val nextLevel = ((profile.value.xp + 25) / 200).coerceAtLeast(1)
            if (auth?.currentUser != null) {
                val result = firestoreRepository.recordSpinReward(coinsWon, profile.value)
                if (result.isSuccess) {
                    localRepository.recordQuestSpinProgress()
                    soundManager.playVictory()
                    _overlay.update {
                        it.copy(snackbarMessage = "+$coinsWon Coins added to your Cloud Treasury!")
                    }
                    if (nextLevel > prevLevel) _levelUpEvent.value = nextLevel
                }
            } else {
                localRepository.recordSpinReward(coinsWon)
                localRepository.recordQuestSpinProgress()
                soundManager.playVictory()
                _overlay.update {
                    it.copy(snackbarMessage = "+$coinsWon Coins added to your Royal Treasury!")
                }
                if (nextLevel > prevLevel) _levelUpEvent.value = nextLevel
            }
        }
    }

    fun claimDailyChest() {
        viewModelScope.launch {
            val prevLevel = profile.value.level
            val nextLevel = ((profile.value.xp + 40) / 200).coerceAtLeast(1)
            val claimed = if (auth?.currentUser != null) {
                firestoreRepository.claimDailyChest(profile.value, 500).getOrDefault(false)
            } else {
                localRepository.claimDailyChest(500)
            }
            if (claimed) {
                soundManager.playVictory()
                _overlay.update {
                    it.copy(snackbarMessage = "Daily Royal Chest claimed: +500 Coins!")
                }
                if (nextLevel > prevLevel) _levelUpEvent.value = nextLevel
            }
        }
    }

    fun awardAdBonusCoins(coins: Int = 500, sourceLabel: String = "Ad Reward") {
        viewModelScope.launch {
            val prevLevel = profile.value.level
            val nextLevel = ((profile.value.xp + 20) / 200).coerceAtLeast(1)
            if (auth?.currentUser != null) {
                val result = firestoreRepository.awardBonusCoins(coins, profile.value, xpGain = 20)
                if (result.isSuccess) {
                    soundManager.playVictory()
                    _overlay.update {
                        it.copy(snackbarMessage = "🎉 $sourceLabel: +$coins Coins collected!")
                    }
                    if (nextLevel > prevLevel) _levelUpEvent.value = nextLevel
                }
            } else {
                localRepository.addBonusCoins(coins, xpGain = 20)
                soundManager.playVictory()
                _overlay.update {
                    it.copy(snackbarMessage = "🎉 $sourceLabel: +$coins Coins collected!")
                }
                if (nextLevel > prevLevel) _levelUpEvent.value = nextLevel
            }
        }
    }

    fun recordMatchFinished(
        mode: GameModeType,
        playerColor: PlayerColor,
        humanWon: Boolean,
        winnerName: String,
        coinsWon: Int,
        capturesMade: Int,
        isTeamMode: Boolean = false,
        cupRound: Int = 0,
        powerUpsUsed: Int = 0
    ) {
        viewModelScope.launch {
            val xpGain = if (humanWon) 120 else 35
            val prevLevel = profile.value.level
            val nextLevel = ((profile.value.xp + xpGain) / 200).coerceAtLeast(1)
            if (auth?.currentUser != null) {
                firestoreRepository.recordMatchResult(
                    mode = mode,
                    playerColor = playerColor,
                    humanWon = humanWon,
                    winnerName = winnerName,
                    coinsWon = coinsWon,
                    capturesMade = capturesMade,
                    currentProfile = profile.value
                )
            } else {
                localRepository.recordMatchResult(
                    isLudo = !mode.isSaanpSeedhi,
                    humanWon = humanWon,
                    coinsWon = coinsWon,
                    capturesMade = capturesMade
                )
            }
            localRepository.recordQuestMatchProgress(humanWon = humanWon, capturesMade = capturesMade)
            localRepository.recordPowerUpsAndCupProgress(
                cupRound = cupRound,
                isTeamMode = isTeamMode,
                humanWon = humanWon,
                powerUpsUsed = powerUpsUsed
            )
            if (cupRound in 1..RoyalCupCatalog.TOTAL_ROUNDS && humanWon) {
                val msg = if (cupRound >= RoyalCupCatalog.TOTAL_ROUNDS) {
                    "🏆 ROYAL CUP CHAMPION! Trophy unlocked!"
                } else {
                    "🏆 Cup Round $cupRound won! Round ${cupRound + 1} unlocked!"
                }
                _overlay.update { it.copy(snackbarMessage = msg) }
            }
            if (nextLevel > prevLevel) {
                _overlay.update {
                    it.copy(snackbarMessage = "👑 Level Up! You reached Level $nextLevel!")
                }
                if (!humanWon) {
                    // Win flow already plays the post-win rewarded ad; trigger here for non-win level-ups
                    _levelUpEvent.value = nextLevel
                }
            }
        }
    }

    fun claimDailyStreak() {
        viewModelScope.launch {
            val coins = localRepository.claimDailyStreakStep()
            if (coins > 0) {
                creditRewardCoins(coins, xpGain = 35, label = "Daily Streak Bonus")
            }
        }
    }

    fun claimDailyQuest(quest: DailyQuestType) {
        viewModelScope.launch {
            if (localRepository.markQuestClaimed(quest)) {
                creditRewardCoins(quest.rewardCoins, xpGain = quest.rewardXp, label = quest.title)
            }
        }
    }

    private suspend fun creditRewardCoins(coins: Int, xpGain: Int, label: String) {
        val prevLevel = profile.value.level
        val nextLevel = ((profile.value.xp + xpGain) / 200).coerceAtLeast(1)
        val ok = if (auth?.currentUser != null) {
            firestoreRepository.awardBonusCoins(coins, profile.value, xpGain = xpGain).isSuccess
        } else {
            localRepository.addBonusCoins(coins, xpGain = xpGain)
            true
        }
        if (ok) {
            soundManager.playVictory()
            _overlay.update {
                it.copy(snackbarMessage = "🎉 $label: +$coins Coins claimed!")
            }
            if (nextLevel > prevLevel) _levelUpEvent.value = nextLevel
        }
    }

    private suspend fun deductCoinsForShop(price: Int): Boolean {
        if (price <= 0) return true
        return if (auth?.currentUser != null) {
            firestoreRepository.spendCoins(price, profile.value).getOrDefault(false)
        } else {
            localRepository.spendCoins(price)
        }
    }

    fun buyOrEquipDiceSkin(skin: DiceSkin) {
        viewModelScope.launch {
            val owned = shopInventory.value.isOwned(skin.id, skin.priceCoins)
            if (owned) {
                localRepository.equipDiceSkin(skin)
                soundManager.playPawnStep()
                _overlay.update { it.copy(snackbarMessage = "🎲 ${skin.title} equipped!") }
            } else {
                if (deductCoinsForShop(skin.priceCoins)) {
                    localRepository.unlockShopItem(skin.id)
                    localRepository.equipDiceSkin(skin)
                    soundManager.playVictory()
                    _overlay.update { it.copy(snackbarMessage = "🎉 Unlocked & equipped ${skin.title}!") }
                } else {
                    _overlay.update {
                        it.copy(snackbarMessage = "Not enough coins! Watch an Ad or Spin the Wheel to earn more.")
                    }
                }
            }
        }
    }

    fun buyOrEquipBoardTheme(theme: BoardTheme) {
        viewModelScope.launch {
            val owned = shopInventory.value.isOwned(theme.id, theme.priceCoins)
            if (owned) {
                localRepository.equipBoardTheme(theme)
                soundManager.playPawnStep()
                _overlay.update { it.copy(snackbarMessage = "🏁 ${theme.title} board equipped!") }
            } else {
                if (deductCoinsForShop(theme.priceCoins)) {
                    localRepository.unlockShopItem(theme.id)
                    localRepository.equipBoardTheme(theme)
                    soundManager.playVictory()
                    _overlay.update { it.copy(snackbarMessage = "🎉 Unlocked & equipped ${theme.title} board!") }
                } else {
                    _overlay.update {
                        it.copy(snackbarMessage = "Not enough coins! Watch an Ad or Spin the Wheel to earn more.")
                    }
                }
            }
        }
    }

    fun buyOrEquipPawnStyle(style: PawnStyle) {
        viewModelScope.launch {
            val owned = shopInventory.value.isOwned(style.id, style.priceCoins)
            if (owned) {
                localRepository.equipPawnStyle(style)
                soundManager.playPawnStep()
                _overlay.update { it.copy(snackbarMessage = "♟️ ${style.title} pawns equipped!") }
            } else {
                if (deductCoinsForShop(style.priceCoins)) {
                    localRepository.unlockShopItem(style.id)
                    localRepository.equipPawnStyle(style)
                    soundManager.playVictory()
                    _overlay.update { it.copy(snackbarMessage = "🎉 Unlocked & equipped ${style.title} pawns!") }
                } else {
                    _overlay.update {
                        it.copy(snackbarMessage = "Not enough coins! Watch an Ad or Spin the Wheel to earn more.")
                    }
                }
            }
        }
    }

    fun buyOrEquipAvatar(item: RoyalAvatarItem) {
        viewModelScope.launch {
            val owned = shopInventory.value.isOwned(item.id, item.priceCoins)
            if (owned) {
                applyAvatarEverywhere(item.emoji)
                soundManager.playPawnStep()
                _overlay.update { it.copy(snackbarMessage = "${item.emoji} ${item.title} equipped!") }
            } else {
                if (deductCoinsForShop(item.priceCoins)) {
                    localRepository.unlockShopItem(item.id)
                    applyAvatarEverywhere(item.emoji)
                    soundManager.playVictory()
                    _overlay.update { it.copy(snackbarMessage = "🎉 Unlocked & equipped ${item.emoji} ${item.title}!") }
                } else {
                    _overlay.update {
                        it.copy(snackbarMessage = "Not enough coins! Watch an Ad or Spin the Wheel to earn more.")
                    }
                }
            }
        }
    }

    private suspend fun applyAvatarEverywhere(emoji: String) {
        localRepository.equipAvatarEmoji(emoji)
        if (auth?.currentUser != null) {
            val cur = profile.value
            firestoreRepository.updateProfilePreferences(
                name = cur.name,
                avatar = emoji,
                preferredColor = cur.preferredColor,
                soundEnabled = cur.soundEnabled,
                hapticsEnabled = cur.hapticsEnabled,
                currentProfile = cur
            )
        }
    }

    fun deleteAccountAndData(onAfterCloudDeleteSignOut: () -> Unit) {
        viewModelScope.launch {
            val wasSignedIn = auth?.currentUser != null
            if (wasSignedIn) {
                firestoreRepository.deleteAllUserData()
                runCatching { auth?.currentUser?.delete() }
            }
            localRepository.clearAllLocalData()
            if (wasSignedIn) {
                onAfterCloudDeleteSignOut()
            }
            _overlay.update {
                it.copy(
                    showSettings = false,
                    snackbarMessage = if (wasSignedIn) {
                        "Your account & cloud data have been deleted."
                    } else {
                        "Local game progress has been reset."
                    }
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }

    private companion object {
        const val TAG = "AppViewModel"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
