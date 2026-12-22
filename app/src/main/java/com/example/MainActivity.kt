package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.RewardedAdManager
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutRoyalAccount
import com.example.data.LudoFirestoreRepository
import com.example.data.RoyalTrophiesEvaluator
import com.example.data.SoundEffectsManager
import com.example.data.UserProfileRepository
import com.example.game.PlayerColor
import com.example.game.ScreenDestination
import com.example.ui.components.DailySpinModal
import com.example.ui.components.GameSetupModal
import com.example.ui.components.LeaderboardModal
import com.example.ui.components.RoyalCupModal
import com.example.ui.components.RoyalQuestsModal
import com.example.ui.components.RoyalShopModal
import com.example.ui.components.RoyalTrophiesModal
import com.example.ui.components.SettingsProfileModal
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LudoGameScreen
import com.example.ui.screens.RoyalSplashScreen
import com.example.ui.screens.SaanpSeedhiGameScreen
import com.example.ui.theme.LudoRoyalTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.LudoViewModel
import com.example.viewmodel.SaanpSeedhiViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        RewardedAdManager.initializeAndPreload(this)
        setContent {
            LudoRoyalTheme {
                LudoRoyalRoot()
            }
        }
    }
}

@Composable
private fun LudoRoyalRoot() {
    var showSplash by rememberSaveable { mutableStateOf(true) }

    if (showSplash) {
        RoyalSplashScreen(onFinished = { showSplash = false })
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManagerProvider = remember(context) {
        lazy(LazyThreadSafetyMode.NONE) { CredentialManager.create(context) }
    }

    val appViewModel: AppViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AppViewModel(
                    localRepository = UserProfileRepository(app.applicationContext),
                    firestoreRepository = LudoFirestoreRepository(app.applicationContext),
                    soundManager = SoundEffectsManager(app.applicationContext)
                )
            }
        }
    )

    val authState by appViewModel.authState.collectAsStateWithLifecycle()
    val profile by appViewModel.profile.collectAsStateWithLifecycle()
    val leaderboardState by appViewModel.leaderboardState.collectAsStateWithLifecycle()
    val matchHistoryState by appViewModel.matchHistoryState.collectAsStateWithLifecycle()
    val screen by appViewModel.screen.collectAsStateWithLifecycle()
    val overlay by appViewModel.overlay.collectAsStateWithLifecycle()
    val shopInventory by appViewModel.shopInventory.collectAsStateWithLifecycle()
    val questsState by appViewModel.questsState.collectAsStateWithLifecycle()
    val royalProgress by appViewModel.royalProgress.collectAsStateWithLifecycle()
    val evaluatedTrophies = remember(profile, royalProgress) {
        RoyalTrophiesEvaluator.evaluate(profile, royalProgress)
    }
    val levelUpEvent by appViewModel.levelUpEvent.collectAsStateWithLifecycle()
    val isAdLoading by RewardedAdManager.isLoadingAd.collectAsStateWithLifecycle()

    val showRewardedAdForCoins: (Int, String) -> Unit = { rewardCoins, label ->
        RewardedAdManager.showRewardedAd(
            context = context,
            onRewardEarned = {
                appViewModel.awardAdBonusCoins(coins = rewardCoins, sourceLabel = label)
            },
            onAdFailed = { msg ->
                appViewModel.showSnackbar(msg)
            }
        )
    }

    // Level Up Bonus is presented as an opt-in dialog below (AdMob Rewarded Ads require user opt-in)

    val triggerGoogleSignIn: () -> Unit = {
        if (!authState.isSigningIn) {
            appViewModel.setAuthLoading(true)
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManagerProvider.value,
                scope = scope,
                onAuthSuccess = {
                    appViewModel.onSignedInSuccess()
                },
                onAuthError = { msg ->
                    appViewModel.setAuthStatusMessage(msg)
                    appViewModel.showSnackbar(msg)
                },
                onAuthCancelled = {
                    val cancelMsg = "Google Sign-In was cancelled. Ensure a Google account is added on this device and try again."
                    appViewModel.setAuthStatusMessage(cancelMsg)
                    appViewModel.showSnackbar(cancelMsg)
                }
            )
        }
    }

    AnimatedContent(
        targetState = screen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screen_transition"
    ) { destination ->
        when (destination) {
            ScreenDestination.Home -> {
                HomeScreen(
                    profile = profile,
                    authState = authState,
                    currentEpochDay = appViewModel.currentEpochDay(),
                    claimableQuestsCount = questsState.claimableCount,
                    cupCurrentRound = royalProgress.cupCurrentRound,
                    unlockedTrophiesCount = evaluatedTrophies.count { it.isUnlocked },
                    totalTrophiesCount = evaluatedTrophies.size,
                    snackbarMessage = overlay.snackbarMessage,
                    isAdLoading = isAdLoading,
                    onClearSnackbar = { appViewModel.clearSnackbar() },
                    onSelectMode = { appViewModel.openSetup(it) },
                    onOpenDailySpin = { appViewModel.openDailySpin() },
                    onOpenQuests = { appViewModel.openQuests() },
                    onOpenCup = { appViewModel.openCup() },
                    onOpenTrophies = { appViewModel.openTrophies() },
                    onOpenSettings = { appViewModel.openSettings() },
                    onOpenLeaderboard = { appViewModel.openLeaderboard() },
                    onOpenShop = { appViewModel.openShop() },
                    onSignInWithGoogle = triggerGoogleSignIn,
                    onWatchAdForCoins = { showRewardedAdForCoins(500, "Free Coins Ad") }
                )
            }

            is ScreenDestination.LudoGame -> {
                key(destination.matchId) {
                    val primaryColor = destination.config.players.firstOrNull()?.color ?: PlayerColor.RED
                    val ludoVm: LudoViewModel = viewModel(
                        key = "ludo_${destination.matchId}",
                        factory = viewModelFactory {
                            initializer {
                                LudoViewModel(
                                    initialConfig = destination.config,
                                    soundManager = appViewModel.soundManager,
                                    onMatchCompleted = { humanWon, winnerName, coinsWon, captures, powerUpsUsed ->
                                        appViewModel.recordMatchFinished(
                                            mode = destination.config.mode,
                                            playerColor = primaryColor,
                                            humanWon = humanWon,
                                            winnerName = winnerName,
                                            coinsWon = coinsWon,
                                            capturesMade = captures,
                                            isTeamMode = destination.config.isTeamMode,
                                            cupRound = destination.config.cupRound,
                                            powerUpsUsed = powerUpsUsed
                                        )
                                    }
                                )
                            }
                        }
                    )
                    LudoGameScreen(
                        viewModel = ludoVm,
                        soundEnabled = profile.soundEnabled,
                        isAdLoading = isAdLoading,
                        shopInventory = shopInventory,
                        onToggleSound = { appViewModel.toggleSoundQuick() },
                        onExitToHome = { appViewModel.returnToHome() },
                        onMatchWinShowAd = {
                            // Preload so the opt-in Victory Coin Boost button shows instantly
                            RewardedAdManager.preloadAd(context)
                        },
                        onWatchAdBonusCoins = { showRewardedAdForCoins(500, "Victory Coin Boost") },
                        onNextCupRound = if (destination.config.cupRound in 1..2) {
                            { appViewModel.startCupRound() }
                        } else null
                    )
                }
            }

            is ScreenDestination.SaanpSeedhiGame -> {
                key(destination.matchId) {
                    val primaryColor = destination.config.players.firstOrNull()?.color ?: PlayerColor.RED
                    val saanpVm: SaanpSeedhiViewModel = viewModel(
                        key = "saanp_${destination.matchId}",
                        factory = viewModelFactory {
                            initializer {
                                SaanpSeedhiViewModel(
                                    initialConfig = destination.config,
                                    soundManager = appViewModel.soundManager,
                                    onMatchCompleted = { humanWon, winnerName, coinsWon ->
                                        appViewModel.recordMatchFinished(
                                            mode = destination.config.mode,
                                            playerColor = primaryColor,
                                            humanWon = humanWon,
                                            winnerName = winnerName,
                                            coinsWon = coinsWon,
                                            capturesMade = 0
                                        )
                                    }
                                )
                            }
                        }
                    )
                    SaanpSeedhiGameScreen(
                        viewModel = saanpVm,
                        soundEnabled = profile.soundEnabled,
                        isAdLoading = isAdLoading,
                        shopInventory = shopInventory,
                        onToggleSound = { appViewModel.toggleSoundQuick() },
                        onExitToHome = { appViewModel.returnToHome() },
                        onMatchWinShowAd = {
                            // Preload so the opt-in Victory Coin Boost button shows instantly
                            RewardedAdManager.preloadAd(context)
                        },
                        onWatchAdBonusCoins = { showRewardedAdForCoins(500, "Victory Coin Boost") }
                    )
                }
            }
        }
    }

    // ==================== MODALS ====================
    overlay.activeSetupMode?.let { mode ->
        GameSetupModal(
            mode = mode,
            profile = profile,
            onDismiss = { appViewModel.dismissSetup() },
            onStartMatch = { config -> appViewModel.startMatch(config) }
        )
    }

    if (overlay.showDailySpin) {
        DailySpinModal(
            profile = profile,
            currentDay = appViewModel.currentEpochDay(),
            soundManager = appViewModel.soundManager,
            isAdLoading = isAdLoading,
            onDismiss = { appViewModel.dismissDailySpin() },
            onSpinReward = { coins -> appViewModel.recordSpinWin(coins) },
            onClaimChest = {
                RewardedAdManager.showRewardedAd(
                    context = context,
                    onRewardEarned = { appViewModel.claimDailyChest() },
                    onAdFailed = { msg -> appViewModel.showSnackbar(msg) }
                )
            },
            onWatchAdForCoins = { showRewardedAdForCoins(500, "Coin Collection Ad") }
        )
    }

    if (overlay.showSettings) {
        SettingsProfileModal(
            profile = profile,
            authState = authState,
            onDismiss = { appViewModel.dismissSettings() },
            onSave = { name, avatar, preferredColor, sound, haptics ->
                appViewModel.saveProfile(name, avatar, preferredColor, sound, haptics)
            },
            onSignInWithGoogle = triggerGoogleSignIn,
            onSignOut = {
                signOutRoyalAccount(
                    credentialManager = credentialManagerProvider.value,
                    scope = scope,
                    onSignOutComplete = { appViewModel.onSignedOutSuccess() }
                )
            },
            onDeleteAccountData = {
                appViewModel.deleteAccountAndData(
                    onAfterCloudDeleteSignOut = {
                        signOutRoyalAccount(
                            credentialManager = credentialManagerProvider.value,
                            scope = scope,
                            onSignOutComplete = {}
                        )
                    }
                )
            }
        )
    }

    if (overlay.showLeaderboard) {
        LeaderboardModal(
            authState = authState,
            leaderboardState = leaderboardState,
            historyState = matchHistoryState,
            onSignInWithGoogle = triggerGoogleSignIn,
            onDismiss = { appViewModel.dismissLeaderboard() }
        )
    }

    if (overlay.showShop) {
        RoyalShopModal(
            profile = profile,
            inventory = shopInventory,
            isAdLoading = isAdLoading,
            onDismiss = { appViewModel.dismissShop() },
            onSelectDice = { appViewModel.buyOrEquipDiceSkin(it) },
            onSelectBoard = { appViewModel.buyOrEquipBoardTheme(it) },
            onSelectPawn = { appViewModel.buyOrEquipPawnStyle(it) },
            onSelectAvatar = { appViewModel.buyOrEquipAvatar(it) },
            onWatchAdForCoins = { showRewardedAdForCoins(500, "Shop Coins Ad") }
        )
    }

    if (overlay.showQuests) {
        RoyalQuestsModal(
            questsState = questsState,
            onDismiss = { appViewModel.dismissQuests() },
            onClaimStreak = { appViewModel.claimDailyStreak() },
            onClaimQuest = { appViewModel.claimDailyQuest(it) }
        )
    }

    if (overlay.showCup) {
        RoyalCupModal(
            progress = royalProgress,
            onDismiss = { appViewModel.dismissCup() },
            onPlayRound = { appViewModel.startCupRound() },
            onResetCup = { appViewModel.resetCup() }
        )
    }

    if (overlay.showTrophies) {
        RoyalTrophiesModal(
            profile = profile,
            progress = royalProgress,
            onDismiss = { appViewModel.dismissTrophies() }
        )
    }

    levelUpEvent?.let { reachedLevel ->
        AlertDialog(
            onDismissRequest = { appViewModel.consumeLevelUpEvent() },
            title = { Text("Level $reachedLevel Reached!") },
            text = {
                Text("Congratulations! Watch a short ad to claim +250 Bonus Coins for leveling up.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        appViewModel.consumeLevelUpEvent()
                        showRewardedAdForCoins(250, "Level $reachedLevel Bonus")
                    },
                    modifier = Modifier.testTag("level_up_watch_ad_button")
                ) {
                    Text("Watch Ad (+250)")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { appViewModel.consumeLevelUpEvent() },
                    modifier = Modifier.testTag("level_up_skip_button")
                ) {
                    Text("Skip")
                }
            }
        )
    }
}
