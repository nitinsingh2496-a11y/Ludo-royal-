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
import com.example.BuildConfig
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.lang.ref.WeakReference
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manages loading and displaying Google AdMob Rewarded Ads for Ludo Royal.
 * - Release builds use the production Rewarded Ad Unit ID (ca-app-pub-7110078599765849/4007589698).
 * - Debug builds automatically use Google's official test Rewarded Ad Unit ID and test device IDs
 *   to protect the publisher's AdMob account from invalid-traffic policy violations during testing.
 */
object RewardedAdManager {

    private const val TAG = "RewardedAdManager"

    private const val PROD_REWARDED_AD_UNIT_ID = "ca-app-pub-7110078599765849/4007589698"
    private const val DEBUG_TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    val REWARDED_AD_UNIT_ID: String
        get() = if (BuildConfig.DEBUG) DEBUG_TEST_REWARDED_AD_UNIT_ID else PROD_REWARDED_AD_UNIT_ID

    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var isInitialized = false
    private var isInitializing = false
    private val pendingInitCallbacks = mutableListOf<() -> Unit>()

    private var lastActivityRef: WeakReference<Activity>? = null
    private var rewardedAd: RewardedAd? = null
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
    private fun computeDebugTestDeviceIds(context: Context): List<String> {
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
            ioScope.launch {
                try {
                    // Pre-create Chromium WebView code cache directories to avoid cold-start cache errors
                    runCatching {
                        File(appContext.cacheDir, "WebView/Default/HTTP Cache/Code Cache/js").mkdirs()
                        File(appContext.cacheDir, "WebView/Default/HTTP Cache/Code Cache/wasm").mkdirs()
                    }

                    if (BuildConfig.DEBUG) {
                        val testIds = computeDebugTestDeviceIds(appContext)
                        val requestConfig = RequestConfiguration.Builder()
                            .setTestDeviceIds(testIds)
                            .build()
                        MobileAds.setRequestConfiguration(requestConfig)
                    }

                    MobileAds.initialize(appContext) { initStatus ->
                        mainHandler.post {
                            isInitialized = true
                            isInitializing = false
                            Log.d(TAG, "MobileAds initialized (debug=${BuildConfig.DEBUG}): ${initStatus.adapterStatusMap.keys}")
                            val callbacks = pendingInitCallbacks.toList()
                            pendingInitCallbacks.clear()
                            callbacks.forEach { it() }
                        }
                    }
                } catch (e: Exception) {
                    mainHandler.post {
                        isInitializing = false
                        Log.e(TAG, "MobileAds.initialize threw exception: ${e.message}", e)
                        val callbacks = pendingInitCallbacks.toList()
                        pendingInitCallbacks.clear()
                        callbacks.forEach { it() }
                    }
                }
            }
        }
    }

    fun preloadAd(context: Context) {
        val appContext = context.applicationContext
        ensureInitialized(appContext) {
            if (rewardedAd != null || isPreloading) return@ensureInitialized
            val loadContext = context.findActivity()?.takeIf { !it.isFinishing && !it.isDestroyed }
                ?: lastActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
                ?: appContext

            isPreloading = true
            loadRewardedAd(
                loadContext = loadContext,
                onLoaded = { ad ->
                    rewardedAd = ad
                    preloadRetryCount = 0
                    isPreloading = false
                    _isAdReady.value = true
                },
                onFailed = { loadError ->
                    isPreloading = false
                    _isAdReady.value = false
                    Log.w(TAG, "Preload rewarded ad failed (code=${loadError.code}): ${loadError.message}")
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
                loadRewardedAd(
                    loadContext = activity,
                    onLoaded = { ad ->
                        if (completed) {
                            rewardedAd = ad
                            return@loadRewardedAd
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
                    onFailed = { loadError ->
                        if (completed) return@loadRewardedAd
                        completed = true
                        mainHandler.removeCallbacks(timeoutRunnable)
                        _isLoadingAd.value = false
                        _isAdReady.value = false
                        Log.w(TAG, "On-demand rewarded ad failed (code=${loadError.code}): ${loadError.message}")
                        val reason = when (loadError.code) {
                            AdRequest.ERROR_CODE_NETWORK_ERROR ->
                                "No internet connection. Please check your network and try again."
                            AdRequest.ERROR_CODE_NO_FILL ->
                                "No ad available right now. Please try again in a moment."
                            else ->
                                "Unable to load ad right now. Please try again shortly."
                        }
                        onAdFailed(reason)
                    }
                )
            }
        }
    }

    /**
     * Loads a Google AdMob Rewarded Ad, retrying once with Non-Personalized Ads (npa=1)
     * if the standard request fails to fill.
     */
    private fun loadRewardedAd(
        loadContext: Context,
        onLoaded: (RewardedAd) -> Unit,
        onFailed: (LoadAdError) -> Unit
    ) {
        RewardedAd.load(
            loadContext,
            REWARDED_AD_UNIT_ID,
            buildAdRequest(nonPersonalized = false),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    Log.d(TAG, "Loaded Rewarded ad.")
                    onLoaded(ad)
                }

                override fun onAdFailedToLoad(firstError: LoadAdError) {
                    Log.w(TAG, "Standard rewarded load failed (code=${firstError.code}), trying NPA...")
                    RewardedAd.load(
                        loadContext,
                        REWARDED_AD_UNIT_ID,
                        buildAdRequest(nonPersonalized = true),
                        object : RewardedAdLoadCallback() {
                            override fun onAdLoaded(ad: RewardedAd) {
                                Log.d(TAG, "Loaded NPA Rewarded ad.")
                                onLoaded(ad)
                            }

                            override fun onAdFailedToLoad(npaError: LoadAdError) {
                                onFailed(npaError)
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
        _isAdReady.value = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingAd = false
                onAdClosed()
                preloadAd(appContext)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingAd = false
                Log.w(TAG, "Rewarded ad failed to show (code=${adError.code}): ${adError.message}")
                onAdFailed("Could not show ad right now. Please try again.")
                preloadAd(appContext)
            }
        }

        ad.show(activity) {
            onRewardEarned()
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
