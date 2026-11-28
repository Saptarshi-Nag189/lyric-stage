package com.lyricstage.stage

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import android.os.SystemClock
import com.lyricstage.audio.AudioOnsets
import com.lyricstage.background.StageGlassField
import com.lyricstage.core.clock.PlaybackClock
import com.lyricstage.core.lyrics.LyricsKind
import com.lyricstage.core.lyrics.Lyrics
import com.lyricstage.core.palette.StagePalette
import com.lyricstage.core.stage.LineTiming
import com.lyricstage.core.stage.Ripple
import com.lyricstage.core.stage.SizeF
import com.lyricstage.core.stage.TemplateId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * The kinetic lyrics stage. One frame loop reads the clock once per frame; drawing happens
 * in two Canvas passes (settled words, and fast-moving words under a blur layer on API 31+).
 * Nothing recomposes per frame.
 *
 * The words can be drawn as glass two ways. Where there is no field to cut them from -
 * no liquid background, battery saver, an older device - each word is drawn with the
 * classic glass treatment inside the drawing: a thin milky veil the background shows
 * through, lit at its top edge. With the liquid field (Android 13+) the words are cut
 * from the field itself, the way the glass panels are cut from it: the letters are
 * painted with the field behind them, so the background is genuinely visible through
 * the glass, clear to milky with the frost slider. While the controls are open
 * ([dimmed]) the line stays glass and frosts a little more when glass is on, and fades
 * back behind the controls when it is off.
 */
