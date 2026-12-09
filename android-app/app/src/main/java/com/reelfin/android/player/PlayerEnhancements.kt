package com.reelfin.android.player

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.view.Display
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.Renderer
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import com.reelfin.android.data.ChapterInfo
import com.reelfin.android.data.MediaSegmentInfo
import com.reelfin.android.data.PlaybackPreferences
import kotlin.math.abs

/**
 * Delegating Media3 text renderer that shifts subtitle presentation timing in real time
 * (positive offset delays subtitles later; negative offset shows subtitles earlier) with zero rebuffering.
 */
@UnstableApi
class OffsetTextRenderer(
    private val delegate: Renderer,
    private val getOffsetMs: () -> Long
) : Renderer by delegate {

    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        val shiftedUs = (positionUs - getOffsetMs() * 1_000L).coerceAtLeast(0L)
        delegate.render(shiftedUs, elapsedRealtimeUs)
    }

    override fun resetPosition(positionUs: Long) {
        val shiftedUs = (positionUs - getOffsetMs() * 1_000L).coerceAtLeast(0L)
        delegate.resetPosition(shiftedUs)
    }
}

enum class SkipSegmentType(val buttonLabel: String) {
    INTRO("Skip Intro"),
    RECAP("Skip Recap"),
    OUTRO("Skip Credits")
}

data class SkipSegment(
    val type: SkipSegmentType,
    val startMs: Long,
    val endMs: Long
)

object SegmentResolver {
    private val INTRO_REGEX = Regex("""\b(intro|opening|op|title sequence|theme song)\b""", RegexOption.IGNORE_CASE)
    private val RECAP_REGEX = Regex("""\b(recap|previously)\b""", RegexOption.IGNORE_CASE)
    private val OUTRO_REGEX = Regex("""\b(outro|credits|end credits|ending|ed|next episode preview)\b""", RegexOption.IGNORE_CASE)

    fun resolve(
        serverSegments: List<MediaSegmentInfo>,
        chapters: List<ChapterInfo>,
        durationMs: Long
    ): List<SkipSegment> {
        val fromApi = serverSegments.mapNotNull { seg ->
            val segType = when (seg.type.lowercase()) {
                "intro" -> SkipSegmentType.INTRO
                "recap" -> SkipSegmentType.RECAP
                "outro" -> SkipSegmentType.OUTRO
                else -> null
            } ?: return@mapNotNull null
            if (seg.endMs <= seg.startMs + 3_000L) return@mapNotNull null
            SkipSegment(segType, seg.startMs, seg.endMs)
        }
        if (fromApi.isNotEmpty()) {
            return fromApi.sortedBy { it.startMs }
        }

        if (chapters.isEmpty()) return emptyList()
        val sorted = chapters.sortedBy { it.startSeconds }
        val derived = mutableListOf<SkipSegment>()
        for (i in sorted.indices) {
            val ch = sorted[i]
            val title = ch.name?.trim().orEmpty()
            if (title.isBlank()) continue
            val startMs = ch.startSeconds * 1_000L
            val rawEndMs = if (i + 1 < sorted.size) {
                sorted[i + 1].startSeconds * 1_000L
            } else {
                durationMs.coerceAtLeast(startMs + 60_000L)
            }
            val lengthMs = rawEndMs - startMs
            // Ignore unrealistically short (<5s) or full-show (>6m) chapter matches
            if (lengthMs < 5_000L || lengthMs > 360_000L) continue

            val type = when {
                INTRO_REGEX.containsMatchIn(title) -> SkipSegmentType.INTRO
                RECAP_REGEX.containsMatchIn(title) -> SkipSegmentType.RECAP
                OUTRO_REGEX.containsMatchIn(title) -> SkipSegmentType.OUTRO
                else -> null
            } ?: continue

            derived.add(SkipSegment(type, startMs, rawEndMs))
        }
        return derived
    }
}

@UnstableApi
object SubtitleStyleHelper {
    fun applyStyle(view: SubtitleView?, prefs: PlaybackPreferences) {
        if (view == null) return
        val fgColor = when (prefs.subtitleColorKey) {
            "amber" -> Color.parseColor("#F5A623")
            "yellow" -> Color.parseColor("#FDE047")
            "cyan" -> Color.parseColor("#67E8F9")
            else -> Color.WHITE
        }
        val bgColor = when (prefs.subtitleBgStyle) {
            "none" -> Color.TRANSPARENT
            "solid" -> Color.argb(225, 10, 12, 18)
            else -> Color.argb(145, 10, 12, 18)
        }
        val edgeType = if (prefs.subtitleBgStyle == "none") {
            CaptionStyleCompat.EDGE_TYPE_OUTLINE
        } else {
            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        }
        val style = CaptionStyleCompat(
            fgColor,
            bgColor,
            Color.TRANSPARENT,
            edgeType,
            Color.BLACK,
            Typeface.DEFAULT_BOLD
        )
        view.setApplyEmbeddedStyles(false)
        view.setApplyEmbeddedFontSizes(false)
        view.setStyle(style)
        val clampedScale = prefs.subtitleSizeScale.coerceIn(0.75f, 1.6f)
        view.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * clampedScale)
        view.setBottomPaddingFraction(prefs.subtitleBottomPadding.coerceIn(0.04f, 0.24f))
    }
}

