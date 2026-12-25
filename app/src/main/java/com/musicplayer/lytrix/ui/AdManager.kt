package com.musicplayer.lytrix.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color as AndroidGraphicsColor
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Message
import android.util.Log
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

object AdManager {

    const val ADSTERRA_SMARTLINK = "https://asiafilm.org/4/803540cda27a85c41ceffe30fb64dfd0"
    private const val REWARDED_AD_DURATION_SECONDS = 15
    private const val PREFS_AD_CONFIG = "lytrix_ad_config_prefs"
    private const val KEY_STARTAPP_APP_ID = "startapp_app_id"
    private const val KEY_SMARTLINK_URL = "smartlink_url"
    private const val TAG = "LytrixAd"

    @Volatile
    private var startAppInitialized = false

    @Volatile
    private var remoteConfigAttached = false

    @Volatile
    private var isAdInFlight = false

    val isAdFreeFlow = MutableStateFlow(true)

    fun getRewardedAdUrl(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_AD_CONFIG, Context.MODE_PRIVATE)
        val override = prefs.getString(KEY_SMARTLINK_URL, "")?.trim().orEmpty()
        return if (override.startsWith("https://") || override.startsWith("http://")) {
            override
        } else {
            ADSTERRA_SMARTLINK
        }
    }

    fun ensureAdConfigLoaded(context: Context) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_AD_CONFIG, Context.MODE_PRIVATE)
        val cachedId = prefs.getString(KEY_STARTAPP_APP_ID, "")?.trim().orEmpty()
        if (cachedId.isNotEmpty() && !startAppInitialized) {
            initStartAppInternal(appCtx, cachedId)
        }
        if (!remoteConfigAttached) {
            remoteConfigAttached = true
            runCatching {
                FirebaseDatabase.getInstance().reference
                    .child("app_config").child("ads")
                    .addValueEventListener(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            val remoteId = snapshot.child("startapp_app_id").getValue(String::class.java)?.trim().orEmpty()
                            val ed = prefs.edit()
                            if (remoteId.isNotEmpty()) {
                                ed.putString(KEY_STARTAPP_APP_ID, remoteId)
                                if (!startAppInitialized) {
                                    initStartAppInternal(appCtx, remoteId)
                                }
                            }
                            val remoteSmartlink = snapshot.child("smartlink_url").getValue(String::class.java)?.trim().orEmpty()
                            if (remoteSmartlink.startsWith("https://") || remoteSmartlink.startsWith("http://")) {
                                ed.putString(KEY_SMARTLINK_URL, remoteSmartlink)
                            } else if (snapshot.hasChild("smartlink_url")) {
                                ed.remove(KEY_SMARTLINK_URL)
                            }
                            ed.apply()
                        }

                        override fun onCancelled(error: DatabaseError) {}
                    })
            }
        }
    }

    private fun initStartAppInternal(appCtx: Context, appId: String) {
        runCatching {
            StartAppSDK.init(appCtx, appId, false)
            StartAppSDK.enableReturnAds(false)
            StartAppAd.disableSplash()
            StartAppAd.disableAutoInterstitial()
            startAppInitialized = true
            Log.d(TAG, "Start.io SDK initialized (Rewarded Opt-In mode).")
        }.onFailure {
            Log.w(TAG, "Start.io init failed: ${it.message}")
        }
    }

    /** Core audio/video switch and downloads are 100% free & ad-free. */
    fun showAdForVideo(activity: Activity, songId: String, onAdDismissed: () -> Unit) {
        onAdDismissed()
    }

    fun runWithAd(context: Context, action: () -> Unit) {
        action()
    }

    fun showInterstitialAd(activity: Activity, onAdDismissed: () -> Unit) {
        onAdDismissed()
    }

    /**
     * Plays an opt-in Rewarded Ad (never skipped by Premium/Ad-Free status).
     * Prefers Start.io native Rewarded Video when App ID is configured, with clean 15s WebView fallback.
     */
    fun showAdNow(activity: Activity, onAdDismissed: () -> Unit) {
        showRewardedInternal(activity, onAdDismissed)
    }

    private fun showRewardedInternal(activity: Activity, onAdDismissed: () -> Unit) {
        ensureAdConfigLoaded(activity)
        if (!isNetworkAvailable(activity)) {
            Log.d(TAG, "No network available for rewarded ad.")
            return
        }
        if (activity.isFinishing || activity.isDestroyed) return
        if (isAdInFlight) return
        isAdInFlight = true

        if (startAppInitialized) {
            var settled = false
            val rewardedAd = StartAppAd(activity)
            var videoCompleted = false
            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            val timeoutRunnable = Runnable {
                if (!settled) {
                    settled = true
                    showWebViewRewardedDialog(activity, onAdDismissed)
                }
            }
            mainHandler.postDelayed(timeoutRunnable, 10_000L)
            rewardedAd.setVideoListener {
                videoCompleted = true
            }
            rewardedAd.loadAd(
                StartAppAd.AdMode.REWARDED_VIDEO,
                object : AdEventListener {
                    override fun onReceiveAd(ad: Ad) {
                        activity.runOnUiThread {
                            if (settled) return@runOnUiThread
                            mainHandler.removeCallbacks(timeoutRunnable)
                            if (activity.isFinishing || activity.isDestroyed) {
                                settled = true
                                isAdInFlight = false
                                return@runOnUiThread
                            }
                            val shown = rewardedAd.showAd(object : AdDisplayListener {
                                override fun adHidden(ad: Ad?) {
                                    activity.runOnUiThread {
                                        if (!settled) {
                                            settled = true
                                            isAdInFlight = false
                                            if (videoCompleted) {
                                                onAdDismissed()
                                            }
                                        }
                                    }
                                }

                                override fun adDisplayed(ad: Ad?) {}
                                override fun adClicked(ad: Ad?) {}
                                override fun adNotDisplayed(ad: Ad?) {
                                    activity.runOnUiThread {
                                        if (!settled) {
                                            settled = true
                                            showWebViewRewardedDialog(activity, onAdDismissed)
                                        }
                                    }
                                }
                            })
                            if (!shown && !settled) {
                                settled = true
                                showWebViewRewardedDialog(activity, onAdDismissed)
                            }
                        }
                    }

                    override fun onFailedToReceiveAd(ad: Ad?) {
                        activity.runOnUiThread {
                            mainHandler.removeCallbacks(timeoutRunnable)
                            if (!settled) {
                                settled = true
                                showWebViewRewardedDialog(activity, onAdDismissed)
                            }
                        }
                    }
                },
            )
            return
        }

        showWebViewRewardedDialog(activity, onAdDismissed)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun showWebViewRewardedDialog(activity: Activity, onRewardEarned: () -> Unit) {
        val componentActivity = activity as? ComponentActivity
        if (componentActivity == null || componentActivity.isFinishing || componentActivity.isDestroyed) {
            isAdInFlight = false
            return
        }

        val dialog = Dialog(componentActivity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setCancelable(false)

        val composeView = ComposeView(componentActivity).apply {
            setViewTreeLifecycleOwner(componentActivity)
            setViewTreeViewModelStoreOwner(componentActivity)
            setViewTreeSavedStateRegistryOwner(componentActivity)

            setContent {
                var timeLeft by remember { mutableIntStateOf(REWARDED_AD_DURATION_SECONDS) }
                var pageLoaded by remember { mutableStateOf(false) }
                var loadProgress by remember { mutableIntStateOf(0) }
                var hasError by remember { mutableStateOf(false) }
                var errorMessage by remember { mutableStateOf<String?>(null) }
                var timerStarted by remember { mutableStateOf(false) }
                var rewardClaimed by remember { mutableStateOf(false) }
                var webViewRef by remember { mutableStateOf<WebView?>(null) }

                // Reliable 3s fallback start so timer runs smoothly even if sub-assets load slowly
                LaunchedEffect(Unit) {
                    delay(3000)
                    if (!timerStarted) {
                        timerStarted = true
                    }
                }
                LaunchedEffect(pageLoaded) {
                    if (pageLoaded) {
                        timerStarted = true
                    }
                }
                LaunchedEffect(timerStarted) {
                    if (timerStarted) {
                        while (timeLeft > 0) {
                            delay(1000)
                            timeLeft--
                        }
                    }
                }

                DisposableEffect(Unit) {
                    onDispose {
                        webViewRef?.let {
                            it.stopLoading()
                            it.destroy()
                        }
                    }
                }

                val canClaim = timeLeft <= 0

                val activeAdUrl = remember(componentActivity) { getRewardedAdUrl(componentActivity) }

                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0E14))) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            var lastUserTapMs = 0L
                            WebView(ctx).apply {
                                val adWebView = this
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                CookieManager.getInstance().apply {
                                    setAcceptCookie(true)
                                    setAcceptThirdPartyCookies(adWebView, true)
                                }
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.databaseEnabled = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.javaScriptCanOpenWindowsAutomatically = true
                                settings.setSupportMultipleWindows(true)
                                settings.loadsImagesAutomatically = true
                                settings.blockNetworkImage = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

                                setOnTouchListener { _, event ->
                                    if (event.action == MotionEvent.ACTION_UP) {
                                        lastUserTapMs = System.currentTimeMillis()
                                    }
                                    false
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        loadProgress = newProgress
                                        if (newProgress >= 35 && !timerStarted) {
                                            timerStarted = true
                                        }
                                    }

                                    override fun onCreateWindow(
                                        view: WebView?,
                                        isDialog: Boolean,
                                        isUserGesture: Boolean,
                                        resultMsg: Message?,
                                    ): Boolean {
                                        val isUserTap = isUserGesture || (System.currentTimeMillis() - lastUserTapMs <= 3000L)
                                        val hitUrl = view?.hitTestResult?.extra
                                        if (!hitUrl.isNullOrBlank()) {
                                            if (isUserTap) {
                                                openAdUrlExternally(ctx, hitUrl)
                                            } else {
                                                view?.loadUrl(hitUrl)
                                            }
                                            return false
                                        }
                                        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                        val tempWebView = WebView(ctx).apply {
                                            webViewClient = object : WebViewClient() {
                                                override fun shouldOverrideUrlLoading(
                                                    v: WebView?,
                                                    req: WebResourceRequest?,
                                                ): Boolean {
                                                    val targetUrl = req?.url?.toString().orEmpty()
                                                    if (targetUrl.isNotBlank()) {
                                                        if (isUserTap) {
                                                            openAdUrlExternally(ctx, targetUrl)
                                                        } else {
                                                            view?.loadUrl(targetUrl)
                                                        }
                                                    }
                                                    v?.destroy()
                                                    return true
                                                }
                                            }
                                        }
                                        transport.webView = tempWebView
                                        resultMsg.sendToTarget()
                                        return true
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val url = request?.url?.toString().orEmpty()
                                        if (url.isBlank()) return false
                                        val isUserTap = (request?.hasGesture() == true) ||
                                            (System.currentTimeMillis() - lastUserTapMs <= 3000L)

                                        if (!url.startsWith("http://") && !url.startsWith("https://")) {
                                            if (isUserTap) openAdUrlExternally(ctx, url)
                                            return true
                                        }

                                        if (pageLoaded && isUserTap && url != view?.url) {
                                            openAdUrlExternally(ctx, url)
                                            return true
                                        }
                                        return false
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        pageLoaded = true
                                        loadProgress = 100
                                        timerStarted = true
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?,
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            val desc = error?.description?.toString().orEmpty()
                                            Log.w(TAG, "WebView main frame error: $desc")
                                            hasError = true
                                            errorMessage = desc.ifBlank { "Unable to reach sponsor network" }
                                            timerStarted = true
                                        }
                                    }
                                }
                                loadUrl(activeAdUrl)
                                webViewRef = this
                            }
                        },
                    )

                    if (hasError) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(Color(0xFF0A0E14).copy(alpha = 0.92f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Ad blocked or unavailable",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = errorMessage ?: "Check network or Private DNS",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFF0EA5E9), RoundedCornerShape(14.dp))
                                    .clickable { openAdUrlExternally(componentActivity, activeAdUrl) }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = "Open in Browser",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    } else if (!pageLoaded && loadProgress < 35) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(Color(0xFF0A0E14).copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 22.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                color = Color(0xFF38BDF8),
                                modifier = Modifier.size(30.dp),
                                strokeWidth = 2.5.dp,
                            )
                            Text(
                                text = "Loading Ad...",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .systemBarsPadding()
                            .padding(top = 14.dp, end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!canClaim) {
                            Box(
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (!timerStarted) "Loading Ad..." else "Reward in ${timeLeft}s",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.52f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        webViewRef?.let {
                                            it.stopLoading()
                                            it.loadUrl("about:blank")
                                        }
                                        dialog.dismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text("Close", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .background(Color(0xFF0EA5E9), RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (rewardClaimed) return@clickable
                                        rewardClaimed = true
                                        webViewRef?.let {
                                            it.stopLoading()
                                            it.loadUrl("about:blank")
                                            it.clearHistory()
                                        }
                                        dialog.dismiss()
                                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                            onRewardEarned()
                                        }, 200)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Claim Reward", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Default.SkipNext, contentDescription = "Claim", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        dialog.setOnDismissListener {
            isAdInFlight = false
            composeView.disposeComposition()
        }
        dialog.setContentView(composeView)
        dialog.show()
    }

    fun refreshAdFreeState(context: Context) {
        isAdFreeFlow.value = true
    }

    /** Forced playback/banner ads are permanently removed; only Premium entitlements remain separate. */
    fun isAdFree(context: Context): Boolean = true

    fun hasPremiumFeatures(context: Context): Boolean {
        val prefs = context.getSharedPreferences("premium_prefs", Context.MODE_PRIVATE)
        val expiryTime = prefs.getLong("subscription_expiry", 0L)
        return prefs.getBoolean("is_permanent", false) || System.currentTimeMillis() < expiryTime
    }

    fun getAdFreeTier(context: Context): Int = 0
    fun getRemainingAdFreeMillis(context: Context): Long = 0L
    fun grantTierAdFree(context: Context, tier: Int) {}
    fun grantOneHourAdFree(context: Context) {}
    fun getRemainingAdFreeTime(context: Context): String = ""

    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }
}