@Composable
fun LyricStage(
    lyrics: Lyrics,
    clock: PlaybackClock,
    palette: StagePalette,
    playSeed: Int,
    lockedTemplate: TemplateId?,
    /** The layouts Auto picks from, when no template is locked. Empty means all of them. */
    pool: Collection<TemplateId> = TemplateId.entries,
    fontScale: Float,
    lyricFont: LyricFont,
    glass: Float = 0f,
    frost: Float = 0f,
    highlightIntensity: Float,
    reduceMotion: Boolean,
    isPlaying: Boolean,
    /** Changes whenever the player reports a new position (seek, track change). */
    anchor: Long,
    /** Battery saver: words fade in whole, and the loop sleeps between changes. */
    simple: Boolean,
    /** Controls are open: with glass on the line frosts, with glass off it fades back. */
    dimmed: Boolean,
    /** The field the glass words are cut from; null when there is none. */
    glassField: StageGlassField? = null,
    showFps: Boolean,
    /** Vocal onsets for audio sync, or null when it is off. */
    audio: AudioOnsets?,
    onRipple: (Ripple) -> Unit,
    onVisibleTemplate: (TemplateId?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val resolver = LocalFontFamilyResolver.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    // The size the stage is laid out for. The swipe-up gesture and the system bars briefly
    // change the window size; following each change re-laid every line mid-song (a line
    // could jump to other rows or vanish for a moment). Size changes are taken only while
    // the app is in front and once the size has held still, and the stage being shown
    // stays up until the new layout is ready.
    val resumed = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.RESUMED)
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(size, resumed) {
        if (size == stageSize || size.width == 0 || size.height == 0) return@LaunchedEffect
        if (stageSize != IntSize.Zero) {
            if (!resumed) return@LaunchedEffect
            delay(SIZE_SETTLE_MS)
        }
        stageSize = size
    }

    val prepared by produceState<PreparedStage?>(null, lyrics, stageSize, playSeed, lockedTemplate, pool, reduceMotion, fontScale, density, lyricFont) {
        val size = stageSize
        // another song's lines must never show while this one is prepared
        if (value?.plan?.lyrics !== lyrics) value = null
        if (size.width == 0 || size.height == 0 || lyrics.lines.isEmpty()) {
            value = null
            return@produceState
        }
        StageFonts.lyricFont = lyricFont
        value = withContext(Dispatchers.Default) {
            // prepare builds one cacheless measurer per worker itself; the resolver is the
            // only shared thing, and its caches are synchronized
            PreparedStage.prepare(
                lyrics, SizeF(size.width.toFloat(), size.height.toFloat()), resolver, density,
                playSeed, lockedTemplate, reduceMotion, fontScale, pool,
            )
        }
    }

    val frame = remember { StageFrame() }
    val renderer = remember { StageRenderer() }

    // Glass: the line is glass while the controls are open whatever the setting says, and
    // the words cut from the field take over from the drawn kind whenever there is a
    // field. The crossfade animates, so opening the controls melts the line.
    // With glass on, the line stays glass and frosts a little more while the controls are
    // open. With glass off it does what it did before glass existed: it fades back behind
    // the controls (below), and never turns to glass at all.
    val glassOn = glass > 0.01f
    val glassTarget = glass
    val frostNow = if (dimmed && glassOn) max(frost, OVERLAY_FROST) else frost
    val glassAnim by animateFloatAsState(glassTarget, tween(280), label = "stage-glass")
    // the frost eases with the glass, so the line does not jump to a milkier look first
    val frostAnim by animateFloatAsState(frostNow, tween(280), label = "stage-frost")
    val colours = remember(palette, highlightIntensity, glassAnim, frostAnim) {
        StageColours(palette, highlightIntensity, glassAnim, frostAnim)
    }

    val ripple by rememberUpdatedState(onRipple)
    val visibleTemplate by rememberUpdatedState(onVisibleTemplate)
    val calm by rememberUpdatedState(reduceMotion)
    val onsets by rememberUpdatedState(audio)
    val prep = prepared

    // Runs while playing; when paused it draws for a moment more (the dim and any entrance
    // finish) and then stops until playback or position changes. In battery saver mode it
    // also sleeps between word changes instead of drawing every frame.
    LaunchedEffect(prep, clock, isPlaying, anchor, simple) {
        frame.tracker.reset()
        var lastTemplate: TemplateId? = null
        var stopAt = -1L
        while (isActive) {
            val nanos = withFrameNanos { nanos ->
                val pos = clock.currentPositionMs()
                frame.positionMs = pos
                if (prep != null) {
                    val li = LineTiming.visibleLine(prep.plan.lyrics, pos)
                    frame.line = li
                    frame.wordShiftMs = alignWords(frame, onsets, prep, li, pos)
                    frame.blur.floatValue = renderer.motionBlur(prep, li, pos - frame.wordShiftMs, calm)
                    frame.ripples.clear()
                    if (!calm) frame.tracker.update(prep.plan, pos, frame.ripples)
                    for (r in frame.ripples) ripple(r)
                    val t = if (li >= 0) prep.plan.templates[li] else null
                    if (t != null && t != lastTemplate) {
                        lastTemplate = t
                        visibleTemplate(t)
                    }
                } else {
                    frame.line = -1
                    frame.blur.floatValue = 0f
                }
                frame.countFrame(nanos)
                frame.tick.longValue = nanos
                nanos
            }
            if (!isPlaying) {
                if (stopAt < 0) stopAt = nanos + PAUSED_TAIL_NS
                if (nanos > stopAt) break
            } else if (simple && prep != null) {
                val idle = renderer.idleMs(prep, frame.line, frame.positionMs - frame.wordShiftMs)
                if (idle > IDLE_MIN_MS) delay(idle.coerceAtMost(IDLE_MAX_MS))
            }
        }
    }

    // The glass words need a height map each, made from their letters. Making them the
    // moment a line first turns to glass - the controls opening, a new line arriving -
    // stopped those very frames to blur every word on the main thread, which is what made
    // the switch to the overlay stutter. They are made ahead now, off the main thread:
    // the line on stage and the next one, whenever the line changes.
    // With glass off nothing on stage is ever drawn as glass, so nothing is made.
    LaunchedEffect(prep, glassField, glassOn) {
        val p = prep ?: return@LaunchedEffect
        val field = glassField ?: return@LaunchedEffect
        if (!glassOn) return@LaunchedEffect
        snapshotFlow { frame.tick.longValue; frame.line }
            .distinctUntilChanged()
            .collect { li ->
                val first = li.coerceAtLeast(0)
                withContext(Dispatchers.Default) {
                    for (l in first..minOf(first + 1, p.words.size - 1)) {
                        val layout = p.plan.layouts[l]
                        field.warm(p.words[l].mapIndexed { k, tl -> tl to layout.words[k].fontPx })
                    }
                }
            }
    }

    // while paused (without the controls) the stage dims back, holding the current line;
    // with the controls open, glass on: the glass itself is the dimming; glass off: the
    // line fades back, as it always did
    val target = when {
        dimmed -> if (glassOn) 1f else OVERLAY_DIM
        !isPlaying -> 0.55f
        else -> 1f
    }
    val dim by animateFloatAsState(target, tween(300), label = "stage-dim")

    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .graphicsLayer { alpha = dim },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            frame.tick.longValue
            val p = prep ?: return@Canvas
            with(renderer) {
                if (frame.line < 0) drawGapDots(p, frame.positionMs, colours, reduceMotion)
                else drawLine(p, frame.line, frame.positionMs, colours, reduceMotion, StageLayer.SETTLED, frame.wordShiftMs, sweep = !simple, field = glassField)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = if (frame.blur.floatValue > 0.5f) BlurEffect(frame.blur.floatValue, frame.blur.floatValue, TileMode.Decal) else null
                    },
            ) {
                frame.tick.longValue
                val p = prep ?: return@Canvas
                with(renderer) { drawLine(p, frame.line, frame.positionMs, colours, reduceMotion, StageLayer.MOTION, frame.wordShiftMs, sweep = !simple, field = glassField) }
            }
        }
        if (showFps) {
            val fps by frame.fps
            Text(
                "$fps fps",
                color = if (fps >= 55) Color(0xFF30D158) else Color(0xFFFF9F0A),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp),
            )
        }
    }
}

/**
 * Audio sync: converts fresh vocal onsets to playback time and lets the aligner nudge the
 * current line's estimated words. Lyrics with real word timings are left alone.
 */
private fun alignWords(frame: StageFrame, audio: AudioOnsets?, prep: PreparedStage, li: Int, pos: Long): Long {
    if (audio == null || li < 0 || prep.plan.lyrics.kind != LyricsKind.LINE_SYNCED) {
        frame.aligner.reset()
        audio?.onsets?.clear()
        return 0
    }
    val now = SystemClock.elapsedRealtime()
    frame.onsetScratch.clear()
    while (true) {
        val o = audio.onsets.poll() ?: break
        frame.onsetScratch += pos - (now - o.at)
    }
    frame.aligner.update(li, prep.plan.lines[li], frame.onsetScratch)
    return frame.aligner.shiftMs
}

/** After pausing, keep drawing this long so the dim and any entrance can finish. */
private const val PAUSED_TAIL_NS = 700_000_000L
/** How long a new stage size must hold before the lines are laid out again. */
private const val SIZE_SETTLE_MS = 350L
private const val IDLE_MIN_MS = 40L
private const val IDLE_MAX_MS = 1_000L
/** How far the line fades back behind the controls when glass is off, as before 2.5.0. */
private const val OVERLAY_DIM = 0.3f

/** The least frost on the overlay glass, so the line stays readable over busy colour. */
private const val OVERLAY_FROST = 0.35f
