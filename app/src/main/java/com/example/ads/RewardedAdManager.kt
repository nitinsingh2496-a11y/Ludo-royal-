package com.example.ads

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.security.MessageDigest
import java.util.Locale

/**
 * Manages loading and displaying Google AdMob Test Ads.
 * Primary ad unit: ca-app-pub-3940256099942544/5224354917 (Google official Rewarded test unit).
 * Automatically registers emulator + device MD5 test IDs, retries with Non-Personalized Ads (npa=1),
 * and falls back to Google's official Test Interstitial unit if Rewarded video has No Fill on a cloud emulator.
 */
object RewardedAdManager {

    private const val TAG = "RewardedAdManager"

    // Official Google AdMob Test Rewarded Ad Unit ID requested by user
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    // Official Google AdMob Test Interstitial Ad Unit ID (lightweight fallback when video has No Fill)
    private const val FALLBACK_INTERSTITIAL_TEST_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

    private val mainHandler = Handler(Looper.getMainLooper())

    private var isInitialized = false
    private var isInitializing = false
    private val pendingInitCallbacks = mutableListOf<() -> Unit>()

    private var lastActivityRef: WeakReference<Activity>? = null
    private var rewardedAd: RewardedAd? = null
    private var fallbackInterstitialAd: InterstitialAd? = null
    private var isShowingAd = false
    private var isPreloading = false
    private var preloadRetryCount = 0

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    private val _isLoadingAd = MutableStateFlow(false)
    val isLoadingAd: StateFlow<Boolean> = _isLoadingAd.asStateFlow()

