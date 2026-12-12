package com.reelfin.android

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.reelfin.android.data.JellyfinClient
import com.reelfin.android.tv.LocalIsTv
import com.reelfin.android.tv.isAndroidTvDevice
import com.reelfin.android.ui.ReelFinApp
import com.reelfin.android.ui.theme.ReelFinTheme
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {

    companion object {
        private val coilInitialized = AtomicBoolean(false)
    }

    var isInPipMode by mutableStateOf(false)
        private set

    var pendingDeepLinkItemId by mutableStateOf<String?>(null)
        private set

    var isPlayerActiveForPip: Boolean = false
    var activeVideoWidth: Int = 16
    var activeVideoHeight: Int = 9
    private var isTvDevice: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isTvDevice = isAndroidTvDevice(applicationContext)
        extractPlayDeepLink(intent)

        // True edge-to-edge transparent dark system bars for modern immersive hero artwork
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        // Initialize Coil once per process, sharing HTTP/2 sockets with JellyfinClient and tuning RAM for TV sticks
        if (coilInitialized.compareAndSet(false, true)) {
            val appCtx = applicationContext
            val memPercent = if (isTvDevice) 0.16 else 0.25
            val diskBytes = if (isTvDevice) 100L * 1024L * 1024L else 150L * 1024L * 1024L
            val imageLoader = ImageLoader.Builder(appCtx)
                .okHttpClient { JellyfinClient.sharedOkHttpClient }
                .allowRgb565(true)
                .memoryCache {
                    MemoryCache.Builder(appCtx)
                        .maxSizePercent(memPercent)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(appCtx.cacheDir.resolve("reelfin_image_cache"))
                        .maxSizeBytes(diskBytes)
                        .build()
                }
                .crossfade(true)
                .respectCacheHeaders(false)
                .build()
            Coil.setImageLoader(imageLoader)
        }

        setContent {
            ReelFinTheme {
                CompositionLocalProvider(LocalIsTv provides isTvDevice) {
                    ReelFinApp(
                        deepLinkPlayItemId = pendingDeepLinkItemId,
                        onConsumeDeepLink = { pendingDeepLinkItemId = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractPlayDeepLink(intent)
    }

    private fun extractPlayDeepLink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme.equals("reelfin", ignoreCase = true) &&
            data.host.equals("play", ignoreCase = true)
        ) {
            val id = data.getQueryParameter("id")?.takeIf { it.isNotBlank() }
            if (id != null) {
                pendingDeepLinkItemId = id
            }
        }
    }

    fun enterPlayerPipMode(videoWidth: Int = activeVideoWidth, videoHeight: Int = activeVideoHeight) {
        if (isTvDevice || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val safeW = if (videoWidth > 0) videoWidth else 16
            val safeH = if (videoHeight > 0) videoHeight else 9
            // Android PiP requires aspect ratio strictly between 1:2.39 and 2.39:1
            val rawRatio = safeW.toFloat() / safeH.toFloat()
            val clampedRatio = rawRatio.coerceIn(0.45f, 2.35f)
            val rational = Rational((clampedRatio * 1000).toInt(), 1000)

            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(rational)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(false)
            }
            enterPictureInPictureMode(builder.build())
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!isTvDevice && isPlayerActiveForPip && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPlayerPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }
}