/**
 * Matches Android TV / Google TV display refresh rate to native cinema frame rate (e.g. 23.976/24/25/50/60Hz)
 * for judder-free playback, restoring the default display mode on player exit.
 */
object TvFrameRateMatcher {
    fun matchFrameRate(activity: Activity?, videoFps: Float): Float? {
        if (activity == null || videoFps < 15f || videoFps > 125f) return null
        return runCatching {
            val win = activity.window ?: return@runCatching null
            val display: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            } ?: return@runCatching null

            val currentMode = display.mode ?: return@runCatching null
            val sameResModes = display.supportedModes.filter { mode ->
                mode.physicalWidth == currentMode.physicalWidth &&
                    mode.physicalHeight == currentMode.physicalHeight
            }
            if (sameResModes.size <= 1) return@runCatching null

            var bestMode: Display.Mode? = null
            var bestScore = Float.MAX_VALUE
            for (mode in sameResModes) {
                val hz = mode.refreshRate
                for (mult in 1..5) {
                    val target = videoFps * mult
                    val diff = abs(hz - target)
                    if (diff <= 0.15f) {
                        // Prefer exact 1x match (23.976Hz) or clean 2x/5x integer multiples
                        val penalty = diff * 10f + (mult - 1) * 0.25f
                        if (penalty < bestScore) {
                            bestScore = penalty
                            bestMode = mode
                        }
                    }
                }
            }

            val chosen = bestMode ?: return@runCatching null
            if (chosen.modeId == currentMode.modeId) return@runCatching null
            val lp = win.attributes
            lp.preferredDisplayModeId = chosen.modeId
            win.attributes = lp
            chosen.refreshRate
        }.getOrNull()
    }

    fun restoreDefaultMode(activity: Activity?) {
        if (activity == null) return
        runCatching {
            val win = activity.window ?: return@runCatching
            val lp = win.attributes
            if (lp.preferredDisplayModeId != 0) {
                lp.preferredDisplayModeId = 0
                win.attributes = lp
            }
        }
    }
}

/**
 * Real-time dialogue boost / night loudness enhancer backed by Android's native LoudnessEnhancer DSP.
 */
class AudioBoostController {
    private var enhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0

    fun applyBoost(audioSessionId: Int, boostDb: Int) {
        if (audioSessionId == 0) return
        runCatching {
            if (boostDb <= 0) {
                enhancer?.enabled = false
                return@runCatching
            }
            if (enhancer == null || attachedSessionId != audioSessionId) {
                release()
                enhancer = LoudnessEnhancer(audioSessionId)
                attachedSessionId = audioSessionId
            }
            enhancer?.setTargetGain(boostDb.coerceIn(0, 12) * 100)
            enhancer?.enabled = true
        }
    }

    fun release() {
        runCatching { enhancer?.release() }
        enhancer = null
        attachedSessionId = 0
    }
}

object LanguageCatalog {
    val audioOptions: List<Pair<String, String>> = listOf(
        "auto" to "Device Default",
        "eng" to "English",
        "jpn" to "Japanese",
        "hin" to "Hindi",
        "spa" to "Spanish",
        "fra" to "French",
        "deu" to "German",
        "kor" to "Korean"
    )

    val subtitleOptions: List<Pair<String, String>> = listOf(
        "off" to "Off",
        "eng" to "English",
        "spa" to "Spanish",
        "fra" to "French",
        "deu" to "German",
        "hin" to "Hindi",
        "jpn" to "Japanese",
        "kor" to "Korean"
    )

    fun toIso2(code: String): String? = when (code.lowercase()) {
        "eng" -> "en"
        "jpn" -> "ja"
        "hin" -> "hi"
        "spa" -> "es"
        "fra" -> "fr"
        "deu" -> "de"
        "kor" -> "ko"
        else -> null
    }

    fun labelFor(code: String, isSubtitle: Boolean): String {
        val list = if (isSubtitle) subtitleOptions else audioOptions
        return list.firstOrNull { it.first == code }?.second ?: code.uppercase()
    }
}