    fun initializeAndPreload(activity: Activity) {
        lastActivityRef = WeakReference(activity)
        val appContext = activity.applicationContext
        // Post after first frame so SurfaceSyncGroup never waits on SDK init
        mainHandler.postDelayed({
            ensureInitialized(appContext) {
                val loadContext = lastActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed } ?: appContext
                preloadAd(loadContext)
            }
        }, 400L)
    }

    @SuppressLint("HardwareIds")
    private fun computeDeviceTestIds(context: Context): List<String> {
        val ids = mutableListOf(AdRequest.DEVICE_ID_EMULATOR)
        runCatching {
            val androidId = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID
            )
            if (!androidId.isNullOrBlank()) {
                val digest = MessageDigest.getInstance("MD5").digest(androidId.toByteArray())
                val md5Hex = digest.joinToString("") { "%02X".format(Locale.US, it) }
                if (md5Hex !in ids) {
                    ids.add(md5Hex)
                }
            }
        }
        return ids
    }

    private fun buildAdRequest(nonPersonalized: Boolean): AdRequest {
        val builder = AdRequest.Builder()
        if (nonPersonalized) {
            val extras = Bundle().apply { putString("npa", "1") }
            builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
        }
        return builder.build()
    }

    private fun ensureInitialized(appContext: Context, onReady: () -> Unit) {
        mainHandler.post {
            if (isInitialized) {
                onReady()
                return@post
            }
            pendingInitCallbacks.add(onReady)
            if (isInitializing) return@post

            isInitializing = true
            try {
                val testIds = computeDeviceTestIds(appContext)
                val requestConfig = RequestConfiguration.Builder()
                    .setTestDeviceIds(testIds)
                    .build()
                MobileAds.setRequestConfiguration(requestConfig)

                MobileAds.initialize(appContext) { initStatus ->
                    mainHandler.post {
                        isInitialized = true
                        isInitializing = false
                        Log.d(TAG, "MobileAds initialized (testIds=$testIds): ${initStatus.adapterStatusMap.keys}")
                        val callbacks = pendingInitCallbacks.toList()
                        pendingInitCallbacks.clear()
                        callbacks.forEach { it() }
                    }
                }
            } catch (e: Exception) {
                isInitializing = false
                Log.e(TAG, "MobileAds.initialize threw exception: ${e.message}", e)
                val callbacks = pendingInitCallbacks.toList()
                pendingInitCallbacks.clear()
                callbacks.forEach { it() }
            }
        }
    }

    fun preloadAd(context: Context) {
        val appContext = context.applicationContext
        ensureInitialized(appContext) {
            if (rewardedAd != null || fallbackInterstitialAd != null || isPreloading) return@ensureInitialized
            val loadContext = context.findActivity()?.takeIf { !it.isFinishing && !it.isDestroyed }
                ?: lastActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
                ?: appContext

            isPreloading = true
            loadWithWaterfall(
                loadContext = loadContext,
                onRewardedLoaded = { ad ->
                    rewardedAd = ad
                    preloadRetryCount = 0
                    isPreloading = false
                    _isAdReady.value = true
                },
                onInterstitialLoaded = { ad ->
                    fallbackInterstitialAd = ad
                    preloadRetryCount = 0
                    isPreloading = false
                    _isAdReady.value = true
                },
                onAllFailed = { loadError ->
                    isPreloading = false
                    _isAdReady.value = false
                    Log.w(TAG, "Preload waterfall failed (code=${loadError.code}): ${loadError.message}")
                    if (preloadRetryCount < 2) {
                        preloadRetryCount++
                        val retryDelayMs = preloadRetryCount * 5_000L
                        mainHandler.postDelayed({ preloadAd(appContext) }, retryDelayMs)
                    }
                }
            )
        }
    }

    fun showRewardedAd(
        context: Context,
        onRewardEarned: () -> Unit,
        onAdClosed: () -> Unit = {},
        onAdFailed: (String) -> Unit = {}
    ) {
        val activity = context.findActivity() ?: lastActivityRef?.get()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onAdFailed("Unable to display ad right now.")
            return
        }
        lastActivityRef = WeakReference(activity)
        val appContext = activity.applicationContext

        mainHandler.post {
            if (isShowingAd) return@post

            val readyRewarded = rewardedAd
            if (readyRewarded != null) {
                presentRewardedAd(
                    activity = activity,
                    appContext = appContext,
                    ad = readyRewarded,
                    onRewardEarned = onRewardEarned,
                    onAdClosed = onAdClosed,
                    onAdFailed = onAdFailed
                )
                return@post
            }

            val readyInterstitial = fallbackInterstitialAd
            if (readyInterstitial != null) {
                presentFallbackInterstitial(
                    activity = activity,
                    appContext = appContext,
                    ad = readyInterstitial,
                    onRewardEarned = onRewardEarned,
                    onAdClosed = onAdClosed,
                    onAdFailed = onAdFailed
                )
                return@post
            }

            // Load on demand once MobileAds is initialized (with 12s safety timeout)
            _isLoadingAd.value = true
            var completed = false
            val timeoutRunnable = Runnable {
                if (!completed) {
                    completed = true
                    _isLoadingAd.value = false
                    onAdFailed("Ad took too long to load. Please try again.")
                }
            }
            mainHandler.postDelayed(timeoutRunnable, 12_000L)

            ensureInitialized(appContext) {
                if (completed) return@ensureInitialized
                if (activity.isFinishing || activity.isDestroyed) {
                    completed = true
                    mainHandler.removeCallbacks(timeoutRunnable)
                    _isLoadingAd.value = false
                    return@ensureInitialized
                }
                loadWithWaterfall(
                    loadContext = activity,
                    onRewardedLoaded = { ad ->
                        if (completed) {
                            rewardedAd = ad
                            return@loadWithWaterfall
                        }
                        completed = true
                        mainHandler.removeCallbacks(timeoutRunnable)
                        preloadRetryCount = 0
                        _isLoadingAd.value = false
                        _isAdReady.value = true
                        if (!activity.isFinishing && !activity.isDestroyed && !isShowingAd) {
                            presentRewardedAd(
                                activity = activity,
                                appContext = appContext,
                                ad = ad,
                                onRewardEarned = onRewardEarned,
                                onAdClosed = onAdClosed,
                                onAdFailed = onAdFailed
                            )
                        } else {
                            rewardedAd = ad
                        }
                    },
                    onInterstitialLoaded = { ad ->
                        if (completed) {
                            fallbackInterstitialAd = ad
                            return@loadWithWaterfall
                        }
                        completed = true
                        mainHandler.removeCallbacks(timeoutRunnable)
                        preloadRetryCount = 0
                        _isLoadingAd.value = false
                        _isAdReady.value = true
                        if (!activity.isFinishing && !activity.isDestroyed && !isShowingAd) {
                            presentFallbackInterstitial(
                                activity = activity,
                                appContext = appContext,
                                ad = ad,
                                onRewardEarned = onRewardEarned,
                                onAdClosed = onAdClosed,
                                onAdFailed = onAdFailed
                            )
                        } else {
                            fallbackInterstitialAd = ad
                        }
                    },
                    onAllFailed = { loadError ->
                        if (completed) return@loadWithWaterfall
                        completed = true
                        mainHandler.removeCallbacks(timeoutRunnable)
                        _isLoadingAd.value = false
                        _isAdReady.value = false
                        Log.w(TAG, "On-demand ad waterfall failed (code=${loadError.code}): ${loadError.message}")
                        val reason = when (loadError.code) {
                            AdRequest.ERROR_CODE_NETWORK_ERROR ->
                                "Network error loading AdMob test ad (code 2). Check internet connection."
                            AdRequest.ERROR_CODE_NO_FILL ->
                                "Google AdMob returned No Fill (code 3) on this cloud emulator network. Test ads will display normally on a real Android phone."
                            else ->
                                "Could not load test ad (code ${loadError.code}): ${loadError.message}"
                        }
                        onAdFailed(reason)
                    }
                )
            }
        }
    }

    /**
     * 3-step real Google Mobile Ads loading chain:
     * 1) User's requested Rewarded Test Ad Unit (standard request)
     * 2) User's requested Rewarded Test Ad Unit (Non-Personalized Ads npa=1)
     * 3) Official Google Test Interstitial Ad Unit (npa=1) if Rewarded video is unfilled on emulator
     */
    private fun loadWithWaterfall(
        loadContext: Context,
        onRewardedLoaded: (RewardedAd) -> Unit,
        onInterstitialLoaded: (InterstitialAd) -> Unit,
        onAllFailed: (LoadAdError) -> Unit
    ) {
        RewardedAd.load(
            loadContext,
            REWARDED_AD_UNIT_ID,
            buildAdRequest(nonPersonalized = false),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    Log.d(TAG, "Loaded primary Rewarded test ad.")
                    onRewardedLoaded(ad)
                }

                override fun onAdFailedToLoad(firstError: LoadAdError) {
                    Log.w(TAG, "Primary rewarded load failed (code=${firstError.code}), trying NPA...")
                    RewardedAd.load(
                        loadContext,
                        REWARDED_AD_UNIT_ID,
                        buildAdRequest(nonPersonalized = true),
                        object : RewardedAdLoadCallback() {
                            override fun onAdLoaded(ad: RewardedAd) {
                                Log.d(TAG, "Loaded NPA Rewarded test ad.")
                                onRewardedLoaded(ad)
                            }

                            override fun onAdFailedToLoad(npaError: LoadAdError) {
                                Log.w(TAG, "NPA rewarded load failed (code=${npaError.code}), trying Interstitial test ad...")
                                InterstitialAd.load(
                                    loadContext,
                                    FALLBACK_INTERSTITIAL_TEST_UNIT_ID,
                                    buildAdRequest(nonPersonalized = true),
                                    object : InterstitialAdLoadCallback() {
                                        override fun onAdLoaded(ad: InterstitialAd) {
                                            Log.d(TAG, "Loaded fallback Interstitial test ad.")
                                            onInterstitialLoaded(ad)
                                        }

                                        override fun onAdFailedToLoad(interstitialError: LoadAdError) {
                                            onAllFailed(interstitialError)
                                        }
                                    }
                                )
                            }
                        }
                    )
                }
            }
        )
    }

    private fun presentRewardedAd(
        activity: Activity,
        appContext: Context,
        ad: RewardedAd,
        onRewardEarned: () -> Unit,
        onAdClosed: () -> Unit,
        onAdFailed: (String) -> Unit
    ) {
        isShowingAd = true
        rewardedAd = null
        _isAdReady.value = fallbackInterstitialAd != null

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingAd = false
                onAdClosed()
                preloadAd(appContext)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingAd = false
                Log.w(TAG, "Rewarded ad failed to show (code=${adError.code}): ${adError.message}")
                onAdFailed("Could not show ad (code ${adError.code}): ${adError.message}")
                preloadAd(appContext)
            }
        }

        ad.show(activity) {
            onRewardEarned()
        }
    }

    private fun presentFallbackInterstitial(
        activity: Activity,
        appContext: Context,
        ad: InterstitialAd,
        onRewardEarned: () -> Unit,
        onAdClosed: () -> Unit,
        onAdFailed: (String) -> Unit
    ) {
        isShowingAd = true
        fallbackInterstitialAd = null
        _isAdReady.value = rewardedAd != null

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingAd = false
                onRewardEarned()
                onAdClosed()
                preloadAd(appContext)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingAd = false
                Log.w(TAG, "Interstitial ad failed to show (code=${adError.code}): ${adError.message}")
                onAdFailed("Could not show ad (code ${adError.code}): ${adError.message}")
                preloadAd(appContext)
            }
        }

        ad.show(activity)
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