object BannerCache {
    fun clear() {}
}

@Composable
fun BannerAdView(modifier: Modifier = Modifier, slot: String? = null) {
    // Banner ads removed across library, online, playlist, and video screens for clean UX.
}

fun PlayerViewModel.playOnlineSongWithAd(
    context: Context,
    song: com.musicplayer.lytrix.model.JioSaavnSong,
    list: List<com.musicplayer.lytrix.model.JioSaavnSong>,
    isShuffle: Boolean = false,
) = playOnlineSong(song, list, isShuffle)

fun PlayerViewModel.playLytrixSongWithAd(
    song: com.musicplayer.lytrix.LytrixSongItem,
    context: Context,
    channelId: String? = null,
    mediaType: String? = null,
) = playLytrixSong(song, context, channelId, mediaType)

fun PlayerViewModel.playLytrixPlaylistWithAd(
    list: List<PlayerViewModel.YtMusicTrack>,
    index: Int,
    context: Context,
    albumTitle: String? = null,
    isShuffle: Boolean = false,
) = playLytrixPlaylist(list, index, context, albumTitle, isShuffle)

fun PlayerViewModel.playPodcastWithAd(
    context: Context,
    episode: com.musicplayer.lytrix.PodcastEpisode,
    list: List<com.musicplayer.lytrix.PodcastEpisode>,
    isRadio: Boolean = false
) = playPodcast(episode, list, isRadio)

fun PlayerViewModel.playAudiobookWithAd(
    context: Context,
    chapter: com.musicplayer.lytrix.PodcastEpisode,
    list: List<com.musicplayer.lytrix.PodcastEpisode>
) = playAudiobook(chapter, list)

private fun openAdUrlExternally(ctx: Context, rawUrl: String): Boolean {
    return runCatching {
        if (rawUrl.startsWith("intent://")) {
            val intent = Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(ctx.packageManager) != null) {
                ctx.startActivity(intent)
                return true
            }
            val fallback = intent.getStringExtra("browser_fallback_url")
            if (!fallback.isNullOrBlank()) {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallback)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            }
            val pkg = intent.`package`
            if (!pkg.isNullOrBlank()) {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            }
            false
        } else {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }
    }.getOrDefault(false)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
