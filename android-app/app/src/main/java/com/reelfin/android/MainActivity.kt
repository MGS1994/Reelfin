package com.reelfin.android

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.reelfin.android.ui.ReelFinApp
import com.reelfin.android.ui.theme.ReelFinTheme

class MainActivity : ComponentActivity() {

    var isInPipMode by mutableStateOf(false)
        private set

    var isPlayerActiveForPip: Boolean = false
    var activeVideoWidth: Int = 16
    var activeVideoHeight: Int = 9

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // True edge-to-edge transparent dark system bars for modern immersive hero artwork
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        // Configure high-speed Coil memory & disk cache for buttery 120Hz scrolling
        val imageLoader = ImageLoader.Builder(applicationContext)
            .memoryCache {
                MemoryCache.Builder(applicationContext)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(applicationContext.cacheDir.resolve("reelfin_image_cache"))
                    .maxSizeBytes(150L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
        Coil.setImageLoader(imageLoader)

        setContent {
            ReelFinTheme {
                ReelFinApp()
            }
        }
    }

    fun enterPlayerPipMode(videoWidth: Int = activeVideoWidth, videoHeight: Int = activeVideoHeight) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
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
        if (isPlayerActiveForPip && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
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
